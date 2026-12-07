package com.shamelessabyss.ferrumforge.data

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Bounded ZIP I/O for local projects. No extracted path may escape the staging directory. */
internal object ProjectArchive {
    const val MAX_ENTRIES = 500
    const val MAX_ENTRY_BYTES = 5L * 1024L * 1024L
    const val MAX_TOTAL_BYTES = 20L * 1024L * 1024L
    private const val IO_BUFFER_BYTES = 8 * 1024

    data class Summary(val fileCount: Int, val uncompressedBytes: Long)

    fun exportProject(projectRoot: File, destination: OutputStream): Summary {
        require(!Files.isSymbolicLink(projectRoot.toPath())) { "Project root cannot be a symbolic link." }
        val root = projectRoot.canonicalFile
        require(root.isDirectory && File(root, "Cargo.toml").isFile) { "Not a Cargo project." }

        val files = root.walkTopDown()
            .onEnter { directory ->
                !Files.isSymbolicLink(directory.toPath()) &&
                    (directory == root || directory.name !in EXCLUDED_DIRECTORIES)
            }
            .filter { file -> file.isFile && !Files.isSymbolicLink(file.toPath()) }
            .toList()
        require(files.size <= MAX_ENTRIES) { "Project contains too many files to export." }

        var total = 0L
        var exported = 0
        ZipOutputStream(BufferedOutputStream(destination)).use { zip ->
            val buffer = ByteArray(IO_BUFFER_BYTES)
            for (file in files) {
                val canonicalFile = file.canonicalFile
                require(canonicalFile.path.startsWith(root.path + File.separator)) {
                    "Project contains a path outside its root."
                }
                val entryName = validateEntryName(file.relativeTo(root).invariantSeparatorsPath)
                require(canonicalFile.length() <= MAX_ENTRY_BYTES) {
                    "A project file exceeds the export size limit."
                }

                zip.putNextEntry(ZipEntry(entryName))
                FileInputStream(canonicalFile).use { input ->
                    var writtenForFile = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        writtenForFile += count
                        val nextTotal = total + count
                        require(writtenForFile <= MAX_ENTRY_BYTES && nextTotal <= MAX_TOTAL_BYTES) {
                            "Project changed or exceeded an export size limit while being read."
                        }
                        total = nextTotal
                        zip.write(buffer, 0, count)
                    }
                }
                zip.closeEntry()
                exported++
            }
        }
        return Summary(exported, total)
    }

    fun extractProject(source: InputStream, stagingRoot: File): Summary {
        require(!Files.isSymbolicLink(stagingRoot.toPath())) { "Staging directory cannot be a symbolic link." }
        val root = stagingRoot.canonicalFile
        require(root.exists() || root.mkdirs()) { "Could not create project staging directory." }
        require(root.isDirectory && root.listFiles().isNullOrEmpty()) { "Staging directory must be empty." }

        val files = mutableSetOf<String>()
        val directories = mutableSetOf<String>()
        var entryCount = 0
        var total = 0L
        ZipInputStream(BufferedInputStream(source)).use { zip ->
            val buffer = ByteArray(IO_BUFFER_BYTES)
            while (true) {
                val entry = zip.nextEntry ?: break
                entryCount++
                require(entryCount <= MAX_ENTRIES) { "Archive contains too many entries." }
                val name = validateEntryName(entry.name)
                val target = File(root, name.replace('/', File.separatorChar)).canonicalFile
                require(target.path.startsWith(root.path + File.separator)) {
                    "Archive path escapes the project directory."
                }

                if (entry.isDirectory) {
                    require(name !in files && directories.add(name)) {
                        "Archive contains a duplicate or conflicting directory."
                    }
                    require(target.exists() || target.mkdirs()) { "Could not create an archive directory." }
                    require(target.isDirectory) { "Archive directory conflicts with a file." }
                } else {
                    require(name !in directories && files.add(name)) {
                        "Archive contains a duplicate or conflicting file."
                    }
                    val parent = target.parentFile ?: error("Archive entry has no parent directory.")
                    require(parent.exists() || parent.mkdirs()) { "Could not create an archive directory." }
                    require(parent.isDirectory && target.path.startsWith(root.path + File.separator)) {
                        "Archive entry conflicts with an existing path."
                    }
                    require(!target.exists()) { "Archive contains conflicting paths." }

                    FileOutputStream(target).use { output ->
                        var entryBytes = 0L
                        while (true) {
                            val count = zip.read(buffer)
                            if (count < 0) break
                            entryBytes += count
                            val nextTotal = total + count
                            require(entryBytes <= MAX_ENTRY_BYTES && nextTotal <= MAX_TOTAL_BYTES) {
                                "Archive exceeds an uncompressed size limit."
                            }
                            total = nextTotal
                            output.write(buffer, 0, count)
                        }
                    }
                }
                zip.closeEntry()
            }
        }
        require(files.isNotEmpty()) { "Archive contains no files." }
        return Summary(files.size, total)
    }

    internal fun validateEntryName(rawName: String): String {
        require(rawName.isNotBlank()) { "Archive contains an empty path." }
        require(rawName.none { it.code < 0x20 || it.code == 0x7f }) {
            "Archive contains control characters in a path."
        }
        require('\\' !in rawName) { "Archive contains an invalid path separator." }
        require(!rawName.startsWith('/') && !Regex("^[A-Za-z]:").containsMatchIn(rawName)) {
            "Archive contains an absolute path."
        }
        val trimmed = rawName.removeSuffix("/")
        val segments = trimmed.split('/')
        require(segments.isNotEmpty() && segments.all { segment ->
            segment.isNotBlank() && segment != "." && segment != ".." && ':' !in segment
        }) { "Archive contains an unsafe path." }
        return segments.joinToString("/")
    }

    private val EXCLUDED_DIRECTORIES = setOf(".git", "target", "build", ".gradle")
}
