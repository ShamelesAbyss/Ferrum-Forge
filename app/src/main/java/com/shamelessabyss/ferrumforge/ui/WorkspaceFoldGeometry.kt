package com.shamelessabyss.ferrumforge.ui

import kotlin.math.ceil
import kotlin.math.floor

/** One physical axis of the available work area, excluding the separating feature. */
internal data class WorkspaceFoldSplit(val beforePx: Int, val gapPx: Int, val afterPx: Int) {
    val beforeFraction: Float get() = beforePx.toFloat() / (beforePx + afterPx).toFloat()
}

/**
 * FoldingFeature bounds are in window coordinates: the workspace may have its own origin
 * after the outer navigation rail, top bar, insets, and the workspace header are applied.
 * Round away from the obstruction so no fractional layout pixel covers a physical hinge.
 */
internal fun calculateWorkspaceFold(
    windowStartPx: Int,
    windowEndPx: Int,
    workspaceOriginPx: Float,
    workspaceSizePx: Int
): WorkspaceFoldSplit? {
    if (!workspaceOriginPx.isFinite() || workspaceSizePx <= 1 || windowEndPx < windowStartPx) return null
    val before = floor(windowStartPx - workspaceOriginPx).toInt()
    val afterStart = ceil(windowEndPx - workspaceOriginPx).toInt()
    if (before <= 0 || afterStart >= workspaceSizePx) return null
    return WorkspaceFoldSplit(before, afterStart - before, workspaceSizePx - afterStart)
}

/** Short, wide phone windows are not roomy enough for persistent sidebars. */
internal fun rootCanShowSidebars(heightDp: Float): Boolean = heightDp >= 480f

/** Compact panes need a usable content area after the 48 dp resize handle and heading. */
internal fun workspaceUsesSinglePanel(heightDp: Float): Boolean = heightDp < 440f

internal fun workspaceTerminalHeight(
    heightDp: Float,
    requestedFraction: Float,
    expanded: Boolean
): Float {
    if (!heightDp.isFinite() || heightDp <= 0f) return 0f
    val fraction = if (requestedFraction.isFinite()) requestedFraction else 0.28f
    val maxHeight = (heightDp * if (expanded) 0.52f else 0.42f).coerceAtMost(360f)
    return (heightDp * fraction).coerceIn(minOf(148f, maxHeight), maxHeight)
}
