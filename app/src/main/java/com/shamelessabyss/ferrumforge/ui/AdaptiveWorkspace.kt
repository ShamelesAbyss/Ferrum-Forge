package com.shamelessabyss.ferrumforge.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Divider
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import androidx.window.layout.WindowLayoutInfo
import kotlinx.coroutines.flow.collect

/** The two primary workspace destinations shared by compact and expanded layouts. */
enum class WorkspaceSection(val title: String, val marker: String) {
    EDITOR("Editor", "E"),
    LESSON("Lesson", "L")
}

/**
 * Adaptive, slot-based shell for the editor workspace.
 *
 * The shell owns navigation and panel presentation only. It does not compile code, run a
 * terminal, or manufacture terminal output; callers provide the actual content in each slot.
 * On compact screens the editor remains the primary surface, with collapsible auxiliary panels.
 * Expanded screens keep the project tree and Bellatrix alongside the central work area.
 */
@Composable
fun AdaptiveWorkspace(
    editor: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    projectTree: @Composable () -> Unit = {},
    terminal: @Composable () -> Unit = {},
    bellatrix: @Composable () -> Unit = {},
    lessonInstructions: @Composable () -> Unit = {},
    lessonCoding: @Composable () -> Unit = {},
    shortcutToolbar: @Composable () -> Unit = {},
    compactBottomNavigation: Boolean = true,
    editorRevealRequest: Int = 0
) {
    var selectedSectionName by rememberSaveable { mutableStateOf(WorkspaceSection.EDITOR.name) }
    var terminalVisible by rememberSaveable { mutableStateOf(false) }
    var bellatrixVisible by rememberSaveable { mutableStateOf(false) }
    var terminalHeightFraction by rememberSaveable { mutableFloatStateOf(0.28f) }
    var projectTreeFraction by rememberSaveable { mutableFloatStateOf(0.18f) }
    var bellatrixFraction by rememberSaveable { mutableFloatStateOf(0.22f) }
    var lessonInstructionsFraction by rememberSaveable { mutableFloatStateOf(0.43f) }
    LaunchedEffect(editorRevealRequest) {
        if (editorRevealRequest > 0) {
            selectedSectionName = WorkspaceSection.EDITOR.name
            terminalVisible = false
            bellatrixVisible = false
        }
    }
    val selectedSection = WorkspaceSection.entries.firstOrNull { it.name == selectedSectionName }
        ?: WorkspaceSection.EDITOR
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val windowLayoutInfo by produceState<WindowLayoutInfo?>(initialValue = null, activity) {
        if (activity != null) {
            WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity).collect { value = it }
        }
    }
    val separatingFold = windowLayoutInfo?.displayFeatures
        ?.filterIsInstance<FoldingFeature>()
        ?.firstOrNull { it.isSeparating }

    BoxWithConstraints(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val verticalFold = separatingFold?.orientation == FoldingFeature.Orientation.VERTICAL
        val horizontalFold = separatingFold?.orientation == FoldingFeature.Orientation.HORIZONTAL
        val isExpanded = (maxWidth >= 760.dp && rootCanShowSidebars(maxHeight.value)) ||
            (verticalFold && maxWidth >= 640.dp)
        val projectTreeWidth = (maxWidth * projectTreeFraction).coerceIn(144.dp, 280.dp)
        val bellatrixWidth = (maxWidth * bellatrixFraction).coerceIn(160.dp, 320.dp)
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx().coerceAtLeast(1f) }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!isExpanded && compactBottomNavigation) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        WorkspaceSection.entries.forEach { section ->
                            NavigationBarItem(
                                selected = selectedSection == section,
                                onClick = { selectedSectionName = section.name },
                                icon = {
                                    Text(
                                        section.marker,
                                        modifier = Modifier.semantics {
                                            contentDescription = "${section.title} workspace section"
                                        },
                                        color = if (selectedSection == section) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                label = { Text(section.title) }
                            )
                        }
                    }
                }
            }
        ) { scaffoldPadding ->
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(scaffoldPadding)
                    .consumeWindowInsets(scaffoldPadding)
                    .imePadding()
            ) {
                WorkspaceHeader(
                    expanded = isExpanded,
                    compactBottomNavigation = compactBottomNavigation,
                    selectedSection = selectedSection,
                    onSelectSection = { selectedSectionName = it.name }
                )
                var workspaceOrigin by remember { mutableStateOf<Offset?>(null) }
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().onGloballyPositioned {
                    workspaceOrigin = it.positionInWindow()
                }) {
                    val heightPx = with(density) { maxHeight.toPx().coerceAtLeast(1f) }
                    val split = workspaceOrigin?.let { origin ->
                        separatingFold?.bounds?.let { hinge ->
                            calculateWorkspaceFold(
                                windowStartPx = if (verticalFold) hinge.left else hinge.top,
                                windowEndPx = if (verticalFold) hinge.right else hinge.bottom,
                                workspaceOriginPx = if (verticalFold) origin.x else origin.y,
                                workspaceSizePx = with(density) {
                                    (if (verticalFold) maxWidth else maxHeight).roundToPx()
                                }
                            )
                        }
                    }
                    if (split != null && verticalFold) {
                        VerticalFoldWorkspaceBody(
                            selectedSection = selectedSection,
                            split = split,
                            projectTree = projectTree,
                            editor = editor,
                            terminal = terminal,
                            bellatrix = bellatrix,
                            lessonInstructions = lessonInstructions,
                            lessonCoding = lessonCoding,
                            shortcutToolbar = shortcutToolbar,
                            terminalVisible = terminalVisible,
                            onToggleTerminal = { terminalVisible = !terminalVisible },
                            bellatrixVisible = bellatrixVisible,
                            onToggleBellatrix = { bellatrixVisible = !bellatrixVisible }
                        )
                    } else if (split != null && horizontalFold) {
                        HorizontalFoldWorkspaceBody(
                            selectedSection = selectedSection,
                            hingeGutter = with(density) { split.gapPx.toDp() },
                            topPaneFraction = split.beforeFraction,
                            projectTree = projectTree,
                            editor = editor,
                            terminal = terminal,
                            bellatrix = bellatrix,
                            lessonInstructions = lessonInstructions,
                            lessonCoding = lessonCoding,
                            shortcutToolbar = shortcutToolbar,
                            terminalVisible = terminalVisible,
                            onToggleTerminal = { terminalVisible = !terminalVisible },
                            bellatrixVisible = bellatrixVisible,
                            onToggleBellatrix = { bellatrixVisible = !bellatrixVisible }
                        )
                    } else if (isExpanded) {
                        ExpandedWorkspaceBody(
                            selectedSection = selectedSection,
                            projectTreeWidth = projectTreeWidth,
                            bellatrixWidth = bellatrixWidth,
                            projectTree = projectTree,
                            editor = editor,
                            terminal = terminal,
                            bellatrix = bellatrix,
                            lessonInstructions = lessonInstructions,
                            lessonCoding = lessonCoding,
                            shortcutToolbar = shortcutToolbar,
                            terminalVisible = terminalVisible,
                            onToggleTerminal = { terminalVisible = !terminalVisible },
                            bellatrixVisible = bellatrixVisible,
                            onToggleBellatrix = { bellatrixVisible = !bellatrixVisible },
                            hingeGutter = 0.dp,
                            terminalHeight = workspaceTerminalHeight(maxHeight.value, terminalHeightFraction, expanded = true).dp,
                            workspaceWidthPx = widthPx,
                            onTerminalDrag = { deltaY ->
                                terminalHeightFraction = (terminalHeightFraction - deltaY / heightPx)
                                    .coerceIn(0.14f, 0.52f)
                            },
                            onAdjustTerminalHeight = { amount ->
                                terminalHeightFraction = (terminalHeightFraction + amount).coerceIn(0.14f, 0.52f)
                            },
                            onProjectTreeResize = { deltaX ->
                                projectTreeFraction = (projectTreeFraction + deltaX).coerceIn(0.14f, 0.30f)
                            },
                            onBellatrixResize = { deltaX ->
                                bellatrixFraction = (bellatrixFraction - deltaX).coerceIn(0.18f, 0.35f)
                            },
                            lessonInstructionsFraction = lessonInstructionsFraction,
                            onLessonResize = { deltaX ->
                                lessonInstructionsFraction = (lessonInstructionsFraction + deltaX).coerceIn(0.30f, 0.70f)
                            }
                        )
                    } else {
                        CompactWorkspaceBody(
                            selectedSection = selectedSection,
                            editor = editor,
                            terminal = terminal,
                            bellatrix = bellatrix,
                            lessonInstructions = lessonInstructions,
                            lessonCoding = lessonCoding,
                            shortcutToolbar = shortcutToolbar,
                            terminalVisible = terminalVisible,
                            onToggleTerminal = { terminalVisible = !terminalVisible },
                            bellatrixVisible = bellatrixVisible,
                            onToggleBellatrix = { bellatrixVisible = !bellatrixVisible },
                            terminalHeight = workspaceTerminalHeight(maxHeight.value, terminalHeightFraction, expanded = false).dp,
                            useSinglePanel = workspaceUsesSinglePanel(maxHeight.value),
                            onTerminalDrag = { deltaY ->
                                terminalHeightFraction = (terminalHeightFraction - deltaY / heightPx)
                                    .coerceIn(0.14f, 0.52f)
                            },
                            onAdjustTerminalHeight = { amount ->
                                terminalHeightFraction = (terminalHeightFraction + amount).coerceIn(0.14f, 0.52f)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkspaceHeader(
    expanded: Boolean,
    compactBottomNavigation: Boolean,
    selectedSection: WorkspaceSection,
    onSelectSection: (WorkspaceSection) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                "FERRUM FORGE",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                "Workspace",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (expanded || !compactBottomNavigation) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WorkspaceSection.entries.forEach { section ->
                    FilterChip(
                        selected = selectedSection == section,
                        onClick = { onSelectSection(section) },
                        label = { Text(section.title) }
                    )
                }
            }
        } else {
            Text(
                selectedSection.title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
private fun ExpandedWorkspaceBody(
    selectedSection: WorkspaceSection,
    projectTreeWidth: Dp,
    bellatrixWidth: Dp,
    projectTree: @Composable () -> Unit,
    editor: @Composable () -> Unit,
    terminal: @Composable () -> Unit,
    bellatrix: @Composable () -> Unit,
    lessonInstructions: @Composable () -> Unit,
    lessonCoding: @Composable () -> Unit,
    shortcutToolbar: @Composable () -> Unit,
    terminalVisible: Boolean,
    onToggleTerminal: () -> Unit,
    bellatrixVisible: Boolean,
    onToggleBellatrix: () -> Unit,
    hingeGutter: Dp,
    terminalHeight: Dp,
    workspaceWidthPx: Float,
    onTerminalDrag: (Float) -> Unit,
    onAdjustTerminalHeight: (Float) -> Unit,
    onProjectTreeResize: (Float) -> Unit,
    onBellatrixResize: (Float) -> Unit,
    lessonInstructionsFraction: Float,
    onLessonResize: (Float) -> Unit
) {
    Row(Modifier.fillMaxSize().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        WorkspacePane(
            title = "PROJECT TREE",
            modifier = Modifier.width(projectTreeWidth).fillMaxHeight(),
            contentDescription = "Persistent project tree panel"
        ) { projectTree() }
        VerticalPaneResizeHandle(
            description = "Adjust project tree width",
            workspaceWidthPx = workspaceWidthPx,
            onDrag = onProjectTreeResize,
            onAdjust = onProjectTreeResize
        )
        Column(Modifier.weight(1f).fillMaxHeight()) {
            if (selectedSection == WorkspaceSection.EDITOR) {
                ShortcutToolbar(shortcutToolbar)
                Box(Modifier.weight(1f).fillMaxWidth()) { editor() }
            } else {
                LessonSplit(
                    instructions = lessonInstructions,
                    coding = lessonCoding,
                    hingeGutter = hingeGutter,
                    instructionFraction = lessonInstructionsFraction,
                    onResize = onLessonResize,
                    modifier = Modifier.weight(1f)
                )
            }
            if (terminalVisible) {
                TerminalPanel(
                    terminal = terminal,
                    onToggle = onToggleTerminal,
                    panelHeight = terminalHeight,
                    onDrag = onTerminalDrag,
                    onAdjustHeight = onAdjustTerminalHeight
                )
            } else {
                CollapsedPanelButton("Terminal", "Show terminal panel", onToggleTerminal)
            }
        }
        if (bellatrixVisible) {
            if (hingeGutter > 0.dp) {
                Spacer(Modifier.width(hingeGutter))
            } else {
                VerticalPaneResizeHandle(
                    description = "Adjust Bellatrix panel width",
                    workspaceWidthPx = workspaceWidthPx,
                    onDrag = onBellatrixResize,
                    onAdjust = { delta -> onBellatrixResize(-delta) }
                )
            }
            WorkspacePane(
                title = "BELLATRIX",
                modifier = Modifier.width(bellatrixWidth).fillMaxHeight(),
                contentDescription = "Bellatrix assistant panel",
                onToggle = onToggleBellatrix
            ) { bellatrix() }
        } else {
            // Keep a labeled control, not a full empty assistant sidebar.
            TextButton(
                onClick = onToggleBellatrix,
                modifier = Modifier.width(96.dp).semantics {
                    contentDescription = "Expand BELLATRIX panel"
                }
            ) { Text("Bellatrix") }
        }
    }
}

@Composable
private fun CompactWorkspaceBody(
    selectedSection: WorkspaceSection,
    editor: @Composable () -> Unit,
    terminal: @Composable () -> Unit,
    bellatrix: @Composable () -> Unit,
    lessonInstructions: @Composable () -> Unit,
    lessonCoding: @Composable () -> Unit,
    shortcutToolbar: @Composable () -> Unit,
    terminalVisible: Boolean,
    onToggleTerminal: () -> Unit,
    bellatrixVisible: Boolean,
    onToggleBellatrix: () -> Unit,
    terminalHeight: Dp,
    useSinglePanel: Boolean,
    onTerminalDrag: (Float) -> Unit,
    onAdjustTerminalHeight: (Float) -> Unit
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp)) {
        if (selectedSection == WorkspaceSection.EDITOR) {
            // Keep the terminal in the same composition when the keyboard changes height.
            // Only its size and companion panes change; an active compiler request is not restarted.
            val terminalTakesSpace = useSinglePanel && terminalVisible
            val guideTakesSpace = useSinglePanel && !terminalVisible && bellatrixVisible
            if (!terminalTakesSpace && !guideTakesSpace) {
                ShortcutToolbar(shortcutToolbar)
                Box(Modifier.weight(1f).fillMaxWidth()) { editor() }
            }
            if (terminalVisible) {
                TerminalPanel(
                    terminal = terminal,
                    onToggle = onToggleTerminal,
                    panelHeight = terminalHeight,
                    onDrag = onTerminalDrag,
                    onAdjustHeight = onAdjustTerminalHeight,
                    modifier = if (terminalTakesSpace) Modifier.weight(1f) else Modifier,
                    showResize = !terminalTakesSpace
                )
            } else if (!guideTakesSpace) {
                CollapsedPanelButton("Terminal", "Show terminal panel", onToggleTerminal)
            }
            if (!terminalTakesSpace) {
                CompactBellatrixPanel(
                    bellatrix = bellatrix,
                    expanded = bellatrixVisible,
                    onToggle = onToggleBellatrix,
                    modifier = if (guideTakesSpace) Modifier.weight(1f) else Modifier,
                    fullHeight = guideTakesSpace
                )
            }
        } else {
            LessonCompact(instructions = lessonInstructions, coding = lessonCoding)
        }
    }
}

@Composable
private fun WorkspacePane(
    title: String,
    modifier: Modifier = Modifier,
    contentDescription: String,
    expanded: Boolean = true,
    onToggle: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .semantics { this.contentDescription = contentDescription }
    ) {
        PanelHeading(title = title, expanded = expanded, onToggle = onToggle)
        if (expanded) {
            Divider(color = MaterialTheme.colorScheme.outlineVariant)
            Box(Modifier.weight(1f).fillMaxWidth().padding(10.dp)) { content() }
        }
    }
}

@Composable
private fun TerminalPanel(
    terminal: @Composable () -> Unit,
    onToggle: () -> Unit,
    panelHeight: Dp,
    onDrag: (Float) -> Unit,
    onAdjustHeight: (Float) -> Unit,
    modifier: Modifier = Modifier,
    showResize: Boolean = true
) {
    Column(
        modifier
            .fillMaxWidth()
            .then(if (showResize) Modifier.height(panelHeight) else Modifier)
            .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
            .background(MaterialTheme.colorScheme.surface)
    ) {
        if (showResize) TerminalResizeHandle(onDrag = onDrag, onAdjustHeight = onAdjustHeight)
        PanelHeading("TERMINAL", true, onToggle)
        Divider(color = MaterialTheme.colorScheme.outlineVariant)
        Box(Modifier.weight(1f).fillMaxWidth().padding(10.dp)) { terminal() }
    }
}

@Composable
private fun TerminalResizeHandle(onDrag: (Float) -> Unit, onAdjustHeight: (Float) -> Unit) {
    val actions = listOf(
        CustomAccessibilityAction("Increase terminal panel height") {
            onAdjustHeight(0.04f)
            true
        },
        CustomAccessibilityAction("Decrease terminal panel height") {
            onAdjustHeight(-0.04f)
            true
        }
    )
    Box(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onDrag(dragAmount.y)
                }
            }
            .semantics {
                contentDescription = "Drag to adjust terminal panel height"
                customActions = actions
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(width = 40.dp, height = 4.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.outline)
        )
    }
}

