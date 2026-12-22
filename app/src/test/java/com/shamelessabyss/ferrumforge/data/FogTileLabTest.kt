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
        assertEquals(listOf("1. Predict", "2. Explain", "3. Transfer", "4. Apply to a row"), steps.map { it.title })
        assertEquals(listOf(1, 0, 2, 1), steps.map { it.correct })
        assertNull(FogTileLab.followUp(steps.map { it.correct }))
    }

    @Test fun rowContrastKeepsEarlierAnswersAndOffersDistinctFeedback() {
        assertNull(FogTileLab.followUp(listOf(1, 0, 2)))
        assertTrue(FogTileLab.followUp(listOf(1, 0, 2, 0))!!.contains("runtime comparison"))
        assertTrue(FogTileLab.followUp(listOf(1, 0, 2, 2))!!.contains("disjoint mutable references"))
        assertTrue(FogTileLab.indexedRow.contains("if i == j"))
        assertTrue(FogTileLab.checkedRow.contains("get_disjoint_mut([i, j])"))
    }

    @Test fun distractorsExposeSpecificMisconceptionsWithoutTrackingLearnerData() {
        val ids = FogTileLab.steps.flatMap { step ->
            step.options.filterIndexed { index, option ->
                assertTrue(option.feedback.isNotBlank())
                !step.isCorrect(index)
            }.map { requireNotNull(it.misconception).id }
        }.toSet()
        assertEquals(
            setOf("all-field-borrows-overlap", "method-body-narrows-receiver", "first-borrow-already-ended",
                "unequal-indices-prove-disjoint", "slice-elements-never-disjoint"),
            ids
        )
        assertTrue(FogTileLab.followUp(listOf(2, 0, 2))!!.contains("distinct fields"))
        assertTrue(FogTileLab.followUp(listOf(1, 2, 2))!!.contains("last use"))
        assertTrue(FogTileLab.followUp(listOf(1, 0, 0))!!.contains("parameter type"))
    }
}
