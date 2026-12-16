package com.shamelessabyss.ferrumforge.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.shamelessabyss.ferrumforge.data.OPTION_REPAIR_MAX_CHARS
import com.shamelessabyss.ferrumforge.data.OPTION_REPAIR_STARTER
import com.shamelessabyss.ferrumforge.data.writeOptionRepairProject
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun OptionRepairCard() {
    var open by rememberSaveable { mutableStateOf(false) }
    var body by rememberSaveable { mutableStateOf(OPTION_REPAIR_STARTER) }
    var hint by rememberSaveable { mutableStateOf(false) }
    var status by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) {
            val snapshot = body
            scope.launch {
                status = try {
                    withContext(Dispatchers.IO) {
                        val output = context.contentResolver.openOutputStream(uri)
                            ?: throw IOException("Location is not writable")
                        writeOptionRepairProject(output, snapshot)
                    }
                    "Repair and three tests exported. Run cargo test --offline to check your code."
                } catch (_: IOException) {
                    "Could not export the project. Try another location."
                } catch (_: SecurityException) {
                    "The selected location is not writable."
                }
            }
        }
    }
    Card {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Repair a panicking lookup", style = MaterialTheme.typography.titleMedium)
            Text("Write a repair, then check it with ordinary Cargo tests on a machine with Rust. Ferrum does not compile or grade this draft.")
            OutlinedButton(onClick = { open = !open }) { Text(if (open) "Hide Option repair" else "Open Option repair") }
            if (open) {
                Text("Return the reading at a valid index, or None for an index outside the slice, even when it is empty.")
                Text("Why is the starter broken? Indexing occurs before Some is constructed. An invalid index panics before Option can represent absence.")
                Text("fn reading_at(readings: &[i32], index: usize) -> Option<i32>", fontFamily = FontFamily.Monospace)
                OutlinedTextField(
                    value = body,
                    onValueChange = { if (it.length <= OPTION_REPAIR_MAX_CHARS) body = it },
                    label = { Text("Repair the Rust function body") },
                    minLines = 3,
                    textStyle = TextStyle(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(onClick = { hint = !hint }) { Text(if (hint) "Hide repair hint" else "Show repair hint") }
                if (hint) Text("Look up slice get: it returns Option<&i32>. Which Option method can copy an i32 out of a shared reference?")
                OutlinedButton(
                    enabled = body.isNotBlank(),
                    onClick = { export.launch("option-repair.zip") }
                ) { Text("Export repair and tests") }
                if (status.isNotBlank()) {
                    Text(status, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                }
            }
        }
    }
}