@Composable
private fun VerticalPaneResizeHandle(
    description: String,
    workspaceWidthPx: Float,
    onDrag: (Float) -> Unit,
    onAdjust: (Float) -> Unit
) {
    val actions = listOf(
        CustomAccessibilityAction("Increase adjacent pane width") {
            onAdjust(0.02f)
            true
        },
        CustomAccessibilityAction("Decrease adjacent pane width") {
            onAdjust(-0.02f)
            true
        }
    )
    Box(
        Modifier
            .width(48.dp)
            .fillMaxHeight()
            .pointerInput(workspaceWidthPx) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onDrag(dragAmount.x / workspaceWidthPx.coerceAtLeast(1f))
                }
            }
            .semantics {
                contentDescription = description
                customActions = actions
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .width(4.dp)
                .fillMaxHeight()
                .padding(vertical = 18.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.outlineVariant)
        )
    }
}

@Composable
private fun CompactBellatrixPanel(
    bellatrix: @Composable () -> Unit,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    fullHeight: Boolean = false
) {
    Column(
        modifier
            .fillMaxWidth()
            .then(if (fullHeight) Modifier else Modifier.heightIn(max = if (expanded) 160.dp else 48.dp))
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
    ) {
        PanelHeading("BELLATRIX", expanded, onToggle)
        if (expanded) {
            Divider(color = MaterialTheme.colorScheme.outlineVariant)
            Box(Modifier.weight(1f, fill = false).fillMaxWidth().padding(10.dp)) { bellatrix() }
        }
    }
}

