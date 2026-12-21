package com.shamelessabyss.ferrumforge.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Bundled, author-controlled paths only. Import service handles staging and unique project names. */
internal object AcademyStarter {
    const val CHALLENGE_ID = "stockroom-planner"
    private data class Template(val folder: String, val paths: List<String>)
    private val projectPaths =
        listOf("Cargo.toml", "README.md", "src/lib.rs", "src/main.rs", "tests/contract.rs", "reference/lib.rs")
    private val templates = mapOf(
        CHALLENGE_ID to Template("stockroom", listOf("Cargo.toml", "README.md", "src/inventory.rs", "src/main.rs")),
        "rail-dispatch" to Template("rail-dispatch", projectPaths),
        "tide-alert" to Template("tide-alert", projectPaths),
        "forge-queue" to Template("forge-queue", projectPaths)
    )

    fun hasStarter(challengeId: String): Boolean = challengeId in templates

    suspend fun createStockroomCopy(context: Context): LocalProject = createCopy(context, CHALLENGE_ID)

    suspend fun createCopy(context: Context, challengeId: String): LocalProject = withContext(Dispatchers.IO) {
        val template = requireNotNull(templates[challengeId]) { "This challenge has no bundled starter." }
        val archive = ByteArrayOutputStream()
        ZipOutputStream(archive).use { zip ->
            for (path in template.paths) {
                zip.putNextEntry(ZipEntry(path))
                context.assets.open("academy/starters/${template.folder}/$path").use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
        LocalProjectStore.importProject(
            context, ByteArrayInputStream(archive.toByteArray()), "${template.folder}-workshop"
        ).getOrThrow()
    }
}
