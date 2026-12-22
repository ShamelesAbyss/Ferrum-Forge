package com.shamelessabyss.ferrumforge.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class ShellWorkspaceDraftsTest {
    @Test fun keepsInputAndDraftBeforeHistoryWithinTheirWorkspace() {
        val drafts = ShellWorkspaceDrafts()
        drafts.setInput(null, "pwd")
        drafts.setInput("a", "ls src")
        drafts.setInput("b", "cat README.md")
        drafts.setBeforeHistory("a", "previous input")
        assertEquals("pwd", drafts.input(null))
        assertEquals("ls src", drafts.input("a"))
        assertEquals("cat README.md", drafts.input("b"))
        assertEquals("previous input", drafts.beforeHistory("a"))
        assertEquals("", drafts.beforeHistory("b"))
        drafts.setInput("a", "")
        drafts.setBeforeHistory("a", "")
        assertEquals("", drafts.input("a"))
        assertEquals("", drafts.beforeHistory("a"))
        assertEquals("pwd", drafts.input(null))
    }

    @Test fun boundsBothTransientBuffers() {
        val drafts = ShellWorkspaceDrafts()
        val full = drafts.setInput("a", "x".repeat(SHELL_MAX_COMMAND + 17))
        drafts.setBeforeHistory("a", full + "tail")
        assertEquals(SHELL_MAX_COMMAND, full.length)
        assertEquals(full, drafts.beforeHistory("a"))
    }

    @Test fun evictsOnlyLeastRecentlyWrittenWorkspaceAtCapacity() {
        val drafts = ShellWorkspaceDrafts()
        repeat(8) { drafts.setInput("p$it", "input $it") }
        drafts.setInput("p0", "most recent")
        drafts.setInput("p8", "new")
        assertEquals("", drafts.input("p1"))
        assertEquals("most recent", drafts.input("p0"))
        assertEquals("new", drafts.input("p8"))
        assertEquals("", ShellWorkspaceDrafts().input("p0"))
    }
}
