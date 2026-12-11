package com.shamelessabyss.ferrumforge.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditableSourceTest {
    @Test fun limitsUtf8BytesIncludingMultibyteCharacters() {
        assertTrue(sourceFitsEditor("a".repeat(MAX_EDITABLE_SOURCE_BYTES)))
        assertTrue(sourceFitsEditor("é".repeat(MAX_EDITABLE_SOURCE_BYTES / 2)))
        assertFalse(sourceFitsEditor("é".repeat(MAX_EDITABLE_SOURCE_BYTES / 2 + 1)))
        assertFalse(sourceFitsEditor("🦀".repeat(MAX_EDITABLE_SOURCE_BYTES / 4 + 1)))
    }

    @Test fun estimatesReplaceAllGrowthWithoutAllocatingTheResult() {
        assertTrue(replacementFitsEditor(sourceLength = 100, matchCount = 10, queryLength = 3, replacementLength = 1))
        assertFalse(replacementFitsEditor(sourceLength = 40_000, matchCount = 40_000, queryLength = 1, replacementLength = 100_000))
    }
}
