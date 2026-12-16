package com.shamelessabyss.ferrumforge.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val logInspectorFiles = listOf("Cargo.toml", "README.md", "sample.log", "src/lib.rs", "tests/acceptance.rs")

@Composable
internal fun LogInspectorPath() {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var status by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) scope.launch {
            status = try {
                withContext(Dispatchers.IO) {
                    val destination = context.contentResolver.openOutputStream(uri)
                        ?: throw IOException("Location is not writable")
                    ZipOutputStream(destination).use { zip ->
                        for (path in logInspectorFiles) {
                            zip.putNextEntry(ZipEntry(path).apply { time = 946684800000L })
                            context.assets.open("academy/practice/log-inspector/$path").use { it.copyTo(zip) }
                            zip.closeEntry()
                        }
                    }
                }
                "Log Inspector starter and five tests saved."
            } catch (_: IOException) {
                "Could not save the starter. Try another location."
            } catch (_: SecurityException) {
                "The selected location is not writable."
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedButton(onClick = { expanded = !expanded }) {
            Text(if (expanded) "Hide Log Inspector build path" else "Open Log Inspector build path")
        }
        if (expanded) {
            Text("From a brief to tested code", style = MaterialTheme.typography.titleSmall)
            Text("1. Parse one record and preserve any pipes in the message.")
            Text("2. Keep valid records in order and report the original malformed line numbers.")
            Text("3. Filter messages and tally severity, then add a regression of your own.")
            Text("Edit src/lib.rs on a machine with Rust and run the README’s offline Cargo commands. The starter intentionally fails some tests. Ferrum does not compile your code or mark this project complete.")
            OutlinedButton(onClick = { export.launch("log-inspector-starter.zip") }) {
                Text("Save Log Inspector starter and tests")
            }
            if (status.isNotBlank()) Text(status, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
    }
}
