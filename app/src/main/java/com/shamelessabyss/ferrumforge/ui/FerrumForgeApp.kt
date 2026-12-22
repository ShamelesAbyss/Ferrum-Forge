package com.shamelessabyss.ferrumforge.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.key
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import com.shamelessabyss.ferrumforge.R
import com.shamelessabyss.ferrumforge.data.KnowledgeArticle
import com.shamelessabyss.ferrumforge.data.replacementFitsEditor
import com.shamelessabyss.ferrumforge.data.sourceFitsEditor
import com.shamelessabyss.ferrumforge.data.AcademyEvidence
import com.shamelessabyss.ferrumforge.data.AcademyProgress
import com.shamelessabyss.ferrumforge.data.AcademyStarter
import com.shamelessabyss.ferrumforge.data.lessonCanBeCompleted
import com.shamelessabyss.ferrumforge.data.quizChoiceOrder
import com.shamelessabyss.ferrumforge.data.nextQuizVariant
import com.shamelessabyss.ferrumforge.data.preferredQuizVariant
import com.shamelessabyss.ferrumforge.data.quizVariant
import com.shamelessabyss.ferrumforge.data.ChallengeProgressStore
import com.shamelessabyss.ferrumforge.data.LessonCatalog
import com.shamelessabyss.ferrumforge.data.LocalProject
import com.shamelessabyss.ferrumforge.data.LocalProjectStore
import com.shamelessabyss.ferrumforge.data.MemorialDedication
import com.shamelessabyss.ferrumforge.data.ProjectChallenge
import com.shamelessabyss.ferrumforge.data.ProjectChallengeCatalog
import com.shamelessabyss.ferrumforge.data.ProgressStore
import com.shamelessabyss.ferrumforge.data.ProjectFileListing
import com.shamelessabyss.ferrumforge.data.BellatrixWalkthrough
import com.shamelessabyss.ferrumforge.data.RustCoach
import com.shamelessabyss.ferrumforge.data.RustLesson
import com.shamelessabyss.ferrumforge.ui.editor.RustEditorSnippet
import com.shamelessabyss.ferrumforge.ui.editor.RustSyntaxPalette
import com.shamelessabyss.ferrumforge.ui.editor.RustSyntaxVisualTransformation
import com.shamelessabyss.ferrumforge.ui.editor.rustLineCount
import com.shamelessabyss.ferrumforge.ui.editor.sourceLineStart
import com.shamelessabyss.ferrumforge.ui.editor.applyRustEditorInput
import com.shamelessabyss.ferrumforge.ui.editor.findRustSearchMatches
import com.shamelessabyss.ferrumforge.ui.editor.EditorFileKey
import com.shamelessabyss.ferrumforge.ui.editor.EditorSessions
import com.shamelessabyss.ferrumforge.ui.editor.insertRustSnippet
import com.shamelessabyss.ferrumforge.ui.editor.indentRustSelection
import com.shamelessabyss.ferrumforge.ui.editor.rustCompletions
import com.shamelessabyss.ferrumforge.ui.editor.nextRustSearchMatch
import com.shamelessabyss.ferrumforge.ui.editor.selectedRustText
import com.shamelessabyss.ferrumforge.ui.theme.ForgeTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val STARTER_SOURCE = "fn main() {\n    println!(\"Forge your first idea.\");\n}\n"
private const val BELLATRIX_SELECTION_LIMIT = 2_000
private const val MAX_RENDERED_EDITOR_LINE_NUMBERS = 5_000
private suspend fun persistEditorSource(context: Context, projectFolder: String?, projectFile: String, source: String) {
    if (projectFolder == null) LocalProjectStore.saveDraft(context, source)
    else LocalProjectStore.saveProjectText(context, projectFolder, projectFile, source)
}

private val RUST_EDITOR_SHORTCUTS = listOf(
    RustEditorSnippet("Tab", "    "),
    RustEditorSnippet("Parens ()", "()", cursorOffset = 1),
    RustEditorSnippet("Braces { }", "{\n    \n}", cursorOffset = 6),
    RustEditorSnippet("Brackets []", "[]", cursorOffset = 1),
    RustEditorSnippet("Arrow =>", "=>"),
    RustEditorSnippet("Mutable &mut", "&mut "),
    RustEditorSnippet("println!", "println!()", cursorOffset = 9)
)

private enum class ForgeRoute(val label: String, val marker: String) {
    ACADEMY("Academy", "A"), FORGE("Forge", "F"), PROJECTS("Projects", "P"),
    TERMINAL("Terminal", "T"), LIBRARY("Library", "L"), BELLATRIX("Bellatrix", "B")
}

