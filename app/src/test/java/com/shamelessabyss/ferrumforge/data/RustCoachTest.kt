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

    private fun fixture(name: String): String =
        requireNotNull(javaClass.getResource("/rustc/$name.txt")).readText()
}
