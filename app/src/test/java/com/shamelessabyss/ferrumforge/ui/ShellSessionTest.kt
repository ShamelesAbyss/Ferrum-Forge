package com.shamelessabyss.ferrumforge.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShellSessionTest {
    @Test fun parsesQuotedPathsAndRejectsMultilineOrUnfinishedCommands() {
        assertEquals(listOf("cat", "src/My Notes.rs"), parseShellCommand("cat 'src/My Notes.rs'"))
        assertEquals(listOf("cat", "src\\main.rs"), parseShellCommand("cat src\\main.rs"))
        assertNull(parseShellCommand("cat \"unfinished"))
        assertNull(parseShellCommand("ls\ncat main.rs"))
        assertEquals(listOf("ls", "|", "pwd"), parseShellCommand("ls | pwd"))
    }

    @Test fun keepsRelativeResolutionWithinTheWorkspace() {
        assertEquals("src/main.rs", resolveShellPath("src", "main.rs"))
        assertEquals("Cargo.toml", resolveShellPath("src", "../Cargo.toml"))
        assertEquals("main.rs", resolveShellPath("src", "\\main.rs"))
        assertEquals("src/main.rs", resolveShellPath("docs", "/workspace/src/main.rs"))
        assertEquals("", resolveShellPath("src", "/workspace"))
        assertNull(resolveShellPath("src", "/workspace/../outside"))
        assertNull(resolveShellPath("src", "../../other"))
        assertNull(resolveShellPath("", "src/\u0000bad"))
    }

    @Test fun longFileOutputAndRepeatedCommandsCannotGrowTheTranscriptUnbounded() {
        var transcript: List<String> = emptyList()
        repeat(350) { transcript = appendShellOutput(transcript, "ls", "file.rs") }
        assertTrue(transcript.size <= 240)
        transcript = appendShellOutput(transcript, "cat main.rs", "A".repeat(70_000))
        assertTrue(transcript.last().contains("Output clipped"))
        assertTrue(transcript.sumOf { it.length + 1 } <= 24 * 1024)
    }
}