@Composable
private fun CollapsedPanelButton(
    title: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().padding(vertical = 3.dp).heightIn(min = 48.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(10.dp)
    ) {
        Text(
            text = "+  $title",
            modifier = Modifier
                .semantics { contentDescription = description }
                .padding(horizontal = 14.dp, vertical = 10.dp),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PanelHeading(title: String, expanded: Boolean, onToggle: (() -> Unit)?) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 42.dp).padding(start = 12.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
        if (onToggle != null) {
            TextButton(
                onClick = onToggle,
                modifier = Modifier.semantics {
                    contentDescription = if (expanded) "Collapse $title panel" else "Expand $title panel"
                },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(if (expanded) "Hide" else "Show")
            }
        }
    }
}

@Composable
private fun ShortcutToolbar(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        Text(
            "KEYBOARD SHORTCUTS",
            modifier = Modifier.padding(start = 4.dp, bottom = 5.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .semantics { contentDescription = "Horizontal keyboard shortcut toolbar" },
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun LessonSplit(
    instructions: @Composable () -> Unit,
    coding: @Composable () -> Unit,
    hingeGutter: Dp = 0.dp,
    instructionFraction: Float = 0.43f,
    onResize: (Float) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val paneGap = if (hingeGutter > 0.dp) hingeGutter else 0.dp
    val lessonWeight = if (hingeGutter > 0.dp) 0.5f else instructionFraction
    BoxWithConstraints(modifier.fillMaxSize()) {
        val localWidthPx = with(LocalDensity.current) { maxWidth.toPx().coerceAtLeast(1f) }
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(paneGap)) {
            WorkspacePane(
                title = "LESSON",
                modifier = Modifier.weight(lessonWeight).fillMaxHeight(),
                contentDescription = "Lesson instruction content slot"
            ) { instructions() }
            if (hingeGutter == 0.dp) {
                VerticalPaneResizeHandle(
                    description = "Adjust lesson and coding pane proportions",
                    workspaceWidthPx = localWidthPx,
                    onDrag = onResize,
                    onAdjust = onResize
                )
            }
            WorkspacePane(
                title = "CODING",
                modifier = Modifier.weight(if (hingeGutter > 0.dp) 0.5f else 1f - instructionFraction).fillMaxHeight(),
                contentDescription = "Lesson coding content slot"
            ) { coding() }
        }
    }
}

@Composable
private fun LessonCompact(
    instructions: @Composable () -> Unit,
    coding: @Composable () -> Unit
) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        WorkspacePane(
            title = "LESSON INSTRUCTIONS",
            modifier = Modifier.weight(0.42f).fillMaxWidth(),
            contentDescription = "Lesson instruction content slot"
        ) { instructions() }
        WorkspacePane(
            title = "CODING",
            modifier = Modifier.weight(0.58f).fillMaxWidth(),
            contentDescription = "Lesson coding content slot"
        ) { coding() }
    }
}

@Composable
private fun VerticalFoldWorkspaceBody(
    selectedSection: WorkspaceSection,
    split: WorkspaceFoldSplit,
    projectTree: @Composable () -> Unit,
    editor: @Composable () -> Unit,
    terminal: @Composable () -> Unit,
    bellatrix: @Composable () -> Unit,
    lessonInstructions: @Composable () -> Unit,
    lessonCoding: @Composable () -> Unit,
    shortcutToolbar: @Composable () -> Unit,
    terminalVisible: Boolean,
    onToggleTerminal: () -> Unit,
    bellatrixVisible: Boolean,
    onToggleBellatrix: () -> Unit
) {
    Layout(
        modifier = Modifier.fillMaxSize(),
        content = {
            Box(Modifier.padding(8.dp)) {
                if (selectedSection == WorkspaceSection.LESSON) {
                    WorkspacePane(
                        title = "LESSON",
                        modifier = Modifier.fillMaxSize(),
                        contentDescription = "Lesson instruction content slot"
                    ) { lessonInstructions() }
                } else {
                    Column(Modifier.fillMaxSize()) {
                        ShortcutToolbar(shortcutToolbar)
                        Box(Modifier.weight(1f).fillMaxWidth()) { editor() }
                    }
                }
            }
            Box(Modifier.padding(8.dp)) {
                if (selectedSection == WorkspaceSection.LESSON) {
                    WorkspacePane(
                        title = "CODING",
                        modifier = Modifier.fillMaxSize(),
                        contentDescription = "Lesson coding content slot"
                    ) { lessonCoding() }
                } else {
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        WorkspacePane(
                            title = "PROJECT TREE",
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentDescription = "Persistent project tree panel"
                        ) { projectTree() }
                        if (terminalVisible) {
                            WorkspacePane(
                                title = "TERMINAL",
                                modifier = Modifier.weight(1.5f).fillMaxWidth(),
                                contentDescription = "Terminal panel",
                                onToggle = onToggleTerminal
                            ) { terminal() }
                        } else {
                            CollapsedPanelButton("Terminal", "Show terminal panel", onToggleTerminal)
                        }
                        WorkspacePane(
                            title = "BELLATRIX",
                            modifier = if (bellatrixVisible) Modifier.weight(1f).fillMaxWidth() else Modifier.fillMaxWidth(),
                            contentDescription = "Bellatrix assistant panel",
                            expanded = bellatrixVisible,
                            onToggle = onToggleBellatrix
                        ) { if (bellatrixVisible) bellatrix() }
                    }
                }
            }
        }
    ) { measurables, constraints ->
        val before = measurables[0].measure(Constraints.fixed(split.beforePx, constraints.maxHeight))
        val after = measurables[1].measure(Constraints.fixed(split.afterPx, constraints.maxHeight))
        layout(constraints.maxWidth, constraints.maxHeight) {
            // Physical positions, not start/end; the hinge does not move in RTL.
            before.place(0, 0)
            after.place(split.beforePx + split.gapPx, 0)
        }
    }
}

