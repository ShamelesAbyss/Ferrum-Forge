package com.shamelessabyss.ferrumforge

import android.content.pm.ActivityInfo
import android.os.ParcelFileDescriptor
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class WorkspaceScreenshotsInstrumentedTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun captureRequiredCompactAndExpandedScreens() {
        val outputDirectory = File(
            InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null),
            "validation-screenshots"
        )
        check(outputDirectory.exists() || outputDirectory.mkdirs())

        composeRule.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        composeRule.waitForIdle()
        capture(outputDirectory, "academy-compact.png")

        composeRule.onNodeWithText("Forge").performClick()
        composeRule.onNodeWithText("Write Rust source").performScrollTo()
        capture(outputDirectory, "editor-compact.png")

        composeRule.onNodeWithText("Shell").performClick()
        composeRule.onNodeWithText("Enter command").performTextInput("help")
        composeRule.onNodeWithText("Run").performClick()
        composeRule.waitForIdle()
        capture(outputDirectory, "terminal-compact.png")

        composeRule.onNodeWithText("Bellatrix").performClick()
        capture(outputDirectory, "bellatrix-compact.png")

        composeRule.onNodeWithText("Projects").performClick()
        capture(outputDirectory, "projects-compact.png")

        composeRule.onNodeWithText("Academy").performClick()
        composeRule.onNodeWithTag("academy-lesson-list").performScrollToNode(hasText("The ownership idea"))
        composeRule.onNodeWithText("The ownership idea").performClick()
        composeRule.onNodeWithText("Open example in Forge").performScrollTo().performClick()
        val arguments = InstrumentationRegistry.getArguments()
        check(arguments.getString("ferrumResizeEmulator") == "true") {
            "Expanded display capture requires explicit CI emulator permission"
        }
        val oldSize = Regex("""Override size:\s*(\d+x\d+)""").find(displayCommand("wm size"))?.groupValues?.get(1)
        val oldDensity = Regex("""Override density:\s*(\d+)""").find(displayCommand("wm density"))?.groupValues?.get(1)
        try {
            displayCommand("wm size 2000x2600")
            displayCommand("wm density 320")
            composeRule.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            composeRule.waitUntil(timeoutMillis = 10_000) {
                composeRule.onAllNodesWithContentDescription("Persistent project tree panel")
                    .fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithContentDescription("Show terminal panel").performClick()
            composeRule.onNodeWithContentDescription("Expand BELLATRIX panel").performClick()
            composeRule.onNodeWithContentDescription("Adjust project tree width").assertIsDisplayed()
            composeRule.onNodeWithContentDescription("Adjust Bellatrix panel width").assertIsDisplayed()
            composeRule.waitForIdle()
            capture(outputDirectory, "workspace-expanded.png")

            composeRule.onNodeWithText("Lesson").performClick()
            composeRule.onNodeWithText("The ownership idea").assertIsDisplayed()
            composeRule.onNodeWithContentDescription("Adjust lesson and coding pane proportions").assertIsDisplayed()
            capture(outputDirectory, "lesson-coding-expanded.png")
        } finally {
            displayCommand("wm size ${oldSize ?: "reset"}")
            displayCommand("wm density ${oldDensity ?: "reset"}")
            composeRule.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            composeRule.waitForIdle()
        }
    }

    private fun displayCommand(command: String): String =
        ParcelFileDescriptor.AutoCloseInputStream(
            InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(command)
        ).bufferedReader().use { it.readText() }

    private fun capture(directory: File, name: String) {
        composeRule.waitForIdle()
        val bitmap = composeRule.onRoot().captureToImage().asAndroidBitmap()
        val output = File(directory, name)
        output.outputStream().use { stream ->
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                "Could not encode screenshot $name."
            }
        }
        bitmap.recycle()
    }
}
