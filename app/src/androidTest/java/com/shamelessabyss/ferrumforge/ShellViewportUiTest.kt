package com.shamelessabyss.ferrumforge

import android.content.pm.ActivityInfo
import android.os.ParcelFileDescriptor
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ShellViewportUiTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test fun localCommandAndTranscriptRemainReachableInShortCompactWindow() {
        // This is a bounded viewport regression, not proof of any particular keyboard or Fold.
        assumeTrue(InstrumentationRegistry.getArguments().getString("ferrumResizeEmulator") == "true")
        val oldSize = Regex("""Override size:\s*(\d+x\d+)""").find(displayCommand("wm size"))?.groupValues?.get(1)
        val oldDensity = Regex("""Override density:\s*(\d+)""").find(displayCommand("wm density"))?.groupValues?.get(1)
        val oldOrientation = rule.activity.requestedOrientation
        try {
            rule.activityRule.scenario.onActivity {
                it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
            displayCommand("wm size 720x1000")
            displayCommand("wm density 320")
            rule.waitUntil(timeoutMillis = 15_000) {
                val window = rule.activity.resources.configuration
                window.screenWidthDp in 350..370 && window.screenHeightDp in 380..500
            }
            rule.onNodeWithText("Shell").assertIsDisplayed().performClick()
            // This optional wide-height bar is omitted only in the compact-height path.
            rule.onNodeWithText("List files").assertDoesNotExist()
            val input = rule.onNodeWithText("Enter command")
            val run = rule.onNodeWithText("Run")
            input.assertIsDisplayed()
            run.assertIsDisplayed().assertIsNotEnabled()
            input.performTextInput("pwd")
            run.assertIsDisplayed().assertIsEnabled().performClick()
            // The transcript can need the restored height after the app accepts the command.
            rule.activityRule.scenario.onActivity { activity ->
                WindowCompat.getInsetsController(activity.window, activity.window.decorView)
                    .hide(WindowInsetsCompat.Type.ime())
            }
            val decor = rule.activity.window.decorView
            rule.waitUntil(timeoutMillis = 5_000) {
                val imeHidden = rule.runOnUiThread {
                    ViewCompat.getRootWindowInsets(decor)?.isVisible(WindowInsetsCompat.Type.ime()) != true
                }
                imeHidden && rule.onAllNodesWithText("/workspace").fetchSemanticsNodes().isNotEmpty()
            }
            rule.onNodeWithText("/workspace").assertIsDisplayed()
            input.assertIsDisplayed()
            run.assertIsDisplayed().assertIsNotEnabled()
        } finally {
            displayCommand("wm size ${oldSize ?: "reset"}")
            displayCommand("wm density ${oldDensity ?: "reset"}")
            rule.activityRule.scenario.onActivity { it.requestedOrientation = oldOrientation }
            rule.waitForIdle()
        }
    }

    private fun displayCommand(command: String): String =
        ParcelFileDescriptor.AutoCloseInputStream(
            InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(command)
        ).bufferedReader().use { it.readText() }
}
