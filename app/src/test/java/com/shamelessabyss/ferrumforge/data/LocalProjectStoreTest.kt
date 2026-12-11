package com.shamelessabyss.ferrumforge.data

import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File
import java.nio.file.Files
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
class LocalProjectStoreTest {
    private val context = RuntimeEnvironment.getApplication()
    private val projectName = "store-test-${UUID.randomUUID()}"
    private lateinit var project: File

    @Before
    fun createProjectFixture() {
        val projects = File(context.filesDir, "projects")
        check(projects.exists() || projects.mkdirs())
        project = File(projects, projectName).apply { check(mkdirs()) }
        File(project, "Cargo.toml").writeText("[package]\nname = \"fixture\"\n")
        File(project, "README.md").writeText("fixture\n")
        File(project, "src").mkdirs()
        File(project, "src/main.rs").writeText("fn main() {}\n")
    }

    @After
    fun removeProjectFixture() {
        project.deleteRecursively()
    }

    @Test
    fun createsNestedRustAndTextFilesAndCanReadAndSaveThem() = runBlocking {
        LocalProjectStore.createProjectFile(context, project.absolutePath, "src/lib.rs", "pub fn answer() -> u8 { 42 }\n")
        LocalProjectStore.createProjectFile(context, project.absolutePath, "notes/editor/ideas.md", "first draft\n")

        assertEquals("pub fn answer() -> u8 { 42 }\n", LocalProjectStore.readProjectText(context, project.absolutePath, "src/lib.rs"))
        assertEquals("first draft\n", LocalProjectStore.readProjectText(context, project.absolutePath, "notes/editor/ideas.md"))

        LocalProjectStore.saveProjectText(context, project.absolutePath, "notes/editor/ideas.md", "revised draft\n")
        assertEquals("revised draft\n", LocalProjectStore.readProjectText(context, project.absolutePath, "notes/editor/ideas.md"))
    }

    @Test
    fun rejectsTraversalUnsupportedExtensionsAndOverlongPaths() = runBlocking {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { LocalProjectStore.createProjectFile(context, project.absolutePath, "../escaped.rs") }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { LocalProjectStore.createProjectFile(context, project.absolutePath, "assets/image.bin") }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { LocalProjectStore.createProjectFile(context, project.absolutePath, "a".repeat(513) + ".txt") }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { LocalProjectStore.createProjectFile(context, project.absolutePath, "large.txt", "x".repeat(256 * 1024 + 1)) }
        }
        assertFalse(File(project.parentFile, "escaped.rs").exists())
    }

    @Test
    fun refusesExistingAndRequiredProjectFilesThroughNewFileOperation() = runBlocking {
        File(project, "notes.txt").writeText("keep me")

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { LocalProjectStore.createProjectFile(context, project.absolutePath, "notes.txt", "overwrite") }
        }
        listOf("Cargo.toml", "src/main.rs", "README.md").forEach { protectedPath ->
            assertThrows(IllegalArgumentException::class.java) {
                runBlocking { LocalProjectStore.createProjectFile(context, project.absolutePath, protectedPath, "replace") }
            }
        }
        assertEquals("keep me", File(project, "notes.txt").readText())
        assertEquals("fn main() {}\n", File(project, "src/main.rs").readText())
    }

    @Test
    fun rejectedOversizeDraftKeepsPreviousSource() = runBlocking {
        LocalProjectStore.saveDraft(context, "fn main() {}\n")
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { LocalProjectStore.saveDraft(context, "é".repeat(128 * 1024 + 1)) }
        }
        assertEquals("fn main() {}\n", LocalProjectStore.readDraft(context))
    }

    @Test
    fun refusesSymlinkedProjectPath() = runBlocking {
        val outside = Files.createTempDirectory("forge-outside").toFile()
        try {
            Files.createSymbolicLink(File(project, "linked").toPath(), outside.toPath())
            assertThrows(IllegalArgumentException::class.java) {
                runBlocking { LocalProjectStore.createProjectFile(context, project.absolutePath, "linked/escaped.txt") }
            }
            assertFalse(File(outside, "escaped.txt").exists())
        } finally {
            outside.deleteRecursively()
        }
    }
}
