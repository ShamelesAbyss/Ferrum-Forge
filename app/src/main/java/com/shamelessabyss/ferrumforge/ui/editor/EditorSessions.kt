package com.shamelessabyss.ferrumforge.ui.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

internal data class EditorFileKey(val folder: String?, val path: String)

/** Session-only cache. The project file on disk remains the authoritative source on reopen. */
internal class EditorSessions(
    private val maxFiles: Int = 12,
    private val maxRetainedChars: Long = 1_500_000
) {
    private val retained = linkedMapOf<EditorFileKey, EditorSession>()

    fun load(key: EditorFileKey, source: String, fallback: TextRange): EditorSession {
        val existing = retained[key]
        if (existing?.value?.text == source) return existing
        val selection = if (existing != null) TextRange.Zero else TextRange(
            fallback.start.coerceIn(0, source.length), fallback.end.coerceIn(0, source.length)
        )
        return EditorSession(TextFieldValue(source, selection))
    }

    /** Retain the active session and evict older ones if either memory bound is exceeded. */
    fun keep(key: EditorFileKey, session: EditorSession) {
        retained.remove(key)
        retained[key] = session
        var chars = retained.values.sumOf { it.retainedChars }
        while (retained.size > 1 && (retained.size > maxFiles || chars > maxRetainedChars)) {
            val oldest = retained.keys.first()
            chars -= retained.remove(oldest)!!.retainedChars
        }
    }

}

internal class EditorSession(
    initial: TextFieldValue,
    private val maxHistoryChars: Long = 750_000,
    private val maxSnapshots: Int = 100
) {
    var value by mutableStateOf(initial)
        private set

    // Deques avoid shifting every snapshot when pruning the oldest entry.
    private val undo = ArrayDeque<TextFieldValue>()
    private val redo = ArrayDeque<TextFieldValue>()
    private var undoCount by mutableIntStateOf(0)
    private var redoCount by mutableIntStateOf(0)
    private var historyChars = 0L
    val canUndo: Boolean get() = undoCount > 0
    val canRedo: Boolean get() = redoCount > 0
    val retainedChars: Long get() = historyChars + value.text.length

    fun edit(updated: TextFieldValue) {
        if (updated.text != value.text) {
            while (redo.isNotEmpty()) historyChars -= redo.removeFirst().text.length
            save(undo, value)
        }
        value = updated
    }

    fun discardComposition() {
        if (value.composition != null) value = value.copy(composition = null)
    }

    fun syncSource(source: String) {
        if (source == value.text) return
        undo.clear()
        redo.clear()
        undoCount = 0
        redoCount = 0
        historyChars = 0
        value = TextFieldValue(source)
    }

    fun undo(): TextFieldValue? = move(undo, redo)
    fun redo(): TextFieldValue? = move(redo, undo)

    private fun move(from: ArrayDeque<TextFieldValue>, to: ArrayDeque<TextFieldValue>): TextFieldValue? {
        val snapshot = from.removeLastOrNull() ?: return null
        historyChars -= snapshot.text.length
        save(to, value)
        value = snapshot
        return snapshot
    }

    private fun save(stack: ArrayDeque<TextFieldValue>, previous: TextFieldValue) {
        stack.addLast(previous.copy(composition = null))
        historyChars += previous.text.length
        while (stack.isNotEmpty() && (undo.size + redo.size > maxSnapshots || historyChars > maxHistoryChars)) {
            historyChars -= stack.removeFirst().text.length
        }
        undoCount = undo.size
        redoCount = redo.size
    }
}
