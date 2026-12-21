package com.shamelessabyss.ferrumforge.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private const val MAX_FILE_FILTER_LENGTH = 120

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
    var fileQuery by rememberSaveable(projectFolder) { mutableStateOf("") }
    var createFileVisible by rememberSaveable(projectFolder) { mutableStateOf(false) }
    var newFilePath by rememberSaveable(projectFolder) { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TextButton(onClick = { fileQuery = ""; filePickerVisible = true }, enabled = !isBusy) { Text("Files") }
            TextButton(onClick = { createFileVisible = true }, enabled = projectFolder != null && !isBusy) { Text("New file") }
        }
        Row(
            Modifier.horizontalScroll(rememberScrollState()).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            openFiles.forEach { path ->
                key(path) {
                    val active = path == activeFile
                    val requester = remember { BringIntoViewRequester() }
                    var positioned by remember { mutableStateOf(false) }
                    LaunchedEffect(active, positioned) {
                        if (active && positioned) requester.bringIntoView()
                    }
                    Row(
                        Modifier.bringIntoViewRequester(requester)
                            .onGloballyPositioned { if (!positioned) positioned = true }
                    ) {
                        TextButton(
                            onClick = { onOpenFile(path) },
                            enabled = !isBusy,
                            modifier = Modifier.widthIn(max = 188.dp).semantics {
                                contentDescription = "Open tab $path"
                                selected = active
                            }
                        ) {
                            Text(
                                path,
                                modifier = Modifier.clearAndSetSemantics {},
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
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
    }

    if (filePickerVisible) {
        val selectableFiles = remember(availableFiles, fileQuery) { findEditorProjectFiles(availableFiles, fileQuery) }
        fun choose(path: String) {
            if (isBusy) return
            filePickerVisible = false
            onOpenFile(path)
        }
        AlertDialog(
            onDismissRequest = { filePickerVisible = false },
            title = { Text("Project files") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fileQuery,
                        onValueChange = { fileQuery = it.take(MAX_FILE_FILTER_LENGTH) },
                        label = { Text("Find project file") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { selectableFiles.singleOrNull()?.let(::choose) })
                    )
                    val status = when {
                        selectableFiles.isEmpty() && fileQuery.isBlank() -> "No supported text files are available."
                        selectableFiles.isEmpty() -> "No matching files."
                        selectableFiles.size == 1 -> "One result. Use Search on the keyboard to open it."
                        else -> "${selectableFiles.size} files"
                    }
                    Text(
                        status, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        style = MaterialTheme.typography.bodySmall
                    )
                    key(fileQuery) {
                        LazyColumn(Modifier.heightIn(max = 320.dp)) {
                            items(selectableFiles, key = { it }) { path ->
                                TextButton(
                                    onClick = { choose(path) },
                                    enabled = !isBusy,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
                                ) {
                                    Text(path, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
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
