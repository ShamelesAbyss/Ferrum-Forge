package com.shamelessabyss.ferrumforge.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.shamelessabyss.ferrumforge.data.reasoningTraces

@Composable
internal fun GuidedLab(onClose: () -> Unit) {
    var traceIndex by rememberSaveable { mutableIntStateOf(-1) }
    var frameIndex by rememberSaveable { mutableIntStateOf(0) }
    var selection by rememberSaveable { mutableIntStateOf(-1) }
    val trace = reasoningTraces.getOrNull(traceIndex)
    val frame = trace?.frames?.getOrNull(frameIndex)
    fun back() {
        if (trace == null) onClose()
        else {
            traceIndex = -1
            frameIndex = 0
            selection = -1
        }
    }
    BackHandler { back() }
    val scroll = rememberLazyListState()
    LaunchedEffect(traceIndex, frameIndex) { scroll.scrollToItem(0) }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        LazyColumn(
            Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(horizontal = 16.dp)
                .testTag("reasoningLab"),
            state = scroll,
            contentPadding = PaddingValues(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                TextButton(onClick = { back() }) { Text(if (trace == null) "Back to Academy" else "All traces") }
                Text(
                    trace?.title ?: "Rust Reasoning Lab",
                    Modifier.semantics { heading() },
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    trace?.subtitle ?: "Predict what Rust does, then reveal the values and owners line by line. These are authored traces, not live compiler runs.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            if (trace == null || frame == null) {
                reasoningTraces.forEachIndexed { index, scenario ->
                    item(key = scenario.title) {
                        OutlinedButton(
                            onClick = { traceIndex = index; frameIndex = 0; selection = -1 },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(scenario.title) }
                    }
                }
            } else {
                item {
                    Text("Step ${frameIndex + 1} of ${trace.frames.size}", style = MaterialTheme.typography.labelLarge)
                    LinearProgressIndicator(
                        progress = { (frameIndex + 1f) / trace.frames.size },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(frame.code, Modifier.padding(14.dp), fontFamily = FontFamily.Monospace)
                    }
                }
                item { Text(frame.question, style = MaterialTheme.typography.titleMedium) }
                if (selection == -1) {
                    frame.choices.forEachIndexed { index, choice ->
                        item(key = "choice-$index") {
                            OutlinedButton(
                                onClick = { selection = index },
                                modifier = Modifier.fillMaxWidth().testTag("reasoningChoice$index")
                            ) { Text(choice) }
                        }
                    }
                } else {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }
                                .testTag("reasoningReveal")
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    if (selection == frame.answer) "You predicted it" else "What Rust actually does",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(frame.choices[frame.answer], style = MaterialTheme.typography.bodyLarge)
                                Text("Bindings: ${frame.bindings}", color = MaterialTheme.colorScheme.tertiary)
                                Text("Value: ${frame.value}", style = MaterialTheme.typography.bodyMedium)
                                Text(frame.explanation, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            val hasNext = frameIndex < trace.frames.lastIndex
                            Button(onClick = {
                                if (hasNext) { frameIndex += 1; selection = -1 } else back()
                            }) { Text(if (hasNext) "Next step" else "Finish trace") }
                        }
                    }
                }
            }
        }
    }
}
