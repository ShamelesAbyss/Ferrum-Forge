package com.shamelessabyss.ferrumforge

import android.content.ContentValues
import android.content.pm.ActivityInfo
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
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
import java.io.OutputStream

@RunWith(AndroidJUnit4::class)
class WorkspaceScreenshotsInstrumentedTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun captureRequiredCompactAndExpandedScreens() {
        check(InstrumentationRegistry.getArguments().getString("ferrumResizeEmulator") == "true") {
            "Screenshot export and display resizing require explicit CI emulator permission"
        }
        check(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            "CI screenshot export requires Android 10 or newer"
        }

        composeRule.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        composeRule.waitForIdle()
        capture("academy-compact.png")

        composeRule.onNodeWithText("Forge").performClick()
        composeRule.onNodeWithText("Write Rust source").performScrollTo()
        capture("editor-compact.png")

        composeRule.onNodeWithText("Shell").performClick()
        composeRule.onNodeWithText("Enter command").performTextInput("help")
        composeRule.onNodeWithText("Run").performClick()
        composeRule.waitForIdle()
        capture("terminal-compact.png")

        composeRule.onNodeWithText("Bellatrix").performClick()
        capture("bellatrix-compact.png")

        composeRule.onNodeWithText("Projects").performClick()
        capture("projects-compact.png")

        composeRule.onNodeWithText("Academy").performClick()
        composeRule.onNodeWithTag("academy-lesson-list").performScrollToNode(hasText("The ownership idea"))
        composeRule.onNodeWithText("The ownership idea").performClick()
        composeRule.onNodeWithText("Open example in Forge").performScrollTo().performClick()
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
            capture("workspace-expanded.png")

            composeRule.onNodeWithText("Lesson").performClick()
            composeRule.onNodeWithText("The ownership idea").assertIsDisplayed()
            composeRule.onNodeWithContentDescription("Adjust lesson and coding pane proportions").assertIsDisplayed()
            capture("lesson-coding-expanded.png")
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

    private fun capture(name: String) {
        composeRule.waitForIdle()
        val bitmap = composeRule.onRoot().captureToImage().asAndroidBitmap()
        try {
            exportScreenshot(name) { stream ->
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                    "Could not encode screenshot $name."
                }
            }
        } finally {
            bitmap.recycle()
        }
    }

    // AGP uninstalls the test app, removing its private external storage before adb can pull.
    // Export synthetic test-only images through scoped Downloads so the CI host can collect them.
    @androidx.annotation.RequiresApi(Build.VERSION_CODES.Q)
    private fun exportScreenshot(name: String, write: (OutputStream) -> Unit) {
        val resolver = InstrumentationRegistry.getInstrumentation().targetContext.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/FerrumForgeCI/")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = checkNotNull(resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values))
        var complete = false
        try {
            checkNotNull(resolver.openOutputStream(uri)).use(write)
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            check(resolver.update(uri, values, null, null) == 1)
            complete = true
        } finally {
            if (!complete) resolver.delete(uri, null, null)
        }
    }
}
