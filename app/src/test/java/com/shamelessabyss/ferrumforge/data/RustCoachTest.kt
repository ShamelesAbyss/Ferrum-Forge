package com.shamelessabyss.ferrumforge.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RustCoachTest {
    @Test
    fun realRustcOutputKeepsDistinctDiagnosticsInOrderAndSkipsAbortSummary() {
        val guidance = RustCoach.pastedDiagnostics(fixture("multiple-mismatches"))
        assertEquals(listOf("E0308", "E0308"), guidance.map { it.code })
        assertEquals(listOf(2, 3), guidance.map { it.sourceLine })
        assertTrue(guidance.all { it.nextStep.contains("expected and found") })
    }

    @Test
    fun realRustcMoveErrorExplainsOwnershipWithoutRecommendingCloneBlindly() {
        val guidance = RustCoach.pastedDiagnostics(fixture("use-after-move")).single()
        assertEquals("E0382", guidance.code)
        assertEquals(4, guidance.sourceLine)
        assertTrue(guidance.explanation.contains("ownership"))
        assertTrue(guidance.nextStep.contains("take a reference"))
        assertFalse(guidance.nextStep.contains("clone"))
    }

    @Test
    fun structuredExactCodeTakesPriorityOverIncidentalWordsOrTokens() {
        val guidance = RustCoach.forDiagnostic("e0716", "temporary value dropped while borrowed; try E0308", 7)
        assertEquals("E0716", guidance.code)
        assertEquals(7, guidance.sourceLine)
        assertTrue(guidance.nextStep.contains("owned result"))
    }

    @Test
    fun unsupportedCodeDoesNotClaimAnExplanationFromTheMessageText() {
        val guidance = RustCoach.forDiagnostic("E9999", "expected `;` after moved value", -1)
        assertEquals("E9999", guidance.code)
        assertNull(guidance.sourceLine)
        assertEquals("No curated explanation yet", guidance.title)
    }

    @Test
    fun uncodedSyntaxDiagnosticHasSpecificHelpButOrdinaryCodeIsNotADiagnostic() {
        val syntax = RustCoach.pastedDiagnostics("error: expected `;`, found `let`\n --> main.rs:3:12").single()
        assertNull(syntax.code)
        assertEquals("Expected a semicolon", syntax.title)
        assertEquals(3, syntax.sourceLine)
        assertTrue(RustCoach.pastedDiagnostics("println!(\"error[E0308]: example\");").isEmpty())
        assertTrue(RustCoach.explain("album argument removal").contains("curated rules"))
    }

    @Test
    fun annotatedPasteRecognizesColorAndSeveralExplicitCodesWithoutDuplicates() {
        val ansi = "\u001B[31merror[E0502]\u001B[0m: cannot borrow as mutable"
        assertEquals("E0502", RustCoach.pastedDiagnostics(ansi).single().code)
        val explicit = RustCoach.pastedDiagnostics("Explain E0499, E0716 and E0499?")
        assertEquals(listOf("E0499", "E0716"), explicit.map { it.code })
    }

    @Test
    fun oversizedOrRepetitiousOutputHasBoundedGuidance() {
        val output = (1..100).joinToString("\n") { "error[E0425]: not in scope\n --> main.rs:$it:1" }
        assertEquals((1..5).toList(), RustCoach.pastedDiagnostics(output).map { it.sourceLine })
        assertTrue(RustCoach.pastedDiagnostics("Explain " + "E0308, ".repeat(10_000) + "E0308").isEmpty())
        assertTrue(RustCoach.pastedDiagnostics("x".repeat(32 * 1024) + "\nerror[E0308]: ignored").isEmpty())
    }

    @Test
    fun naturalLifetimeQuestionGetsAnExplanationRatherThanUnknownDiagnostic() {
        assertTrue(RustCoach.explain("What is a lifetime?").contains("does not extend"))
        assertTrue(RustCoach.pastedDiagnostics("Why does my result have type error_code_e0308?").isEmpty())
    }

    @Test
    fun sourceHintsExplainRecognizedSyntaxWithoutTreatingItAsCompilerOutput() {
        assertTrue(RustCoach.explainSelection("pub(crate) fn run() -> u32 { 42 }").contains("starts a function"))
        assertTrue(RustCoach.explainSelection("match option { None => 0, Some(n) => n }").contains("starts a match"))
        assertTrue(RustCoach.explainSelection("&mut item").contains("exclusive borrow"))
        assertTrue(RustCoach.explainSelection("\"error[E0308]: moved\"").contains("No supported Rust construct"))
        assertTrue(RustCoach.explainSelection("// fn not_a_function()").contains("No supported Rust construct"))
    }


    @Test
    fun questionMarkExplainsOptionInResultFromCompilerHeader() {
        val output = "error[E0277]: the `?` operator can only be used on `Result`s, not `Option`s, in a function that returns `Result`\n --> src/main.rs:8:31"
        val guidance = RustCoach.pastedDiagnostics(output).single()
        assertEquals("E0277", guidance.code)
        assertEquals(8, guidance.sourceLine)
        assertTrue(guidance.nextStep.contains("ok_or_else"))
    }

    @Test
    fun questionMarkDistinguishesReturningOptionAndConvertingResultErrors() {
        val option = RustCoach.forDiagnostic(
            "E0277", "the `?` operator can only be used on `Option`s, not `Result`s, in a function that returns `Option`"
        )
        val result = RustCoach.forDiagnostic(
            "E0277", "`?` couldn't convert the error to `ReportError`"
        )
        assertTrue(option.nextStep.contains("If losing the error is intentional"))
        assertTrue(result.nextStep.contains("map_err"))
        assertFalse(result.nextStep.contains("ok_or"))
    }

    @Test
    fun questionMarkUnitReturnDoesNotTurnAllTraitErrorsIntoPropagationErrors() {
        val unit = RustCoach.forDiagnostic(
            "E0277", "the `?` operator can only be used in a function that returns `Result` or `Option`"
        )
        assertTrue(unit.nextStep.contains("otherwise handle the case with match"))
        assertEquals("Trait bound not satisfied", RustCoach.forDiagnostic(
            "E0277", "`Widget` doesn't implement `Debug`; suggestion includes ?"
        ).title)
        assertEquals("Mismatched types", RustCoach.forDiagnostic(
            "E0308", "`?` couldn't convert the error"
        ).title)
    }

    @Test
    fun newCuratedCodesExplainCompilerErrorsWithoutSourceOrGuesswork() {
        val steps = mapOf(
            "E0004" to "explicit arm",
            "E0005" to "let-else",
            "E0061" to "supplies self",
            "E0369" to "operand types",
            "E0384" to "let mut",
            "E0505" to "finish using references",
            "E0506" to "last use",
            "E0594" to "exclusive &mut",
            "E0608" to "handle None first",
            "E0624" to "public method"
        )
        for ((code, text) in steps) {
            val guidance = RustCoach.forDiagnostic(code, "", 21)
            assertEquals(code, guidance.code)
            assertEquals(21, guidance.sourceLine)
            assertTrue("$code should explain $text", guidance.nextStep.contains(text))
        }
    }

    @Test
    fun indexedStrDistinguishesBytesScalarValuesAndByteRangeBoundaries() {
        val output = "error[E0277]: the type `str` cannot be indexed by `{integer}`\n --> src/main.rs:2:15"
        val guidance = RustCoach.pastedDiagnostics(output).single()
        assertEquals("E0277", guidance.code)
        assertEquals(2, guidance.sourceLine)
        assertTrue(guidance.explanation.contains("UTF-8"))
        assertTrue(guidance.nextStep.contains("as_bytes().get(i)"))
        assertTrue(guidance.nextStep.contains("chars().nth(i)"))
        assertTrue(guidance.nextStep.contains("character boundaries"))
    }

    @Test
    fun debugAndDisplayHaveDifferentTeachingSteps() {
        val debug = RustCoach.forDiagnostic("E0277", "`Meter` doesn't implement `Debug`")
        val display = RustCoach.forDiagnostic("E0277", "`Vec<Meter>` doesn't implement `std::fmt::Display`")
        assertTrue(debug.nextStep.contains("derive(Debug)"))
        assertTrue(debug.nextStep.contains("its fields implement"))
        assertTrue(display.nextStep.contains("user-facing text"))
        assertTrue(display.nextStep.contains("type implements Debug"))
        assertFalse(display.nextStep.contains("derive(Display)"))
    }

    @Test
    fun formattingLanguageAloneDoesNotOverrideRealTraitBoundGuidance() {
        val incidental = "`Meter` doesn't implement `Debug`; suggested format is {:?}"
        assertEquals("Trait bound not satisfied", RustCoach.forDiagnostic("E0277", incidental).title)
        assertEquals("Mismatched types", RustCoach.forDiagnostic("E0308", "`Meter` doesn't implement `Debug`").title)
    }

    private fun fixture(name: String): String =
        requireNotNull(javaClass.getResource("/rustc/$name.txt")).readText()
}
