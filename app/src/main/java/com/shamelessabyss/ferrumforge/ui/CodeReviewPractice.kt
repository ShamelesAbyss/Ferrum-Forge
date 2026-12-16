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

private val suggestedCode = """
    fn unique_pages(mut pages: Vec<u32>) -> Vec<u32> {
        pages.dedup();
        pages
    }
""".trimIndent()

private val reviewedCode = """
    fn unique_pages(pages: Vec<u32>) -> Vec<u32> {
        let mut unique = Vec::new();
        for page in pages {
            if !unique.contains(&page) {
                unique.push(page);
            }
        }
        unique
    }
""".trimIndent()

private const val reviewInput = "vec![3, 1, 3, 2]"
private const val suggestedOutput = "[3, 1, 3, 2]"
private const val sortedOutput = "[1, 2, 3]"
private const val reviewedOutput = "[3, 1, 2]"

@Composable
internal fun CodeReviewPractice() {
    var open by rememberSaveable { mutableIntStateOf(0) }
    var diagnosis by rememberSaveable { mutableIntStateOf(-1) }
    var example by rememberSaveable { mutableIntStateOf(-1) }
    val announce = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    Card {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Code Review: trust the contract", style = MaterialTheme.typography.titleMedium)
            Text("Review a hand-written stand-in for an AI suggestion. No AI or live compiler runs here.")
            OutlinedButton(onClick = { open = 1 - open }) {
                Text(if (open == 1) "Hide code review" else "Open code review")
            }
            if (open == 1) {
                Text("Contract: keep each page once, in the order it first appeared.")
                Text(suggestedCode, fontFamily = FontFamily.Monospace)
                Text("What can this suggestion get wrong?")
                OutlinedButton(onClick = { diagnosis = 0; example = -1 }) { Text("Separated duplicates might survive") }
                OutlinedButton(onClick = { diagnosis = 1; example = -1 }) { Text("It always sorts the page numbers") }
                if (diagnosis == 1) {
                    Text("dedup does not sort. It only removes repeated neighbors, so check what happens when a duplicate is separated.", announce)
                }
                if (diagnosis == 0) {
                    Text("Right: Vec::dedup removes consecutive repeats, not every repeated value.", announce)
                    Text("Which regression probes both separated repeats and first-seen order?")
                    OutlinedButton(onClick = { example = 0 }) { Text("vec![2, 2, 1]") }
                    OutlinedButton(onClick = { example = 1 }) { Text(reviewInput) }
                    OutlinedButton(onClick = { example = 2 }) { Text("vec![]") }
                    when (example) {
                        0 -> Text("Adjacent repeats are worth testing, but this suggestion already removes them.", announce)
                        2 -> Text("Empty input is a useful edge case, but it cannot expose either problem here.", announce)
                        1 -> {
                            Text("This input catches both defects.", announce)
                            Text("Prechecked output for $reviewInput:", style = MaterialTheme.typography.titleSmall)
                            Text("Suggested: $suggestedOutput")
                            Text("Sorting first: $sortedOutput")
                            Text("Order-preserving repair: $reviewedOutput")
                            Text("Sorting removes repeats but breaks first-seen order. Instead, walk the input and only append pages you haven't kept yet.")
                            Text(reviewedCode, fontFamily = FontFamily.Monospace)
                            Text("This simple scan is clear for small input; a set can track seen pages in larger inputs.")
                            OutlinedButton(onClick = { diagnosis = -1; example = -1 }) { Text("Review again") }
                        }
                        else -> Unit
                    }
                }
            }
        }
    }
}
