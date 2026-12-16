package com.shamelessabyss.ferrumforge.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

private val iteratorProgram = """
    let mut doubled = (1..=3).map(|n| {
        println!("map {n}");
        n * 2
    });
    println!("ready");
    let first = doubled.next();
    println!("{first:?}");
    let rest: Vec<_> = doubled.collect();
    println!("{rest:?}");
""".trimIndent()

private data class IteratorStep(val action: String, val output: String, val reason: String)

private val iteratorSteps = listOf(
    IteratorStep("Build the adapter", "ready", "map stores the transformation. It has not called the closure for any item."),
    IteratorStep("Pull one item", "map 1\nSome(2)", "next asks for one mapped item. The remaining two are untouched."),
    IteratorStep("Collect what remains", "map 2\nmap 3\n[4, 6]", "collect consumes the remaining iterator items. It does not start over.")
)

@Composable
internal fun IteratorTrace() {
    var expanded by rememberSaveable { mutableIntStateOf(0) }
    var prediction by rememberSaveable { mutableIntStateOf(-1) }
    var step by rememberSaveable { mutableIntStateOf(0) }
    Card {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Iterator Trace", style = MaterialTheme.typography.titleMedium)
            Text("A guided, prechecked example. No learner code is run or graded here.")
            OutlinedButton(onClick = { expanded = 1 - expanded }) {
                Text(if (expanded == 1) "Hide iterator trace" else "Open iterator trace")
            }
            if (expanded == 1) {
                Text(iteratorProgram, fontFamily = FontFamily.Monospace)
                if (prediction < 0) {
                    Text("What is the first printed line?")
                    OutlinedButton(onClick = { prediction = 0 }) { Text("Predict ready") }
                    OutlinedButton(onClick = { prediction = 1 }) { Text("Predict map 1") }
                } else {
                    Text(
                        if (prediction == 0) "Correct. Building the adapter does not yet transform any items."
                        else "Not quite. The map closure cannot print until an operation pulls an item.",
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                    val current = iteratorSteps[step]
                    Text(
                        "Step ${step + 1} of ${iteratorSteps.size}: ${current.action}",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                    Text("New output")
                    Text(current.output, fontFamily = FontFamily.Monospace)
                    Text(current.reason)
                    if (step < iteratorSteps.lastIndex) {
                        OutlinedButton(onClick = { step++ }) { Text("Advance iterator trace") }
                    } else {
                        OutlinedButton(onClick = { prediction = -1; step = 0 }) { Text("Try iterator trace again") }
                    }
                }
            }
        }
    }
}
