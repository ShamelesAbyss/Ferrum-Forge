package com.shamelessabyss.ferrumforge.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkspaceFoldGeometryTest {
    @Test fun excludesPhysicalHingeAfterNavigationRailAndKeepsAsymmetricWidths() {
        val split = calculateWorkspaceFold(548, 580, 104f, 1000)
        assertEquals(WorkspaceFoldSplit(444, 32, 524), split)
    }

    @Test fun splitsZeroWidthFoldAtTrueOffsetWithoutAnArtificialGap() {
        val split = calculateWorkspaceFold(672, 672, 172f, 1000)
        assertEquals(WorkspaceFoldSplit(500, 0, 500), split)
        assertEquals(0.5f, requireNotNull(split).beforeFraction, 0.0001f)
    }

    @Test fun excludesBothFractionalBoundaryPixels() {
        assertEquals(WorkspaceFoldSplit(139, 24, 337), calculateWorkspaceFold(240, 263, 100.5f, 500))
    }

    @Test fun ignoresFeaturesWhollyOutsideTheMeasuredWorkspace() {
        assertNull(calculateWorkspaceFold(32, 45, 50f, 500))
        assertNull(calculateWorkspaceFold(600, 619, 50f, 500))
        assertNull(calculateWorkspaceFold(0, 100, 0f, 500))
        assertNull(calculateWorkspaceFold(400, 490, 0f, 0))
    }

    @Test fun compactPhoneAndImeUseAFullPanelInsteadOfClippingItsControls() {
        assertTrue(workspaceUsesSinglePanel(320f))
        assertTrue(workspaceUsesSinglePanel(439f))
        assertFalse(workspaceUsesSinglePanel(440f))
        assertFalse(rootCanShowSidebars(479f))
        assertTrue(rootCanShowSidebars(480f))
        assertEquals(148f, workspaceTerminalHeight(440f, 0.14f, expanded = false), 0.001f)
        assertEquals(201.6f, workspaceTerminalHeight(480f, 0.52f, expanded = false), 0.001f)
    }

    @Test fun expandedTerminalIsBoundedAndResizeStateCanRecover() {
        assertEquals(336f, workspaceTerminalHeight(1200f, 0.28f, expanded = true), 0.001f)
        assertEquals(360f, workspaceTerminalHeight(1200f, 0.52f, expanded = true), 0.001f)
        assertEquals(336f, workspaceTerminalHeight(1200f, Float.NaN, expanded = true), 0.001f)
        assertEquals(0f, workspaceTerminalHeight(Float.POSITIVE_INFINITY, 0.28f, expanded = true), 0.001f)
    }
}
