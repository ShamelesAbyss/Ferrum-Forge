package com.shamelessabyss.ferrumforge.data

import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ProjectArchiveLimitTest {
    @Test
    fun extractionRejectsMoreThanTheEntryCountLimit() {
        withTempDirectory { root ->
            val archive = ByteArrayOutputStream().also { bytes ->
                ZipOutputStream(bytes).use { zip ->
                    repeat(ProjectArchive.MAX_ENTRIES + 1) { index ->
                        zip.putNextEntry(ZipEntry("entry-$index.txt"))
                        zip.closeEntry()
                    }
                }
            }.toByteArray()

            assertThrows(IllegalArgumentException::class.java) {
                ProjectArchive.extractProject(ByteArrayInputStream(archive), File(root, "staging"))
            }
        }
    }

    @Test
    fun extractionRejectsAggregateExpandedSizeOverTheProjectLimit() {
        withTempDirectory { root ->
            val archive = ByteArrayOutputStream().also { bytes ->
                ZipOutputStream(bytes).use { zip ->
                    val fileBytes = ByteArray(ProjectArchive.MAX_ENTRY_BYTES.toInt())
                    repeat(4) { index ->
                        zip.putNextEntry(ZipEntry("part-$index.bin"))
                        zip.write(fileBytes)
                        zip.closeEntry()
                    }
                    zip.putNextEntry(ZipEntry("one-byte-too-many.bin"))
                    zip.write(1)
                    zip.closeEntry()
                }
            }.toByteArray()

            assertThrows(IllegalArgumentException::class.java) {
                ProjectArchive.extractProject(ByteArrayInputStream(archive), File(root, "staging"))
            }
        }
    }

    private fun withTempDirectory(block: (File) -> Unit) {
        val root = Files.createTempDirectory("ferrum-archive-limit-test").toFile()
        try {
            block(root)
        } finally {
            root.deleteRecursively()
        }
    }
}
