package com.shamelessabyss.ferrumforge.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

private val editorTextExtensions = setOf("rs", "toml", "md", "txt", "json", "yaml", "yml", "xml", "csv", "sh", "html", "css", "js", "ts")

@Composable
internal fun ProjectFileTabs(
    projectFolder: String?,
    availableFiles: List<String>,
    openFiles: List<String>,
    activeFile: String,
    onOpenFile: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onCreateFile: (String) -> Unit,
    isBusy: Boolean
) {
    var filePickerVisible by rememberSaveable(projectFolder) { mutableStateOf(false) }
    var createFileVisible by rememberSaveable(projectFolder) { mutableStateOf(false) }
    var newFilePath by rememberSaveable(projectFolder) { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TextButton(onClick = { filePickerVisible = true }, enabled = !isBusy) { Text("Files") }
            TextButton(onClick = { createFileVisible = true }, enabled = projectFolder != null && !isBusy) { Text("New file") }
        }
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            openFiles.forEach { path ->
                Row {
                    TextButton(
                        onClick = { onOpenFile(path) },
                        enabled = !isBusy,
                        modifier = Modifier.semantics {
                            contentDescription = "Open tab $path"
                            selected = path == activeFile
                        }
                    ) {
                        Text(
                            path,
                            color = if (path == activeFile) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    if (openFiles.size > 1) {
                        TextButton(
                            onClick = { onCloseTab(path) },
                            enabled = !isBusy,
                            modifier = Modifier.semantics { contentDescription = "Close tab $path" }
                        ) { Text("×") }
                    }
                }
            }
        }
    }

    if (filePickerVisible) {
        val selectableFiles = availableFiles.filter(::isEditorTextFile)
        AlertDialog(
            onDismissRequest = { filePickerVisible = false },
            title = { Text("Project files") },
            text = {
                if (selectableFiles.isEmpty()) {
                    Text("No supported text files are available.")
                } else {
                    LazyColumn(Modifier.heightIn(max = 420.dp)) {
                        items(selectableFiles, key = { it }) { path ->
                            TextButton(
                                onClick = {
                                    filePickerVisible = false
                                    onOpenFile(path)
                                },
                                enabled = !isBusy,
                                modifier = Modifier.padding(vertical = 2.dp)
                            ) { Text(path, maxLines = 1) }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { filePickerVisible = false }) { Text("Done") } }
        )
    }

    if (createFileVisible) {
        AlertDialog(
            onDismissRequest = { createFileVisible = false },
            title = { Text("Create project file") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Create an app-private text file. Use a relative path such as src/helper.rs.")
                    OutlinedTextField(
                        value = newFilePath,
                        onValueChange = { newFilePath = it },
                        label = { Text("Relative file path") },
                        singleLine = true
                    )
                    Text(
                        "Cargo.toml, src/main.rs, and README.md are protected. Maximum file size: 256 KiB.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val path = newFilePath.trim()
                        createFileVisible = false
                        newFilePath = ""
                        onCreateFile(path)
                    },
                    enabled = newFilePath.isNotBlank() && projectFolder != null && !isBusy
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { createFileVisible = false }) { Text("Cancel") } }
        )
    }
}

internal fun isEditorTextFile(path: String): Boolean =
    path.substringAfterLast('/', path).substringAfterLast('.', "").lowercase() in editorTextExtensions
