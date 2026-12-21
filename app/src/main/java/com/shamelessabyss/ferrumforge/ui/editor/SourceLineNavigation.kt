package com.shamelessabyss.ferrumforge.ui.editor

/** One-based compiler line number to a UTF-16 caret offset; no full line splitting or allocation. */
internal fun sourceLineStart(source: String, line: Int): Int? {
    if (line < 1) return null
    if (line == 1) return 0
    var seen = 1
    for (index in source.indices) {
        if (source[index] == '\n' && ++seen == line) return index + 1
    }
    return null
}