@Composable
internal fun FerrumForgeApp(context: Context, shellDrafts: ShellWorkspaceDrafts) {
    var darkTheme by rememberSaveable { mutableStateOf(true) }
    ForgeTheme(darkTheme = darkTheme) {
        ForgeMainContent(
            context = context,
            shellDrafts = shellDrafts,
            darkTheme = darkTheme,
            onToggleTheme = { darkTheme = !darkTheme }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ForgeMainContent(context: Context, shellDrafts: ShellWorkspaceDrafts, darkTheme: Boolean, onToggleTheme: () -> Unit) {
    var route by rememberSaveable { mutableStateOf(ForgeRoute.ACADEMY.name) }
    var lessonId by rememberSaveable { mutableStateOf<String?>(null) }
    var diagnosticJumpLine by rememberSaveable { mutableIntStateOf(0) }
    var editorText by rememberSaveable { mutableStateOf(STARTER_SOURCE) }
    var activeProjectFolder by rememberSaveable { mutableStateOf<String?>(null) }
    var activeProjectFile by rememberSaveable { mutableStateOf("main.rs") }
    var projectFileSwitching by remember { mutableStateOf(false) }
    var openingLessonCopy by remember { mutableStateOf(false) }
    var lessonCopyStatus by rememberSaveable { mutableStateOf("") }
    val academyEvidence by ProgressStore.academyEvidence(context).collectAsState(initial = null)
    val savedQuizVariants by ProgressStore.quizVariants(context).collectAsState(initial = null)
    val selectedRoute = ForgeRoute.valueOf(route)
    val scope = rememberCoroutineScope()
    var saveMessage by rememberSaveable { mutableStateOf("Loading saved draft…") }
    var draftLoaded by rememberSaveable { mutableStateOf(false) }
    var draftLoadAttempt by rememberSaveable { mutableIntStateOf(0) }
    val routeStateHolder = rememberSaveableStateHolder()
    val editorSessions = remember { EditorSessions() }
    // Transient: restored state may include edits never written by the old Activity.
    var untouchedHydratedDraft by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(context, draftLoadAttempt) {
        if (!draftLoaded) {
            if (activeProjectFolder == null && editorText == STARTER_SOURCE) {
                runCatching { LocalProjectStore.readDraft(context) }
                    .onSuccess {
                        untouchedHydratedDraft = it
                        editorText = it
                        draftLoaded = true
                        saveMessage = "Draft loaded locally"
                    }
                    .onFailure { saveMessage = "Could not load the saved draft. Existing data was not overwritten." }
            } else {
                draftLoaded = true
            }
        }
    }
    LaunchedEffect(editorText, activeProjectFolder, activeProjectFile, draftLoaded) {
        if (!draftLoaded) return@LaunchedEffect
        val targetFolder = activeProjectFolder
        val targetFile = activeProjectFile
        val sourceToSave = editorText
        if (targetFolder == null && sourceToSave == untouchedHydratedDraft) return@LaunchedEffect
        // Never skip based on the old hydration value again, even after undo or a failed write.
        untouchedHydratedDraft = null
        kotlinx.coroutines.delay(450)
        saveMessage = try {
            persistEditorSource(context, targetFolder, targetFile, sourceToSave)
            if (targetFolder == null) "Draft saved in app-private storage" else "$targetFile saved in app-private storage"
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            "Save failed — copy your code before leaving"
        }
    }

    fun openProjectTarget(folder: String?, file: String, source: String) {
        if (projectFileSwitching) {
            saveMessage = "A file is still opening; try again in a moment."
            return
        }
        if (!draftLoaded) {
            saveMessage = "Source is still loading; try again in a moment."
            return
        }
        if (folder != null && folder == activeProjectFolder && file == activeProjectFile) {
            route = ForgeRoute.FORGE.name
            return
        }
        val previousFolder = activeProjectFolder
        val previousPath = activeProjectFile
        val previousText = editorText
        projectFileSwitching = true
        scope.launch {
            try {
                val previousSave = runCatching {
                    persistEditorSource(context, previousFolder, previousPath, previousText)
                }
                if (previousSave.isFailure) {
                    saveMessage = "Could not save the current source; it remains open."
                    return@launch
                }
                saveMessage = "Previous source saved locally"
                activeProjectFolder = folder
                activeProjectFile = file
                editorText = source
                route = ForgeRoute.FORGE.name
            } finally {
                projectFileSwitching = false
            }
        }
    }
    fun openLessonCopy(lesson: RustLesson) {
        if (openingLessonCopy || projectFileSwitching || !draftLoaded) return
        openingLessonCopy = true
        lessonCopyStatus = ""
        scope.launch {
            try {
                LocalProjectStore.createLessonCopy(context, lesson).fold(
                    { copy ->
                        // Do not interrupt a learner who navigated elsewhere while the copy was written.
                        if (route == ForgeRoute.ACADEMY.name && lessonId == lesson.id) {
                            openProjectTarget(copy.absolutePath, "src/main.rs", lesson.example)
                        }
                    },
                    { lessonCopyStatus = "Could not create a lesson copy. Your existing source was left alone." }
                )
            } finally {
                openingLessonCopy = false
            }
        }
    }

    fun openStandaloneDraft() {
        if (projectFileSwitching || !draftLoaded || activeProjectFolder == null) return
        val fromFolder = activeProjectFolder
        val fromFile = activeProjectFile
        fun stillCurrent(): Boolean = route == ForgeRoute.FORGE.name && !projectFileSwitching &&
            activeProjectFolder == fromFolder && activeProjectFile == fromFile
        scope.launch {
            runCatching { LocalProjectStore.readDraft(context) }.fold(
                { source ->
                    if (stillCurrent()) openProjectTarget(null, "main.rs", source)
                },
                {
                    if (stillCurrent()) {
                        saveMessage = "Could not reopen the standalone draft. The project is still open."
                    }
                }
            )
        }
    }

    fun openProjectFile(path: String) {
        val folder = activeProjectFolder ?: return
        if (projectFileSwitching) return
        if (path == activeProjectFile) {
            route = ForgeRoute.FORGE.name
            return
        }
        if (!draftLoaded) {
            saveMessage = "Source is still loading; try again in a moment."
            return
        }
        val previousPath = activeProjectFile
        val previousText = editorText
        projectFileSwitching = true
        scope.launch {
            try {
                val saved = runCatching { persistEditorSource(context, folder, previousPath, previousText) }
                if (saved.isFailure) {
                    saveMessage = "Could not save $previousPath; it remains open."
                    return@launch
                }
                val loaded = runCatching {
                    withContext(Dispatchers.IO) { LocalProjectStore.readProjectText(context, folder, path) }
                }
                loaded.fold(
                    { source ->
                        activeProjectFile = path
                        editorText = source
                        saveMessage = "$path opened from app-private storage"
                        route = ForgeRoute.FORGE.name
                    },
                    { error -> saveMessage = error.message ?: "Could not open $path." }
                )
            } finally {
                projectFileSwitching = false
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val expanded = maxWidth >= 760.dp
        Scaffold(
            contentWindowInsets = WindowInsets.navigationBars,
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("FERRUM FORGE", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, letterSpacing = 1.4.sp)
                            Text("Learn. Write. Practice. Create.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    },
                    navigationIcon = {
                        Box(
                            Modifier.padding(start = 12.dp).size(38.dp).clip(RoundedCornerShape(12.dp))
                                .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary))),
                            contentAlignment = Alignment.Center
                        ) { Text("FF", color = Color(0xFF10141C), fontWeight = FontWeight.Black, fontSize = 13.sp) }
                    },
                    actions = {
                        TextButton(onClick = { route = ForgeRoute.TERMINAL.name }) { Text("Shell") }
                        if (!draftLoaded) {
                            TextButton(onClick = { draftLoadAttempt++ }) { Text("Retry draft") }
                        }
                        TextButton(onClick = onToggleTheme) { Text(if (darkTheme) "Light" else "Dark") }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                )
            },
            bottomBar = {
                if (!expanded) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        listOf(ForgeRoute.ACADEMY, ForgeRoute.FORGE, ForgeRoute.PROJECTS, ForgeRoute.LIBRARY, ForgeRoute.BELLATRIX).forEach { item ->
                            NavigationBarItem(
                                selected = selectedRoute == item,
                                onClick = { route = item.name },
                                icon = { RouteGlyph(item.marker, selectedRoute == item) },
                                label = { Text(item.label, maxLines = 1, fontSize = 10.sp) }
                            )
                        }
                    }
                }
            }
        ) { contentPadding ->
            Row(Modifier.fillMaxSize().padding(contentPadding).consumeWindowInsets(contentPadding)) {
                if (expanded) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        ForgeRoute.entries.forEach { item ->
                            NavigationRailItem(
                                selected = selectedRoute == item,
                                onClick = { route = item.name },
                                icon = { RouteGlyph(item.marker, selectedRoute == item) },
                                label = { Text(item.label) },
                                alwaysShowLabel = false
                            )
                        }
                    }
                }
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    routeStateHolder.SaveableStateProvider(selectedRoute.name) {
                    when (selectedRoute) {
                        ForgeRoute.ACADEMY -> AcademyPage(
                            evidence = academyEvidence,
                            savedQuizVariants = savedQuizVariants,
                            onQuizChecked = { lesson, chosen, variantId ->
                                scope.launch { ProgressStore.recordQuizCheck(context, lesson, chosen, variantId) }
                            },
                            selectedLesson = LessonCatalog.lessons.firstOrNull { it.id == lessonId },
                            onSelectLesson = { lessonId = it.id },
                            onBack = { lessonId = null },
                            onComplete = { id -> scope.launch { ProgressStore.markLessonComplete(context, id) } },
                            canOpenInForge = draftLoaded && !projectFileSwitching && !openingLessonCopy,
                            lessonCopyStatus = lessonCopyStatus,
                            onOpenInForge = ::openLessonCopy
                        )
                        ForgeRoute.FORGE -> ForgePage(
                            context = context,
                            editorText = editorText,
                            editorSessions = editorSessions,
                            projectFolder = activeProjectFolder,
                            projectFile = activeProjectFile,
                            isFileSwitching = projectFileSwitching,
                            pendingDiagnosticLine = diagnosticJumpLine,
                            onDiagnosticNavigationComplete = { diagnosticJumpLine = 0 },
                            saveMessage = saveMessage,
                            isDraftReady = draftLoaded,
                            lesson = LessonCatalog.lessons.firstOrNull { it.id == lessonId },
                            onEditorChange = { editorText = it },
                            onOpenProjectFile = ::openProjectFile,
                            onOpenStandaloneDraft = ::openStandaloneDraft
                        )
                        ForgeRoute.PROJECTS -> ProjectsPage(
                            context = context,
                            onOpenProject = { project, source ->
                                openProjectTarget(project.folder, "src/main.rs", source)
                            }
                        )
                        ForgeRoute.TERMINAL -> TerminalPage(
                            context,
                            shellDrafts,
                            activeProjectFolder,
                            activeProjectFile,
                            editorText,
                            onNavigateToLine = { line ->
                                diagnosticJumpLine = line
                                route = ForgeRoute.FORGE.name
                            }
                        )
                        ForgeRoute.LIBRARY -> LibraryPage(context)
                        ForgeRoute.BELLATRIX -> BellatrixPage()
                    }
                    }
                }
            }
        }
    }
}

