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

private val brokenQuestionMark = """
    fn read_level(input: &str) -> u8 {
        let level = input.parse::<u8>()?;
        level
    }
""".trimIndent()

private val repairedQuestionMark = """
    fn read_level(input: &str) -> Result<u8, std::num::ParseIntError> {
        let level = input.parse::<u8>()?;
        Ok(level)
    }
""".trimIndent()

@Composable
internal fun QuestionMarkDiagnostic() {
    var expanded by rememberSaveable { mutableIntStateOf(0) }
    var answer by rememberSaveable { mutableIntStateOf(-1) }
    var trial by rememberSaveable { mutableIntStateOf(-1) }
    Card {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Diagnostic Lab: where does the error go?", style = MaterialTheme.typography.titleMedium)
            Text("Reason through a prechecked rustc E0277 example. Ferrum does not compile learner code here.")
            OutlinedButton(onClick = { expanded = 1 - expanded }) {
                Text(if (expanded == 1) "Hide E0277 lab" else "Open E0277 lab")
            }
            if (expanded == 1) {
                Text(brokenQuestionMark, fontFamily = FontFamily.Monospace)
                Text("The caller needs either a number or the original parse error. Which repair keeps both outcomes?")
                OutlinedButton(onClick = { answer = 0; trial = -1 }) { Text("Keep u8 and use unwrap") }
                OutlinedButton(onClick = { answer = 1; trial = -1 }) { Text("Return Result and wrap success in Ok") }
                when (answer) {
                    0 -> Text(
                        "unwrap can produce the number on success, but it panics on Err. The caller never receives that parse error.",
                        Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                    1 -> {
                        Text(
                            "Correct. The declared Result gives ? somewhere to return the error. Ok(level) is the success path.",
                            Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        )
                        Text(repairedQuestionMark, fontFamily = FontFamily.Monospace)
                        OutlinedButton(onClick = { trial = 0 }) { Text("Trace valid input: 9") }
                        OutlinedButton(onClick = { trial = 1 }) { Text("Trace invalid input: ore") }
                        if (trial >= 0) {
                            Text(
                                if (trial == 0) "Caller receives Ok(9). Parsing succeeds and Ok(level) is reached."
                                else "Caller receives Err. The ? returns early, so Ok(level) is never reached.",
                                Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                            )
                        }
                    }
                    else -> Unit
                }
            }
        }
    }
}
