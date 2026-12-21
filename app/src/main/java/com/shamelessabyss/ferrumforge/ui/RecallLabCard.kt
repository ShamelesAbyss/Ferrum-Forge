package com.shamelessabyss.ferrumforge.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.shamelessabyss.ferrumforge.data.RecallLab
import com.shamelessabyss.ferrumforge.data.RecallTopic
import com.shamelessabyss.ferrumforge.data.TransferLab

@Composable
internal fun RecallLabCard() {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var deck by rememberSaveable { mutableStateOf(intArrayOf()) }
    var position by rememberSaveable { mutableIntStateOf(0) }
    var selected by rememberSaveable { mutableIntStateOf(-1) }
    var checked by rememberSaveable { mutableStateOf(false) }
    var missed by rememberSaveable { mutableStateOf(intArrayOf()) }
    var transferRound by rememberSaveable { mutableStateOf(false) }
    val bank = if (transferRound) TransferLab.cards else RecallLab.cards
    val current = deck.getOrNull(position)?.let(bank::getOrNull)
    val announce = Modifier.semantics { liveRegion = LiveRegionMode.Polite }

    fun start(indices: IntArray, transfer: Boolean = false) {
        transferRound = transfer
        deck = indices
        position = 0
        selected = -1
        checked = false
        missed = intArrayOf()
    }

    Card {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Recall Lab: think before you run", style = MaterialTheme.typography.titleMedium)
            Text("Predict output, diagnose a borrow, and pick a test that exposes a bug. Offline practice; no compiler or lesson credit.")
            OutlinedButton(onClick = { expanded = !expanded }) {
                Text(if (expanded) "Hide Recall Lab" else "Open Recall Lab")
            }
            if (expanded) {
                when {
                    current != null -> {
                        val mode = if (transferRound) "Transfer" else "Card"
                        Text("$mode ${position + 1} of ${deck.size} · ${current.topic.label}", announce)
                        Text(current.prompt)
                        Text(current.code, fontFamily = FontFamily.Monospace)
                        Column(Modifier.selectableGroup()) {
                            current.choices.forEachIndexed { index, choice ->
                                val isSelected = selected == index
                                Column(
                                    Modifier.fillMaxWidth()
                                        .selectable(
                                            selected = isSelected, enabled = !checked,
                                            role = Role.RadioButton, onClick = { selected = index }
                                        )
                                        .padding(8.dp)
                                ) {
                                    RadioButton(selected = isSelected, onClick = null, enabled = !checked)
                                    Text(choice.text)
                                }
                            }
                        }
                        if (checked) {
                            val response = current.choices[selected].feedback
                            val status = if (selected == current.correct) "Correct." else "Not quite."
                            Text("$status $response", announce)
                            if (selected != current.correct) {
                                val answer = current.choices[current.correct]
                                Text("Better answer: ${answer.text}. ${answer.feedback}")
                            }
                            Text(current.takeaway)
                            OutlinedButton(onClick = {
                                position += 1
                                selected = -1
                                checked = false
                            }) { Text(if (position + 1 == deck.size) "See results" else "Next card") }
                        } else {
                            OutlinedButton(
                                enabled = selected in current.choices.indices,
                                onClick = {
                                    checked = true
                                    if (selected != current.correct) missed += deck[position]
                                }
                            ) { Text("Check reasoning") }
                        }
                        OutlinedButton(onClick = { start(intArrayOf()) }) { Text("Choose another set") }
                    }
                    deck.isNotEmpty() -> {
                        val lead = if (transferRound) "Transfer round" else "Correct on first check this round"
                        Text("$lead: ${deck.size - missed.size} of ${deck.size}.", announce)
                        if (missed.isNotEmpty()) {
                            OutlinedButton(onClick = { start(missed, transfer = transferRound) }) {
                                Text("Retry ${missed.size} missed cards")
                            }
                        }
                        if (!transferRound) {
                            OutlinedButton(onClick = {
                                val topics = missed.toList().mapNotNull { RecallLab.cards.getOrNull(it)?.topic }
                                start(TransferLab.indicesFor(topics), transfer = true)
                            }) { Text("Try a transfer round") }
                            Text("Four new examples test whether you can use the same ideas in different situations.")
                        }
                        OutlinedButton(onClick = { start(intArrayOf()) }) { Text("Choose another set") }
                    }
                    else -> {
                        FogTileLabPrompt()
                        OutlinedButton(onClick = { start(RecallLab.cards.indices.toList().toIntArray()) }) {
                            Text("Mixed set · ${RecallLab.cards.size} cards")
                        }
                        RecallTopic.entries.forEach { topic ->
                            val indices = RecallLab.cards.indices.filter { RecallLab.cards[it].topic == topic }
                            OutlinedButton(onClick = { start(indices.toIntArray()) }) {
                                Text("${topic.label} · ${indices.size} cards")
                            }
                        }
                    }
                }
            }
        }
    }
}
