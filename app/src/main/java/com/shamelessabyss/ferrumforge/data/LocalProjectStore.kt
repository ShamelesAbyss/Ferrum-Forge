package com.shamelessabyss.ferrumforge.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object LocalProjectStore {
    private const val PROJECTS_DIR = "projects"
    private const val DRAFTS_DIR = "drafts"

    suspend fun createProject(context: Context, requestedName: String): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = requestedName.trim()
                .replace(Regex("[^A-Za-z0-9_-]+"), "-")
                .trim('-')
                .take(48)
                .ifBlank { "rust-project" }
            val appRoot = context.filesDir.canonicalFile
            val root = File(appRoot, PROJECTS_DIR)
            check(root.exists() || root.mkdirs())
            val canonicalRoot = root.canonicalFile
            require(canonicalRoot.path.startsWith(appRoot.path + File.separator))
            val project = File(canonicalRoot, safeName).canonicalFile
            require(project.path.startsWith(canonicalRoot.path + File.separator))
            require(!project.exists()) { "A project named $safeName already exists." }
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
            project
        }
    }

    suspend fun listProjects(context: Context): List<LocalProject> = withContext(Dispatchers.IO) {
        File(context.filesDir, PROJECTS_DIR)
            .listFiles()
            .orEmpty()
            .filter { it.isDirectory && File(it, "Cargo.toml").isFile }
            .map { LocalProject(it.name, it.absolutePath, it.lastModified()) }
            .sortedByDescending { it.modifiedAtMillis }
    }

    suspend fun readMain(context: Context, project: LocalProject): String = withContext(Dispatchers.IO) {
        val root = File(project.folder).canonicalFile
        val projectsRoot = File(context.filesDir, PROJECTS_DIR).canonicalFile
        require(root.path.startsWith(projectsRoot.path + File.separator))
        File(root, "src/main.rs").takeIf { it.isFile }?.readText(Charsets.UTF_8).orEmpty()
    }

    suspend fun saveProjectMain(context: Context, projectFolder: String, source: String) = withContext(Dispatchers.IO) {
        val projectsRoot = File(context.filesDir, PROJECTS_DIR).canonicalFile
        val root = File(projectFolder).canonicalFile
        require(root.path.startsWith(projectsRoot.path + File.separator))
        val sourceFile = File(root, "src/main.rs").canonicalFile
        require(sourceFile.path.startsWith(root.path + File.separator))
        sourceFile.writeText(source, Charsets.UTF_8)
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
}
