package com.shamelessabyss.ferrumforge.ui.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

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
        "trait", "true", "type", "union", "unsafe", "use", "where", "while"
    )
    private val primitiveTypes = setOf(
        "bool", "char", "f32", "f64", "i8", "i16", "i32", "i64", "i128", "isize", "str",
        "u8", "u16", "u32", "u64", "u128", "usize"
    )

    fun tokens(source: String): List<RustToken> {
        val result = mutableListOf<RustToken>()
        var index = 0
        while (index < source.length) {
            // Literal lookahead is evaluated once and advances past all of its contents.
            val literalEnd = rawStringEnd(source, index) ?: quotedStringEnd(source, index)
                ?: characterEnd(source, index)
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
                literalEnd != null -> {
                    result += RustToken(index, literalEnd, RustTokenKind.STRING)
                    index = literalEnd
                }
                source[index] in '0'..'9' -> {
                    val end = numberEnd(source, index)
                    result += RustToken(index, end, RustTokenKind.NUMBER)
                    index = end
                }
                source.startsWith("r#", index) && identifierStartAt(source, index + 2) -> {
                    index = identifierEnd(source, index + 2)
                }
                source[index] == '\'' && identifierStartAt(source, index + 1) -> {
                    // Lifetimes and labels are identifiers, including 'static and '_.
                    index = identifierEnd(source, index + 1)
                }
                identifierStartAt(source, index) -> {
                    val end = identifierEnd(source, index)
                    val macro = source.getOrNull(end) == '!' && source.getOrNull(end + 1) != '='
                    val identifier = source.substring(index, end)
                    val kind = when {
                        macro -> RustTokenKind.MACRO
                        identifier in keywords -> RustTokenKind.KEYWORD
                        identifier in primitiveTypes -> RustTokenKind.TYPE
                        else -> null
                    }
                    if (kind != null) result += RustToken(index, if (macro) end + 1 else end, kind)
                    index = if (macro) end + 1 else end
                }
                else -> index += Character.charCount(source.codePointAt(index))
            }
        }
        return result
    }

    // Kotlin strings use UTF-16 offsets, matching Compose. Walk supplementary identifiers by code point.
    private fun identifierStartAt(source: String, index: Int): Boolean =
        index in source.indices && (source[index] == '_' || Character.isUnicodeIdentifierStart(source.codePointAt(index)))

    private fun identifierEnd(source: String, start: Int): Int {
        var index = start
        while (index < source.length) {
            val cp = source.codePointAt(index)
            if (!(Character.isUnicodeIdentifierPart(cp) && !Character.isIdentifierIgnorable(cp))) break
            index += Character.charCount(cp)
        }
        return index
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
                else -> index++
            }
        }
        return source.length
    }

    private fun characterEnd(source: String, start: Int): Int? {
        val quote = if (source.getOrNull(start) == 'b' && source.getOrNull(start + 1) == '\'') start + 1 else start
        if (quote >= source.length || source[quote] != '\'' || quote + 2 >= source.length) return null
        if (source[quote + 1] == '\\') {
            var index = quote + 2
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
        if (source[quote + 1] == '\'' || source[quote + 1] == '\n' || source[quote + 1] == '\r') return null
        val close = if (Character.isHighSurrogate(source[quote + 1]) && quote + 3 < source.length) quote + 3 else quote + 2
        return if (close < source.length && source[close] == '\'') close + 1 else null
    }

    private fun numberEnd(source: String, start: Int): Int {
        val radix = if (source[start] == '0') when (source.getOrNull(start + 1)) {
            'x' -> 16
            'o' -> 8
            'b' -> 2
            else -> 10
        } else 10
        fun scanDigits(from: Int, base: Int): Int {
            var end = from
            while (end < source.length && (source[end] == '_' || source[end].isAsciiDigitIn(base))) end++
            return end
        }
        var end = scanDigits(if (radix == 10) start else start + 2, radix)
        if (radix == 10) {
            // A decimal point is not part of a range or method/field access.
            if (source.getOrNull(end) == '.' && source.getOrNull(end + 1) != '.' &&
                !identifierStartAt(source, end + 1)
            ) {
                end = scanDigits(end + 1, 10)
            }
            if (source.getOrNull(end) == 'e' || source.getOrNull(end) == 'E') {
                var digits = end + 1
                if (source.getOrNull(digits) == '+' || source.getOrNull(digits) == '-') digits++
                val exponentEnd = scanDigits(digits, 10)
                if ((digits until exponentEnd).any { source[it] in '0'..'9' }) end = exponentEnd
            }
        }
        // Include an attached suffix (also lets an unfinished literal retain one span).
        return if (identifierStartAt(source, end)) identifierEnd(source, end) else end
    }

    private fun Char.isAsciiDigitIn(radix: Int): Boolean = when (this) {
        in '0'..'9' -> this - '0' < radix
        in 'a'..'f', in 'A'..'F' -> radix == 16
        else -> false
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
    // Cursor moves can call filter again without changing source. Retain only the current tokenization.
    private var cachedSource: String? = null
    private var cachedTokens: List<RustToken> = emptyList()

    // Keep just the latest styled result. Equality includes input annotations, not only source.
    private var cachedInput: AnnotatedString? = null
    private var cachedOutput: TransformedText? = null

    override fun filter(text: AnnotatedString): TransformedText {
        cachedOutput?.let { if (cachedInput == text) return it }
        if (cachedSource != text.text) {
            cachedTokens = RustSyntax.tokens(text.text)
            cachedSource = text.text
        }
        val highlighted = buildAnnotatedString {
            append(text)
            cachedTokens.forEach { token ->
                addStyle(palette.style(token.kind), token.start, token.end)
            }
        }
        return TransformedText(highlighted, OffsetMapping.Identity).also {
            cachedInput = text
            cachedOutput = it
        }
    }
}

internal fun applyRustEditorInput(previous: TextFieldValue, incoming: TextFieldValue): TextFieldValue {
    if (previous.composition != null || incoming.composition != null ||
        !previous.selection.collapsed || !incoming.selection.collapsed
    ) return incoming
    val source = previous.text
    val cursor = previous.selection.start
    if (cursor !in 0..source.length || incoming.text.length != source.length + 1 ||
        incoming.selection.start != cursor + 1
    ) return incoming

    val typed = incoming.text[cursor]
    if (typed !in "()[]{}\"\n") return incoming
    // Ordinary typing needs no auto-pair validation; delimiters still require an exact insertion.
    if (!incoming.text.regionMatches(0, source, 0, cursor) ||
        !incoming.text.regionMatches(cursor + 1, source, cursor, source.length - cursor)
    ) return incoming
    val context = editorContext(source, cursor)
    val next = source.getOrNull(cursor)
    if (typed == next &&
        ((typed in ")]}" && context == null) ||
            (typed == '"' && context == RustTokenKind.STRING && endsOrdinaryStringAt(source, cursor)))
    ) return previous.copy(selection = TextRange(cursor + 1))

    if (typed == '\n') {
        // Whitespace is string data, including in a multiline raw or normal string.
        if (context == RustTokenKind.STRING) return incoming
        val line = source.lastIndexOf('\n', cursor - 1) + 1
        val prefix = source.substring(line, cursor)
        val baseIndent = prefix.takeWhile { it == ' ' || it == '\t' }
        val open = prefix.indexOfLast { !it.isWhitespace() }.takeIf { it >= 0 }?.plus(line)
        val close = if (context == null && open != null && editorContext(source, open) == null) {
            pairedDelimiter(source[open])?.takeUnless { it == '"' }
        } else null
        val afterSpace = (cursor until source.length).firstOrNull { source[it] != ' ' && source[it] != '\t' }
            ?: source.length
        val betweenPair = close != null && source.getOrNull(afterSpace) == close
        val indent = baseIndent + if (close != null) RUST_INDENT else ""
        val newline = if (source.getOrNull(cursor) == '\r' || '\r' in source && "\r\n" in source) "\r\n" else "\n"
        val inner = newline + indent
        val inserted = if (betweenPair) inner + newline + baseIndent else inner
        val updated = source.replaceRange(cursor, if (betweenPair) afterSpace else cursor, inserted)
        return TextFieldValue(updated, TextRange(cursor + inner.length))
    }

    if (context != null) return incoming
    val close = pairedDelimiter(typed) ?: return incoming
    // Don't insert another pair immediately before an existing token or identifier.
    if (next != null && !next.isWhitespace() && next !in ",;)]}") return incoming
    // A raw string must be closed with the same hash count; leave both delimiters to the user.
    if (typed == '"' && hasRawStringPrefix(source, cursor)) return incoming
    val updated = source.replaceRange(cursor, cursor, "$typed$close")
    return TextFieldValue(updated, TextRange(cursor + 1))
}

private const val RUST_INDENT = "    "

private fun pairedDelimiter(open: Char): Char? = when (open) {
    '(' -> ')'
    '[' -> ']'
    '{' -> '}'
    '"' -> '"'
    else -> null
}

private fun editorContext(source: String, offset: Int): RustTokenKind? {
    fun List<RustToken>.contextAtOffset() = lastOrNull {
        it.start < offset && offset < it.end && (it.kind == RustTokenKind.STRING || it.kind == RustTokenKind.COMMENT)
    }?.kind
    // Check both complete input (e.g. character literals) and the prefix with a sentinel
    // (e.g. typing at the end of an unterminated quote or a // comment).
    return RustSyntax.tokens(source).contextAtOffset()
        ?: RustSyntax.tokens(source.substring(0, offset) + " ").contextAtOffset()
}

private fun endsOrdinaryStringAt(source: String, offset: Int): Boolean {
    val token = RustSyntax.tokens(source).lastOrNull {
        it.kind == RustTokenKind.STRING && it.start < offset && it.end == offset + 1
    } ?: return false
    val openingQuote = if (source[token.start] == 'b' || source[token.start] == 'c') token.start + 1 else token.start
    if (source[openingQuote] != '"') return false
    var backslashes = 0
    var index = offset - 1
    while (index >= openingQuote && source[index] == '\\') { backslashes++; index-- }
    return backslashes % 2 == 0
}

private fun hasRawStringPrefix(source: String, cursor: Int): Boolean {
    var start = cursor
    while (source.getOrNull(start - 1) == '#') start--
    if (source.getOrNull(start - 1) != 'r') return false
    val prefix = if (source.getOrNull(start - 2) == 'b' || source.getOrNull(start - 2) == 'c') start - 2 else start - 1
    if (source.getOrNull(prefix - 1)?.let { it.isLetterOrDigit() || it == '_' } == true) return false
    return true
}

/** Indent selected Rust lines, or insert a soft tab at the caret. Shift+Tab removes one indent. */
internal fun indentRustSelection(value: TextFieldValue, outdent: Boolean): TextFieldValue {
    if (value.composition != null) return value
    if (value.selection.collapsed && !outdent) {
        return insertRustSnippet(value, RustEditorSnippet("Tab", RUST_INDENT))
    }
    val source = value.text
    val selection = value.selection
    val starts = mutableListOf(source.lastIndexOf('\n', selection.min - 1) + 1)
    while (true) {
        val lineEnd = source.indexOf('\n', starts.last())
        if (lineEnd < 0 || lineEnd + 1 >= selection.max) break
        starts += lineEnd + 1
    }

    val edits = starts.mapNotNull { start ->
        if (!outdent) return@mapNotNull start to RUST_INDENT.length
        val remove = if (source.getOrNull(start) == '\t') 1 else {
            (start until (start + RUST_INDENT.length).coerceAtMost(source.length))
                .takeWhile { source[it] == ' ' }.size
        }
        if (remove == 0) null else start to -remove
    }
    if (edits.isEmpty()) return value
    val updated = StringBuilder(source)
    edits.asReversed().forEach { (start, delta) ->
        if (delta > 0) updated.insert(start, RUST_INDENT) else updated.delete(start, start - delta)
    }
    fun map(offset: Int): Int = offset + edits.sumOf { (start, delta) ->
        if (offset < start) 0 else if (delta > 0) delta else maxOf(delta, start - offset)
    }
    return TextFieldValue(updated.toString(), TextRange(map(selection.start), map(selection.end)))
}

/** Match Kotlin lines(): CRLF is one break; lone CR and LF count too. */
internal fun rustLineCount(source: String): Int {
    var lines = 1
    var previousWasCr = false
    for (ch in source) {
        if (ch == '\r' || ch == '\n' && !previousWasCr) lines++
        previousWasCr = ch == '\r'
    }
    return lines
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

private val completionTerms = listOf(
    "assert!", "assert_eq!", "async", "break", "checked_add", "const", "continue",
    "derive", "eprintln!", "enum", "extend", "for", "format!", "impl",
    "iter", "let", "loop", "match", "mod", "move", "mut", "None", "Option", "println!",
    "pub", "Result", "return", "Some", "String", "struct", "trait", "type", "unwrap_or",
    "use", "Vec", "where", "while"
)

internal data class RustCompletion(
    val prefixStart: Int,
    val caret: Int,
    val term: String,
    private val prefix: String
) {
    fun apply(value: TextFieldValue): TextFieldValue {
        if (value.selection != TextRange(caret) || value.composition != null ||
            prefixStart !in 0 until caret || caret > value.text.length ||
            value.text.substring(prefixStart, caret) != prefix) return value
        return TextFieldValue(value.text.replaceRange(prefixStart, caret, term),
            TextRange(prefixStart + term.length))
    }
}

/** Keyword/library spelling help, not a language server, type checker or compiler. */
internal fun rustCompletions(value: TextFieldValue): List<RustCompletion> {
    val source = value.text
    val caret = value.selection.end
    if (!value.selection.collapsed || value.composition != null || caret !in 2..source.length) return emptyList()
    if (source.getOrNull(caret)?.let { it.isLetterOrDigit() || it in "_!" || it.isSurrogate() } == true) return emptyList()
    var start = caret
    while (start > 0 && (source[start - 1].isLetterOrDigit() || source[start - 1] == '_')) start--
    if (caret - start !in 2..18 || source.getOrNull(start - 1)?.let { it in "#'." || it.isSurrogate() } == true) return emptyList()
    val prefix = source.substring(start, caret)
    val matches = completionTerms.filter { it.length > prefix.length && it.startsWith(prefix) }.take(4)
    if (matches.isEmpty() || editorContext(source, caret) != null) return emptyList()
    return matches.map { RustCompletion(start, caret, it, prefix) }
}
