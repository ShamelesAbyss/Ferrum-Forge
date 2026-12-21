package com.shamelessabyss.ferrumforge

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TeachingJourneyUiTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test fun lessonMakesPredictionAndHintOptionalBeforeShowingAnswers() {
        val title = "Your first Rust program"
        rule.onNodeWithTag("academy-lesson-list").performScrollToNode(hasText(title))
        rule.onNodeWithText(title).performClick()
        rule.onNodeWithText("Expected behavior").assertDoesNotExist()
        rule.onNodeWithTag("lesson-reveal-expected").performScrollTo().performClick()
        rule.onNodeWithText("Expected behavior").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Go to exercise").performScrollTo().performClick()
        rule.onNodeWithTag("lesson-reveal-hint").performScrollTo().performClick()
        rule.onNodeWithText("Hide hint").assertIsDisplayed()
        rule.onNodeWithText("Go to quick check").performScrollTo().performClick()
        rule.onNodeWithText("QUICK CHECK").assertIsDisplayed()
    }

    @Test fun academyHasAnOfflineReasoningLabEntry() {
        rule.onNodeWithTag("academy-lesson-list")
            .performScrollToNode(hasTestTag("academy-open-reasoning-lab"))
        rule.onNodeWithTag("academy-open-reasoning-lab").assertIsDisplayed()
    }

    @Test fun goToLineRejectsOutOfRangeWithoutChangingSource() {
        rule.onNodeWithText("Forge").performClick()
        val editor = rule.onNodeWithText("Write Rust source")
        editor.performScrollTo().performTextReplacement("fn main() {}\n// second line")
        rule.onNodeWithTag("rust-line-jump").performScrollTo().performClick()
        val target = rule.onNodeWithTag("rust-line-jump-input")
        target.performTextInput("999999")
        rule.onNodeWithText("Jump").assertIsNotEnabled()
        target.performTextReplacement("2")
        rule.onNodeWithText("Jump").performClick()
        rule.onNodeWithText("fn main() {}\n// second line").assertIsDisplayed()
    }
}
