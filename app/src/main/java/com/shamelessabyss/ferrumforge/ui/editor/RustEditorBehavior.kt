package com.shamelessabyss.ferrumforge.ui.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.withStyle

internal enum class RustTokenKind {
    KEYWORD,
    TYPE,
    NUMBER,
    STRING,
    COMMENT,
    MACRO
}

internal data class RustToken(val start: Int, val end: Int, val kind: RustTokenKind)

internal object RustSyntax {
    private val keywords = setOf(
        "as", "async", "await", "break", "const", "continue", "crate", "dyn", "else", "enum",
        "extern", "false", "fn", "for", "if", "impl", "in", "let", "loop", "match", "mod",
        "move", "mut", "pub", "ref", "return", "self", "Self", "static", "struct", "super",
        "trait", "true", "type", "unsafe", "use", "where", "while"
    )
    private val primitiveTypes = setOf(
        "bool", "char", "f32", "f64", "i8", "i16", "i32", "i64", "i128", "isize", "str",
        "u8", "u16", "u32", "u64", "u128", "usize"
    )

    fun tokens(source: String): List<RustToken> {
        val result = mutableListOf<RustToken>()
        var index = 0
        while (index < source.length) {
            when {
                source.startsWith("//", index) -> {
                    val end = source.indexOf('\n', index).let { if (it < 0) source.length else it }
                    result += RustToken(index, end, RustTokenKind.COMMENT)
                    index = end
                }
                source.startsWith("/*", index) -> {
                    val end = blockCommentEnd(source, index)
                    result += RustToken(index, end, RustTokenKind.COMMENT)
                    index = end
                }
                rawStringEnd(source, index) != null -> {
                    val end = rawStringEnd(source, index)!!
                    result += RustToken(index, end, RustTokenKind.STRING)
                    index = end
                }
                quotedStringEnd(source, index) != null -> {
                    val end = quotedStringEnd(source, index)!!
                    result += RustToken(index, end, RustTokenKind.STRING)
                    index = end
                }
                characterEnd(source, index) != null -> {
                    val end = characterEnd(source, index)!!
                    result += RustToken(index, end, RustTokenKind.STRING)
                    index = end
                }
                source[index].isDigit() -> {
                    val end = numberEnd(source, index)
                    result += RustToken(index, end, RustTokenKind.NUMBER)
                    index = end
                }
                source[index].isLetter() || source[index] == '_' -> {
                    var end = index + 1
                    while (end < source.length && (source[end].isLetterOrDigit() || source[end] == '_')) end++
                    val kind = when {
                        end < source.length && source[end] == '!' -> RustTokenKind.MACRO
                        source.substring(index, end) in keywords -> RustTokenKind.KEYWORD
                        source.substring(index, end) in primitiveTypes -> RustTokenKind.TYPE
                        else -> null
                    }
                    if (kind != null) {
                        val tokenEnd = if (kind == RustTokenKind.MACRO) end + 1 else end
                        result += RustToken(index, tokenEnd, kind)
                    }
                    index = end
                }
                else -> index++
            }
        }
        return result
    }

    private fun blockCommentEnd(source: String, start: Int): Int {
        var depth = 1
        var index = start + 2
        while (index < source.length && depth > 0) {
            when {
                source.startsWith("/*", index) -> { depth++; index += 2 }
                source.startsWith("*/", index) -> { depth--; index += 2 }
                else -> index++
            }
        }
        return index
    }

    private fun rawStringEnd(source: String, start: Int): Int? {
        var prefix = start
        if (prefix < source.length && (source[prefix] == 'b' || source[prefix] == 'c') &&
            prefix + 1 < source.length && source[prefix + 1] == 'r'
        ) prefix++
        if (prefix >= source.length || source[prefix] != 'r') return null
        var quote = prefix + 1
        while (quote < source.length && source[quote] == '#') quote++
        if (quote >= source.length || source[quote] != '"') return null
        val hashes = quote - prefix - 1
        var index = quote + 1
        while (index < source.length) {
            if (source[index] == '"') {
                var end = index + 1
                var matched = 0
                while (matched < hashes && end < source.length && source[end] == '#') {
                    end++
                    matched++
                }
                if (matched == hashes) return end
            }
            index++
        }
        return source.length
    }

    private fun quotedStringEnd(source: String, start: Int): Int? {
        var quote = start
        if (quote < source.length && (source[quote] == 'b' || source[quote] == 'c') &&
            quote + 1 < source.length && source[quote + 1] == '"'
        ) quote++
        if (quote >= source.length || source[quote] != '"') return null
        var index = quote + 1
        while (index < source.length) {
            when (source[index]) {
                '\\' -> index = (index + 2).coerceAtMost(source.length)
                '"' -> return index + 1
                '\n', '\r' -> return null
                else -> index++
            }
        }
        return source.length
    }

    private fun characterEnd(source: String, start: Int): Int? {
        if (start >= source.length || source[start] != '\'' || start + 2 >= source.length) return null
        if (source[start + 1] == '\\') {
            var index = start + 2
            if (index >= source.length || source[index] == '\n' || source[index] == '\r') return null
            if (source[index] == 'u' && index + 1 < source.length && source[index + 1] == '{') {
                index += 2
                while (index < source.length && source[index] != '}') index++
                if (index < source.length) index++
            } else if (source[index] == 'x') {
                index = (index + 3).coerceAtMost(source.length)
            } else {
                index++
            }
            return if (index < source.length && source[index] == '\'') index + 1 else null
        }
        val close = if (Character.isHighSurrogate(source[start + 1]) && start + 3 < source.length) start + 3 else start + 2
        return if (close < source.length && source[close] == '\'') close + 1 else null
    }

