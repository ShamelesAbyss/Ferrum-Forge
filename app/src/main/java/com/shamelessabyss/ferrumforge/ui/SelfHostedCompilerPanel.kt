package com.shamelessabyss.ferrumforge.ui

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.shamelessabyss.ferrumforge.R
import com.shamelessabyss.ferrumforge.data.BellatrixWalkthrough
import com.shamelessabyss.ferrumforge.data.CompilerBackendSettingsStore
import com.shamelessabyss.ferrumforge.data.RustCoach
import com.shamelessabyss.ferrumforge.data.SelfHostedCompilerSettings
import com.shamelessabyss.ferrumforge.execution.RustCompilerApiException
import com.shamelessabyss.ferrumforge.execution.RustCompilerClient
import com.shamelessabyss.ferrumforge.execution.WamrExecutor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.URI
import java.nio.charset.StandardCharsets

private const val MAX_VISIBLE_OUTPUT_CHARS = 64 * 1024

private const val MAX_DIAGNOSTIC_SUMMARIES = 12

private data class RustDiagnosticSummary(
    val code: String?,
    val message: String,
    val line: Int?
)

private fun parseRustDiagnosticSummaries(raw: String): List<RustDiagnosticSummary> =
    raw.lineSequence().mapNotNull { line ->
        val json = runCatching { JSONObject(line) }.getOrNull() ?: return@mapNotNull null
        if (json.optString("level") != "error") return@mapNotNull null
        val message = json.optString("message").takeIf { it.isNotBlank() && !it.startsWith("aborting due to ") }
            ?: return@mapNotNull null
        val spans = json.optJSONArray("spans")
        val primary = spans?.let {
            (0 until it.length()).asSequence().mapNotNull(it::optJSONObject).firstOrNull { span ->
                span.optBoolean("is_primary")
            }
        }
        // The protocol compiles one source snapshot as main.rs. A library span is not a line in that snapshot.
        val sourceLine = primary?.takeIf {
            it.optString("file_name").replace('\\', '/').substringAfterLast('/') == "main.rs"
        }?.optInt("line_start", 0)?.takeIf { it > 0 }
        val code = json.optJSONObject("code")?.optString("code")?.takeIf(String::isNotBlank)
        RustDiagnosticSummary(code, message, sourceLine)
    }.distinct().take(MAX_DIAGNOSTIC_SUMMARIES + 1).toList()

private fun renderCompilerDetails(raw: String): String = raw.lineSequence().joinToString("\n") { line ->
    runCatching { JSONObject(line).optString("rendered") }
        .getOrNull()?.trimEnd()?.takeIf(String::isNotEmpty) ?: line
}.take(MAX_VISIBLE_OUTPUT_CHARS)

