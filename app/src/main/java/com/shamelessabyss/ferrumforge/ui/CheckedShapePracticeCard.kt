package com.shamelessabyss.ferrumforge.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val shapeHints = listOf(
    "Multiplying by 1 leaves the value unchanged. What does that suggest for the empty shape?",
    "Check for zero before multiplying. A late zero still takes precedence.",
    "Use u64::checked_mul. It returns None when the product cannot fit in u64."
)

@Composable
internal fun CheckedShapePracticeCard() {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var hintCount by rememberSaveable { mutableIntStateOf(0) }
    var prediction by rememberSaveable { mutableIntStateOf(-1) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var exportStatus by rememberSaveable { mutableStateOf<String?>(null) }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        context.assets.open("academy/practice/checked-shape.zip").use { source ->
                            val destination = context.contentResolver.openOutputStream(uri)
                                ?: throw IOException("No writable document")
                            destination.use { source.copyTo(it) }
                        }
                    }
                    exportStatus = "Starter and five tests saved."
                } catch (_: IOException) {
                    exportStatus = "Could not save the starter. Choose another location and try again."
                } catch (_: SecurityException) {
                    exportStatus = "The selected location is not writable. Choose another location."
                }
            }
        }
    }
    Card {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Checked Shape", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Cargo practice · slices, Result, and overflow", style = MaterialTheme.typography.bodySmall)
            Text("Count elements from the lengths of a tensor's axes without allocating the tensor.")
            Text("This walkthrough is offline. The app does not run Cargo or award progress for this activity.",
                style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = { expanded = !expanded }) {
                Text(if (expanded) "Hide Checked Shape walkthrough" else "Open Checked Shape walkthrough")
            }

            if (expanded) {
                Text("1. Understand the contract", style = MaterialTheme.typography.titleSmall)
                Text("A shape of [2, 3] describes six elements. An empty shape describes one scalar.")
                Text("A zero axis is an error. If there are no zeros, multiply the lengths and report overflow if the product does not fit in u64.")

                Text("2. Predict before writing", style = MaterialTheme.typography.titleSmall)
                Text("What should elements(&[u64::MAX, 2, 0]) return?")
                TextButton(onClick = { prediction = 0 }) { Text("Predict Overflow") }
                TextButton(onClick = { prediction = 1 }) { Text("Predict ZeroDimension") }
                val feedback = when (prediction) {
                    0 -> "Multiplying the first two axes would overflow. But the contract gives any zero axis priority, even at the end."
                    1 -> "Yes. Check all axes for zero before multiplying so that an earlier overflow cannot hide a later zero."
                    else -> null
                }
                if (feedback != null) {
                    Text(feedback, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                }

                Text("3. Implement and test on a computer with Rust and Cargo", style = MaterialTheme.typography.titleSmall)
                SelectionContainer {
                    Text("pub fn elements(shape: &[u64]) -> Result<u64, ShapeError>", fontFamily = FontFamily.Monospace)
                }
                Text("Save the starter, then extract the ZIP on a computer with Rust and Cargo. Implement elements in src/lib.rs. Acceptance tests are already included.")
                OutlinedButton(
                    onClick = {
                        exportStatus = null
                        export.launch("checked-shape-starter.zip")
                    }
                ) { Text("Save starter and tests") }
                exportStatus?.let { message ->
                    Text(message, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                }
                SelectionContainer { Text("cargo test --offline", fontFamily = FontFamily.Monospace) }
                Text("Run the command inside your copied crate. Initial failures are expected. Improve your implementation without changing the tests.")
                shapeHints.take(hintCount).forEachIndexed { index, hint ->
                    Text("Hint ${index + 1}: $hint", style = MaterialTheme.typography.bodySmall)
                }
                if (hintCount < shapeHints.size) {
                    TextButton(onClick = { hintCount++ }) { Text("Reveal hint ${hintCount + 1} of ${shapeHints.size}") }
                }
            }
        }
    }
}