@Composable
private fun RouteGlyph(mark: String, selected: Boolean) {
    Box(
        Modifier.size(26.dp).clip(RoundedCornerShape(8.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else Color.Transparent),
        contentAlignment = Alignment.Center
    ) {
        Text(mark, color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

@Composable
private fun AcademyPage(
    evidence: AcademyEvidence?,
    savedQuizVariants: Set<String>?,
    onQuizChecked: (RustLesson, Int, String) -> Unit,
    selectedLesson: RustLesson?,
    onSelectLesson: (RustLesson) -> Unit,
    onBack: () -> Unit,
    onComplete: (String) -> Unit,
    canOpenInForge: Boolean,
    lessonCopyStatus: String,
    onOpenInForge: (RustLesson) -> Unit
) {
    val lessonStateHolder = rememberSaveableStateHolder()
    val academyListState = rememberLazyListState()
    var query by rememberSaveable { mutableStateOf("") }
    var unfinishedOnly by rememberSaveable { mutableStateOf(false) }
    var reviewOnly by rememberSaveable { mutableStateOf(false) }
    var reasoningLabOpen by rememberSaveable { mutableStateOf(false) }
    if (reasoningLabOpen) {
        BackHandler { reasoningLabOpen = false }
        lessonStateHolder.SaveableStateProvider("rust-reasoning-lab") {
            GuidedLab(onClose = { reasoningLabOpen = false })
        }
        return
    }
    if (evidence == null) {
        Text("Loading saved Academy progress…")
        return
    }
    val progress = remember(evidence) {
        AcademyProgress(LessonCatalog.lessons, evidence.completed, evidence.due, evidence.checked)
    }
    val focus = LocalFocusManager.current
    if (selectedLesson != null) {
        if (savedQuizVariants == null) {
            Text("Loading saved practice…")
            return
        }
        lessonStateHolder.SaveableStateProvider(selectedLesson.id) {
            LessonDetail(
                selectedLesson, progress.isComplete(selectedLesson.id), progress.needsReview(selectedLesson.id),
                onBack, onComplete, canOpenInForge, lessonCopyStatus, onOpenInForge,
                hasConceptualCheck = progress.hasConceptualCheck(selectedLesson.id),
                initialVariant = preferredQuizVariant(selectedLesson.id, savedQuizVariants),
                onQuizChecked = onQuizChecked
            )
        }
        return
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 880.dp).fillMaxSize().testTag("academy-lesson-list"),
            state = academyListState,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                HeroCard(
                    eyebrow = "OFFLINE RUST ACADEMY",
                    title = "Start with one line.\nBuild from there.",
                    body = "Short, hands-on lessons. Clear explanations. Your progress stays on this device.",
                    accent = MaterialTheme.colorScheme.secondary
                )
            }
            item(key = "academy-progress") {
                ForgeCard {
                    Text("${progress.completedCount} of ${LessonCatalog.lessons.size} lessons complete",
                        style = MaterialTheme.typography.titleMedium)
                    LinearProgressIndicator(
                        progress = { progress.completedCount.toFloat() / LessonCatalog.lessons.size },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("About ${progress.remainingMinutes} minutes of lessons left",
                        style = MaterialTheme.typography.bodySmall)
                    Text("Lesson completion is a saved course marker; earlier completions stay as recorded.",
                        style = MaterialTheme.typography.bodySmall)
                    Text("Conceptual checks recorded: ${progress.checkedCount} lessons",
                        style = MaterialTheme.typography.bodyMedium)
                    Text("Concepts due for review: ${progress.reviewCount} lessons",
                        style = MaterialTheme.typography.bodyMedium)
                    Text("Coding tests: not tracked here. Run the exported Cargo tests to check your code against the exercise requirements.",
                        style = MaterialTheme.typography.bodySmall)
                    if (query.isBlank() && !reviewOnly) progress.nextLesson?.let { next ->
                        OutlinedButton(onClick = { onSelectLesson(next) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Continue: ${next.title}")
                        }
                    }
                }
            }
            item(key = "academy-reasoning-lab") {
                ForgeCard {
                    Text(
                        "RUST REASONING LAB",
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                    Text("Predict what Rust does, try a choice, and see why it works.",
                        style = MaterialTheme.typography.bodyMedium)
                    Text("Works offline. No compiler setup required.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(
                        onClick = { reasoningLabOpen = true },
                        modifier = Modifier.fillMaxWidth().testTag("academy-open-reasoning-lab")
                    ) { Text("Open Rust Reasoning Lab") }
                }
            }
            item(key = "academy-recall-lab") { RecallLabCard() }
            item(key = "academy-filter") {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it.take(120) },
                    label = { Text("Search lessons") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                    trailingIcon = if (query.isNotEmpty()) {
                        { TextButton(onClick = { query = "" }) { Text("Clear") } }
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = unfinishedOnly,
                        onClick = { unfinishedOnly = !unfinishedOnly },
                        label = { Text("Unfinished only") }
                    )
                    FilterChip(
                        selected = reviewOnly,
                        onClick = { reviewOnly = !reviewOnly },
                        label = { Text("Review (${progress.reviewCount})") },
                        modifier = Modifier.testTag("academy-review-filter")
                    )
                }
            }
            val chapters = progress.chapters(query, unfinishedOnly, reviewOnly)
            if (chapters.isEmpty()) item(key = "no-results") {
                Text(when {
                    reviewOnly && progress.reviewCount == 0 -> "No lessons to review. Checked misses will appear here."
                    reviewOnly -> "No review lessons match these filters."
                    query.isBlank() -> "No unfinished lessons."
                    else -> "No lessons match your search."
                })
            }
            chapters.forEach { (chapter, lessons) ->
                item(key = "chapter:$chapter") {
                    SectionTitle(chapter.substringAfter('·').trim(),
                        "${lessons.count { progress.isComplete(it.id) }} of ${lessons.size} shown complete")
                }
                items(lessons, key = { it.id }) { lesson ->
                    LessonRow(lesson, progress.isComplete(lesson.id), progress.needsReview(lesson.id), onClick = { onSelectLesson(lesson) })
                }
            }
            item {
                Text("${LessonCatalog.lessons.size} authored lessons across ten stages. Examples are instructional; optional compile/run uses your configured self-hosted compiler and requires confirmation for every source transfer.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 8.dp))
            }
        }
    }
}

@Composable
private fun LessonDetail(
    lesson: RustLesson,
    isComplete: Boolean,
    needsReview: Boolean,
    onBack: () -> Unit,
    onComplete: (String) -> Unit,
    canOpenInForge: Boolean,
    lessonCopyStatus: String,
    onOpenInForge: (RustLesson) -> Unit,
    hasConceptualCheck: Boolean,
    initialVariant: String,
    onQuizChecked: (RustLesson, Int, String) -> Unit
) {
    var variantId by rememberSaveable(lesson.id) { mutableStateOf(initialVariant) }
    val variant = quizVariant(lesson.id, variantId)
    val quiz = remember(lesson, variant) { variant?.forLesson(lesson) ?: lesson }
    var chosen by rememberSaveable(lesson.id) { mutableIntStateOf(-1) }
    var checked by rememberSaveable(lesson.id) { mutableStateOf(false) }
    var expectedRevealed by rememberSaveable(lesson.id) { mutableStateOf(false) }
    var hintRevealed by rememberSaveable(lesson.id) { mutableStateOf(false) }
    val practiceRequester = remember { BringIntoViewRequester() }
    val checkRequester = remember { BringIntoViewRequester() }
    val navigationScope = rememberCoroutineScope()
    var choiceOrder by rememberSaveable(lesson.id, lesson.quizQuestion) {
        mutableStateOf(quizChoiceOrder(quiz.quizOptions.size))
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TextButton(onClick = onBack) { Text("←  Back to lessons") }
        Text(lesson.chapter.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Text(lesson.title, modifier = Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("${lesson.durationMinutes} min  ·  ${lesson.concept}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Read → Predict → Practise → Check",
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { navigationScope.launch { practiceRequester.bringIntoView() } },
                    modifier = Modifier.weight(1f)) { Text("Go to exercise") }
                TextButton(onClick = { navigationScope.launch { checkRequester.bringIntoView() } },
                    modifier = Modifier.weight(1f)) { Text("Go to quick check") }
            }
        }
        ForgeCard {
            Text("THE IDEA", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Text(lesson.explanation, style = MaterialTheme.typography.bodyLarge)
        }
        ForgeCard {
            Text("RUST EXAMPLE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
            CodeBlock(lesson.example)
            Text("Predict what happens before revealing the behavior.",
                style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(
                onClick = { expectedRevealed = !expectedRevealed },
                modifier = Modifier.fillMaxWidth().testTag("lesson-reveal-expected")
            ) { Text(if (expectedRevealed) "Hide expected behavior" else "Reveal expected behavior") }
            if (expectedRevealed) {
                Text("Expected behavior", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(lesson.expectedBehavior, style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
            Text("The example is instructional and is not run automatically. Open it in Forge to use the optional self-hosted compile/run panel.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        when (lesson.id) {
            "ownership-intro" -> OwnershipObservatory()
            "map-filter" -> IteratorTrace()
            "vec" -> CodeReviewPractice()
            "option" -> OptionRepairCard()
            "question-mark" -> QuestionMarkDiagnostic()
            "integration-tests" -> BoundaryWorkshopCard()
        }
        ForgeCard {
            Text("YOUR TURN", modifier = Modifier.bringIntoViewRequester(practiceRequester).semantics { heading() },
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Text(lesson.exercise, style = MaterialTheme.typography.bodyLarge)
            TextButton(
                onClick = { hintRevealed = !hintRevealed },
                modifier = Modifier.testTag("lesson-reveal-hint")
            ) { Text(if (hintRevealed) "Hide hint" else "Reveal a hint") }
            if (hintRevealed) {
                Text(lesson.hint, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
            Text("Opens an editable copy in Projects without replacing your draft. Some examples are teaching fragments.")
            OutlinedButton(
                onClick = { onOpenInForge(lesson) },
                enabled = canOpenInForge,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Open example in Forge") }
            if (lessonCopyStatus.isNotBlank()) {
                Text(lessonCopyStatus, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
        }
        ForgeCard {
            Text("QUICK CHECK", modifier = Modifier.bringIntoViewRequester(checkRequester).semantics { heading() },
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
            if (hasConceptualCheck) {
                Text("Conceptual check recorded for this lesson.", style = MaterialTheme.typography.bodySmall)
            }
            Text(quiz.quizQuestion, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            variant?.let { CodeBlock(it.code) }
            Column(Modifier.selectableGroup()) {
                choiceOrder.forEach { index ->
                    val option = quiz.quizOptions[index]
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(if (chosen == index) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent)
                            .selectable(selected = chosen == index, enabled = !checked, role = Role.RadioButton) {
                                chosen = index
                                checked = false
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        androidx.compose.material3.RadioButton(selected = chosen == index, onClick = null)
                        Text(option, modifier = Modifier.padding(start = 10.dp), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            if (checked) {
                Text(
                    variant?.feedback?.getOrNull(chosen)?.let {
                        (if (chosen == quiz.correctOption) "Correct. " else "Not quite. ") + it
                    } ?: if (chosen == quiz.correctOption) "Correct. The explanation above is the key idea."
                    else "Not quite. Revisit the explanation and try again.",
                    color = if (chosen == quiz.correctOption) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
            }
            if (needsReview) {
                Text("This concept is due for review. A correct check schedules the next review.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
            }
            Button(
                onClick = {
                    onQuizChecked(quiz, chosen, variantId)
                    checked = true
                },
                enabled = chosen in quiz.quizOptions.indices && !checked,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Check answer") }
            if (checked) {
                TextButton(onClick = {
                    variantId = nextQuizVariant(lesson.id, variantId)
                    val nextSize = quizVariant(lesson.id, variantId)?.answers?.size ?: lesson.quizOptions.size
                    choiceOrder = quizChoiceOrder(nextSize)
                    chosen = -1
                    checked = false
                }) { Text("Start a new attempt") }
            }
        }
        Button(
            onClick = { onComplete(lesson.id) },
            enabled = lessonCanBeCompleted(isComplete, checked, chosen, quiz.correctOption),
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (isComplete) "Lesson complete" else "Complete lesson") }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun LessonRow(lesson: RustLesson, complete: Boolean, needsReview: Boolean, onClick: () -> Unit) {
    Card(onClick = onClick, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(38.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                Text(if (complete) "✓" else "${lesson.durationMinutes}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(lesson.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(lesson.concept, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Text(
                if (needsReview) "REVIEW" else if (complete) "DONE" else "OPEN",
                style = MaterialTheme.typography.labelSmall,
                color = if (complete && !needsReview) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ForgePage(
    context: Context,
    editorText: String,
    editorSessions: EditorSessions,
    projectFolder: String?,
    projectFile: String,
    isFileSwitching: Boolean,
    pendingDiagnosticLine: Int,
    onDiagnosticNavigationComplete: () -> Unit,
    saveMessage: String,
    isDraftReady: Boolean,
    lesson: RustLesson?,
    onEditorChange: (String) -> Unit,
    onOpenProjectFile: (String) -> Unit,
    onOpenStandaloneDraft: () -> Unit
) {
    val fileTabsSaver = remember {
        listSaver<List<String>, String>(save = { it }, restore = { it })
    }
    var openProjectFiles by rememberSaveable(projectFolder, stateSaver = fileTabsSaver) {
        mutableStateOf(listOf(projectFile))
    }
    var filesRefresh by remember(projectFolder) { mutableIntStateOf(0) }
    // The root already saves source for activity recreation; do not put a second
    // full text buffer in Android's saved-state transaction.
    var selectionStart by rememberSaveable(projectFolder, projectFile) { mutableIntStateOf(0) }
    var selectionEnd by rememberSaveable(projectFolder, projectFile) { mutableIntStateOf(0) }
    val fileKey = EditorFileKey(projectFolder, projectFile)
    val editorSession = remember(fileKey) {
        editorSessions.load(fileKey, editorText, TextRange(selectionStart, selectionEnd))
    }
    val editorValue = editorSession.value
    SideEffect { editorSessions.keep(fileKey, editorSession) }
    DisposableEffect(editorSession) {
        onDispose { editorSession.discardComposition() }
    }
    LaunchedEffect(editorValue.selection) {
        selectionStart = editorValue.selection.start
        selectionEnd = editorValue.selection.end
    }
    var editorFocusMode by rememberSaveable { mutableStateOf(false) }
    var searchVisible by rememberSaveable(projectFolder) { mutableStateOf(false) }
    var searchQuery by rememberSaveable(projectFolder) { mutableStateOf("") }
    var replacementText by rememberSaveable(projectFolder) { mutableStateOf("") }
    var editorFontSize by rememberSaveable(projectFolder) { mutableIntStateOf(14) }
    var shortcutSaveStatus by rememberSaveable(projectFolder) { mutableStateOf("") }
    var editorLimitError by remember(projectFolder, projectFile) { mutableStateOf(false) }
    var selectionExplanationSource by rememberSaveable(projectFolder) { mutableStateOf<String?>(null) }
    var selectionExplanationText by rememberSaveable(projectFolder) { mutableStateOf<String?>(null) }
    val searchFocusRequester = remember(projectFolder) { FocusRequester() }
    val editorFocusRequester = remember(projectFolder, projectFile) { FocusRequester() }
    val editorScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val selectedSource = selectedRustText(editorValue, maxLength = BELLATRIX_SELECTION_LIMIT)?.takeIf { it.isNotBlank() }
    val selectionLength = (editorValue.selection.max - editorValue.selection.min).coerceAtLeast(0)
    val searchMatches = remember(editorValue.text, searchQuery) { findRustSearchMatches(editorValue.text, searchQuery) }
    val activeSearchIndex = searchMatches.indexOfFirst {
        it.start == editorValue.selection.start && it.end == editorValue.selection.end
    }
    val editorSource = editorValue.text
    val editorLineCount = remember(editorSource) { rustLineCount(editorSource) }
    val renderedLineCount = editorLineCount.coerceIn(15, MAX_RENDERED_EDITOR_LINE_NUMBERS)
    val gutterText = remember(renderedLineCount) { (1..renderedLineCount).joinToString("\n") }
    var lineJumpOpen by rememberSaveable(projectFolder, projectFile) { mutableStateOf(false) }
    var lineJumpText by rememberSaveable(projectFolder, projectFile) { mutableStateOf("") }
    var pendingManualLine by remember(fileKey) { mutableIntStateOf(0) }
    var editorRevealRequest by remember { mutableIntStateOf(0) }
    val colorScheme = MaterialTheme.colorScheme
    val syntaxTransformation = remember(colorScheme) {
        RustSyntaxVisualTransformation(
            RustSyntaxPalette(
                keyword = colorScheme.primary,
                type = colorScheme.tertiary,
                number = colorScheme.secondary,
                string = colorScheme.secondary,
                comment = colorScheme.onSurfaceVariant,
                macro = colorScheme.primary
            )
        )
    }
    LaunchedEffect(editorText) {
        editorSession.syncSource(editorText)
    }
    LaunchedEffect(searchVisible) {
        if (searchVisible) searchFocusRequester.requestFocus()
    }
    fun applyEditorValue(updated: TextFieldValue) {
        if (isFileSwitching || !isDraftReady) return
        if (updated.text != editorSession.value.text && !sourceFitsEditor(updated.text)) {
            editorLimitError = true
            return
        }
        val changed = updated.text != editorSession.value.text
        if (changed) editorLimitError = false
        editorSession.edit(updated)
        if (changed) onEditorChange(updated.text)
    }
    fun undoEditorChange() {
        if (isFileSwitching || !isDraftReady) return
        val previous = editorSession.undo() ?: return
        editorLimitError = false
        onEditorChange(previous.text)
    }
    fun redoEditorChange() {
        if (isFileSwitching || !isDraftReady) return
        val next = editorSession.redo() ?: return
        editorLimitError = false
        onEditorChange(next.text)
    }
    fun replaceCurrentMatch() {
        if (searchQuery.isEmpty()) return
        val match = searchMatches.firstOrNull {
            it.start == editorValue.selection.min && it.end == editorValue.selection.max
        } ?: nextRustSearchMatch(searchMatches, editorValue.selection.min, editorValue.selection.max, true)
            ?: return
        val updatedText = editorValue.text.replaceRange(match.start, match.end, replacementText)
        val cursor = match.start + replacementText.length
        applyEditorValue(TextFieldValue(updatedText, TextRange(cursor)))
    }
    fun replaceAllMatches() {
        if (searchQuery.isEmpty()) return
        if (!replacementFitsEditor(editorValue.text.length, searchMatches.size, searchQuery.length, replacementText.length)) {
            editorLimitError = true
            return
        }
        val updatedText = editorValue.text.replace(searchQuery, replacementText, ignoreCase = true)
        if (updatedText != editorValue.text) applyEditorValue(TextFieldValue(updatedText))
    }
    fun selectSearchMatch(forward: Boolean) {
        val match = nextRustSearchMatch(
            searchMatches,
            editorValue.selection.min,
            editorValue.selection.max,
            forward
        ) ?: return
        editorSession.edit(editorValue.copy(selection = TextRange(match.start, match.end), composition = null))
    }
    fun navigateToDiagnosticLine(lineNumber: Int) {
        if (isFileSwitching || !isDraftReady) return
        val current = editorSession.value
        val offset = sourceLineStart(current.text, lineNumber) ?: return
        editorSession.edit(current.copy(selection = TextRange(offset), composition = null))
        editorFocusRequester.requestFocus()
    }
    fun openLineJump() {
        lineJumpText = ""
        lineJumpOpen = true
    }
    if (lineJumpOpen) {
        val targetLine = lineJumpText.toIntOrNull()?.takeIf { it in 1..editorLineCount }
        fun acceptLine() {
            if (targetLine != null && !isFileSwitching && isDraftReady) {
                lineJumpOpen = false
                pendingManualLine = targetLine
            }
        }
        AlertDialog(
            onDismissRequest = { lineJumpOpen = false },
            title = { Text("Go to source line") },
            text = {
                OutlinedTextField(
                    value = lineJumpText,
                    onValueChange = { value -> lineJumpText = value.filter { it in '0'..'9' }.take(6) },
                    modifier = Modifier.fillMaxWidth().testTag("rust-line-jump-input"),
                    label = { Text("Line from 1 to $editorLineCount") },
                    supportingText = { Text("Wrapped screen rows count as one source line.") },
                    singleLine = true,
                    isError = lineJumpText.isNotEmpty() && targetLine == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { acceptLine() })
                )
            },
            confirmButton = {
                TextButton(onClick = { acceptLine() }, enabled = targetLine != null && !isFileSwitching && isDraftReady) {
                    Text("Jump")
                }
            },
            dismissButton = { TextButton(onClick = { lineJumpOpen = false }) { Text("Cancel") } }
        )
    }
    LaunchedEffect(pendingDiagnosticLine, projectFolder, projectFile) {
        if (pendingDiagnosticLine > 0) {
            pendingManualLine = pendingDiagnosticLine
            editorRevealRequest += 1
            onDiagnosticNavigationComplete()
        }
    }
    var projectFiles by remember(projectFolder) { mutableStateOf(ProjectFileListing(emptyList(), false)) }
    LaunchedEffect(projectFolder, filesRefresh) {
        projectFiles = if (projectFolder == null) ProjectFileListing(listOf("main.rs"), false)
        else runCatching { LocalProjectStore.listProjectFiles(context, projectFolder) }
            .getOrDefault(ProjectFileListing(emptyList(), false))
    }
    LaunchedEffect(projectFile) {
        if (projectFile !in openProjectFiles) openProjectFiles = (openProjectFiles + projectFile).takeLast(12)
    }
    fun requestOpenFile(path: String) {
        if (isFileSwitching) return
        if (path == projectFile) return
        // Finish the old input session before opening a different file.
        focusManager.clearFocus()
        if (path !in openProjectFiles) openProjectFiles = (openProjectFiles + path).takeLast(12)
        onOpenProjectFile(path)
    }
    fun requestCloseTab(path: String) {
        if (isFileSwitching || openProjectFiles.size <= 1) return
        val remaining = openProjectFiles.filterNot { it == path }
        openProjectFiles = remaining.ifEmpty { listOf(if (projectFolder == null) "main.rs" else "src/main.rs") }
        if (path == projectFile) requestOpenFile(openProjectFiles.last())
    }
    fun requestCreateFile(path: String) {
        if (isFileSwitching) return
        val folder = projectFolder ?: return
        editorScope.launch {
            runCatching {
                withContext(Dispatchers.IO) { LocalProjectStore.createProjectFile(context, folder, path) }
            }.fold(
                {
                    filesRefresh++
                    requestOpenFile(path)
                    shortcutSaveStatus = "$path created in app-private storage."
                },
                { error -> shortcutSaveStatus = error.message ?: "Could not create $path." }
            )
        }
    }
    var completionVisible by remember(projectFolder, projectFile) { mutableStateOf(false) }
    val completions = remember(editorValue, completionVisible) {
        if (completionVisible) rustCompletions(editorValue) else emptyList()
    }
    val editorContent: @Composable () -> Unit = {
        // The editor can be unmounted behind a full-height auxiliary pane.
        // Request focus only here, after the text field is back in composition.
        LaunchedEffect(pendingManualLine, isDraftReady, isFileSwitching) {
            if (pendingManualLine > 0 && isDraftReady && !isFileSwitching) {
                navigateToDiagnosticLine(pendingManualLine)
                pendingManualLine = 0
            }
        }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(if (editorFocusMode) 10.dp else 20.dp),
            verticalArrangement = Arrangement.spacedBy(if (editorFocusMode) 6.dp else 14.dp)
        ) {
        TextButton(
            onClick = { editorFocusMode = !editorFocusMode },
            modifier = Modifier.fillMaxWidth().semantics {
                stateDescription = if (editorFocusMode) "Focus mode on" else "Focus mode off"
            }
        ) {
            Text(if (editorFocusMode) "Exit editor focus" else "Focus editor")
        }
        if (!editorFocusMode) {
            HeroCard("THE FORGE", "A quiet place to shape code.", "This starter editor saves your Rust draft on-device.", MaterialTheme.colorScheme.primary)
        }
        ProjectFileTabs(
            projectFolder = projectFolder,
            availableFiles = projectFiles.paths,
            openFiles = openProjectFiles,
            activeFile = projectFile,
            onOpenFile = ::requestOpenFile,
            onCloseTab = ::requestCloseTab,
            onCreateFile = ::requestCreateFile,
            isBusy = isFileSwitching
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(projectFile.substringAfterLast('/'), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (projectFolder != null) {
                    Text(projectFile, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                }
                Text(saveMessage, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("Rust", color = MaterialTheme.colorScheme.secondary, fontFamily = FontFamily.Monospace)
        }
        if (projectFolder != null) {
            TextButton(onClick = onOpenStandaloneDraft, enabled = isDraftReady && !isFileSwitching) {
                Text("Open standalone draft")
            }
        }
        // Keep controls out of the document header so filename, save status and
        // the font-size indicator do not squeeze each other on a cover display.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { searchVisible = !searchVisible }, modifier = Modifier.weight(1f)) {
                Text(if (searchVisible) "Close search" else "Find / replace", maxLines = 2)
            }
            TextButton(onClick = { editorFontSize = (editorFontSize - 1).coerceAtLeast(11) }, enabled = editorFontSize > 11) { Text("A−") }
            TextButton(onClick = { editorFontSize = (editorFontSize + 1).coerceAtMost(24) }, enabled = editorFontSize < 24) { Text("A+") }
            Text("${editorFontSize}sp", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(12.dp)) {
                Text(if (projectFolder == null) "Single-file draft · autosave · app-private storage" else "Project file · autosave · app-private storage", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (searchVisible) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth().focusRequester(searchFocusRequester),
                        singleLine = true,
                        label = { Text("Find in source") }
                    )
                    OutlinedTextField(
                        value = replacementText,
                        onValueChange = { replacementText = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Replace with") }
                    )
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        val matchStatus = when {
                            searchQuery.isEmpty() -> "Enter text to search"
                            searchMatches.isEmpty() -> "No matches"
                            activeSearchIndex >= 0 -> "${activeSearchIndex + 1} of ${searchMatches.size} matches"
                            else -> "${searchMatches.size} matches"
                        }
                        Text(matchStatus, modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = { selectSearchMatch(forward = false) }, enabled = searchMatches.isNotEmpty()) { Text("Previous") }
                        TextButton(onClick = { selectSearchMatch(forward = true) }, enabled = searchMatches.isNotEmpty()) { Text("Next") }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { replaceCurrentMatch() }, enabled = searchMatches.isNotEmpty() && !isFileSwitching) { Text("Replace") }
                        TextButton(onClick = { replaceAllMatches() }, enabled = searchMatches.isNotEmpty() && !isFileSwitching) { Text("Replace all") }
                    }
                }
                // Keep the choices by the editor header, not beneath the tall text field.
                // The first choice starts at the left edge even on a narrow cover display.
                TextButton(
                    onClick = { completionVisible = !completionVisible },
                    enabled = isDraftReady && !isFileSwitching
                ) { Text(if (completionVisible) "Hide completions" else "Suggest completions") }
                if (completionVisible) {
                    if (completions.isEmpty()) {
                        Text(
                            "Type the start of a Rust keyword or common name. Suggestions aren't type-checked.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            completions.forEach { completion ->
                                TextButton(
                                    onClick = {
                                        val before = editorSession.value
                                        val after = completion.apply(before)
                                        if (after.text != before.text) {
                                            applyEditorValue(after)
                                            completionVisible = false
                                            editorFocusRequester.requestFocus()
                                        }
                                    },
                                    enabled = isDraftReady && !isFileSwitching,
                                    modifier = Modifier.testTag("rust-completion-${completion.term}")
                                ) { Text(completion.term, fontFamily = FontFamily.Monospace) }
                            }
                        }
                    }
                }
                if (editorLimitError) {
                    Text("Edit not applied: source must fit within 256 KiB.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                }
                TextButton(
                    onClick = { openLineJump() },
                    enabled = isDraftReady && !isFileSwitching,
                    modifier = Modifier.testTag("rust-line-jump")
                ) { Text("Go to line") }
                Text("$editorLineCount lines · ${editorSource.length} characters", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    // One text layout instead of thousands of composables on a long source file.
                    Text(
                        gutterText,
                        modifier = Modifier.padding(top = 8.dp, end = 8.dp)
                            .clearAndSetSemantics { contentDescription = "Rust editor line numbers" },
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = (editorFontSize - 2).sp,
                        lineHeight = (editorFontSize + 7).sp,
                        textAlign = TextAlign.End,
                        softWrap = false
                    )
                    key(projectFolder, projectFile) {
                        OutlinedTextField(
                            value = editorValue,
                            onValueChange = { incoming -> if (!isFileSwitching) applyEditorValue(applyRustEditorInput(editorValue, incoming)) },
                            modifier = Modifier.weight(1f).focusRequester(editorFocusRequester).onPreviewKeyEvent { event ->
                                if (event.type != KeyEventType.KeyDown || isFileSwitching || !isDraftReady) return@onPreviewKeyEvent false
                                if (event.key == Key.Tab && !event.isCtrlPressed && !event.isAltPressed &&
                                    !event.isMetaPressed && editorValue.composition == null) {
                                    applyEditorValue(indentRustSelection(editorValue, outdent = event.isShiftPressed))
                                    return@onPreviewKeyEvent true
                                }
                                if (event.key == Key.Escape && !event.isCtrlPressed) {
                                    when {
                                        completionVisible -> completionVisible = false
                                        editorFocusMode -> editorFocusMode = false
                                        else -> focusManager.clearFocus()
                                    }
                                    return@onPreviewKeyEvent true
                                }
                                if (!event.isCtrlPressed) return@onPreviewKeyEvent false
                                when {
                                    event.key == Key.Spacebar -> { completionVisible = !completionVisible; true }
                                    event.key == Key.F -> { searchVisible = true; true }
                                    event.key == Key.G -> { openLineJump(); true }
                                    event.key == Key.S -> {
                                        editorScope.launch {
                                            shortcutSaveStatus = runCatching { persistEditorSource(context, projectFolder, projectFile, editorValue.text) }
                                                .fold({ "Saved immediately to app-private storage." }, { "Save failed; copy your code before leaving." })
                                        }
                                        true
                                    }
                                    event.key == Key.Z && event.isShiftPressed -> { redoEditorChange(); true }
                                    event.key == Key.Z -> { undoEditorChange(); true }
                                    event.key == Key.Y -> { redoEditorChange(); true }
                                    else -> false
                                }
                            },
                            minLines = 15,
                            textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = editorFontSize.sp, lineHeight = (editorFontSize + 7).sp, color = MaterialTheme.colorScheme.onSurface),
                            visualTransformation = syntaxTransformation,
                            readOnly = !isDraftReady || isFileSwitching,
                            label = { Text(if (isDraftReady) "Write Rust source" else "Loading saved source") }
                        )
                    }
                }
                if (editorLineCount > MAX_RENDERED_EDITOR_LINE_NUMBERS) {
                    Text("Line-number gutter is capped at $MAX_RENDERED_EDITOR_LINE_NUMBERS lines for responsiveness.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { undoEditorChange() }, enabled = editorSession.canUndo && isDraftReady && !isFileSwitching) { Text("Undo") }
                    TextButton(onClick = { redoEditorChange() }, enabled = editorSession.canRedo && isDraftReady && !isFileSwitching) { Text("Redo") }
                    if (!editorFocusMode) {
                        Text("Tab indent · Shift+Tab outdent · Esc leave editor · Ctrl+Space suggestions", modifier = Modifier.weight(1f).padding(top = 10.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (shortcutSaveStatus.isNotEmpty()) {
                    Text(shortcutSaveStatus, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                }
                if (selectedSource != null) {
                    OutlinedButton(
                        onClick = {
                            selectionExplanationSource = selectedSource
                            selectionExplanationText = RustCoach.explainSelection(selectedSource)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Ask Bellatrix about selection")
                    }
                    selectionExplanationText?.takeIf { selectionExplanationSource == selectedSource }?.let { explanation ->
                        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("BELLATRIX · OFFLINE HINT", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                            Text(selectedSource, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, maxLines = 4, overflow = TextOverflow.Ellipsis)
                            Text(explanation, style = MaterialTheme.typography.bodyMedium)
                            Text("Curated guidance only—not compiler analysis. Your selection stays on this device and is not edited.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else if (selectionLength > BELLATRIX_SELECTION_LIMIT) {
                    Text("Select no more than 2,000 characters for an offline Bellatrix hint.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("Colors are lexical hints only. Real rustc diagnostics appear in the self-hosted compile panel after you approve a run.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (!editorFocusMode) {
            ForgeCard {
                Text("Compilation boundary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Rust compilation is optional and self-hosted. Open the terminal panel to configure your own HTTPS compiler and compile/run a single dependency-free file. Nothing is sent until you approve each run.", style = MaterialTheme.typography.bodyMedium)
                Text("The returned WASI program runs locally in the bounded WAMR runtime. Only the selected file is compiled; Cargo dependencies and module-aware multi-file builds are not supported.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
            }
        }
    }
    }
    AdaptiveWorkspace(
        editor = editorContent,
        modifier = Modifier.fillMaxSize(),
        compactBottomNavigation = false,
        editorRevealRequest = editorRevealRequest,
        projectTree = {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    projectFolder?.substringAfterLast('/') ?: "Local draft",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "APP-PRIVATE FILES",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                projectFiles.paths.filter(::isEditorTextFile).forEach { path ->
                    TextButton(onClick = { requestOpenFile(path) }, enabled = !isFileSwitching) {
                        Text(
                            text = if (path == projectFile) "●  $path" else "  $path",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = if (path == projectFile) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                if (projectFiles.truncated) {
                    Text("Showing the first 300 paths; this project tree is truncated.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (projectFolder == null) {
                    Text("Open a Cargo project to browse its files.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        terminal = {
            SelfHostedCompilerPanel(
                context = context,
                source = editorValue.text,
                activeFile = projectFile,
                onNavigateToLine = { line ->
                    pendingManualLine = line
                    editorRevealRequest += 1
                }
            )
        },
        bellatrix = {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("OFFLINE GUIDE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                if (selectedSource == null) {
                    Text("Select a short piece of Rust, then choose Ask Bellatrix. Your selection stays on this device.", style = MaterialTheme.typography.bodySmall)
                } else {
                    Text(selectedSource, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, maxLines = 5, overflow = TextOverflow.Ellipsis)
                    Text(
                        selectionExplanationText?.takeIf { selectionExplanationSource == selectedSource }
                            ?: "Choose Ask Bellatrix in the editor for a curated local explanation.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Text("Curated guidance only—not compiler or LSP diagnostics.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        lessonInstructions = {
            if (lesson == null) {
                Text("Open a lesson from Academy to see its instructions beside the editor.", style = MaterialTheme.typography.bodyMedium)
            } else {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(lesson.chapter.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                    Text(lesson.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(lesson.concept, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(lesson.explanation, style = MaterialTheme.typography.bodyMedium)
                    Text("YOUR TURN", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Text(lesson.exercise, style = MaterialTheme.typography.bodyMedium)
                    Text("Hint: ${lesson.hint}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        lessonCoding = editorContent,
        shortcutToolbar = {
                RUST_EDITOR_SHORTCUTS.forEach { snippet ->
                    OutlinedButton(onClick = {
                        val updated = if (snippet.label == "Tab") indentRustSelection(editorValue, outdent = false)
                            else insertRustSnippet(editorValue, snippet)
                        applyEditorValue(updated)
                    }, enabled = !isFileSwitching) {
                    Text(snippet.label, fontFamily = FontFamily.Monospace, maxLines = 1)
                }
            }
        }
    )
}

@Composable
private fun ProjectsPage(context: Context, onOpenProject: (LocalProject, String) -> Unit) {
    val scope = rememberCoroutineScope()
    var projects by remember { mutableStateOf<List<LocalProject>>(emptyList()) }
    val completedChallenges by ChallengeProgressStore.completedIds(context).collectAsState(initial = emptySet())
    var creatingStarter by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    var showCreate by remember { mutableStateOf(false) }
    var projectName by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Projects stay in this app until you export them.") }
    var pendingExportProject by remember { mutableStateOf<LocalProject?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        val project = pendingExportProject
        pendingExportProject = null
        if (uri == null || project == null) {
            status = "Export canceled."
        } else {
            scope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        val output = context.contentResolver.openOutputStream(uri)
                            ?: error("Could not open the selected destination.")
                        output.use { LocalProjectStore.exportProject(context, project.folder, it).getOrThrow() }
                    }
                }
                result.fold(
                    { status = "Exported ${it.fileCount} files (${it.uncompressedBytes} bytes)." },
                    { status = it.message ?: "Project export failed." }
                )
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) {
            status = "Import canceled."
        } else {
            scope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        val displayName = documentDisplayName(context, uri) ?: "imported-project.zip"
                        val input = context.contentResolver.openInputStream(uri)
                            ?: error("Could not open the selected archive.")
                        input.use { LocalProjectStore.importProject(context, it, displayName).getOrThrow() }
                    }
                }
                result.fold(
                    {
                        status = "Imported ${it.name} into app-private storage; files were not executed."
                        refresh++
                    },
                    { status = it.message ?: "Project import failed." }
                )
            }
        }
    }
    LaunchedEffect(refresh) {
        runCatching { LocalProjectStore.listProjects(context) }
            .onSuccess { projects = it }
            .onFailure { status = it.message ?: "Could not load projects." }
    }
    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("New Cargo project") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Creates Cargo.toml, src/main.rs, and README.md locally.")
                    OutlinedTextField(value = projectName, onValueChange = { projectName = it }, label = { Text("Project name") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        val result = LocalProjectStore.createProject(context, projectName)
                        status = result.fold({ "Created ${it.name} in app-private storage." }, { it.message ?: "Project creation failed." })
                        projectName = ""
                        showCreate = false
                        refresh++
                    }
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }
    LazyColumn(Modifier.fillMaxSize().testTag("projects-list"), contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { HeroCard("PROJECT WORKSHOP", "Real project files.\nKept on your device.", "Create a conventional Cargo layout that you can later export or open in a desktop Rust toolchain.", MaterialTheme.colorScheme.secondary) }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { showCreate = true }, modifier = Modifier.weight(1f)) { Text("+  New project") }
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")) },
                    modifier = Modifier.weight(1f)
                ) { Text("Import ZIP") }
            }
        }
        item { Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (projects.isEmpty()) {
            item { ForgeCard { Text("No projects yet", style = MaterialTheme.typography.titleMedium); Text("Create a project to add Cargo.toml and src/main.rs.", style = MaterialTheme.typography.bodyMedium) } }
        }
        items(projects, key = { "project:${it.folder}" }) { project ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(project.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Cargo.toml  ·  src/main.rs  ·  README.md", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(
                        onClick = {
                            scope.launch {
                                val result = LocalProjectStore.setFavorite(context, project.folder, !project.isFavorite)
                                result.fold(
                                    { status = if (project.isFavorite) "Removed ${project.name} from favorites." else "Added ${project.name} to favorites."; refresh++ },
                                    { status = it.message ?: "Could not update project favorite." }
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (project.isFavorite) "Remove from favorites" else "Add to favorites") }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                runCatching { LocalProjectStore.readMain(context, project) }
                                    .onSuccess { source -> onOpenProject(project, source) }
                                    .onFailure { error ->
                                        status = error.message ?: "Could not read ${project.name}/src/main.rs."
                                    }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Open src/main.rs in Forge") }
                    OutlinedButton(
                        onClick = {
                            pendingExportProject = project
                            exportLauncher.launch("${project.name}.zip")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Export project ZIP") }
                }
            }
        }
        item {
            SectionTitle(
                "${ProjectChallengeCatalog.challenges.size} project challenges",
                "${completedChallenges.size} marked complete · self-reported · no code execution"
            )
        }
        item(key = "practice:checked-shape") { CheckedShapePracticeCard() }
        item(key = "practice:memory-budget") { MemoryBudgetPracticeCard() }
        items(ProjectChallengeCatalog.challenges, key = { "challenge:${it.id}" }) { challenge ->
            ProjectChallengeCard(
                challenge = challenge,
                isCompleted = challenge.id in completedChallenges,
                creatingStarter = creatingStarter,
                onCreateStarter = if (AcademyStarter.hasStarter(challenge.id)) {
                    {
                        creatingStarter = true
                        scope.launch {
                            try {
                                val project = AcademyStarter.createCopy(context, challenge.id)
                                val source = LocalProjectStore.readMain(context, project)
                                status = "Created ${project.name}. Existing files were not replaced."
                                refresh++
                                onOpenProject(project, source)
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                status = "Could not open the starter. Check your Projects list before trying again."
                                refresh++
                            } finally {
                                creatingStarter = false
                            }
                        }
                    }
                } else null,
                onToggleCompleted = {
                    scope.launch {
                        runCatching {
                            ChallengeProgressStore.setCompleted(
                                context,
                                challenge.id,
                                challenge.id !in completedChallenges
                            )
                        }.onFailure { status = it.message ?: "Could not update challenge progress." }
                    }
                }
            )
        }
    }
}

private fun documentDisplayName(context: Context, uri: Uri): String? = runCatching {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    } ?: uri.lastPathSegment?.substringAfterLast('/')
}.getOrNull()

@Composable
private fun ProjectChallengeCard(
    challenge: ProjectChallenge,
    isCompleted: Boolean,
    creatingStarter: Boolean,
    onCreateStarter: (() -> Unit)?,
    onToggleCompleted: () -> Unit
) {
    var expanded by rememberSaveable(challenge.id) { mutableStateOf(false) }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(challenge.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${challenge.difficulty} · about ${challenge.estimatedMinutes} minutes", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = { expanded = !expanded }) {
                    Text(if (expanded) "Hide brief" else "Details")
                }
            }
            Text(challenge.brief, style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onToggleCompleted) {
                Text(if (isCompleted) "Clear completion mark" else "Mark as complete")
            }
            if (challenge.id == "log-inspector") LogInspectorPath()
            if (onCreateStarter != null) {
                OutlinedButton(onClick = onCreateStarter, enabled = !creatingStarter, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        if (creatingStarter) "Creating copy…"
                        else if (challenge.id == AcademyStarter.CHALLENGE_ID) "Create Stockroom starter"
                        else "Create ${challenge.title} starter"
                    )
                }
                Text("Makes an editable multi-file copy. Export to run the full Cargo project.",
                    style = MaterialTheme.typography.bodySmall)
            }
            if (expanded) {
                Text("Build requirements", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                challenge.requirements.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                Text("Completion checks", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                challenge.acceptanceChecks.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                Text("Concepts: ${challenge.concepts.joinToString(" · ")}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
            }
        }
    }
}

@Composable
private fun TerminalPage(
    context: Context,
    shellDrafts: ShellWorkspaceDrafts,
    projectFolder: String?,
    activeProjectFile: String,
    editorText: String,
    onNavigateToLine: (Int) -> Unit
) {
    val stringListSaver = remember {
        listSaver<List<String>, String>(save = { it }, restore = { it })
    }
    var workingDirectory by rememberSaveable(projectFolder) { mutableStateOf("") }
    var commandInput by remember(shellDrafts, projectFolder) { mutableStateOf(shellDrafts.input(projectFolder)) }
    var commandHistory by rememberSaveable(projectFolder, stateSaver = stringListSaver) { mutableStateOf(emptyList()) }
    var historyIndex by rememberSaveable(projectFolder) { mutableIntStateOf(0) }
    var recentCommandsOpen by remember(projectFolder) { mutableStateOf(false) }

    fun updateInput(value: String) {
        commandInput = shellDrafts.setInput(projectFolder, value)
    }

    fun recallCommand(index: Int) {
        val command = commandHistory.getOrNull(index) ?: return
        if (historyIndex == commandHistory.size) {
            shellDrafts.setBeforeHistory(projectFolder, commandInput)
        }
        historyIndex = index
        updateInput(command)
    }

    fun returnToDraft() {
        historyIndex = commandHistory.size
        updateInput(shellDrafts.beforeHistory(projectFolder))
    }

    // Keep only small, static help/status responses across activity recreation.
    // Full terminal output may contain app-private source and stays in memory.
    var savedHelp by rememberSaveable(projectFolder, stateSaver = stringListSaver) {
        mutableStateOf(emptyList())
    }
    var output by remember(projectFolder) {
        mutableStateOf(savedHelp.ifEmpty { listOf("Workspace ready. Try ls to see what is here.") })
    }
    var transcriptRevision by remember(projectFolder) { mutableIntStateOf(0) }
    var commandBusy by remember { mutableStateOf(false) }
    var activeCommandJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    val outputScroll = androidx.compose.foundation.lazy.rememberLazyListState()

    LaunchedEffect(transcriptRevision) {
        if (output.isNotEmpty()) {
            outputScroll.scrollToItem(output.indexOfLast { it.startsWith("$ ") }.coerceAtLeast(0))
        }
    }

    fun finishShellCommand(command: String, response: String) {
        output = appendShellOutput(output, command, response)
        if (command.equals("help", ignoreCase = true)) {
            savedHelp = appendShellOutput(emptyList(), "help", response)
        }
        transcriptRevision += 1
        commandBusy = false
    }

    fun submitCommand(input: String = commandInput) {
        val sourceLine = input.trim()
        if (sourceLine.isEmpty() || commandBusy) return
        val tokens = parseShellCommand(sourceLine)
        if (tokens.isNullOrEmpty()) {
            finishShellCommand(sourceLine, "! Use one line and close any quoted path before running.")
            return
        }
        updateInput("")
        shellDrafts.setBeforeHistory(projectFolder, "")
        if (commandHistory.lastOrNull() != sourceLine) commandHistory = (commandHistory + sourceLine).takeLast(50)
        historyIndex = commandHistory.size
        val name = tokens.firstOrNull()?.lowercase().orEmpty()
        if (name == "clear" && tokens.size == 1) {
            output = emptyList()
            savedHelp = emptyList()
            transcriptRevision += 1
            return
        }

        commandBusy = true
        activeCommandJob = scope.launch {
            val result = try {
                when (name) {
                    "help" -> if (tokens.size == 1) {
                        """Supported: help, clear, pwd, ls, cd, cat, history, status
Explore: ls [path], cd [directory], pwd
Read: cat <file> (quote paths with spaces)
Session: history, status, clear, help
This is a local project browser, not an OS shell. Compile & run above is separate and asks permission before sending one source file."""
                    } else "Usage: help"
                    "pwd" -> if (tokens.size == 1) "/workspace${if (workingDirectory.isEmpty()) "" else "/$workingDirectory"}" else "Usage: pwd"
                    "status" -> if (tokens.size == 1) {
                        "Local workspace shell ready. Rust compile/run is available only through the optional self-hosted panel after explicit per-run confirmation. Cargo and external dependencies are unsupported."
                    } else "Usage: status"
                    "history" -> if (tokens.size == 1) commandHistory.mapIndexed { index, command -> "${index + 1}  $command" }.joinToString("\n").ifEmpty { "Command history is empty." } else "Usage: history"
                    "ls" -> if (tokens.size <= 2) {
                        val target = if (tokens.size == 1) workingDirectory else resolveShellPath(workingDirectory, tokens[1])
                            ?: return@launch finishShellCommand(sourceLine, "! Path would leave the workspace.")
                        val paths = projectFolder?.let { LocalProjectStore.listProjectFiles(context, it) }
                        if (target.isNotEmpty() && (paths == null || paths.paths.none { it.startsWith("$target/") })) {
                            "! Not a workspace directory: $target"
                        } else {
                            val entries = if (projectFolder == null) {
                                if (target.isEmpty()) listOf("main.rs") else emptyList()
                            } else {
                                paths!!.paths.mapNotNull { path ->
                                    val remainder = if (target.isEmpty()) path else path.removePrefix("$target/").takeIf { path.startsWith("$target/") }
                                    remainder?.takeIf(String::isNotEmpty)?.substringBefore('/')
                                }.distinct().sorted()
                            }
                            buildString {
                                append(entries.joinToString("  ").ifEmpty { "(empty directory)" })
                                if (paths?.truncated == true) append("\n! Listing is capped at 300 files.")
                            }
                        }
                    } else "Usage: ls [path]"
                    "cd" -> if (tokens.size <= 2) {
                        val target = if (tokens.size == 1) "" else resolveShellPath(workingDirectory, tokens[1])
                            ?: return@launch finishShellCommand(sourceLine, "! Path would leave the workspace.")
                        val paths = projectFolder?.let { LocalProjectStore.listProjectFiles(context, it) }
                        val exists = target.isEmpty() || paths?.paths?.any { it.startsWith("$target/") } == true
                        if (exists) {
                            workingDirectory = target
                            "Working directory: /workspace${if (target.isEmpty()) "" else "/$target"}"
                        } else "! Not a workspace directory: $target"
                    } else "Usage: cd [directory]"
                    "cat" -> if (tokens.size == 2) {
                        val target = resolveShellPath(workingDirectory, tokens[1])
                            ?: return@launch finishShellCommand(sourceLine, "! Path would leave the workspace.")
                        val text = when {
                            target == activeProjectFile -> editorText
                            projectFolder != null -> LocalProjectStore.readProjectText(context, projectFolder, target)
                            else -> error("No such workspace file: $target")
                        }
                        text.ifEmpty { "(empty file)" }
                    } else "Usage: cat <file>"
                    "cargo", "rustc" -> "! Cargo/rustc shell commands are unsupported. Use the self-hosted compile/run panel; it sends only the confirmed open file and runs the result locally."
                    else -> "! Unsupported command. Type help for supported commands."
                }
            } catch (cancelled: CancellationException) {
                finishShellCommand(sourceLine, "^C (command cancelled)")
                activeCommandJob = null
                return@launch
            } catch (error: Exception) {
                "! ${error.message ?: "Command failed."}"
            }
            finishShellCommand(sourceLine, result)
            activeCommandJob = null
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().imePadding().padding(horizontal = 16.dp)) {
        val shortWindow = maxHeight < 370.dp
        val compilerLimit = (maxHeight * if (shortWindow) 0.37f else 0.43f).coerceAtLeast(42.dp)
        Column(
            Modifier.fillMaxSize().padding(vertical = if (shortWindow) 4.dp else 12.dp).onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.isCtrlPressed && event.key == Key.C && commandBusy) {
                    activeCommandJob?.cancel()
                    true
                } else false
            },
            verticalArrangement = Arrangement.spacedBy(if (shortWindow) 4.dp else 8.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!shortWindow) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Workshop terminal", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                        Text("/workspace${if (workingDirectory.isEmpty()) "" else "/$workingDirectory"}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                    }
                    Text(if (projectFolder == null) "Draft" else projectFolder.substringAfterLast('/'), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(Modifier.fillMaxWidth().heightIn(max = compilerLimit).verticalScroll(rememberScrollState())) {
                    SelfHostedCompilerPanel(
                        context = context,
                        source = editorText,
                        activeFile = activeProjectFile,
                        onNavigateToLine = onNavigateToLine,
                        compact = true
                    )
                }
                if (!shortWindow) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("List files" to "ls", "Location" to "pwd", "Commands" to "help", "Clear" to "clear").forEach { (label, command) ->
                        OutlinedButton(onClick = { submitCommand(command) }, enabled = !commandBusy) { Text(label) }
                    }
                }
                Card(Modifier.weight(1f).fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp).testTag("shell-transcript"),
                        state = outputScroll,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 10.dp)
                    ) {
                        items(output) { line ->
                            val isError = line.startsWith("! ")
                            val isPrompt = line.startsWith("$ ")
                            Text(
                                line.removePrefix("! "),
                                color = when { isError -> MaterialTheme.colorScheme.error; isPrompt -> MaterialTheme.colorScheme.primary; else -> MaterialTheme.colorScheme.onSurfaceVariant },
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (commandBusy) item { Text("Working…", color = MaterialTheme.colorScheme.tertiary, fontFamily = FontFamily.Monospace) }
                        if (!commandBusy && output.isEmpty()) item { Text("Console cleared.", style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = commandInput,
                    onValueChange = {
                        updateInput(it)
                        historyIndex = commandHistory.size
                    },
                    modifier = Modifier.weight(1f).onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (event.key) {
                            Key.DirectionUp -> {
                                if (commandHistory.isNotEmpty()) {
                                    recallCommand((historyIndex - 1).coerceAtLeast(0))
                                }
                                true
                            }
                            Key.DirectionDown -> {
                                if (historyIndex < commandHistory.lastIndex) {
                                    recallCommand(historyIndex + 1)
                                } else if (historyIndex < commandHistory.size) {
                                    returnToDraft()
                                }
                                true
                            }
                            else -> false
                        }
                    },
                    label = { Text("Enter command") },
                    trailingIcon = if (commandHistory.isEmpty()) null else {
                        {
                            Box {
                                TextButton(
                                    onClick = { recentCommandsOpen = true },
                                    enabled = !commandBusy,
                                    modifier = Modifier.semantics { contentDescription = "Recent Shell commands" }
                                ) { Text("Recent", style = MaterialTheme.typography.labelMedium) }
                                DropdownMenu(
                                    expanded = recentCommandsOpen && !commandBusy,
                                    onDismissRequest = { recentCommandsOpen = false }
                                ) {
                                    if (historyIndex < commandHistory.size) {
                                        DropdownMenuItem(
                                            text = { Text("Return to draft") },
                                            onClick = {
                                                recentCommandsOpen = false
                                                returnToDraft()
                                            }
                                        )
                                        HorizontalDivider()
                                    }
                                    commandHistory.indices.reversed().take(8).forEach { index ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(commandHistory[index], maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            },
                                            onClick = {
                                                recentCommandsOpen = false
                                                recallCommand(index)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    },
                    singleLine = true,
                    enabled = !commandBusy,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitCommand() })
                )
                if (commandBusy) {
                    OutlinedButton(onClick = { activeCommandJob?.cancel() }) { Text("Cancel") }
                } else {
                    Button(onClick = { submitCommand() }, enabled = commandInput.isNotBlank()) { Text("Run") }
                }
            }
            if (!shortWindow) {
                Text("Local file commands · no system shell", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun LibraryPage(context: Context) {
    var selectedLicense by rememberSaveable { mutableStateOf<String?>(null) }
    val licenseDocuments = listOf(
        "FERRUM-FORGE-MIT-LICENSE.txt" to "Ferrum Forge MIT License",
        "Apache-2.0.txt" to "AndroidX Window 1.4.0 Apache-2.0",
        "WAMR-LICENSE.txt" to "WAMR Apache-2.0 and LLVM exceptions",
        "WAMR-SSP-NUXI-BSD-2-CLAUSE.txt" to "WASI Nuxi BSD-2-Clause",
        "WAMR-SSP-CC0-1.0.txt" to "WASI include CC0-1.0"
    )
    val selectedLicenseText = remember(selectedLicense) {
        selectedLicense?.let { filename ->
            runCatching {
                context.assets.open("third_party_licenses/$filename").bufferedReader().use { it.readText() }
            }.getOrElse { "Could not load this bundled notice: ${it.message ?: "unknown error"}" }
        }
    }
    val articles = listOf(
        KnowledgeArticle("Rust Book", "The official book for learning Rust, linked for online reading.", "https://doc.rust-lang.org/book/"),
        KnowledgeArticle("Rust by Example", "Runnable examples that introduce Rust language features.", "https://doc.rust-lang.org/rust-by-example/"),
        KnowledgeArticle("Rust Standard Library", "Reference documentation for std types and functions.", "https://doc.rust-lang.org/std/"),
        KnowledgeArticle("Cargo Book", "Official reference for Cargo projects, dependencies, and commands.", "https://doc.rust-lang.org/cargo/"),
        KnowledgeArticle("Ownership quick reference", "A local reminder: each value has one owner; borrowing provides temporary access; references must obey Rust's aliasing rules."),
        KnowledgeArticle("Error handling quick reference", "Option expresses presence or absence. Result expresses success or failure. Handle both cases or propagate errors explicitly.")
    )
    LazyColumn(Modifier.fillMaxSize().testTag("library-list"), contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { HeroCard("OFFLINE-FRIENDLY LIBRARY", "A reference shelf for the road.", "Core reminders are bundled. Official books and API references open in your browser when you choose.", MaterialTheme.colorScheme.secondary) }
        items(articles) { article ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(article.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(article.summary, style = MaterialTheme.typography.bodyMedium)
                    if (article.url != null) {
                        TextButton(onClick = {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(article.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        }) { Text("Open official resource") }
                    }
                }
            }
        }
        item {
            ForgeCard {
                Text("Open-source notices", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Read Ferrum Forge's MIT license and the bundled WAMR, WASI, and AndroidX Window license texts offline. The complete Android dependency inventory is still being prepared.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(onClick = { selectedLicense = "THIRD_PARTY_NOTICES.md" }) {
                    Text("View third-party notices")
                }
            }
        }
        item { Text("The links require connectivity. This app does not download or mirror third-party books.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
    if (selectedLicense != null) {
        AlertDialog(
            onDismissRequest = { selectedLicense = null },
            title = { Text(if (selectedLicense == "THIRD_PARTY_NOTICES.md") "Third-party notices" else selectedLicense!!.removeSuffix(".txt")) },
            text = {
                Column(
                    Modifier.heightIn(max = 440.dp).verticalScroll(remember(selectedLicense) {
                        androidx.compose.foundation.ScrollState(0)
                    }),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (selectedLicense == "THIRD_PARTY_NOTICES.md") {
                        licenseDocuments.forEach { (filename, label) ->
                            TextButton(onClick = { selectedLicense = filename }) { Text("View $label") }
                        }
                        Text(selectedLicenseText.orEmpty(), style = MaterialTheme.typography.bodySmall)
                    } else {
                        TextButton(onClick = { selectedLicense = "THIRD_PARTY_NOTICES.md" }) { Text("← Back to notice index") }
                        Text(selectedLicenseText.orEmpty(), style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { selectedLicense = null }) { Text("Close") } }
        )
    }
}

@Composable
private fun BellatrixPage() {
    var question by rememberSaveable { mutableStateOf("") }
    var answer by rememberSaveable { mutableStateOf("I am Bellatrix's offline guide. Ask about ownership, borrowing, mutability, functions, Option, Result, or a supported diagnostic code.") }
    var walkthroughCode by rememberSaveable { mutableStateOf<String?>(null) }
    var visibleHint by rememberSaveable { mutableIntStateOf(-1) }
    val focus = LocalFocusManager.current
    var answered by remember { mutableIntStateOf(0) }
    val lift = remember { Animatable(0f) }
    LaunchedEffect(answered) {
        if (answered == 0) return@LaunchedEffect
        lift.snapTo(0f)
        lift.animateTo(-5f, tween(durationMillis = 120))
        lift.animateTo(0f, tween(durationMillis = 180))
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ForgeCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Image(painterResource(R.drawable.bellatrix_mascot), contentDescription = "Bellatrix, a black cat with violet eyes",
                    modifier = Modifier.size(100.dp).graphicsLayer { translationY = lift.value.dp.toPx() })
                Column(Modifier.weight(1f)) {
                    Text("Bellatrix", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Your patient, curious coding companion", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        HeroCard("OFFLINE COMPANION", "Compiler errors are clues.", "This version uses curated local rules. It is not a generative AI model and does not send source code anywhere.", MaterialTheme.colorScheme.secondary)
        ForgeCard {
            Text("Ask Bellatrix", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = question,
                onValueChange = { if (it.length <= 8_000 || it.length < question.length) question = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                maxLines = 6,
                supportingText = { Text("Paste a rustc diagnostic or ask a question (up to 8,000 characters).") },
                label = { Text("A Rust question or diagnostic") }
            )
            Button(
                onClick = {
                    val walkthrough = BellatrixWalkthrough.forInput(question)
                    walkthroughCode = walkthrough?.code
                    visibleHint = -1
                    answer = walkthrough?.let { "Found ${it.code}. Try the guided walkthrough below." }
                        ?: RustCoach.explain(question)
                    answered++
                    focus.clearFocus()
                },
                enabled = question.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Explain offline") }
        }
        ForgeCard {
            Text("BELLATRIX", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
            Text(answer, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
        val walkthrough = walkthroughCode?.let(BellatrixWalkthrough::forInput)
        if (walkthrough != null) {
            ForgeCard {
                Text(walkthrough.title, style = MaterialTheme.typography.titleMedium)
                BellatrixWalkthroughSteps(walkthrough, visibleHint) { visibleHint = it }
            }
        }
        Text("Supported patterns are deliberately limited; unknown questions receive a scope disclosure instead of a guessed answer.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ForgeCard {
            Text(MemorialDedication.HEADING.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
            Text(MemorialDedication.NAME, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(MemorialDedication.DATES, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("“${MemorialDedication.QUOTE}”", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, fontStyle = FontStyle.Italic)
        }
    }
}

@Composable
internal fun BellatrixWalkthroughSteps(
    walkthrough: BellatrixWalkthrough.Guide,
    visibleHint: Int,
    onReveal: (Int) -> Unit
) {
    Text("A curated Rust example, not an analysis of your program.")
    walkthrough.steps.take(visibleHint + 1).forEach { step ->
        Text(step.title, style = MaterialTheme.typography.titleSmall)
        Text(step.text, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        step.code?.let { CodeBlock(it) }
    }
    if (visibleHint < walkthrough.steps.lastIndex) {
        val next = visibleHint + 1
        OutlinedButton(onClick = { onReveal(next) }, modifier = Modifier.fillMaxWidth()) {
            Text(if (next == walkthrough.steps.lastIndex) "Reveal example solution" else walkthrough.steps[next].title)
        }
    }
}

@Composable
private fun HeroCard(eyebrow: String, title: String, body: String, accent: Color) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(
            Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(accent.copy(alpha = 0.16f), MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.surface))).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(eyebrow, style = MaterialTheme.typography.labelMedium, letterSpacing = 1.2.sp, color = accent, fontWeight = FontWeight.Bold)
            Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ForgeCard(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@Composable
private fun CodeBlock(code: String) {
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF0B0F15)).padding(14.dp)) {
        Text(code, color = Color(0xFFB6A6FC), fontFamily = FontFamily.Monospace, fontSize = 13.sp, lineHeight = 20.sp)
    }
}

@Composable
private fun MetricCard(value: String, caption: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Text(caption, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SectionTitle(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
