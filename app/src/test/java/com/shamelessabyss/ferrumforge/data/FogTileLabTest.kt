package com.shamelessabyss.ferrumforge.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FogTileLabTest {
    @Test fun originalBankAndCorrectPathStayStable() {
        assertEquals(12, RecallLab.cards.size)
        assertEquals(4, TransferLab.cards.size)
        val steps = FogTileLab.steps
        assertEquals(listOf("1. Predict", "2. Explain", "3. Transfer"), steps.map { it.title })
        assertEquals(listOf(1, 0, 2), steps.map { it.correct })
        assertNull(FogTileLab.followUp(steps.map { it.correct }))
    }

    @Test fun distractorsExposeSpecificMisconceptionsWithoutTrackingLearnerData() {
        val ids = FogTileLab.steps.flatMap { step ->
            step.options.filterIndexed { index, option ->
                assertTrue(option.feedback.isNotBlank())
                !step.isCorrect(index)
            }.map { requireNotNull(it.misconception).id }
        }.toSet()
        assertEquals(
            setOf("all-field-borrows-overlap", "method-body-narrows-receiver", "first-borrow-already-ended"),
            ids
        )
        assertTrue(FogTileLab.followUp(listOf(2, 0, 2))!!.contains("distinct fields"))
        assertTrue(FogTileLab.followUp(listOf(1, 2, 2))!!.contains("last use"))
        assertTrue(FogTileLab.followUp(listOf(1, 0, 0))!!.contains("parameter type"))
    }
}
