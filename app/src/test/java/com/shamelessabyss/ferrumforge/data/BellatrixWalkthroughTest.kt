package com.shamelessabyss.ferrumforge.data

import org.junit.Assert.*
import org.junit.Test

class BellatrixWalkthroughTest {
    @Test
    fun usesOnlyRecognizedDiagnostics() {
        val pasted = BellatrixWalkthrough.forInput("error[E0382]: borrow of moved value: label")
        assertNotNull(pasted)
        assertEquals(pasted, BellatrixWalkthrough.forDiagnosticCode("E0382"))
        assertNull(BellatrixWalkthrough.forDiagnosticCode("E0308"))
        assertNull(BellatrixWalkthrough.forDiagnosticCode(null))
        assertEquals(pasted, BellatrixWalkthrough.forInput("E0382"))
        assertNull(BellatrixWalkthrough.forInput("// output mentions E0382"))
        assertNull(BellatrixWalkthrough.forInput("error[E0308]: mismatched types"))
    }

    @Test
    fun startsWithReasoningAndKeepsSolutionLast() {
        val steps = requireNotNull(BellatrixWalkthrough.forInput("E0382")).steps
        assertEquals(4, steps.size)
        assertNull(steps[0].code)
        assertNull(steps[1].code)
        assertTrue(steps[2].code.orEmpty().contains("show(label)"))
        assertTrue(steps[3].code.orEmpty().contains("show(&label)"))
    }
}
