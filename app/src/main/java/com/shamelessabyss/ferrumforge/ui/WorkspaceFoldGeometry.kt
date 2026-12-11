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
