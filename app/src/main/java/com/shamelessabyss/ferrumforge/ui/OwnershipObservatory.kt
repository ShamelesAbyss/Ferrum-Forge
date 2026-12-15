package com.shamelessabyss.ferrumforge.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

private data class Trace(val name: String, val rust: String, val firstUsable: Boolean, val reason: String)

private val traces = listOf(
    Trace("Move", """
        let first = String::from("forge");
        let second = first;
    """.trimIndent(), false, "Only second is usable. Assigning a String transfers ownership. Reading first now would use a moved value."),
    Trace("Copy", """
        let first = 7_u32;
        let second = first;
    """.trimIndent(), true, "Both are usable. u32 implements Copy, so the assignment copies the value while leaving first usable."),
    Trace("Clone", """
        let first = String::from("forge");
        let second = first.clone();
    """.trimIndent(), true, "Both are usable. String::clone duplicates the text into a separately owned String instead of moving first.")
)

@Composable
internal fun OwnershipObservatory() {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var choice by rememberSaveable { mutableIntStateOf(-1) }
    var checked by rememberSaveable { mutableIntStateOf(0) }
    Card {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Ownership Observatory", style = MaterialTheme.typography.titleMedium)
            Text("Predict which bindings can be read. This is guided practice, not live execution or a mastery check.")
            if (step == traces.size) {
                Text("Trace complete: compare what assignment does for Copy and non-Copy types, and when clone is explicit.")
                OutlinedButton(onClick = { step = 0; choice = -1; checked = 0 }) { Text("Trace again") }
            } else {
                val trace = traces[step]
                Text("Trace ${step + 1} of ${traces.size}", style = MaterialTheme.typography.labelMedium)
                Text(trace.rust, fontFamily = FontFamily.Monospace)
                BindingSnapshot("Before the second line", "Holds the value", "Not declared")
                Text("After the second line, which bindings can you read?")
                Column(Modifier.selectableGroup()) {
                    listOf("Only second", "Both first and second").forEachIndexed { index, label ->
                        Row(
                            Modifier.fillMaxWidth()
                                .selectable(selected = choice == index, enabled = checked == 0, role = Role.RadioButton) {
                                    choice = index
                                }
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RadioButton(selected = choice == index, onClick = null)
                            Text(label)
                        }
                    }
                }
                if (checked == 0) {
                    OutlinedButton(enabled = choice >= 0, onClick = { checked = 1 }) { Text("Check prediction") }
                } else {
                    val correct = (choice == 1) == trace.firstUsable
                    BindingSnapshot(
                        "After the second line",
                        if (trace.firstUsable) "Keeps its value" else "Value moved out",
                        when (trace.name) {
                            "Copy" -> "Receives a copy"
                            "Clone" -> "Owns cloned text"
                            else -> "Owns the original String"
                        }
                    )
                    Text(
                        (if (correct) "Correct. " else "Not quite. ") + trace.reason,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                    OutlinedButton(onClick = { step++; choice = -1; checked = 0 }) {
                        Text(if (step == traces.lastIndex) "Finish trace" else "Next trace")
                    }
                }
            }
        }
    }
    BorrowingLaboratory()
}

@Composable
private fun BindingSnapshot(title: String, first: String, second: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BindingCell("first", first, Modifier.weight(1f))
            BindingCell("second", second, Modifier.weight(1f))
        }
    }
}

@Composable
private fun BindingCell(binding: String, state: String, modifier: Modifier) {
    Card(modifier) {
        Column(Modifier.fillMaxWidth().padding(10.dp)) {
            Text(binding, fontFamily = FontFamily.Monospace)
            Text(state, style = MaterialTheme.typography.bodySmall)
        }
    }
}

private val readThenWrite = """
    let mut word = String::from("ore");
    let view = &word;
    println!("{view}");
    word.push('!');
    println!("{word}");
""".trimIndent()

private val writeThenRead = """
    let mut word = String::from("ore");
    let view = &word;
    word.push('!');
    println!("{view}");
    println!("{word}");
""".trimIndent()

@Composable
private fun BorrowingLaboratory() {
    var expanded by rememberSaveable { mutableIntStateOf(0) }
    var answer by rememberSaveable { mutableIntStateOf(-1) }
    Card {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Borrowing Laboratory", style = MaterialTheme.typography.titleMedium)
            Text("Find the last use of a shared reference in one straight-line example.")
            OutlinedButton(onClick = { expanded = 1 - expanded }) {
                Text(if (expanded == 1) "Hide borrow challenge" else "Open borrow challenge")
            }
            if (expanded == 1) {
                Text("Which order allows word.push to borrow word mutably?")
                Text("A · Read, then write", style = MaterialTheme.typography.labelLarge)
                Text(readThenWrite, fontFamily = FontFamily.Monospace)
                Text("B · Write, then read", style = MaterialTheme.typography.labelLarge)
                Text(writeThenRead, fontFamily = FontFamily.Monospace)
                OutlinedButton(onClick = { answer = 0 }) { Text("Choose A: read, then write") }
                OutlinedButton(onClick = { answer = 1 }) { Text("Choose B: write, then read") }
                if (answer >= 0) {
                    Text(
                        if (answer == 0)
                            "Correct. The shared borrow can end after println! reads view, before push needs mutable access."
                        else
                            "Not quite. println! uses view after push, so the shared borrow overlaps the mutable access. rustc rejects B with E0502.",
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                    Text("The name view is still in the block. In A, what matters is that nothing reads it again.")
                    Text("This is a conceptual exercise with prechecked examples, not an app-run compilation.")
                }
            }
        }
    }
}
