package com.shamelessabyss.ferrumforge.ui.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class RustEditorBehaviorTest {
    @Test
    fun lineCountMatchesKotlinForMixedAndTrailingLineEndings() {
        val fixtures = listOf("", "single", "\n", "\r", "\r\n", "\r\r\n",
            "let café = 42;\r\n\n// 𐐀\r\n", "a\r\nb\rc\n")
        for (source in fixtures) assertEquals(source.lineSequence().count(), rustLineCount(source))
        // Exercise all short mixtures rather than assuming every newline is LF.
        val chars = charArrayOf('x', '\r', '\n')
        repeat(243) { seed ->
            var digits = seed
            val source = buildString {
                repeat(5) {
                    append(chars[digits % chars.size])
                    digits /= chars.size
                }
            }
            assertEquals(source.lineSequence().count(), rustLineCount(source))
        }
    }

    @Test
    fun highlightsRustTokensWithoutTreatingCommentOrStringContentsAsCode() {
        val source = "fn main() { let value: i32 = 42; println!(\"fn let\"); /* fn /* nested */ let */ }"

        val tokens = RustSyntax.tokens(source)

        assertEquals(
            listOf(
                RustTokenKind.KEYWORD,
                RustTokenKind.KEYWORD,
                RustTokenKind.TYPE,
                RustTokenKind.NUMBER,
                RustTokenKind.MACRO,
                RustTokenKind.STRING,
                RustTokenKind.COMMENT
            ),
            tokens.map { it.kind }
        )
        assertTrue(tokens.all { it.start >= 0 && it.end <= source.length && it.start < it.end })
        val macro = tokens.single { it.kind == RustTokenKind.MACRO }
        assertEquals("println!", source.substring(macro.start, macro.end))
    }

    @Test
    fun handlesRawStringsAndDoesNotTreatLifetimesAsCharacterLiterals() {
        val source = "let borrowed: &'a str = r#\"fn let\"#; let ch = '\\n';"

        val tokens = RustSyntax.tokens(source)

        assertEquals(
            listOf(
                RustTokenKind.KEYWORD,
                RustTokenKind.TYPE,
                RustTokenKind.STRING,
                RustTokenKind.KEYWORD,
                RustTokenKind.STRING
            ),
            tokens.map { it.kind }
        )
        assertEquals("r#\"fn let\"#", source.substring(tokens[2].start, tokens[2].end))
        assertEquals("'\\n'", source.substring(tokens[4].start, tokens[4].end))
    }

    @Test
    fun visualTransformationPreservesSourceAndEveryOffset() {
        val source = "fn main() { println!(\"hi\"); }"
        val transformation = RustSyntaxVisualTransformation(
            RustSyntaxPalette(
                keyword = androidx.compose.ui.graphics.Color.Red,
                type = androidx.compose.ui.graphics.Color.Blue,
                number = androidx.compose.ui.graphics.Color.Green,
                string = androidx.compose.ui.graphics.Color.Yellow,
                comment = androidx.compose.ui.graphics.Color.Gray,
                macro = androidx.compose.ui.graphics.Color.Magenta
            )
        )

        val result = transformation.filter(AnnotatedString(source))

        assertEquals(source, result.text.text)
        assertEquals(source.length, result.offsetMapping.originalToTransformed(source.length))
        assertEquals(source.length, result.offsetMapping.transformedToOriginal(source.length))
    }

    @Test
    fun reusesIdenticalHighlightsButPreservesChangedAnnotationsAndEdits() {
        val filter = RustSyntaxVisualTransformation(
            RustSyntaxPalette(Color.Red, Color.Blue, Color.Green, Color.Yellow, Color.Gray, Color.Magenta)
        )
        val source = "let café = 42;"
        val plain = AnnotatedString(source)
        val first = filter.filter(plain)
        assertSame(first, filter.filter(AnnotatedString(source)))
        val span = AnnotatedString.Range(SpanStyle(background = Color.Cyan), 4, 8)
        val annotated = AnnotatedString(source, listOf(span))
        val restyled = filter.filter(annotated)
        assertNotSame(first, restyled)
        assertTrue(span in restyled.text.spanStyles)
        assertSame(restyled, filter.filter(annotated))
        val edited = filter.filter(AnnotatedString(source.replace("42", "r#\"value\"#")))
        assertNotSame(restyled, edited)
        assertEquals("let café = r#\"value\"#;", edited.text.text)
        assertTrue(span !in edited.text.spanStyles)
    }

    @Test
    fun ordinaryInputIsReturnedUnchangedAndDelimiterRequiresTheSameSurroundings() {
        val prior = TextFieldValue("abc", TextRange(1))
        val letter = TextFieldValue("axbc", TextRange(2))
        val unrelatedEdit = TextFieldValue("a(cd", TextRange(2))
        assertSame(letter, applyRustEditorInput(prior, letter))
        assertSame(unrelatedEdit, applyRustEditorInput(prior, unrelatedEdit))
    }

    @Test
    fun openingDelimiterInsertsItsPairAndLeavesCaretInside() {
        val previous = TextFieldValue("", selection = TextRange.Zero)
        val incoming = TextFieldValue("(", selection = TextRange(1))

        val result = applyRustEditorInput(previous, incoming)

        assertEquals("()", result.text)
        assertEquals(TextRange(1), result.selection)
    }

    @Test
    fun enterBetweenBracesCreatesIndentedLineAndKeepsClosingBrace() {
        val source = "fn main() {}"
        val cursor = source.indexOf('}')
        val previous = TextFieldValue(source, selection = TextRange(cursor))
        val incomingText = source.substring(0, cursor) + "\n" + source.substring(cursor)
        val incoming = TextFieldValue(incomingText, selection = TextRange(cursor + 1))

        val result = applyRustEditorInput(previous, incoming)

        assertEquals("fn main() {\n    \n}", result.text)
        assertEquals(TextRange("fn main() {\n    ".length), result.selection)
    }

    @Test
    fun doesNotRewriteSelectionsOrComposingInput() {
        val selected = TextFieldValue("abc", selection = TextRange(0, 2))
        val selectedEdit = TextFieldValue("(c", selection = TextRange(1))
        val composing = TextFieldValue("(", selection = TextRange(1), composition = TextRange(0, 1))

        assertEquals(selectedEdit, applyRustEditorInput(selected, selectedEdit))
        assertEquals(composing, applyRustEditorInput(TextFieldValue("", selection = TextRange.Zero), composing))
    }

    @Test
    fun searchFindsCaseInsensitiveNonOverlappingMatchesAndIgnoresEmptyQuery() {
        val matches = findRustSearchMatches("Rust rust RUST", "rust")

        assertEquals(listOf(0, 5, 10), matches.map { it.start })
        assertTrue(matches.all { it.end - it.start == 4 })
        assertEquals(listOf(5), findRustSearchMatches("Rust rust RUST", "rust", caseSensitive = true).map { it.start })
        assertTrue(findRustSearchMatches("anything", "").isEmpty())
    }

    @Test
    fun searchNavigationMovesAndWrapsInBothDirections() {
        val matches = findRustSearchMatches("one two one", "one")

        assertEquals(RustSearchMatch(8, 11), nextRustSearchMatch(matches, 0, 3, forward = true))
        assertEquals(RustSearchMatch(0, 3), nextRustSearchMatch(matches, 8, 11, forward = true))
        assertEquals(RustSearchMatch(0, 3), nextRustSearchMatch(matches, 8, 11, forward = false))
        assertEquals(RustSearchMatch(8, 11), nextRustSearchMatch(matches, 0, 3, forward = false))
        assertEquals(null, nextRustSearchMatch(emptyList(), 0, 0, forward = true))
    }

    @Test
    fun snippetReplacesSelectionAndPlacesCaretInsidePairedText() {
        val current = TextFieldValue("abc", selection = TextRange(1, 2))

        val result = insertRustSnippet(current, RustEditorSnippet("()", "()", cursorOffset = 1))

        assertEquals("a()c", result.text)
        assertEquals(TextRange(2), result.selection)
    }

    @Test
    fun snippetCanPlaceCaretAtEndOfInsertion() {
        val current = TextFieldValue("", selection = TextRange.Zero)

        val result = insertRustSnippet(current, RustEditorSnippet("=>", " => "))

        assertEquals(" => ", result.text)
        assertEquals(TextRange(4), result.selection)
    }

    @Test
    fun selectedTextHandlesReversedAndCollapsedSelections() {
        val reversed = TextFieldValue("fn main", selection = TextRange(7, 3))
        val collapsed = TextFieldValue("fn main", selection = TextRange(3))

        assertEquals("main", selectedRustText(reversed))
        assertEquals(null, selectedRustText(reversed, maxLength = 3))
        assertEquals(null, selectedRustText(collapsed))
    }

    @Test
    fun enterAtBeginningOfAlreadyBlankLineDoesNotThrow() {
        val previous = TextFieldValue("\nfn main() {}", TextRange(0))
        val incoming = TextFieldValue("\n\nfn main() {}", TextRange(1))
        assertEquals(incoming, applyRustEditorInput(previous, incoming))
    }

    @Test
    fun distinguishesRawIdentifiersLifetimesAndNotEqualsFromRealKeywordsAndMacros() {
        val source = "let r#match = anything!=0; 'static 'loop: println!(r#type);"
        val highlighted = RustSyntax.tokens(source).map { source.substring(it.start, it.end) to it.kind }
        assertEquals(listOf("let" to RustTokenKind.KEYWORD, "0" to RustTokenKind.NUMBER, "println!" to RustTokenKind.MACRO), highlighted)
    }

    @Test
    fun numericRangesExponentsAndSuffixesDoNotSwallowOperatorsOrMethodNames() {
        val source = "0xF0_u32 0b1010u8 1..=2 1.5e-4f64 2E+9 1.foo() 7."
        val numbers = RustSyntax.tokens(source).filter { it.kind == RustTokenKind.NUMBER }
        assertEquals(listOf("0xF0_u32", "0b1010u8", "1", "2", "1.5e-4f64", "2E+9", "1", "7."), numbers.map { source.substring(it.start, it.end) })
    }

    @Test
    fun honorsByteAndMultilineStringsNestedCommentAndSupplementaryIdentifierOffsets() {
        val source = "let \uD801\uDC00fn = b'\\x41'; \"hi\nfn let\"; /* A /* fn */ B */ let"
        val highlights = RustSyntax.tokens(source).map { source.substring(it.start, it.end) }
        assertEquals(listOf("let", "b'\\x41'", "\"hi\nfn let\"", "/* A /* fn */ B */", "let"), highlights)
    }

    @Test
    fun openingDelimiterOnlyPairsOutsideCommentsStringsAndRawStringPrefixes() {
        assertEquals("// hello {", typeAt("// hello ", 9, '{').text)
        assertEquals("/* inner ( comment */", typeAt("/* inner  comment */", 9, '(').text)
        assertEquals("\"a{b\"", typeAt("\"ab\"", 2, '{').text)
        assertEquals("r##\"", typeAt("r##", 3, '"').text)
        assertEquals("(())", typeAt("()", 1, '(').text)
        assertEquals("(name", typeAt("name", 0, '(').text)
    }

    @Test
    fun closingDelimiterMovesCaretWithoutChangingSourceAndKeepsEscapedQuotes() {
        val closed = typeAt("()", 1, ')')
        assertEquals("()", closed.text)
        assertEquals(TextRange(2), closed.selection)
        assertEquals("\"hi\"", typeAt("\"hi\"", 3, '"').text)
        assertEquals("\"hi\\\"\"", typeAt("\"hi\\\"", 4, '"').text)
        assertEquals("// ))", typeAt("// )", 3, ')').text)
    }

    @Test
    fun enterInsideStringDoesNotAlterLiteralContentAndCommentBraceDoesNotIndent() {
        assertEquals("    r#\"{\n\"#", typeAt("    r#\"{\"#", 8, '\n').text)
        assertEquals("    // {\n    ", typeAt("    // {", 8, '\n').text)
        assertEquals("    \"x\n y\"", typeAt("    \"x y\"", 6, '\n').text)
    }

    @Test
    fun enterSkipsExistingInnerSpacesAndPreservesCrLfAndTabIndent() {
        val source = "mod x {\r\n\tfn main() {  }\r\n}"
        val cursor = source.indexOf("{  }") + 1
        val next = typeAt(source, cursor, '\n')
        assertEquals("mod x {\r\n\tfn main() {\r\n\t    \r\n\t}\r\n}", next.text)
        assertEquals(TextRange("mod x {\r\n\tfn main() {\r\n\t    ".length), next.selection)
    }

    @Test
    fun indentAndOutdentMultipleLinesKeepReversedSelectionAndIgnoreUnselectedNextLine() {
        val first = TextFieldValue("first\nsecond\nthird", TextRange(13, 0))
        val indented = indentRustSelection(first, outdent = false)
        assertEquals("    first\n    second\nthird", indented.text)
        assertEquals(TextRange(21, 4), indented.selection)
        val restored = indentRustSelection(indented, outdent = true)
        assertEquals(first.text, restored.text)
        assertEquals(first.selection, restored.selection)
    }

    @Test
    fun outdentMixedIndentSaturatesCaretAndSoftTabPreservesComposition() {
        assertEquals(TextFieldValue("abc", TextRange(0)), indentRustSelection(TextFieldValue("  abc", TextRange(1)), outdent = true))
        assertEquals(TextFieldValue("    abc", TextRange(4)), indentRustSelection(TextFieldValue("abc", TextRange(0)), outdent = false))
        val composing = TextFieldValue("abc", TextRange(1), TextRange(0, 1))
        assertEquals(composing, indentRustSelection(composing, outdent = false))
    }

    private fun typeAt(source: String, offset: Int, char: Char): TextFieldValue =
        applyRustEditorInput(
            TextFieldValue(source, TextRange(offset)),
            TextFieldValue(source.replaceRange(offset, offset, char.toString()), TextRange(offset + 1))
        )

}
