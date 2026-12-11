package com.shamelessabyss.ferrumforge.data

internal const val MAX_EDITABLE_SOURCE_BYTES = 256 * 1024

/** Bound UTF-8 rather than UTF-16 length. Small keystrokes need no byte-array allocation. */
internal fun sourceFitsEditor(text: String): Boolean = when {
    text.length > MAX_EDITABLE_SOURCE_BYTES -> false
    text.length <= MAX_EDITABLE_SOURCE_BYTES / 3 -> true
    else -> text.toByteArray(Charsets.UTF_8).size <= MAX_EDITABLE_SOURCE_BYTES
}

internal fun replacementFitsEditor(sourceLength: Int, matchCount: Int, queryLength: Int, replacementLength: Int): Boolean =
    sourceLength.toLong() + matchCount.toLong() * (replacementLength - queryLength) <= MAX_EDITABLE_SOURCE_BYTES
