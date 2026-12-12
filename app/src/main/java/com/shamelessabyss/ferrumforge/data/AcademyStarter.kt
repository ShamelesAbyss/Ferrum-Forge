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
    private val paths = listOf("Cargo.toml", "README.md", "src/inventory.rs", "src/main.rs")

    suspend fun createStockroomCopy(context: Context): LocalProject = withContext(Dispatchers.IO) {
        val archive = ByteArrayOutputStream()
        ZipOutputStream(archive).use { zip ->
            for (path in paths) {
                zip.putNextEntry(ZipEntry(path))
                context.assets.open("academy/starters/stockroom/$path").use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
        LocalProjectStore.importProject(
            context, ByteArrayInputStream(archive.toByteArray()), "stockroom-workshop"
        ).getOrThrow()
    }
}
