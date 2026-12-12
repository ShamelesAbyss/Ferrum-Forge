package com.shamelessabyss.ferrumforge.ui.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import kotlin.math.ceil

// Measurements are of these operations on a host JVM, not Android input-to-frame time.
private object ResultSink {
    @Volatile var value: Any? = null
}

private fun fixture(functions: Int) = buildString {
    appendLine("// Quicksilver fixed input; UTF-16 editor offsets, UTF-8 on disk.")
    repeat(functions) { i ->
        appendLine("fn tally_$i(n: u64) -> u64 {")
        appendLine("    /* nested /* comment */ café */")
        appendLine("    let message = r##\"tally café #\"##;")
        appendLine("    if n % 2 == 0 { n + message.len() as u64 } else { n }")
        appendLine("}")
    }
    appendLine("fn main() { println!(\"{}\", tally_0(42)); }")
}

private fun measure(label: String, metric: String, units: Int, run: (Int) -> Any) {
    repeat(50) { ResultSink.value = run(it) }
    val samples = LongArray(120) { i ->
        val start = System.nanoTime()
        ResultSink.value = run(i)
        System.nanoTime() - start
    }
    samples.sort()
    val median = (samples[59] + samples[60]) / 2.0
    val p95 = samples[ceil(samples.size * 0.95).toInt() - 1]
    println("$label,$units,$metric,${samples.size},$median,$p95")
}

fun main() {
    println("fixture,utf16_units,operation,samples,median_ns,p95_ns")
    for ((label, n) in listOf("small" to 32, "medium" to 320, "large" to 2400)) {
        val source = fixture(n)
        val first = AnnotatedString(source)
        val mark = source.lastIndexOf("42") + 2
        val other = AnnotatedString(source.replaceRange(mark - 1, mark, "3"))
        val colors = RustSyntaxPalette(Color.Red, Color.Green, Color.Blue, Color.Yellow, Color.Gray, Color.Cyan)
        val filter = RustSyntaxVisualTransformation(colors)
        check(RustSyntax.tokens(source).isNotEmpty())
        check(findRustSearchMatches(source, "tally_").size == n + 1)
        check(filter.filter(first).text.text == source)
        val before = TextFieldValue(source, TextRange(mark))
        val incoming = TextFieldValue(source.replaceRange(mark, mark, "("), TextRange(mark + 1))
        val letter = TextFieldValue(source.replaceRange(mark, mark, "x"), TextRange(mark + 1))
        check(rustLineCount(source) == source.lineSequence().count())
        measure(label, "line_count_original", source.length) { source.lineSequence().count() }
        measure(label, "line_count_scan", source.length) { rustLineCount(source) }
        measure(label, "lex", source.length) { RustSyntax.tokens(source) }
        measure(label, "highlight_unchanged_text", source.length) { filter.filter(first) }
        measure(label, "highlight_after_edit", source.length) { filter.filter(if (it % 2 == 0) other else first) }
        measure(label, "ordinary_input_transform", source.length) { applyRustEditorInput(before, letter) }
        measure(label, "delimiter_input_transform", source.length) { applyRustEditorInput(before, incoming) }
        measure(label, "literal_search_ignore_case", source.length) { findRustSearchMatches(source, "TALLY_") }
        measure(label, "literal_replace_all_ignore_case", source.length) { source.replace("TALLY_", "score_", ignoreCase = true) }
    }
}
