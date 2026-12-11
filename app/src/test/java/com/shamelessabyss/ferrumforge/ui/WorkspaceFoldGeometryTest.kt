package com.shamelessabyss.ferrumforge.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
}
