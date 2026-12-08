package com.shamelessabyss.ferrumforge

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shamelessabyss.ferrumforge.data.MemorialDedication
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityUiTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun bellatrixExplainsKnownDiagnosticOfflineAndShowsDedication() {
        composeRule.onNodeWithText("Bellatrix").performClick()
        composeRule.onNodeWithText("OFFLINE COMPANION").assertIsDisplayed()
        composeRule.onNodeWithText("A Rust question or diagnostic").performTextInput(
            "error[E0308]: mismatched types, expected i32, found &str"
        )
        composeRule.onNodeWithText("Explain offline").performClick()
        composeRule.onNodeWithText("mismatched-types diagnostic", substring = true).assertIsDisplayed()

        composeRule.onNodeWithText(MemorialDedication.NAME).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(MemorialDedication.DATES).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(MemorialDedication.QUOTE, substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun shellClearlyDisclosesThatCompilationIsUnavailable() {
        composeRule.onNodeWithText("Shell").performClick()
        composeRule.onNodeWithText("Backend not installed").assertIsDisplayed()
        composeRule.onNodeWithText(
            "No fabricated compiler version, build result, or program output is shown."
        ).assertIsDisplayed()
    }

    @Test
    fun learnerCanCreateAndOpenAnAppPrivateCargoProject() {
        val projectName = "ui-test-${System.currentTimeMillis()}"
        composeRule.onNodeWithText("Projects").performClick()
        composeRule.onNodeWithText("+  New project").performClick()
        composeRule.onNodeWithText("Project name").performTextInput(projectName)
        composeRule.onNodeWithText("Create").performClick()

        composeRule.onNodeWithText("Created $projectName in app-private storage.").assertIsDisplayed()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Open src/main.rs in Forge")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Open src/main.rs in Forge").performScrollTo().performClick()
        composeRule.onNodeWithText("Write Rust source").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Compiler status").performScrollTo().assertIsDisplayed()
    }
}