@Composable
fun SelfHostedCompilerPanel(
    context: Context,
    source: String,
    activeFile: String,
    onNavigateToLine: (Int) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val settings by CompilerBackendSettingsStore.settings(context).collectAsState(initial = SelfHostedCompilerSettings())
    val scope = rememberCoroutineScope()
    var settingsDialog by rememberSaveable { mutableStateOf(false) }
    var confirmSendDialog by rememberSaveable { mutableStateOf(false) }
    var endpointDraft by rememberSaveable { mutableStateOf("") }
    var tokenDraft by remember { mutableStateOf("") }
    var sharingAcknowledged by rememberSaveable { mutableStateOf(false) }
    var running by remember { mutableStateOf(false) }
    var activeJob by remember { mutableStateOf<Job?>(null) }
    var status by rememberSaveable { mutableStateOf("Optional self-hosted compiler is disabled until you configure it.") }
    // Compiler diagnostics may echo source. Do not serialize the transcript into activity state.
    var output by remember { mutableStateOf("") }
    var lastRunFingerprint by rememberSaveable { mutableStateOf<Int?>(null) }
    var lastRunFile by rememberSaveable { mutableStateOf<String?>(null) }
    var isCompilerDiagnostics by rememberSaveable { mutableStateOf(false) }
    var expandedDiagnostic by remember(output) { mutableStateOf<Int?>(null) }
    var showCompilerDetails by remember(output) { mutableStateOf(false) }
    val sourceBytes = remember(source) { source.toByteArray(StandardCharsets.UTF_8).size }
    val isStale = lastRunFingerprint != null &&
        (lastRunFingerprint != source.hashCode() || activeFile != lastRunFile)
    val diagnosticSummaries = remember(output, isCompilerDiagnostics) {
        if (isCompilerDiagnostics) parseRustDiagnosticSummaries(output) else emptyList()
    }
    val endpointHost = runCatching { URI(settings.endpoint).host }.getOrNull().orEmpty()
    val canCompile = settings.isConfigured && RustCompilerClient.isAllowedEndpoint(settings.endpoint) &&
        RustCompilerClient.isAllowedBearerToken(settings.token) && sourceBytes in 1..(1024 * 1024) && !running

    fun startCompileAndRun(sourceSnapshot: String, settingsSnapshot: SelfHostedCompilerSettings) {
        if (running) return
        running = true
        lastRunFingerprint = sourceSnapshot.hashCode()
        lastRunFile = activeFile
        isCompilerDiagnostics = false
        output = ""
        status = "Sending the confirmed source snapshot to the self-hosted compiler…"
        activeJob = scope.launch {
            try {
                val artifact = RustCompilerClient.compile(
                    endpoint = settingsSnapshot.endpoint,
                    bearerToken = settingsSnapshot.token,
                    source = sourceSnapshot,
                    edition = "2021"
                )
                status = "rustc compiled ${artifact.target}; executing the returned module locally in WAMR…"
                val execution = WamrExecutor.executeOnIo(
                    artifact.module,
                    timeoutMs = 10_000,
                    maxOutputBytes = 64 * 1024,
                    maxMemoryPages = 512
                )
                val details = buildString {
                    if (execution.stdout.isNotEmpty()) append(execution.stdout)
                    if (execution.stderr.isNotEmpty()) {
                        if (isNotEmpty()) append("\n")
                        append("[stderr]\n").append(execution.stderr)
                    }
                    if (execution.exitCode != null) {
                        if (isNotEmpty()) append("\n")
                        append("Process exit code: ").append(execution.exitCode)
                    }
                    execution.error?.let { error ->
                        if (isNotEmpty()) append("\n")
                        append("Runner error: ").append(error)
                    }
                    if (execution.timedOut) append("\nExecution timed out and was stopped.")
                    if (execution.cancelled) append("\nExecution was cancelled.")
                    if (execution.outputTruncated) append("\n[Output capped at 64 KiB]")
                }
                output = details.take(MAX_VISIBLE_OUTPUT_CHARS)
                status = if (execution.succeeded) {
                    "Compile succeeded; local WASI execution exited with code 0."
                } else {
                    "Compilation succeeded, but local WASI execution did not complete successfully."
                }
            } catch (cancelled: CancellationException) {
                status = "Compile/run cancelled."
                throw cancelled
            } catch (failure: RustCompilerApiException) {
                status = "rustc/API ${failure.errorCode} (HTTP ${failure.statusCode}): ${failure.message}"
                isCompilerDiagnostics = failure.errorCode == "compile_error" && !failure.diagnostics.isNullOrBlank()
                output = failure.diagnostics?.take(MAX_VISIBLE_OUTPUT_CHARS)
                    ?: failure.exitCode?.let { "rustc exit code: $it" }.orEmpty()
                if (failure.timedOut) status = "Self-hosted rustc timed out; no program was run."
            } catch (failure: Exception) {
                status = "Compile/run failed: ${failure.message ?: failure.javaClass.simpleName}"
                output = "No simulated compiler result is shown. Check the configured endpoint and retry."
            } finally {
                running = false
                activeJob = null
            }
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("SELF-HOSTED RUST COMPILER", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                    Text(if (settings.isConfigured) "Configured · $endpointHost" else "Not configured", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                }
                TextButton(
                    enabled = !running,
                    onClick = {
                        endpointDraft = settings.endpoint
                        tokenDraft = settings.token
                        sharingAcknowledged = false
                        settingsDialog = true
                    }
                ) { Text("Settings") }
            }
            if (!compact) Text(
                "The server compiles one dependency-free Rust file. Ferrum Forge receives WASI bytecode and runs it locally; the server never executes learner programs.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = { confirmSendDialog = true },
                    enabled = canCompile,
                    modifier = Modifier.weight(1f)
                ) { Text("Compile & run") }
                if (running) {
                    OutlinedButton(onClick = { activeJob?.cancel() }) { Text("Cancel") }
                }
            }
            if (sourceBytes > 1024 * 1024) {
                Text("This source exceeds the 1 MiB service limit.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
            }
            Text(status, style = MaterialTheme.typography.bodySmall, color = if (status.contains("failed", ignoreCase = true) || status.contains("error", ignoreCase = true) || status.contains("timed out", ignoreCase = true)) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
            if (isStale) {
                Text("The editor source changed after this result; run again to validate the current version.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
            }
            if (output.isNotEmpty()) {
                Text("DIAGNOSTICS / LOCAL OUTPUT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                // Expanded advice shares one bounded, accessible viewport with raw compiler output.
                // Keep the compiler buttons and shell input reachable on compact displays.
                Column(
                    Modifier.fillMaxWidth().heightIn(max = if (compact) 116.dp else 220.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    if (diagnosticSummaries.isNotEmpty()) {
                        diagnosticSummaries.take(MAX_DIAGNOSTIC_SUMMARIES).forEachIndexed { index, diagnostic ->
                            val expanded = expandedDiagnostic == index
                            CompilerDiagnosticCard(
                                diagnostic = diagnostic,
                                expanded = expanded,
                                isStale = isStale,
                                onToggleGuidance = { expandedDiagnostic = if (expanded) null else index },
                                onNavigateToLine = onNavigateToLine
                            )
                        }
                        if (diagnosticSummaries.size > MAX_DIAGNOSTIC_SUMMARIES) {
                            Text(
                                stringResource(R.string.compiler_diagnostics_more),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        TextButton(onClick = { showCompilerDetails = !showCompilerDetails }) {
                            Text(stringResource(if (showCompilerDetails) R.string.compiler_details_hide else R.string.compiler_details_show))
                        }
                    }
                    if (diagnosticSummaries.isEmpty() || showCompilerDetails) {
                        val details = remember(output, isCompilerDiagnostics) {
                            if (isCompilerDiagnostics) renderCompilerDetails(output) else output
                        }
                        Text(
                            details,
                            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }

    if (settingsDialog) {
        AlertDialog(
            onDismissRequest = { settingsDialog = false },
            title = { Text("Self-hosted compiler") },
            text = {
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Configure only a server you control. Saving sends no network request. Release builds require HTTPS; debug builds also permit HTTP to localhost for the emulator integration test.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = endpointDraft,
                        onValueChange = { endpointDraft = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Server origin, e.g. https://compiler.example") }
                    )
                    OutlinedTextField(
                        value = tokenDraft,
                        onValueChange = { tokenDraft = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        label = { Text("Bearer token (at least 32 characters)") }
                    )
                    Text("The token is encrypted with Android Keystore. Source is never sent just by saving settings; each compile/run asks separately.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = sharingAcknowledged,
                            onCheckedChange = { sharingAcknowledged = it },
                            modifier = Modifier.semantics {
                                contentDescription = "Acknowledge compiler source-sharing risk"
                            }
                        )
                        Text("I understand that confirmed source is sent to this server, whose operator can read it.", style = MaterialTheme.typography.bodySmall)
                    }
                    if (settings.isConfigured) {
                        TextButton(
                            onClick = {
                                scope.launch {
                                    CompilerBackendSettingsStore.clear(context)
                                    settingsDialog = false
                                    status = "Self-hosted compiler settings removed."
                                }
                            }
                        ) { Text("Forget server and token") }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = sharingAcknowledged && RustCompilerClient.isAllowedEndpoint(endpointDraft) && RustCompilerClient.isAllowedBearerToken(tokenDraft),
                    onClick = {
                        scope.launch {
                            runCatching { CompilerBackendSettingsStore.save(context, endpointDraft, tokenDraft) }
                                .onSuccess {
                                    settingsDialog = false
                                    status = "Settings saved. Each compile/run still requires a separate source-sharing confirmation."
                                }
                                .onFailure { failure -> status = "Could not save settings: ${failure.message ?: "storage error"}" }
                        }
                    }
                ) { Text("Save securely") }
            },
            dismissButton = { TextButton(onClick = { settingsDialog = false }) { Text("Cancel") } }
        )
    }

    if (confirmSendDialog) {
        AlertDialog(
            onDismissRequest = { confirmSendDialog = false },
            title = { Text("Send this source to your compiler?") },
            text = {
                Text(
                    "Ferrum Forge will send the complete open file “$activeFile” (${sourceBytes} UTF-8 bytes) to $endpointHost for rustc compilation. The server operator can read this source. Ferrum Forge will download the resulting executable WASI module and run it locally with limited permissions. That module comes from your server, not F-Droid, so it bypasses F-Droid’s checks. Choose “Keep source local” to send and download nothing.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmSendDialog = false
                        startCompileAndRun(source, settings)
                    }
                ) { Text("Send source & compile") }
            },
            dismissButton = { TextButton(onClick = { confirmSendDialog = false }) { Text("Keep source local") } }
        )
    }
}


@Composable
private fun CompilerDiagnosticCard(
    diagnostic: RustDiagnosticSummary,
    expanded: Boolean,
    isStale: Boolean,
    onToggleGuidance: () -> Unit,
    onNavigateToLine: (Int) -> Unit
) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        val errorLabel = diagnostic.code ?: stringResource(R.string.compiler_label_error)
        Text(
            stringResource(R.string.compiler_diagnostic_summary, errorLabel, diagnostic.message),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.semantics { heading() }
        )
        diagnostic.line?.let { line ->
            val jumpLabel = stringResource(R.string.compiler_diagnostic_jump, line)
            TextButton(
                onClick = { onNavigateToLine(line) },
                enabled = !isStale,
                modifier = Modifier.semantics { contentDescription = jumpLabel }
            ) { Text(jumpLabel) }
        }
        val expansion = stringResource(
            if (expanded) R.string.compiler_diagnostic_expanded else R.string.compiler_diagnostic_collapsed
        )
        TextButton(
            onClick = onToggleGuidance,
            modifier = Modifier.semantics { stateDescription = expansion }
        ) {
            Text(stringResource(if (expanded) R.string.compiler_guidance_hide else R.string.compiler_guidance_show))
        }
        val walkthrough = BellatrixWalkthrough.forDiagnosticCode(diagnostic.code)
        if (walkthrough != null) {
            var visibleHint by remember(diagnostic) { mutableStateOf<Int?>(null) }
            TextButton(onClick = { visibleHint = 0 }) {
                Text(stringResource(R.string.compiler_guided_walkthrough_open))
            }
            visibleHint?.let { step ->
                AlertDialog(
                    onDismissRequest = { visibleHint = null },
                    title = { Text(walkthrough.title) },
                    text = {
                        Column(
                            Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BellatrixWalkthroughSteps(walkthrough, step) { visibleHint = it }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { visibleHint = null }) { Text(stringResource(android.R.string.ok)) }
                    }
                )
            }
        }
        if (expanded) {
            val guidance = remember(diagnostic) {
                RustCoach.forDiagnostic(diagnostic.code, diagnostic.message, diagnostic.line)
            }
            Text(guidance.title, style = MaterialTheme.typography.titleSmall)
            Text(guidance.explanation, style = MaterialTheme.typography.bodySmall)
            Text(
                stringResource(R.string.compiler_guidance_step, guidance.nextStep),
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                stringResource(R.string.compiler_guidance_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
