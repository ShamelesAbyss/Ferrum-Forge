package com.shamelessabyss.ferrumforge.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.FileAlreadyExistsException
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.StandardOpenOption
import java.nio.file.StandardCopyOption
import java.util.Locale
import java.util.PriorityQueue
import java.util.UUID

data class ProjectFileListing(val paths: List<String>, val truncated: Boolean)

object LocalProjectStore {
    private const val PROJECTS_DIR = "projects"
    private const val DRAFTS_DIR = "drafts"
    private const val IMPORTS_DIR = ".project-imports"
    private const val MAX_PROJECT_FILE_PATH_LENGTH = 512
    private val MAX_PROJECT_FILE_BYTES = MAX_EDITABLE_SOURCE_BYTES.toLong()
    private val editorWriteLock = Mutex()
    private val allowedProjectFileExtensions = setOf(
        "rs", "toml", "md", "txt", "json", "yaml", "yml", "xml", "csv", "sh", "html", "css", "js", "ts"
    )
    private val protectedNewProjectPaths = setOf("Cargo.toml", "src/main.rs", "README.md")
    private val importLock = Any()

    suspend fun createProject(
        context: Context, requestedName: String, initialSource: String? = null
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val root = projectsRoot(context)
            val safeName = sanitizeProjectName(requestedName)
            val project = File(root, safeName).canonicalFile
            require(project.path.startsWith(root.path + File.separator))
            require(!project.exists()) { "A project named $safeName already exists." }
            val source = initialSource ?: "fn main() {\n    println!(\"Hello from $safeName!\");\n}\n"
            require(source.toByteArray(Charsets.UTF_8).size.toLong() <= MAX_PROJECT_FILE_BYTES) {
                "Project source exceeds the 256 KiB edit limit."
            }
            check(project.mkdirs()) { "Could not create the project directory." }
            File(project, "src").mkdirs()
            File(project, "Cargo.toml").writeText(
                "[package]\nname = \"${safeName.replace('-', '_')}\"\nversion = \"0.1.0\"\nedition = \"2024\"\n\n[dependencies]\n",
                Charsets.UTF_8
            )
            File(project, "src/main.rs").writeText(source, Charsets.UTF_8)
            File(project, "README.md").writeText("# $safeName\n\nA Rust project created in Ferrum Forge.\n", Charsets.UTF_8)
            ForgeDatabase.get(context).projectMetadataDao().upsert(
                ProjectMetadataEntity(project.absolutePath, safeName, project.lastModified())
            )
            project
        }
    }

    internal suspend fun createLessonCopy(context: Context, lesson: RustLesson): Result<File> {
        val name = "lesson-${lesson.id.take(25)}-${UUID.randomUUID().toString().take(8)}"
        return createProject(context, name, initialSource = lesson.example)
    }

    suspend fun listProjects(context: Context): List<LocalProject> = withContext(Dispatchers.IO) {
        val root = projectsRoot(context)
        val entries = root.listFiles() ?: error("Could not read the projects directory.")
        val discovered = entries
            .filter { it.isDirectory && !Files.isSymbolicLink(it.toPath()) && File(it, "Cargo.toml").isFile }
            .map { it.canonicalFile }
        val dao = ForgeDatabase.get(context).projectMetadataDao()
        val current = discovered.map { folder ->
            ProjectMetadataEntity(
                folder = folder.absolutePath,
                name = folder.name,
                modifiedAtMillis = folder.lastModified()
            )
        }
        dao.reconcileProjects(current)
        dao.listAll().map { LocalProject(it.name, it.folder, it.modifiedAtMillis, it.isFavorite) }
    }

    suspend fun listProjectFiles(context: Context, projectFolder: String): ProjectFileListing = withContext(Dispatchers.IO) {
        val root = safeProjectRoot(context, projectFolder)
        val ordering = compareBy<String> {
            when (it) {
                "Cargo.toml" -> 0
                "src/main.rs" -> 1
                else -> 2
            }
        }.thenBy { it }
        val retained = PriorityQueue<String>(300, ordering.reversed())
        var totalFiles = 0
        root.walkTopDown()
            .onEnter { directory ->
                directory == root || (!Files.isSymbolicLink(directory.toPath()) &&
                    directory.canonicalPath.startsWith(root.path + File.separator))
            }
            .filter { file -> file.isFile && !Files.isSymbolicLink(file.toPath()) }
            .map { file -> root.toPath().relativize(file.toPath()).toString().replace(File.separatorChar, '/') }
            .forEach { path ->
                totalFiles += 1
                if (retained.size < 300) {
                    retained.add(path)
                } else if (ordering.compare(path, retained.peek()) < 0) {
                    retained.remove()
                    retained.add(path)
                }
            }
        ProjectFileListing(paths = retained.sortedWith(ordering), truncated = totalFiles > 300)
    }

    suspend fun readMain(context: Context, project: LocalProject): String = withContext(Dispatchers.IO) {
        val root = safeProjectRoot(context, project.folder)
        val sourceFile = File(root, "src/main.rs").canonicalFile
        require(sourceFile.path.startsWith(root.path + File.separator)) {
            "Project source resolves outside app-private storage."
        }
        require(sourceFile.isFile) { "Project is missing src/main.rs." }
        require(sourceFile.length() <= MAX_PROJECT_FILE_BYTES) { "Project file exceeds the 256 KiB edit limit." }
        sourceFile.readText(Charsets.UTF_8)
    }

    suspend fun readProjectText(
        context: Context,
        projectFolder: String,
        relativePath: String,
        maxBytes: Long = 256L * 1024L
    ): String = withContext(Dispatchers.IO) {
        val root = safeProjectRoot(context, projectFolder)
        val normalized = relativePath.replace('\\', '/')
        require(normalized.isNotBlank() && !normalized.startsWith('/') && !normalized.contains('\u0000')) {
            "Project path must be relative."
        }
        require(normalized.split('/').none { it.isBlank() || it == "." || it == ".." }) {
            "Project path contains an unsupported segment."
        }
        val file = File(root, normalized).canonicalFile
        require(file.path.startsWith(root.path + File.separator)) {
            "Project file resolves outside app-private storage."
        }
        require(file.isFile) { "Project file does not exist: $normalized" }
        require(file.length() <= maxBytes) { "Project file exceeds the shell's 256 KiB read limit." }
        file.readText(Charsets.UTF_8)
    }

    /** Creates a new text/source file inside a project without replacing an existing file. */
    suspend fun createProjectFile(
        context: Context,
        projectFolder: String,
        relativePath: String,
        content: String = ""
    ): File = withContext(Dispatchers.IO) {
        val root = safeProjectRoot(context, projectFolder)
        val normalized = validateEditableProjectPath(relativePath)
        require(normalized !in protectedNewProjectPaths) {
            "Required project files cannot be created through the new-file operation."
        }
        val bytes = content.toByteArray(Charsets.UTF_8)
        require(bytes.size.toLong() <= MAX_PROJECT_FILE_BYTES) { "Project file exceeds the 256 KiB edit limit." }

        val file = resolveEditableProjectFile(root, normalized, createParents = true)
        require(!Files.exists(file.toPath(), LinkOption.NOFOLLOW_LINKS)) { "Project file already exists: $normalized" }
        try {
            Files.newOutputStream(
                file.toPath(),
                StandardOpenOption.CREATE_NEW,
                StandardOpenOption.WRITE
            ).use { it.write(bytes) }
        } catch (_: FileAlreadyExistsException) {
            throw IllegalArgumentException("Project file already exists: $normalized")
        }
        file.canonicalFile
    }

    /** Saves a bounded UTF-8 text/source file, replacing only an existing regular project file. */
    suspend fun saveProjectText(
        context: Context,
        projectFolder: String,
        relativePath: String,
        content: String
    ) = withContext(Dispatchers.IO) {
        val root = safeProjectRoot(context, projectFolder)
        val normalized = validateEditableProjectPath(relativePath)
        val bytes = content.toByteArray(Charsets.UTF_8)
        require(bytes.size.toLong() <= MAX_PROJECT_FILE_BYTES) { "Project file exceeds the 256 KiB edit limit." }

        val file = resolveEditableProjectFile(root, normalized, createParents = false)
        require(file.isFile) { "Project file does not exist: $normalized" }
        editorWriteLock.withLock { writeProjectFileAtomically(file, bytes) }
    }

    suspend fun saveProjectMain(context: Context, projectFolder: String, source: String) =
        saveProjectText(context, projectFolder, "src/main.rs", source)

    internal suspend fun setFavorite(context: Context, projectFolder: String, isFavorite: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val folder = safeProjectRoot(context, projectFolder)
                val dao = ForgeDatabase.get(context).projectMetadataDao()
                val updated = dao.setFavorite(folder.absolutePath, isFavorite)
                if (updated == 0) {
                    dao.upsert(ProjectMetadataEntity(folder.absolutePath, folder.name, folder.lastModified(), isFavorite))
                }
            }
        }

    internal suspend fun exportProject(context: Context, projectFolder: String, destination: OutputStream): Result<ProjectArchive.Summary> =
        withContext(Dispatchers.IO) {
            runCatching {
                ProjectArchive.exportProject(safeProjectRoot(context, projectFolder), destination)
            }
        }

    suspend fun importProject(context: Context, source: InputStream, requestedName: String): Result<LocalProject> =
        withContext(Dispatchers.IO) {
            runCatching {
                val imported = synchronized(importLock) {
                    val appRoot = context.filesDir.canonicalFile
                    val projects = projectsRoot(context)
                    val importsRoot = File(appRoot, IMPORTS_DIR)
                    check(importsRoot.exists() || importsRoot.mkdirs()) { "Could not create import staging directory." }
                    val canonicalImportsRoot = importsRoot.canonicalFile
                    require(canonicalImportsRoot.path.startsWith(appRoot.path + File.separator))
                    val staging = File(canonicalImportsRoot, UUID.randomUUID().toString()).canonicalFile
                    require(staging.path.startsWith(canonicalImportsRoot.path + File.separator))
                    try {
                        ProjectArchive.extractProject(source, staging)
                        require(File(staging, "Cargo.toml").isFile) {
                            "Archive must contain a top-level Cargo.toml file."
                        }
                        val baseName = sanitizeProjectName(requestedName)
                        val name = uniqueProjectName(projects, baseName)
                        val destination = File(projects, name)
                        try {
                            Files.move(staging.toPath(), destination.toPath(), StandardCopyOption.ATOMIC_MOVE)
                        } catch (_: AtomicMoveNotSupportedException) {
                            Files.move(staging.toPath(), destination.toPath())
                        }
                        val canonicalDestination = destination.canonicalFile
                        require(canonicalDestination.path.startsWith(projects.path + File.separator))
                        val modifiedAt = canonicalDestination.lastModified()
                        LocalProject(name, canonicalDestination.absolutePath, modifiedAt)
                    } finally {
                        if (staging.exists()) staging.deleteRecursively()
                    }
                }
                ForgeDatabase.get(context).projectMetadataDao().upsert(
                    ProjectMetadataEntity(imported.folder, imported.name, imported.modifiedAtMillis)
                )
                imported
            }
        }

    suspend fun saveDraft(context: Context, source: String) = withContext(Dispatchers.IO) {
        require(sourceFitsEditor(source)) { "Draft exceeds the 256 KiB edit limit." }
        val folder = File(context.filesDir, DRAFTS_DIR)
        editorWriteLock.withLock {
            check(folder.isDirectory || folder.mkdirs())
            writeProjectFileAtomically(File(folder, "main.rs"), source.toByteArray(Charsets.UTF_8))
        }
    }

    suspend fun readDraft(context: Context): String = withContext(Dispatchers.IO) {
        val file = File(context.filesDir, "$DRAFTS_DIR/main.rs")
        if (!file.exists()) return@withContext "fn main() {\n    println!(\"Forge your first idea.\");\n}\n"
        require(file.isFile && file.length() <= MAX_PROJECT_FILE_BYTES) { "Saved draft cannot be opened safely." }
        file.readText(Charsets.UTF_8)
    }

    private fun projectsRoot(context: Context): File {
        val appRoot = context.filesDir.canonicalFile
        val projects = File(appRoot, PROJECTS_DIR)
        check(projects.exists() || projects.mkdirs()) { "Could not create projects directory." }
        val canonicalProjects = projects.canonicalFile
        require(canonicalProjects.path.startsWith(appRoot.path + File.separator))
        return canonicalProjects
    }

    private fun safeProjectRoot(context: Context, projectFolder: String): File {
        val projects = projectsRoot(context)
        val project = File(projectFolder).canonicalFile
        require(project.path.startsWith(projects.path + File.separator)) { "Project is outside app-private storage." }
        require(project.isDirectory && File(project, "Cargo.toml").isFile) { "Project is missing its Cargo.toml file." }
        return project
    }

    private fun validateEditableProjectPath(relativePath: String): String {
        require(relativePath.length in 1..MAX_PROJECT_FILE_PATH_LENGTH) {
            "Project path must be between 1 and $MAX_PROJECT_FILE_PATH_LENGTH characters."
        }
        val normalized = relativePath.replace('\\', '/')
        require(!normalized.startsWith('/') && !normalized.contains('\u0000') && !Regex("^[A-Za-z]:").containsMatchIn(normalized)) {
            "Project path must be relative."
        }
        val segments = normalized.split('/')
        require(segments.none { it.isBlank() || it == "." || it == ".." || it.contains(':') }) {
            "Project path contains an unsupported segment."
        }
        val extension = segments.last().substringAfterLast('.', "").lowercase(Locale.ROOT)
        require(extension in allowedProjectFileExtensions) { "Unsupported project text-file extension." }
        return segments.joinToString("/")
    }

    private fun resolveEditableProjectFile(root: File, normalizedPath: String, createParents: Boolean): File {
        val segments = normalizedPath.split('/')
        var current = root
        segments.forEachIndexed { index, segment ->
            val next = File(current, segment)
            require(!Files.isSymbolicLink(next.toPath())) { "Symbolic links are not supported in project paths." }
            if (index < segments.lastIndex) {
                if (createParents && !next.exists()) {
                    check(next.mkdir() || next.isDirectory) { "Could not create project directory: $segment" }
                }
                require(next.isDirectory) { "Project path parent is not a directory: $segment" }
            }
            val canonical = next.canonicalFile
            require(canonical.path.startsWith(root.path + File.separator)) {
                "Project file resolves outside app-private storage."
            }
            current = canonical
        }
        return current
    }

    private fun writeProjectFileAtomically(file: File, bytes: ByteArray) {
        val parent = file.parentFile ?: error("Project file has no parent directory.")
        val temporary = Files.createTempFile(parent.toPath(), ".forge-edit-", ".tmp").toFile()
        try {
            FileOutputStream(temporary).use { stream ->
                stream.write(bytes)
                stream.fd.sync()
            }
            try {
                Files.move(
                    temporary.toPath(), file.toPath(),
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING
                )
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(temporary.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
        } finally {
            if (temporary.exists()) temporary.delete()
        }
    }

    private fun sanitizeProjectName(requestedName: String): String = requestedName
        .substringAfterLast('/')
        .substringAfterLast('\\')
        .removeSuffix(".zip")
        .trim()
        .replace(Regex("[^A-Za-z0-9_-]+"), "-")
        .trim('-')
        .take(48)
        .ifBlank { "rust-project" }

    private fun uniqueProjectName(projectsRoot: File, baseName: String): String {
        if (!File(projectsRoot, baseName).exists()) return baseName
        for (suffix in 2..9999) {
            val candidate = "${baseName.take(43)}-$suffix"
            if (!File(projectsRoot, candidate).exists()) return candidate
        }
        error("Could not choose a unique project name.")
    }
}
