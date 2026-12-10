package com.shamelessabyss.ferrumforge.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.PriorityQueue
import java.util.UUID

data class ProjectFileListing(val paths: List<String>, val truncated: Boolean)

object LocalProjectStore {
    private const val PROJECTS_DIR = "projects"
    private const val DRAFTS_DIR = "drafts"
    private const val IMPORTS_DIR = ".project-imports"
    private val importLock = Any()

    suspend fun createProject(context: Context, requestedName: String): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val root = projectsRoot(context)
            val safeName = sanitizeProjectName(requestedName)
            val project = File(root, safeName).canonicalFile
            require(project.path.startsWith(root.path + File.separator))
            require(!project.exists()) { "A project named $safeName already exists." }
            check(project.mkdirs()) { "Could not create the project directory." }
            File(project, "src").mkdirs()
            File(project, "Cargo.toml").writeText(
                "[package]\nname = \"${safeName.replace('-', '_')}\"\nversion = \"0.1.0\"\nedition = \"2024\"\n\n[dependencies]\n",
                Charsets.UTF_8
            )
            File(project, "src/main.rs").writeText(
                "fn main() {\n    println!(\"Hello from $safeName!\");\n}\n",
                Charsets.UTF_8
            )
            File(project, "README.md").writeText("# $safeName\n\nA Rust project created in Ferrum Forge.\n", Charsets.UTF_8)
            ForgeDatabase.get(context).projectMetadataDao().upsert(
                ProjectMetadataEntity(project.absolutePath, safeName, project.lastModified())
            )
            project
        }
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

    suspend fun saveProjectMain(context: Context, projectFolder: String, source: String) = withContext(Dispatchers.IO) {
        val root = safeProjectRoot(context, projectFolder)
        val sourceFile = File(root, "src/main.rs").canonicalFile
        require(sourceFile.path.startsWith(root.path + File.separator))
        sourceFile.writeText(source, Charsets.UTF_8)
    }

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
        val folder = File(context.filesDir, DRAFTS_DIR)
        check(folder.exists() || folder.mkdirs())
        File(folder, "main.rs").writeText(source, Charsets.UTF_8)
    }

    suspend fun readDraft(context: Context): String = withContext(Dispatchers.IO) {
        File(context.filesDir, "$DRAFTS_DIR/main.rs")
            .takeIf { it.isFile }
            ?.readText(Charsets.UTF_8)
            ?: "fn main() {\n    println!(\"Forge your first idea.\");\n}\n"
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
