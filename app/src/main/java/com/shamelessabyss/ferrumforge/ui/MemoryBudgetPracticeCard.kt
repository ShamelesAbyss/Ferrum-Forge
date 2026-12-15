package com.shamelessabyss.ferrumforge.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

@Composable
internal fun MemoryBudgetPracticeCard() {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var hinted by rememberSaveable { mutableStateOf(false) }
    val export = rememberPracticeExport("academy/practice/memory-budget.zip", "memory-budget-starter.zip")
    Card {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Memory Budget", style = MaterialTheme.typography.titleMedium)
            Text("Check whether a plan for buffers fits within a byte budget without allocating any buffers.")
            Text("Guided practice only. Run the included tests on a computer; this app does not run Cargo or award progress here.")
            OutlinedButton(onClick = { expanded = !expanded }) {
                Text(if (expanded) "Hide Memory Budget walkthrough" else "Open Memory Budget walkthrough")
            }
            if (expanded) {
                Text("1. Start with an empty plan and an exact fit.")
                Text("2. Stop at the first refusal. Report its zero-based index, requested bytes, and available bytes.")
                Text("3. Handle counts near u64::MAX without wrapping or panicking.")
                OutlinedButton(onClick = { hinted = !hinted }) {
                    Text(if (hinted) "Hide budget hint" else "Reveal budget hint")
                }
                if (hinted) {
                    Text(
                        "Track remaining bytes. Can you check a request before subtracting it?",
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }
                OutlinedButton(onClick = export.save) { Text("Save Memory Budget starter and tests") }
                export.status?.let {
                    Text(it, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                }
                Text("Extract the ZIP into a new folder on a computer with Rust and Cargo. Edit src/lib.rs and run this command in that folder:")
                SelectionContainer { Text("cargo test --offline", fontFamily = FontFamily.Monospace) }
                Text("The starter should fail. Keep the tests unchanged and write one new case of your own.")
            }
        }
    }
}
