package com.shamelessabyss.ferrumforge.execution

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shamelessabyss.ferrumforge.MainActivity
import com.shamelessabyss.ferrumforge.data.CompilerBackendSettingsStore
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RustCompilerEndToEndTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun clearCompilerSettings() = runBlocking<Unit> {
        CompilerBackendSettingsStore.clear(composeRule.activity)
    }

    @After
    fun removeDisposableCompilerSettings() = runBlocking<Unit> {
        CompilerBackendSettingsStore.clear(composeRule.activity)
    }

    @Test
    fun compilesUnseenSourceRunsWasmLocallyAndDisplaysRealRustcDiagnostics() {
        val arguments = InstrumentationRegistry.getArguments()
        val endpoint = arguments.getString("ferrumBackendUrl").orEmpty()
        val token = arguments.getString("ferrumBackendToken").orEmpty()
        assertTrue(
            "CI must supply its isolated self-hosted compiler endpoint and disposable token.",
            endpoint.isNotBlank() && token.isNotBlank()
        )

        composeRule.onNodeWithText("Forge").performClick()
        val editor = composeRule.onNodeWithText("Write Rust source")
        editor.performScrollTo().performTextReplacement(
            "fn main() { let answer = 6 * 7; println!(\"ferrum-e2e-answer-{}\", answer); }"
        )
        composeRule.onNodeWithText("Shell").performClick()
        configureBackendAndAcknowledge(endpoint, token)

        composeRule.onNodeWithText("Compile & run").performClick()
        composeRule.onNodeWithText("Send this source to your compiler?").assertIsDisplayed()
        composeRule.onNodeWithText("Send source & compile").performClick()
        awaitVisible("Compile succeeded; local WASI execution exited with code 0.")
        composeRule.onNodeWithText("ferrum-e2e-answer-42", substring = true).assertIsDisplayed()

        composeRule.onNodeWithText("Forge").performClick()
        composeRule.onNodeWithText("Write Rust source")
            .performScrollTo()
            .performTextReplacement("fn main() { let _: u32 = \"not a number\"; }")
        composeRule.onNodeWithText("Shell").performClick()
        composeRule.onNodeWithText("Compile & run").performClick()
        composeRule.onNodeWithText("Send this source to your compiler?").assertIsDisplayed()
        composeRule.onNodeWithText("Send source & compile").performClick()
        awaitVisible("E0308")
        composeRule.onNodeWithText("Open Bellatrix walkthrough").assertDoesNotExist()
        composeRule.onNodeWithText("E0308", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("DIAGNOSTICS / LOCAL OUTPUT").assertIsDisplayed()
        composeRule.onNodeWithText("Ask Bellatrix offline").performScrollTo().performClick()
        composeRule.onNodeWithText("mismatched-types diagnostic", substring = true)
            .performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Hide Bellatrix guidance").performScrollTo().performClick()
        composeRule.onNodeWithText("mismatched-types diagnostic", substring = true).assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Go to compiler diagnostic line 1").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Write Rust source").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Write Rust source").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("Write Rust source").performTextReplacement(
            "fn main() { let a = String::from(\"forge\"); let b = a; println!(\"{a} {b}\"); }"
        )
        composeRule.onNodeWithText("Shell").performClick()
        composeRule.onNodeWithText("Compile & run").performClick()
        composeRule.onNodeWithText("Send source & compile").performClick()
        awaitVisible("E0382")
        composeRule.onNodeWithText("Open Bellatrix walkthrough").performScrollTo().performClick()
        composeRule.onNodeWithText("Trace a moved String").assertIsDisplayed()
        composeRule.onNodeWithText("One possible solution").assertDoesNotExist()
        listOf("Explain the move", "Try a related example", "Reveal example solution").forEach {
            composeRule.onNodeWithText(it).performScrollTo().performClick()
        }
        composeRule.onNodeWithText("One possible solution").performScrollTo().assertIsDisplayed()
    }

    private fun configureBackendAndAcknowledge(endpoint: String, token: String) {
        composeRule.onNodeWithText("Settings").performClick()
        composeRule.onNodeWithText("Server origin, e.g. https://compiler.example").performTextInput(endpoint)
        composeRule.onNodeWithText("Bearer token (at least 32 characters)").performTextInput(token)
        composeRule.onNodeWithText("Save securely").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Acknowledge compiler source-sharing risk").performClick()
        composeRule.onNodeWithText("Save securely").performClick()
        awaitVisible("Settings saved.")
    }

    private fun awaitVisible(text: String) {
        composeRule.waitUntil(timeoutMillis = 60_000) {
            composeRule.onAllNodesWithText(text, substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }
}