    private fun numberEnd(source: String, start: Int): Int {
        var index = start + 1
        while (index < source.length) {
            val ch = source[index]
            if (ch.isLetterOrDigit() || ch == '_') {
                index++
            } else if (ch == '.' && index + 1 < source.length && source[index + 1].isDigit()) {
                index++
            } else {
                break
            }
        }
        return index
    }
}

internal data class RustSyntaxPalette(
    val keyword: Color,
    val type: Color,
    val number: Color,
    val string: Color,
    val comment: Color,
    val macro: Color
) {
    fun style(kind: RustTokenKind): SpanStyle = SpanStyle(
        color = when (kind) {
            RustTokenKind.KEYWORD -> keyword
            RustTokenKind.TYPE -> type
            RustTokenKind.NUMBER -> number
            RustTokenKind.STRING -> string
            RustTokenKind.COMMENT -> comment
            RustTokenKind.MACRO -> macro
        },
        fontWeight = if (kind == RustTokenKind.KEYWORD || kind == RustTokenKind.MACRO) androidx.compose.ui.text.font.FontWeight.SemiBold else null
    )
}

internal class RustSyntaxVisualTransformation(private val palette: RustSyntaxPalette) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val highlighted = buildAnnotatedString {
            append(text)
            RustSyntax.tokens(text.text).forEach { token ->
                addStyle(palette.style(token.kind), token.start, token.end)
            }
        }
        return TransformedText(highlighted, OffsetMapping.Identity)
    }
}

internal fun applyRustEditorInput(previous: TextFieldValue, incoming: TextFieldValue): TextFieldValue {
    if (incoming.composition != null || !previous.selection.collapsed) return incoming
    val cursor = previous.selection.start
    if (cursor !in 0..previous.text.length || incoming.text.length != previous.text.length + 1) return incoming
    if (!incoming.text.startsWith(previous.text.substring(0, cursor)) ||
        !incoming.text.regionMatches(cursor + 1, previous.text, cursor, previous.text.length - cursor)
    ) return incoming

    val typed = incoming.text[cursor]
    val closing = when (typed) {
        '(' -> ')'
        '[' -> ']'
        '{' -> '}'
        '"' -> '"'
        else -> null
    }
    if (closing != null) {
        val updated = previous.text.substring(0, cursor) + typed + closing + previous.text.substring(cursor)
        return TextFieldValue(updated, androidx.compose.ui.text.TextRange(cursor + 1))
    }
    if (typed != '\n') return incoming

    val lineStart = previous.text.lastIndexOf('\n', (cursor - 1).coerceAtLeast(0)).let { it + 1 }
    val currentLinePrefix = previous.text.substring(lineStart, cursor)
    val baseIndent = currentLinePrefix.takeWhile { it == ' ' || it == '\t' }
    val preceding = currentLinePrefix.trimEnd().lastOrNull()
    val expectedClose = when (preceding) {
        '(' -> ')'
        '[' -> ']'
        '{' -> '}'
        else -> null
    }
    val remaining = previous.text.substring(cursor).dropWhile { it == ' ' || it == '\t' }
    val betweenPair = expectedClose != null && remaining.startsWith(expectedClose)
    val extraIndent = if (expectedClose == null) "" else "    "
    val inserted = if (betweenPair) "\n$baseIndent$extraIndent\n$baseIndent" else "\n$baseIndent$extraIndent"
    val updated = previous.text.substring(0, cursor) + inserted + previous.text.substring(cursor)
    val newCursor = if (betweenPair) cursor + 1 + baseIndent.length + extraIndent.length else cursor + inserted.length
    return TextFieldValue(updated, androidx.compose.ui.text.TextRange(newCursor))
}

internal data class RustSearchMatch(val start: Int, val end: Int)

internal fun findRustSearchMatches(source: String, query: String, caseSensitive: Boolean = false): List<RustSearchMatch> {
    if (query.isEmpty()) return emptyList()
    val matches = mutableListOf<RustSearchMatch>()
    var searchFrom = 0
    while (searchFrom <= source.length - query.length) {
        val start = source.indexOf(query, searchFrom, ignoreCase = !caseSensitive)
        if (start < 0) break
        matches += RustSearchMatch(start, start + query.length)
        searchFrom = start + query.length
    }
    return matches
}

internal fun nextRustSearchMatch(
    matches: List<RustSearchMatch>,
    selectionStart: Int,
    selectionEnd: Int,
    forward: Boolean
): RustSearchMatch? {
    if (matches.isEmpty()) return null
    return if (forward) {
        matches.firstOrNull { it.start >= selectionEnd } ?: matches.first()
    } else {
        matches.lastOrNull { it.start < selectionStart } ?: matches.last()
    }
}

internal data class RustEditorSnippet(
    val label: String,
    val insertion: String,
    val cursorOffset: Int = insertion.length
)

internal fun insertRustSnippet(value: TextFieldValue, snippet: RustEditorSnippet): TextFieldValue {
    val replaceStart = value.selection.min.coerceIn(0, value.text.length)
    val replaceEnd = value.selection.max.coerceIn(replaceStart, value.text.length)
    val updated = value.text.substring(0, replaceStart) + snippet.insertion + value.text.substring(replaceEnd)
    val cursor = (replaceStart + snippet.cursorOffset).coerceIn(0, updated.length)
    return TextFieldValue(updated, androidx.compose.ui.text.TextRange(cursor))
}

internal fun selectedRustText(value: TextFieldValue, maxLength: Int = Int.MAX_VALUE): String? {
    val start = value.selection.min.coerceIn(0, value.text.length)
    val end = value.selection.max.coerceIn(start, value.text.length)
    return if (end > start && end - start <= maxLength) value.text.substring(start, end) else null
}
