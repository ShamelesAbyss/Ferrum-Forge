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
import com.shamelessabyss.ferrumforge.data.BOUNDARY_TEST_LIMIT
import com.shamelessabyss.ferrumforge.data.boundaryStarterTest
import com.shamelessabyss.ferrumforge.data.boundaryBuggyExample
import com.shamelessabyss.ferrumforge.data.writeBoundaryWorkshopProject
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun BoundaryWorkshopCard() {
    var open by rememberSaveable { mutableStateOf(false) }
    var body by rememberSaveable { mutableStateOf(boundaryStarterTest) }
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
                        writeBoundaryWorkshopProject(output, snapshot)
                    }
                    "Workshop and your tests exported. Run cargo test --offline on a machine with Rust."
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
            Text("Workshop: write a test that catches a bug", style = MaterialTheme.typography.titleMedium)
            Text("Write tests before changing the library. Ferrum exports your draft; it does not compile or grade it.")
            OutlinedButton(onClick = { open = !open }) { Text(if (open) "Hide boundary workshop" else "Open boundary workshop") }
            if (open) {
                Text("Contract: below 0 returns 0. Above 100 returns 100. From 0 through 100, return the input unchanged.")
                Text("The library is intentionally buggy. The middle-value test passes anyway. Add a test that fails before any fix.")
                Text(boundaryBuggyExample, fontFamily = FontFamily.Monospace)
                Text("Write complete #[test] functions. The ZIP adds the import for display_percent.")
                OutlinedTextField(
                    value = body,
                    onValueChange = { if (it.length <= BOUNDARY_TEST_LIMIT) body = it },
                    label = { Text("Write Rust integration tests") },
                    minLines = 5,
                    supportingText = { Text("${body.length} / $BOUNDARY_TEST_LIMIT characters") },
                    textStyle = TextStyle(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(onClick = { hint = !hint }) { Text(if (hint) "Hide boundary hint" else "Show boundary hint") }
                if (hint) Text("Try just below, exactly at, and just above an endpoint. What should happen at 99, 100, and 101?")
                OutlinedButton(
                    enabled = body.isNotBlank(),
                    onClick = { export.launch("boundary-workshop.zip") }
                ) { Text("Export workshop and your tests") }
                Text("After a failing test, repair src/lib.rs and rerun without changing the test. A useful test should fail before the fix and pass afterward.")
                if (status.isNotBlank()) {
                    Text(status, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                }
            }
        }
    }
}
