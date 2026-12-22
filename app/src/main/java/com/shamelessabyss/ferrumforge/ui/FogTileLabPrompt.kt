package com.shamelessabyss.ferrumforge.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.shamelessabyss.ferrumforge.data.FogTileLab

@Composable
internal fun FogTileLabPrompt() {
    var open by rememberSaveable { mutableStateOf(false) }
    var picks by rememberSaveable { mutableStateOf(intArrayOf()) }
    var selected by rememberSaveable { mutableIntStateOf(-1) }
    var stepIndex by rememberSaveable { mutableIntStateOf(0) }
    val stage = FogTileLab.steps.getOrNull(stepIndex)
    val submitted = picks.getOrNull(stepIndex)
    val announce = Modifier.semantics { liveRegion = LiveRegionMode.Polite }

    OutlinedButton(onClick = { open = !open }) {
        Text(if (open) "Hide Fog Tile challenge" else "Open Fog Tile challenge")
    }
    if (!open) return

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Fog Tile: split a borrow", style = MaterialTheme.typography.titleMedium)
        Text("Predict, explain, and apply the idea to a new edit. Offline practice, not a compiler run.")
        if (stage == null) {
            val count = FogTileLab.steps.zip(picks.toList()).count { (step, choice) -> step.isCorrect(choice) }
            Text("Fog Tile: $count of ${FogTileLab.steps.size} correct on first check.", announce)
            FogTileLab.followUp(picks.toList())?.let { Text(it) }
            OutlinedButton(onClick = {
                picks = intArrayOf()
                stepIndex = 0
                selected = -1
            }) { Text("Retry Fog Tile") }
            return@Column
        }

        Text(stage.title, announce, style = MaterialTheme.typography.titleSmall)
        if (stepIndex == FogTileLab.steps.lastIndex) {
            Text(FogTileLab.indexedRow, fontFamily = FontFamily.Monospace)
        } else {
            Text(FogTileLab.setup, fontFamily = FontFamily.Monospace)
            Text("A: ${FogTileLab.direct}", fontFamily = FontFamily.Monospace)
            Text("B: ${FogTileLab.receiver}", fontFamily = FontFamily.Monospace)
        }
        Text(stage.question)
        Column(Modifier.selectableGroup()) {
            stage.options.forEachIndexed { index, option ->
                val chosen = (submitted ?: selected) == index
                Row(
                    modifier = Modifier.fillMaxWidth().selectable(
                        selected = chosen, enabled = submitted == null,
                        role = Role.RadioButton, onClick = { selected = index }
                    ).padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RadioButton(selected = chosen, onClick = null, enabled = submitted == null)
                    Text(option.label)
                }
            }
        }
        if (submitted == null) {
            OutlinedButton(
                enabled = selected in stage.options.indices,
                onClick = { if (picks.size == stepIndex && selected in stage.options.indices) picks += selected }
            ) { Text("Check Fog Tile answer") }
        } else {
            val answer = stage.options[submitted]
            if (stepIndex == 0) {
                Text("Prediction recorded. Explain it next before seeing the compiler result.", announce)
            } else {
                Text(if (stage.isCorrect(submitted)) "Correct. ${answer.feedback}" else "Not quite. ${answer.feedback}", announce)
                if (stepIndex == 1) {
                    val prediction = picks.first()
                    Text(if (FogTileLab.steps.first().isCorrect(prediction)) {
                        "Your prediction was right: A compiles, B is rejected."
                    } else {
                        "Compiler result: A compiles; B is rejected with E0499."
                    })
                    if (!stage.isCorrect(submitted)) {
                        Text(stage.options[stage.correct].feedback)
                    }
                }
            }
            if (stepIndex == 2) {
                Text(FogTileLab.fieldHelper, fontFamily = FontFamily.Monospace)
                Text(FogTileLab.fieldOnly, fontFamily = FontFamily.Monospace)
            }
            if (stepIndex == FogTileLab.steps.lastIndex) {
                Text(FogTileLab.checkedRow, fontFamily = FontFamily.Monospace)
            }
            OutlinedButton(onClick = {
                selected = -1
                stepIndex += 1
            }) { Text(if (stepIndex == FogTileLab.steps.lastIndex) "See Fog Tile results" else "Continue Fog Tile") }
        }
    }
}