@Composable
private fun HorizontalFoldWorkspaceBody(
    selectedSection: WorkspaceSection,
    hingeGutter: Dp,
    topPaneFraction: Float,
    projectTree: @Composable () -> Unit,
    editor: @Composable () -> Unit,
    terminal: @Composable () -> Unit,
    bellatrix: @Composable () -> Unit,
    lessonInstructions: @Composable () -> Unit,
    lessonCoding: @Composable () -> Unit,
    shortcutToolbar: @Composable () -> Unit,
    terminalVisible: Boolean,
    onToggleTerminal: () -> Unit,
    bellatrixVisible: Boolean,
    onToggleBellatrix: () -> Unit
) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(hingeGutter)) {
        if (selectedSection == WorkspaceSection.LESSON) {
            WorkspacePane(
                title = "LESSON",
                modifier = Modifier.weight(topPaneFraction).fillMaxWidth(),
                contentDescription = "Lesson instruction content slot"
            ) { lessonInstructions() }
            WorkspacePane(
                title = "CODING",
                modifier = Modifier.weight(1f - topPaneFraction).fillMaxWidth(),
                contentDescription = "Lesson coding content slot"
            ) { lessonCoding() }
        } else {
            Row(Modifier.weight(topPaneFraction).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WorkspacePane(
                    title = "PROJECT TREE",
                    modifier = Modifier.weight(0.28f).fillMaxHeight(),
                    contentDescription = "Persistent project tree panel"
                ) { projectTree() }
                Column(Modifier.weight(0.72f).fillMaxHeight()) {
                    ShortcutToolbar(shortcutToolbar)
                    Box(Modifier.weight(1f).fillMaxWidth()) { editor() }
                }
            }
            Row(Modifier.weight(1f - topPaneFraction).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (terminalVisible) {
                    WorkspacePane(
                        title = "TERMINAL",
                        modifier = Modifier.weight(0.6f).fillMaxHeight(),
                        contentDescription = "Terminal panel",
                        onToggle = onToggleTerminal
                    ) { terminal() }
                } else {
                    CollapsedPanelButton(
                        "Terminal",
                        "Show terminal panel",
                        onToggleTerminal,
                        modifier = Modifier.weight(0.6f)
                    )
                }
                WorkspacePane(
                    title = "BELLATRIX",
                    modifier = Modifier.weight(0.4f).fillMaxHeight(),
                    contentDescription = "Bellatrix assistant panel",
                    expanded = bellatrixVisible,
                    onToggle = onToggleBellatrix
                ) { if (bellatrixVisible) bellatrix() }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
