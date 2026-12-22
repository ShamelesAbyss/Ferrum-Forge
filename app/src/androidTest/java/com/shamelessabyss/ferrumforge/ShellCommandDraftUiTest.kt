package com.shamelessabyss.ferrumforge

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ShellCommandDraftUiTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test fun recreationRetainsUnsentCommandWithoutReplayingTheTranscript() {
        rule.onNodeWithText("Shell").performClick()
        rule.onNodeWithText("Enter command").performTextInput("pwd extra")
        rule.onNodeWithText("Run").performClick()
        rule.waitUntil(timeoutMillis = 5_000) {
            rule.onAllNodesWithText("Usage: pwd").fetchSemanticsNodes().isNotEmpty()
        }

        rule.onNodeWithText("Enter command").performTextInput("pwd")
        rule.activityRule.scenario.recreate()
        rule.waitForIdle()

        rule.onNodeWithText("Usage: pwd").assertDoesNotExist()
        rule.onNodeWithText("pwd").assertIsDisplayed()
        rule.onNodeWithText("Run").assertIsEnabled().assertIsDisplayed().performClick()
        val pwdOutput = hasText("/workspace") and hasAnyAncestor(hasTestTag("shell-transcript"))
        rule.waitUntil(timeoutMillis = 5_000) {
            rule.onAllNodes(pwdOutput).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNode(pwdOutput).assertIsDisplayed()
    }
    @Test fun touchHistoryRecallsForEditingWithoutRunningAndRestoresDraft() {
        rule.onNodeWithText("Shell").performClick()
        rule.onNodeWithText("Enter command").performTextInput("pwd extra")
        rule.onNodeWithText("Run").performClick()
        rule.waitUntil(timeoutMillis = 5_000) {
            rule.onAllNodesWithText("Usage: pwd").fetchSemanticsNodes().isNotEmpty()
        }

        rule.onNodeWithText("Enter command").performTextInput("unfinished draft")
        rule.onNodeWithContentDescription("Recent Shell commands").assertIsDisplayed().performClick()
        rule.onNodeWithText("pwd extra").performClick()
        rule.onNodeWithText("pwd extra").assertIsDisplayed()
        rule.onAllNodesWithText("Usage: pwd").assertCountEquals(1)

        rule.onNodeWithContentDescription("Recent Shell commands").performClick()
        rule.onNodeWithText("Return to draft").performClick()
        rule.onNodeWithText("unfinished draft").assertIsDisplayed()
        rule.onAllNodesWithText("Usage: pwd").assertCountEquals(1)
    }
}
