package com.shamelessabyss.ferrumforge

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.text.TextRange
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shamelessabyss.ferrumforge.data.MemorialDedication
import com.shamelessabyss.ferrumforge.data.CompilerBackendSettingsStore
import com.shamelessabyss.ferrumforge.data.LocalProjectStore
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.SystemClock
import android.util.Log
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityUiTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun bellatrixWaitsForExplicitSolutionReveal() {
        composeRule.onNodeWithText("Bellatrix").performClick()
        composeRule.onNodeWithText("A Rust question or diagnostic").performTextInput("E0382")
        composeRule.onNodeWithText("Explain offline").performClick()
        composeRule.onNodeWithText("One possible solution").assertDoesNotExist()
        listOf("Find the handoff", "Explain the move", "Try a related example").forEach {
            composeRule.onNodeWithText(it).performScrollTo().performClick()
        }
        composeRule.onNodeWithText("One possible solution").assertDoesNotExist()
        composeRule.onNodeWithText("Reveal example solution").performScrollTo().performClick()
        composeRule.onNodeWithText("One possible solution").performScrollTo().assertIsDisplayed()
    }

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
        if (QuicksilverProbe.enabled) {
            val scenario = composeRule.activityRule.scenario
            composeRule.onNodeWithContentDescription("Bellatrix, a black cat with violet eyes")
                .performScrollTo().assertIsDisplayed()
            composeRule.waitForIdle()
            repeat(3) { QuicksilverProbe.observeIdleWindow("bellatrix_visible", it) }

            composeRule.onNodeWithText("Academy").performClick()
            composeRule.onNodeWithText("OFFLINE RUST ACADEMY").assertIsDisplayed()
            composeRule.onAllNodesWithContentDescription("Bellatrix, a black cat with violet eyes")
                .assertCountEquals(0)
            composeRule.waitForIdle()
            repeat(3) { QuicksilverProbe.observeIdleWindow("academy_bellatrix_absent", it) }

            composeRule.onNodeWithText("Bellatrix").performClick()
            composeRule.onNodeWithText("OFFLINE COMPANION").assertIsDisplayed()
            try {
                scenario.moveToState(Lifecycle.State.CREATED)
                assertEquals(Lifecycle.State.CREATED, scenario.state)
                repeat(3) { QuicksilverProbe.observeIdleWindow("bellatrix_activity_stopped", it) }
            } finally {
                scenario.moveToState(Lifecycle.State.RESUMED)
            }
            composeRule.onNodeWithText("OFFLINE COMPANION").assertIsDisplayed()
        }
    }

    @Test
    fun shellRunsLocalHelpAndRejectsCargoCommands() {
        composeRule.onNodeWithText("Shell").performClick()
        composeRule.onNodeWithText("Enter command").performTextInput("help")
        composeRule.onNodeWithText("Run").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Supported: help, clear, pwd, ls, cd, cat, history, status", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Supported: help, clear, pwd, ls, cd, cat, history, status", substring = true)
            .performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("Enter command").performTextInput("cargo check")
        composeRule.onNodeWithText("Run").performClick()
        composeRule.onNodeWithText("Cargo/rustc shell commands are unsupported.", substring = true)
            .performScrollTo().assertIsDisplayed()
    }

    @Test
    fun shellHistoryAndOutputSurviveActivityRecreation() {
        composeRule.onNodeWithText("Shell").performClick()
        composeRule.onNodeWithText("Enter command").performTextInput("help")
        composeRule.onNodeWithText("Run").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Supported: help, clear, pwd", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.activityRule.scenario.recreate()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Supported: help, clear, pwd", substring = true)
            .performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Enter command").performTextInput("history")
        composeRule.onNodeWithText("Run").performClick()
        composeRule.onNodeWithText("1  help", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun libraryShowsBundledOriginalAndWamrLicenseTextsOffline() {
        composeRule.onNodeWithText("Library").performClick()
        composeRule.onNodeWithTag("library-list").performScrollToNode(hasText("View third-party notices"))
        composeRule.onNodeWithText("View third-party notices").performClick()
        composeRule.onNodeWithText("View Ferrum Forge MIT License").performScrollTo().performClick()
        composeRule.onNodeWithText("MIT License", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("← Back to notice index").performClick()
        composeRule.onNodeWithText("View WAMR Apache-2.0 and LLVM exceptions").performScrollTo().performClick()
        composeRule.onNodeWithText("Apache License", substring = true)
            .assertIsDisplayed()
    }

    @Test
    fun compilerSettingsRequireRiskAcknowledgementAndRunConsent() = runBlocking<Unit> {
        CompilerBackendSettingsStore.clear(composeRule.activity)
        try {
            composeRule.onNodeWithText("Shell").performClick()
            composeRule.onNodeWithText("Settings").performClick()
            composeRule.onNodeWithText("Server origin, e.g. https://compiler.example")
                .performTextInput("https://compiler.invalid")
            composeRule.onNodeWithText("Bearer token (at least 32 characters)")
                .performTextInput("ferrum-test-token-value-that-is-long-enough-2026")
            composeRule.onNodeWithText("Save securely").assertIsNotEnabled()

            composeRule.onNodeWithContentDescription("Acknowledge compiler source-sharing risk").performClick()
            composeRule.onNodeWithText("Save securely").performClick()
            composeRule.waitUntil(timeoutMillis = 10_000) {
                composeRule.onAllNodesWithText("Settings saved.", substring = true)
                    .fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Compile & run").performClick()
            composeRule.onNodeWithText("Send this source to your compiler?").assertIsDisplayed()
            composeRule.onNodeWithText("bypasses F-Droid’s checks", substring = true).assertIsDisplayed()
            composeRule.onNodeWithText("Keep source local").performClick()
            composeRule.onNodeWithText("Settings saved.", substring = true).assertIsDisplayed()
        } finally {
            CompilerBackendSettingsStore.clear(composeRule.activity)
        }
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
        composeRule.onNodeWithText("Rust compilation is optional and self-hosted", substring = true)
            .performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Shell").performClick()
        composeRule.onNodeWithText("Compile & run").assertIsDisplayed()
    }

    @Test
    fun projectEditorCreatesAndSwitchesBetweenIndependentlySavedFiles() = runBlocking<Unit> {
        val project = LocalProjectStore.createProject(
            composeRule.activity,
            "multi-file-ui-${System.currentTimeMillis()}"
        ).getOrThrow()
        val addedSource = "pub fn answer() -> u8 { 42 }\n"
        val originalFile = File(project, "src/main.rs")
        val originalSource = originalFile.readText()
        val addedFile = File(project, "src/notes.rs")
        try {
            composeRule.onNodeWithText("Projects").performClick()
            composeRule.waitUntil(timeoutMillis = 10_000) {
                composeRule.onAllNodesWithText("Open src/main.rs in Forge")
                    .fetchSemanticsNodes().isNotEmpty()
            }
            val openProject = composeRule.onNodeWithText("Open src/main.rs in Forge").performScrollTo()
            val startOpen = System.nanoTime()
            openProject.performClick()
            if (QuicksilverProbe.enabled) {
                composeRule.onNodeWithText("Write Rust source").fetchSemanticsNode()
                QuicksilverProbe.sample("forge_project_open_to_semantics", 0, System.nanoTime() - startOpen, originalSource.length)
            }
            composeRule.onNodeWithText("New file").performScrollTo().performClick()
            composeRule.onNodeWithText("Relative file path").performTextInput("src/notes.rs")
            composeRule.onNodeWithText("Create").performClick()
            val newFileTab = composeRule.onNodeWithContentDescription("Open tab src/notes.rs")
            val sourceEditor = composeRule.onNodeWithText("Write Rust source")
            // Creating the file publishes its tab before the async file read makes it editable.
            // Do not send input to the previous read-only buffer during that transition.
            composeRule.waitUntil(timeoutMillis = 10_000) {
                addedFile.isFile && runCatching {
                    newFileTab.fetchSemanticsNode().config[SemanticsProperties.Selected] &&
                        sourceEditor.fetchSemanticsNode().config.contains(SemanticsActions.SetText)
                }.getOrDefault(false)
            }
            newFileTab.assertIsSelected()
            sourceEditor.performScrollTo().performTextReplacement(addedSource)
            composeRule.waitUntil(timeoutMillis = 10_000) {
                addedFile.isFile && addedFile.readText() == addedSource
            }

            fun selectTab(label: String, expectedSource: String) {
                val tab = composeRule.onNodeWithContentDescription(label)
                tab.performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
                composeRule.waitUntil(timeoutMillis = 10_000) {
                    runCatching {
                        tab.fetchSemanticsNode().config[SemanticsProperties.Selected] &&
                            composeRule.onNodeWithText("Write Rust source")
                                .fetchSemanticsNode().config[SemanticsProperties.EditableText].text == expectedSource
                    }.getOrDefault(false)
                }
                tab.assertIsSelected()
                assertEquals(expectedSource, composeRule.onNodeWithText("Write Rust source")
                    .fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
            }
            val editor = composeRule.onNodeWithText("Write Rust source")
            editor.performTextInputSelection(TextRange(3))
            selectTab("Open tab src/main.rs", originalSource)
            composeRule.onNodeWithText("Undo", substring = false).performScrollTo().assertIsNotEnabled()
            selectTab("Open tab src/notes.rs", addedSource)
            assertEquals(TextRange(3), editor.fetchSemanticsNode().config[SemanticsProperties.TextSelectionRange])
            composeRule.onNodeWithText("Undo", substring = false).performScrollTo().performClick()
            assertEquals("", editor.fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
            composeRule.onNodeWithText("Redo", substring = false).performScrollTo().performClick()
            assertEquals(addedSource, editor.fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
            assertEquals(originalSource, originalFile.readText())
            composeRule.waitUntil(timeoutMillis = 10_000) { addedFile.readText() == addedSource }
            if (QuicksilverProbe.enabled) {
                repeat(12) { index ->
                    val source = if (index % 2 == 0) originalSource else addedSource
                    val label = if (index % 2 == 0) "Open tab src/main.rs" else "Open tab src/notes.rs"
                    val start = System.nanoTime()
                    selectTab(label, source)
                    QuicksilverProbe.sample("forge_tab_to_asserted_source", index, System.nanoTime() - start, source.length)
                }
                val baseline = buildString {
                    repeat(80) { i -> appendLine("fn tally_$i(n: u64) -> u64 { n + $i }") }
                    appendLine("fn main() {}")
                }
                editor.performScrollTo().performTextReplacement(baseline)
                editor.performSemanticsAction(SemanticsActions.RequestFocus)
                QuicksilverProbe.forgeFrameExperiment(composeRule.activity, composeRule::waitForIdle) {
                    repeat(16) { index ->
                        editor.performTextInputSelection(TextRange(index + 3))
                        val start = System.nanoTime()
                        editor.performTextInput("x")
                        val actual = editor.fetchSemanticsNode().config[SemanticsProperties.EditableText].text
                        val elapsed = System.nanoTime() - start
                        assertEquals(baseline.substring(0, 3) + "x".repeat(index + 1) + baseline.substring(3), actual)
                        QuicksilverProbe.sample("forge_input_to_semantics", index, elapsed, actual.length)
                    }
                }
            }
        } finally {
            project.deleteRecursively()
        }
    }

    @Test
    fun editorBufferSurvivesLandscapePortraitAndActivityRecreation() {
        val source = "fn main() { println!(\"rotation-buffer-preserved\"); }"
        val editor = composeRule.onNodeWithText("Write Rust source")
        composeRule.onNodeWithText("Forge").performClick()
        editor.performScrollTo().performTextReplacement(source)

        val instrumentation = InstrumentationRegistry.getInstrumentation()
        // Rotation is a platform relaunch, not a Compose transaction. Wait for the
        // new focused Activity before the test framework tries to synchronize roots.
        fun resumedActivity(): MainActivity? = ActivityLifecycleMonitorRegistry.getInstance()
            .getActivitiesInStage(Stage.RESUMED).filterIsInstance<MainActivity>().singleOrNull()

        fun onPlatformMain(block: (MainActivity?) -> Unit) {
            instrumentation.runOnMainSync { block(resumedActivity()) }
        }

        fun awaitWindow(orientation: Int, differentFrom: MainActivity? = null): MainActivity {
            val deadline = SystemClock.uptimeMillis() + 10_000
            do {
                var ready: MainActivity? = null
                onPlatformMain { activity ->
                    if (activity != null && activity !== differentFrom &&
                        activity.resources.configuration.orientation == orientation &&
                        activity.window.decorView.isLaidOut && activity.hasWindowFocus()
                    ) {
                        val ime = WindowInsetsCompat.Type.ime()
                        val insets = ViewCompat.getRootWindowInsets(activity.window.decorView)
                        if (insets != null && !insets.isVisible(ime)) ready = activity
                    }
                }
                ready?.let { return it }
                SystemClock.sleep(50)
            } while (SystemClock.uptimeMillis() < deadline)
            throw AssertionError("No distinct focused window with orientation $orientation and hidden IME")
        }

        try {
            onPlatformMain { active ->
                val activity = checkNotNull(active)
                WindowCompat.getInsetsController(activity.window, activity.window.decorView)
                    .hide(WindowInsetsCompat.Type.ime())
            }
            // WorkspaceScreenshotsInstrumentedTest checks panel layout with controlled bounds.
            // The editor must retain its source and be reachable even in a shorter viewport.
            val portrait = awaitWindow(Configuration.ORIENTATION_PORTRAIT)

            Log.i("FerrumRotation", "Requesting landscape")
            onPlatformMain { checkNotNull(it).requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
            val expanded = awaitWindow(Configuration.ORIENTATION_LANDSCAPE, differentFrom = portrait)
            Log.i("FerrumRotation", "Landscape window focused; verifying editor")
            composeRule.onNodeWithText(source, substring = true).performScrollTo().assertIsDisplayed()

            Log.i("FerrumRotation", "Requesting portrait")
            onPlatformMain { checkNotNull(it).requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT }
            val restored = awaitWindow(Configuration.ORIENTATION_PORTRAIT, differentFrom = expanded)
            Log.i("FerrumRotation", "Portrait window focused; verifying editor")
            composeRule.onNodeWithText(source, substring = true).performScrollTo().assertIsDisplayed()

            Log.i("FerrumRotation", "Recreating settled portrait Activity")
            onPlatformMain { checkNotNull(it).recreate() }
            awaitWindow(Configuration.ORIENTATION_PORTRAIT, differentFrom = restored)
            composeRule.onNodeWithText(source, substring = true).performScrollTo().assertIsDisplayed()
        } finally {
            onPlatformMain { it?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
        }
    }

    @Test
    fun checkedShapePredictsAndOffersRealTestsWithoutClaimingAppExecution() {
        composeRule.onNodeWithText("Projects").performClick()
        val projects = composeRule.onNodeWithTag("projects-list")
        projects.performScrollToNode(hasText("Open Checked Shape walkthrough"))
        composeRule.onNodeWithText("Open Checked Shape walkthrough").performClick()
        projects.performScrollToNode(hasText("Predict ZeroDimension"))
        composeRule.onNodeWithText("Predict ZeroDimension").performClick()
        projects.performScrollToNode(hasText("earlier overflow", substring = true))
        composeRule.onNodeWithText("earlier overflow", substring = true).assertIsDisplayed()
        projects.performScrollToNode(hasText("Save starter and tests"))
        composeRule.onNodeWithText("Save starter and tests").assertIsDisplayed()
        projects.performScrollToNode(hasText("does not run Cargo", substring = true))
        composeRule.onNodeWithText("does not run Cargo", substring = true).assertIsDisplayed()
    }

    @Test
    fun memoryBudgetWorkshopOffersOfflineCargoPractice() {
        composeRule.onNodeWithText("Projects").performClick()
        val projects = composeRule.onNodeWithTag("projects-list")
        projects.performScrollToNode(hasText("Open Memory Budget walkthrough"))
        composeRule.onNodeWithText("Open Memory Budget walkthrough").performClick()
        projects.performScrollToNode(hasText("Reveal budget hint"))
        composeRule.onNodeWithText("Reveal budget hint").performClick()
        projects.performScrollToNode(hasText("Track remaining bytes.", substring = true))
        projects.performScrollToNode(hasText("Save Memory Budget starter and tests"))
        composeRule.onNodeWithText("Save Memory Budget starter and tests").assertIsDisplayed()
        projects.performScrollToNode(hasText("cargo test --offline"))
        composeRule.onNodeWithText("cargo test --offline").assertIsDisplayed()
    }

    @Test
    fun academySearchOpensNewLessonAndRequiresACheckedAnswer() {
        val academy = composeRule.onNodeWithTag("academy-lesson-list")
        academy.performScrollToNode(hasText("Search lessons"))
        composeRule.onNodeWithText("Search lessons").performTextInput("checked arithmetic")
        academy.performScrollToNode(hasText("Checked arithmetic at input boundaries"))
        composeRule.onNodeWithText("Checked arithmetic at input boundaries").performClick()
        composeRule.onNodeWithText("Complete lesson").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithText("None", substring = false).performScrollTo().performClick()
        composeRule.onNodeWithText("Complete lesson").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithText("Check answer").performScrollTo().performClick()
        composeRule.onNodeWithText("Complete lesson").performScrollTo().performClick()
        composeRule.onNodeWithText("Lesson complete").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun academyReviewSurvivesRecreationAndClearsAfterCorrectCheck() {
        val lesson = "Parsing commands with slice patterns"
        val list = composeRule.onNodeWithTag("academy-lesson-list")
        list.performScrollToNode(hasText(lesson))
        composeRule.onNodeWithText(lesson).performClick()
        composeRule.onNodeWithText("add", substring = false).performScrollTo().performClick()
        composeRule.onNodeWithText("Check answer").performScrollTo().performClick()
        val reviewFlag = "This concept is due for review."
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText(reviewFlag, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.activityRule.scenario.recreate()
        composeRule.onNodeWithText("Back to lessons", substring = true).performScrollTo().performClick()
        list.performScrollToNode(hasTestTag("academy-review-filter"))
        composeRule.onNodeWithTag("academy-review-filter").assertIsDisplayed().performClick().assertIsSelected()
        list.performScrollToNode(hasText(lesson))
        composeRule.onNodeWithText(lesson).performClick()
        composeRule.onNodeWithText(reviewFlag, substring = true).performScrollTo().assertIsDisplayed()
        if (composeRule.onAllNodesWithText("Start a new attempt").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("Start a new attempt").performScrollTo().performClick()
        }
        composeRule.onNodeWithText("add 14", substring = false).performScrollTo().performClick()
        composeRule.onNodeWithText("Check answer").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText(reviewFlag, substring = true).fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun editingAndReturningToHydratedDraftStillPersistsBothChanges() {
        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val draft = File(context.filesDir, "drafts/main.rs")
        val original = runBlocking { LocalProjectStore.readDraft(context) }
        composeRule.onNodeWithText("Forge").performClick()
        val editor = composeRule.onNodeWithText("Write Rust source")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            editor.fetchSemanticsNode().config[SemanticsProperties.EditableText].text == original
        }
        val edited = original + "\n// save this new line"
        editor.performScrollTo().performTextReplacement(edited)
        composeRule.waitUntil(timeoutMillis = 10_000) {
            draft.isFile && draft.readText() == edited
        }
        editor.performTextReplacement(original)
        composeRule.waitUntil(timeoutMillis = 10_000) {
            draft.isFile && draft.readText() == original
        }
    }

    @Test
    fun editorFocusReducesChromeWithoutLosingDraftOrCompilerAccess() {
        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val draft = File(context.filesDir, "drafts/main.rs")
        val original = runBlocking { LocalProjectStore.readDraft(context) }
        val edited = original + "\n// focus mode keeps this draft"
        composeRule.onNodeWithText("Forge").performClick()
        val editor = composeRule.onNodeWithText("Write Rust source")
        composeRule.waitUntil(timeoutMillis = 10_000) {
            runCatching { editor.fetchSemanticsNode().config[SemanticsProperties.EditableText].text == original }
                .getOrDefault(false)
        }

        composeRule.onNodeWithText("A quiet place to shape code.").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Focus editor").performScrollTo().performClick()
        val exit = composeRule.onNodeWithText("Exit editor focus")
        assertEquals("Focus mode on", exit.fetchSemanticsNode().config[SemanticsProperties.StateDescription])
        composeRule.onNodeWithText("A quiet place to shape code.").assertDoesNotExist()
        editor.performScrollTo().performTextReplacement(edited)
        composeRule.waitUntil(timeoutMillis = 10_000) { draft.isFile && draft.readText() == edited }

        composeRule.activityRule.scenario.recreate()
        exit.performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Shell").performClick()
        composeRule.onNodeWithText("Compile & run").assertIsDisplayed()
        composeRule.onNodeWithText("Forge").performClick()
        exit.performScrollTo().performClick()
        composeRule.onNodeWithText("A quiet place to shape code.").performScrollTo().assertIsDisplayed()
        assertEquals(edited, editor.fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
        editor.performScrollTo().performTextReplacement(original)
        composeRule.waitUntil(timeoutMillis = 10_000) { draft.isFile && draft.readText() == original }
    }

    @Test
    fun forgeCompletionAndIndentCanBeUndone() {
        composeRule.onNodeWithText("Forge").performClick()
        val editor = composeRule.onNodeWithText("Write Rust source")
        editor.performScrollTo().performTextReplacement("prin")
        editor.performTextInputSelection(TextRange(4))
        composeRule.onNodeWithText("Suggest completions").performScrollTo().performClick()
        composeRule.onNodeWithTag("rust-completion-println!").performScrollTo().assertIsDisplayed().performClick()
        fun source() = editor.fetchSemanticsNode().config[SemanticsProperties.EditableText].text
        assertEquals("println!", source())
        // Input dispatch goes to the focused node, not the node used to call performKeyInput.
        editor.performScrollTo().performClick().assertIsFocused()
        editor.performTextInputSelection(TextRange("println!".length))
        editor.performKeyInput { pressKey(Key.Tab) }
        assertEquals("println!    ", source())
        editor.performKeyInput {
            keyDown(Key.CtrlLeft)
            pressKey(Key.Z)
            keyUp(Key.CtrlLeft)
        }
        assertEquals("println!", source())
    }

    @Test
    fun ownershipPredictionStateSurvivesNavigationAndCompletesAllTraces() {
        composeRule.onNodeWithTag("academy-lesson-list").performScrollToNode(hasText("The ownership idea"))
        composeRule.onNodeWithText("The ownership idea").performClick()
        fun predict(answer: String, feedback: String) {
            composeRule.onNodeWithText(answer).performScrollTo().performClick()
            composeRule.onNodeWithText("Check prediction").performScrollTo().performClick()
            composeRule.onNodeWithText(feedback, substring = true).performScrollTo().assertIsDisplayed()
        }

        composeRule.onNodeWithText("Before the second line").performScrollTo().assertIsDisplayed()
        predict("Both first and second", "Not quite. Only second is usable.")
        composeRule.onNodeWithText("Value moved out").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Forge").performClick()
        composeRule.onNodeWithText("Academy").performClick()
        composeRule.onNodeWithText("Not quite. Only second is usable.", substring = true)
            .performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("Next trace").performScrollTo().performClick()
        predict("Both first and second", "u32 implements Copy")
        composeRule.onNodeWithText("Next trace").performScrollTo().performClick()
        predict("Both first and second", "String::clone duplicates the text")
        composeRule.onNodeWithText("Finish trace").performScrollTo().performClick()
        composeRule.onNodeWithText("Trace complete:", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun borrowingLaboratoryLetsLearnerCompareReferenceLastUse() {
        composeRule.onNodeWithTag("academy-lesson-list").performScrollToNode(hasText("The ownership idea"))
        composeRule.onNodeWithText("The ownership idea").performClick()
        composeRule.onNodeWithText("Open borrow challenge").performScrollTo().performClick()
        composeRule.onNodeWithText("Choose B: write, then read").performScrollTo().performClick()
        composeRule.onNodeWithText("rustc rejects B with E0502.", substring = true)
            .performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Choose A: read, then write").performScrollTo().performClick()
        composeRule.onNodeWithText("The shared borrow can end", substring = true)
            .performScrollTo().assertIsDisplayed()
    }

    @Test
    fun resultQuickCheckRotatesAndKeepsAttemptAcrossNavigation() {
        val title = "Result for recoverable failure"
        val alternate = "Which line prints, and can the program continue after this match?"
        composeRule.onNodeWithTag("academy-lesson-list").performScrollToNode(hasText(title))
        composeRule.onNodeWithText(title).performClick()

        // Exercise remains valid after prior practice on the same install.
        val originalChoice = "A recoverable failure carrying a value of type"
        val original = composeRule.onAllNodesWithText(originalChoice, substring = true)
            .fetchSemanticsNodes().isNotEmpty()
        val correct = if (original) originalChoice else "out of range, then the program continues"
        composeRule.onNodeWithText(correct, substring = true).performScrollTo().performClick()
        composeRule.onNodeWithText("Check answer").performScrollTo().performClick()
        composeRule.onNodeWithText("Correct.", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Start a new attempt").performScrollTo().performClick()

        val nextPrompt = if (original) alternate else "What does the `Err(E)` variant of `Result<T, E>` represent?"
        composeRule.onNodeWithText(nextPrompt).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Forge").performClick()
        composeRule.onNodeWithText("Academy").performClick()
        composeRule.onNodeWithText(nextPrompt).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun iteratorTraceShowsWorkOnlyWhenItemsAreRequested() {
        val title = "Iterator adapters map and filter"
        composeRule.onNodeWithTag("academy-lesson-list").performScrollToNode(hasText(title))
        composeRule.onNodeWithText(title).performClick()
        composeRule.onNodeWithText("Open iterator trace").performScrollTo().performClick()
        composeRule.onNodeWithText("Predict map 1").performScrollTo().performClick()
        composeRule.onNodeWithText("Not quite. The map closure", substring = true)
            .performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("ready").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Advance iterator trace").performScrollTo().performClick()
        composeRule.onNodeWithText("map 1\nSome(2)").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Advance iterator trace").performScrollTo().performClick()
        composeRule.onNodeWithText("map 2\nmap 3\n[4, 6]").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Try iterator trace again").performScrollTo().performClick()
        composeRule.onNodeWithText("Predict ready").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun optionRepairKeepsLearnerCodeWithoutClaimingCompilation() {
        val title = "Option for optional values"
        composeRule.onNodeWithTag("academy-lesson-list").performScrollToNode(hasText(title))
        composeRule.onNodeWithText(title).performClick()
        composeRule.onNodeWithText("Open Option repair").performScrollTo().performClick()
        val field = composeRule.onNodeWithText("Repair the Rust function body")
        field.performScrollTo().performTextReplacement("readings.get(index).copied()")
        composeRule.onNodeWithText("Show repair hint").performScrollTo().performClick()
        composeRule.onNodeWithText("Look up slice get", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Forge").performClick()
        composeRule.onNodeWithText("Academy").performClick()
        field.performScrollTo()
        assertEquals("readings.get(index).copied()", field.fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
        composeRule.onNodeWithText("Ferrum does not compile or grade this draft.", substring = true)
            .performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Export repair and tests").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun questionMarkDiagnosticContrastsPanicWithErrorPropagation() {
        val title = "Propagating errors with ?"
        composeRule.onNodeWithTag("academy-lesson-list").performScrollToNode(hasText(title))
        composeRule.onNodeWithText(title).performClick()
        composeRule.onNodeWithText("Open E0277 lab").performScrollTo().performClick()
        composeRule.onNodeWithText("Keep u8 and use unwrap").performScrollTo().performClick()
        composeRule.onNodeWithText("it panics on Err", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Return Result and wrap success in Ok").performScrollTo().performClick()
        composeRule.onNodeWithText("Trace valid input: 9").performScrollTo().performClick()
        composeRule.onNodeWithText("Caller receives Ok(9)", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Trace invalid input: ore").performScrollTo().performClick()
        composeRule.onNodeWithText("Caller receives Err", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun boundaryWorkshopKeepsLearnerTestsAndExplainsTheVerificationStep() {
        val title = "Integration and documentation tests"
        composeRule.onNodeWithTag("academy-lesson-list").performScrollToNode(hasText(title))
        composeRule.onNodeWithText(title).performClick()
        composeRule.onNodeWithText("Open boundary workshop").performScrollTo().performClick()
        val editor = composeRule.onNodeWithText("Write Rust integration tests")
        val draft = "#[test] fn upper() { assert_eq!(display_percent(100), 100); }"
        editor.performScrollTo().performTextReplacement(draft)
        composeRule.onNodeWithText("Show boundary hint").performScrollTo().performClick()
        composeRule.onNodeWithText("Try just below", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Forge").performClick()
        composeRule.onNodeWithText("Academy").performClick()
        editor.performScrollTo()
        assertEquals(draft, editor.fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
        composeRule.onNodeWithText("Export workshop and your tests").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun academySeparatesConceptualEvidenceFromCodingTests() {
        val list = composeRule.onNodeWithTag("academy-lesson-list")
        list.performScrollToNode(hasText("Conceptual checks recorded:", substring = true))
        composeRule.onNodeWithText("Conceptual checks recorded:", substring = true).assertIsDisplayed()
        list.performScrollToNode(hasText("Coding tests: not tracked here.", substring = true))
        composeRule.onNodeWithText("Coding tests: not tracked here.", substring = true).assertIsDisplayed()
        val title = "Parsing commands with slice patterns"
        list.performScrollToNode(hasText(title))
        composeRule.onNodeWithText(title).performClick()
        composeRule.onNodeWithText("add 14", substring = false).performScrollTo().performClick()
        composeRule.onNodeWithText("Check answer").performScrollTo().performClick()
        val label = "Conceptual check recorded for this lesson."
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(label).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun logInspectorOffersAnIncrementalBuildAndOfflineTests() {
        composeRule.onNodeWithText("Projects").performClick()
        val projects = composeRule.onNodeWithTag("projects-list")
        projects.performScrollToNode(hasText("Open Log Inspector build path"))
        composeRule.onNodeWithText("Open Log Inspector build path").performClick()
        projects.performScrollToNode(hasText("Save Log Inspector starter and tests"))
        composeRule.onNodeWithText("Save Log Inspector starter and tests").assertIsDisplayed()
        projects.performScrollToNode(hasText("Hide Log Inspector build path"))
        composeRule.onNodeWithText("Hide Log Inspector build path").performClick()
        composeRule.onNodeWithText("Save Log Inspector starter and tests").assertDoesNotExist()
    }

    @Test
    fun codeReviewFindsARegressionRatherThanTrustingASuggestion() {
        val lesson = "Vectors for growable sequences"
        composeRule.onNodeWithTag("academy-lesson-list").performScrollToNode(hasText(lesson))
        composeRule.onNodeWithText(lesson).performClick()
        composeRule.onNodeWithText("Open code review").performScrollTo().performClick()
        composeRule.onNodeWithText("It always sorts the page numbers").performScrollTo().performClick()
        composeRule.onNodeWithText("dedup does not sort.", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Separated duplicates might survive").performScrollTo().performClick()
        composeRule.onNodeWithText("vec![2, 2, 1]").performScrollTo().performClick()
        composeRule.onNodeWithText("Adjacent repeats are worth testing", substring = true)
            .performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("vec![3, 1, 3, 2]").performScrollTo().performClick()
        composeRule.onNodeWithText("Suggested: [3, 1, 3, 2]").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Sorting first: [1, 2, 3]").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Order-preserving repair: [3, 1, 2]").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun academyExampleKeepsTheStandaloneDraftEditableAndUnchanged() {
        val context = composeRule.activity
        val original = runBlocking { LocalProjectStore.readDraft(context) }
        val before = runBlocking { LocalProjectStore.listProjects(context) }.map { it.folder }.toSet()
        val standalone = original + "\n// Preserve this standalone draft"
        val editedLesson = "fn main() { println!(\"lesson copy edited\"); }"
        try {
            composeRule.onNodeWithText("Forge").performClick()
            val editor = composeRule.onNodeWithText("Write Rust source")
            composeRule.waitUntil(timeoutMillis = 10_000) {
                composeRule.onAllNodesWithText("Write Rust source").fetchSemanticsNodes().isNotEmpty()
            }
            editor.performScrollTo().performTextReplacement(standalone)
            composeRule.waitUntil(timeoutMillis = 10_000) {
                runBlocking { LocalProjectStore.readDraft(context) } == standalone
            }

            composeRule.onNodeWithText("Academy").performClick()
            val title = "Your first Rust program"
            composeRule.onNodeWithTag("academy-lesson-list").performScrollToNode(hasText(title))
            composeRule.onNodeWithText(title).performClick()
            composeRule.onNodeWithText("without replacing your draft", substring = true)
                .performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText("Open example in Forge").performScrollTo().performClick()
            composeRule.waitUntil(timeoutMillis = 10_000) {
                composeRule.onAllNodesWithText("Open standalone draft").fetchSemanticsNodes().isNotEmpty()
            }
            val copy = runBlocking { LocalProjectStore.listProjects(context) }
                .single { it.folder !in before && it.name.startsWith("lesson-first-program-") }
            assertEquals(standalone, runBlocking { LocalProjectStore.readDraft(context) })
            editor.performScrollTo().performTextReplacement(editedLesson)
            // Switch directly, without waiting on the editor's debounced autosave.
            composeRule.onNodeWithText("Open standalone draft").performScrollTo().performClick()
            composeRule.waitUntil(timeoutMillis = 10_000) {
                runCatching { editor.fetchSemanticsNode().config[SemanticsProperties.EditableText].text == standalone }
                    .getOrDefault(false)
            }
            assertEquals(editedLesson, File(copy.folder, "src/main.rs").readText())
            editor.performScrollTo().performTextReplacement(original)
            composeRule.waitUntil(timeoutMillis = 10_000) {
                runBlocking { LocalProjectStore.readDraft(context) } == original
            }
        } finally {
            runBlocking { LocalProjectStore.saveDraft(context, original) }
            runBlocking { LocalProjectStore.listProjects(context) }.filter {
                it.folder !in before && it.name.startsWith("lesson-first-program-")
            }.forEach { File(it.folder).deleteRecursively() }
        }
    }

    @Test
    fun editorCaretSurvivesRouteRemovalAndRestoration() {
        val source = "fn main() { println!(\"caret-state\"); }"
        composeRule.onNodeWithText("Forge").performClick()
        val editor = composeRule.onNodeWithText("Write Rust source")
        editor.performScrollTo()
        editor.performTextReplacement(source)
        editor.performTextInputSelection(TextRange(0))

        composeRule.onNodeWithText("Library").performClick()
        composeRule.onNodeWithText("Forge").performClick()
        composeRule.onNodeWithText("Write Rust source")
            .performScrollTo()
            .performTextInput("// retained-caret\n")

        composeRule.onNodeWithText("// retained-caret\n$source", substring = true)
            .performScrollTo().assertIsDisplayed()
    }

    @Test
    fun editorSupportsLineNumbersReplaceUndoFontAndExternalKeyboardShortcuts() {
        composeRule.onNodeWithText("Forge").performClick()
        val editor = composeRule.onNodeWithText("Write Rust source")
        editor.performScrollTo().performTextReplacement("fn main() {\n    println!(\"alpha\");\n}\n")
        composeRule.onNodeWithContentDescription("Rust editor line numbers").assertIsDisplayed()

        editor.performKeyInput {
            keyDown(Key.CtrlLeft)
            pressKey(Key.F)
            keyUp(Key.CtrlLeft)
        }
        composeRule.onNodeWithText("Find in source").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Find in source").performTextInput("alpha")
        composeRule.onNodeWithText("Replace with").performTextInput("beta")
        composeRule.onNodeWithText("Replace all").performScrollTo().performClick()
        composeRule.onNodeWithText("println!(\"beta\");", substring = true).performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("Write Rust source").performScrollTo().performClick()
        composeRule.onNodeWithText("Write Rust source").performKeyInput {
            keyDown(Key.CtrlLeft)
            pressKey(Key.Z)
            keyUp(Key.CtrlLeft)
        }
        composeRule.onNodeWithText("println!(\"alpha\");", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Write Rust source").performKeyInput {
            keyDown(Key.CtrlLeft)
            keyDown(Key.ShiftLeft)
            pressKey(Key.Z)
            keyUp(Key.ShiftLeft)
            keyUp(Key.CtrlLeft)
        }
        composeRule.onNodeWithText("println!(\"beta\");", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("A+").performScrollTo().performClick()
        composeRule.onNodeWithText("15sp").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun missingProjectSourceIsReportedWithoutOpeningOrRecreatingIt() = runBlocking<Unit> {
        val project = LocalProjectStore.createProject(
            composeRule.activity,
            "missing-source-${System.currentTimeMillis()}"
        ).getOrThrow()
        val source = File(project, "src/main.rs")
        try {
            assertTrue(source.delete())
            composeRule.onNodeWithText("Projects").performClick()
            composeRule.waitUntil(timeoutMillis = 10_000) {
                composeRule.onAllNodesWithText("Open src/main.rs in Forge")
                    .fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Open src/main.rs in Forge").performScrollTo().performClick()
            composeRule.onNodeWithText("Project is missing src/main.rs.").assertIsDisplayed()
            assertFalse(source.exists())
            assertTrue(composeRule.onAllNodesWithText("Write Rust source")
                .fetchSemanticsNodes().isEmpty())
        } finally {
            project.deleteRecursively()
        }
    }

    @Test
    fun projectTreeRetainsCargoFilesAndReportsItsCap() = runBlocking<Unit> {
        val project = LocalProjectStore.createProject(
            composeRule.activity,
            "tree-test-${System.currentTimeMillis()}"
        ).getOrThrow()
        try {
            val generated = File(project, "generated")
            assertTrue(generated.mkdirs())
            repeat(305) { index -> File(generated, "file-%03d.rs".format(index)).writeText("// test") }

            val listing = LocalProjectStore.listProjectFiles(composeRule.activity, project.absolutePath)
            assertEquals(300, listing.paths.size)
            assertTrue(listing.truncated)
            assertEquals("Cargo.toml", listing.paths[0])
            assertEquals("src/main.rs", listing.paths[1])
        } finally {
            project.deleteRecursively()
        }
    }

    @Test
    fun projectFileReaderIsBoundedAndRejectsTraversal() = runBlocking<Unit> {
        val project = LocalProjectStore.createProject(
            composeRule.activity,
            "shell-read-${System.currentTimeMillis()}"
        ).getOrThrow()
        try {
            assertTrue(LocalProjectStore.readProjectText(composeRule.activity, project.absolutePath, "Cargo.toml")
                .contains("[package]"))
            val failure = runCatching {
                LocalProjectStore.readProjectText(composeRule.activity, project.absolutePath, "../Cargo.toml")
            }.exceptionOrNull()
            assertTrue("Path traversal must be rejected", failure is IllegalArgumentException)
        } finally {
            project.deleteRecursively()
        }
    }
}
