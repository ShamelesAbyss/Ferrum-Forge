package com.shamelessabyss.ferrumforge.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class ProjectFileSearchTest {
    private val paths = listOf("docs/main.rs.backup.md", "src/main.rs", "tests/maincase.rs",
        "README.md", "images/main.png", "src/UPPER.RS", "src/main.rs")

    @Test fun blankFilterPreservesSupportedUniqueProjectOrder() {
        assertEquals(listOf("docs/main.rs.backup.md", "src/main.rs", "tests/maincase.rs", "README.md", "src/UPPER.RS"),
            findEditorProjectFiles(paths, "   "))
    }

    @Test fun ranksExactNameBeforePrefixAndPathMatches() {
        assertEquals(listOf("src/main.rs", "docs/main.rs.backup.md"), findEditorProjectFiles(paths, "MAIN.RS"))
        assertEquals(listOf("src/main.rs", "docs/main.rs.backup.md", "tests/maincase.rs"), findEditorProjectFiles(paths, "main"))
    }

    @Test fun eachTokenMustMatchSomewhereInThePath() {
        assertEquals(listOf("src/UPPER.RS"), findEditorProjectFiles(paths, "SRC   upper"))
        assertEquals(emptyList<String>(), findEditorProjectFiles(paths, "src readme"))
    }
}
