package com.shamelessabyss.ferrumforge.ui.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SourceLineNavigationTest {
    @Test fun acceptsFirstAndTrailingEmptyLines() {
        assertEquals(0, sourceLineStart("", 1))
        assertEquals(6, sourceLineStart("rust!\n", 2))
        assertNull(sourceLineStart("rust!\n", 3))
    }
    @Test fun returnsUtf16OffsetsAcrossWindowsAndUnixNewlines() {
        assertEquals(4, sourceLineStart("🦀\r\nlet v = 1;\n", 2))
        assertEquals(15, sourceLineStart("🦀\r\nlet v = 1;\n", 3))
    }
    @Test fun rejectsInvalidLines() {
        assertNull(sourceLineStart("\n", 0))
        assertNull(sourceLineStart("", Int.MAX_VALUE))
    }
}
