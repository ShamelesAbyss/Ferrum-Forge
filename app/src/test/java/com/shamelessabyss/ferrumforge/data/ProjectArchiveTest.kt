package com.shamelessabyss.ferrumforge.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.RandomAccessFile
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ProjectArchiveTest {
    @Test
    fun exportAndImportRoundTripPreservesFilesAndCountsStreamedBytesExactly() {
        withTempDirectory { root ->
            val project = File(root, "project").apply { mkdirs() }
            File(project, "Cargo.toml").writeText("[package]\nname = \"sample\"\n", Charsets.UTF_8)
            File(project, "README.md").writeText("A local Cargo project.\n", Charsets.UTF_8)
            File(project, "src").mkdirs()
            File(project, "src/main.rs").writeText("fn main() { println!(\"hello\"); }\n", Charsets.UTF_8)
            File(project, ".git").mkdirs()
            File(project, ".git/config").writeText("must not be exported")
            File(project, "target/debug").mkdirs()
            File(project, "target/debug/output").writeText("must not be exported")

            val expectedBytes = listOf("Cargo.toml", "README.md", "src/main.rs")
                .sumOf { File(project, it).length() }
            val archive = ByteArrayOutputStream()
            val exported = ProjectArchive.exportProject(project, archive)
            val restored = File(root, "restored")
            val imported = ProjectArchive.extractProject(ByteArrayInputStream(archive.toByteArray()), restored)

            assertEquals(3, exported.fileCount)
            assertEquals(expectedBytes, exported.uncompressedBytes)
            assertEquals(exported, imported)
            assertEquals(File(project, "Cargo.toml").readText(), File(restored, "Cargo.toml").readText())
            assertEquals(File(project, "src/main.rs").readText(), File(restored, "src/main.rs").readText())
            assertFalse(File(restored, ".git/config").exists())
            assertFalse(File(restored, "target/debug/output").exists())
        }
    }

    @Test
    fun extractionRejectsParentTraversalBeforeWritingOutsideStagingRoot() {
        withTempDirectory { root ->
            val staging = File(root, "staging")
            val archive = zipOf("../escaped.txt" to "not written")

            assertThrows(IllegalArgumentException::class.java) {
                ProjectArchive.extractProject(ByteArrayInputStream(archive), staging)
            }
            assertFalse(File(root, "escaped.txt").exists())
        }
    }

    @Test
    fun exportRejectsAnIndividualFileOverTheEntryLimit() {
        withTempDirectory { root ->
            val project = File(root, "project").apply { mkdirs() }
            File(project, "Cargo.toml").writeText("[package]\n", Charsets.UTF_8)
            val oversized = File(project, "large.bin")
            RandomAccessFile(oversized, "rw").use { it.setLength(ProjectArchive.MAX_ENTRY_BYTES + 1) }

            assertThrows(IllegalArgumentException::class.java) {
                ProjectArchive.exportProject(project, ByteArrayOutputStream())
            }
        }
    }

    @Test
    fun exportRejectsAggregateSizeOverTheProjectLimit() {
        withTempDirectory { root ->
            val project = File(root, "project").apply { mkdirs() }
            File(project, "Cargo.toml").writeText("[package]\n", Charsets.UTF_8)
            repeat(4) { index ->
                val file = File(project, "part-$index.bin")
                RandomAccessFile(file, "rw").use { it.setLength(ProjectArchive.MAX_ENTRY_BYTES) }
            }

            assertThrows(IllegalArgumentException::class.java) {
                ProjectArchive.exportProject(project, ByteArrayOutputStream())
            }
        }
    }

    @Test
    fun extractionRejectsAnEntryWhoseExpandedSizeExceedsTheLimit() {
        withTempDirectory { root ->
            val oversizedBytes = ByteArray((ProjectArchive.MAX_ENTRY_BYTES + 1).toInt())
            val archive = zipOf("large.bin" to oversizedBytes)

            assertThrows(IllegalArgumentException::class.java) {
                ProjectArchive.extractProject(ByteArrayInputStream(archive), File(root, "staging"))
            }
        }
    }

    @Test
    fun entryValidationRejectsAbsoluteAndWindowsTraversalPaths() {
        assertThrows(IllegalArgumentException::class.java) { ProjectArchive.validateEntryName("/rooted.txt") }
        assertThrows(IllegalArgumentException::class.java) { ProjectArchive.validateEntryName("..\\outside.txt") }
        assertTrue(ProjectArchive.validateEntryName("src/main.rs") == "src/main.rs")
    }

    private fun zipOf(vararg entries: Pair<String, Any>): ByteArray {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { zip ->
            entries.forEach { (name, content) ->
                zip.putNextEntry(ZipEntry(name))
                when (content) {
                    is ByteArray -> zip.write(content)
                    is String -> zip.write(content.toByteArray(Charsets.UTF_8))
                    else -> error("Unsupported test ZIP content type")
                }
                zip.closeEntry()
            }
        }
        return bytes.toByteArray()
    }

    private fun withTempDirectory(block: (File) -> Unit) {
        val root = Files.createTempDirectory("ferrum-archive-test").toFile()
        try {
            block(root)
        } finally {
            root.deleteRecursively()
        }
    }
}
