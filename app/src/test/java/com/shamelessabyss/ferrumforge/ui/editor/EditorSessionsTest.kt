package com.shamelessabyss.ferrumforge.ui.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.*
import org.junit.Test

class EditorSessionsTest {
    private val main = EditorFileKey("/first", "src/main.rs")
    private val helper = EditorFileKey("/first", "src/helper.rs")
    private val otherMain = EditorFileKey("/second", "src/main.rs")

    @Test fun restoresOnlyTheMatchingFileEvenWhenAnotherProjectHasIdenticalSource() {
        val sessions = EditorSessions()
        val first = sessions.load(main, "one", TextRange.Zero)
        first.edit(TextFieldValue("two", TextRange(2)))
        sessions.keep(main, first)
        sessions.keep(helper, sessions.load(helper, "two", TextRange.Zero))
        val other = sessions.load(otherMain, "two", TextRange.Zero)
        sessions.keep(otherMain, other)
        assertFalse(other.canUndo)
        assertEquals(TextRange.Zero, other.value.selection)
        val reopened = sessions.load(main, "two", TextRange.Zero)
        assertEquals(TextRange(2), reopened.value.selection)
        assertEquals("one", reopened.undo()?.text)
        assertEquals("two", reopened.redo()?.text)
        assertEquals("two", other.value.text)
    }

    @Test fun reloadWithChangedDiskTextDiscardsStaleHistory() {
        val sessions = EditorSessions()
        val session = sessions.load(main, "old", TextRange.Zero)
        session.edit(TextFieldValue("new", TextRange(2)))
        sessions.keep(main, session)
        val reopened = sessions.load(main, "external edit", TextRange(2))
        assertFalse(reopened.canUndo)
        assertEquals(TextRange.Zero, reopened.value.selection)
        assertEquals("external edit", reopened.value.text)
        session.syncSource("changed while open")
        assertFalse(session.canUndo)
        assertEquals("changed while open", session.value.text)
    }

    @Test fun selectionMovesAreNotUndoStepsAndARealEditClearsRedo() {
        val session = EditorSession(TextFieldValue("a"))
        session.edit(TextFieldValue("a", TextRange(1)))
        assertFalse(session.canUndo)
        session.edit(TextFieldValue("ab", TextRange(2), TextRange(1, 2)))
        session.discardComposition()
        assertNull(session.value.composition)
        assertEquals(TextRange(1), session.undo()?.selection)
        assertTrue(session.canRedo)
        session.edit(TextFieldValue("ax", TextRange(2)))
        assertFalse(session.canRedo)
    }

    @Test fun cacheEvictsOldestByFileCountAndCharacterBudget() {
        val cache = EditorSessions(maxFiles = 2, maxRetainedChars = 12)
        val first = cache.load(main, "aaaa", TextRange(2))
        first.edit(TextFieldValue("aaaas", TextRange(4)))
        cache.keep(main, first)
        cache.keep(helper, cache.load(helper, "bbbb", TextRange(3)))
        assertFalse(cache.load(main, "aaaas", TextRange.Zero).canUndo)
        cache.keep(otherMain, cache.load(otherMain, "cccc", TextRange(2)))
        val third = EditorFileKey("/third", "src/main.rs")
        cache.keep(third, cache.load(third, "dddd", TextRange(2)))
        assertEquals(TextRange.Zero, cache.load(helper, "bbbb", TextRange.Zero).value.selection)
        assertEquals(TextRange(2), cache.load(otherMain, "cccc", TextRange.Zero).value.selection)
    }

    @Test fun undoPrunesOldestSnapshotsInsteadOfGrowingWithTyping() {
        val session = EditorSession(TextFieldValue("0"), maxSnapshots = 2, maxHistoryChars = 6)
        listOf("12", "234", "3456").forEach { session.edit(TextFieldValue(it)) }
        assertEquals("234", session.undo()?.text)
        // The large redo entry uses the same budget and may evict its oldest entry.
        assertEquals("12", session.undo()?.text)
        assertNull(session.undo())
        assertTrue(session.retainedChars <= 6 + session.value.text.length)
    }
}
