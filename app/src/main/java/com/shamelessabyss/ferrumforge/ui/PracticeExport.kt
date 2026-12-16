package com.shamelessabyss.ferrumforge.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class PracticeExport(val status: String?, val save: () -> Unit)

@Composable
internal fun rememberPracticeExport(assetPath: String, filename: String): PracticeExport {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var exportStatus by rememberSaveable { mutableStateOf<String?>(null) }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        context.assets.open(assetPath).use { source ->
                            val destination = context.contentResolver.openOutputStream(uri)
                                ?: throw IOException("No writable document")
                            destination.use { source.copyTo(it) }
                        }
                    }
                    exportStatus = "Starter and five tests saved."
                } catch (_: IOException) {
                    exportStatus = "Could not save the starter. Choose another location and try again."
                } catch (_: SecurityException) {
                    exportStatus = "The selected location is not writable. Choose another location."
                }
            }
        }
    }
    return PracticeExport(exportStatus) {
        exportStatus = null
        export.launch(filename)
    }
}
