package com.shamelessabyss.ferrumforge.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TransferLabTest {
    @Test fun freshExamplesCoverTheFourTopicsWithoutAffectingRecallInventory() {
        assertEquals(12, RecallLab.cards.size)
        assertEquals(RecallTopic.entries.toList(), TransferLab.cards.map(RecallCard::topic))
        assertEquals(4, TransferLab.cards.map(RecallCard::id).toSet().size)
        val oldIds = RecallLab.cards.map(RecallCard::id).toSet()
        val oldPrograms = RecallLab.cards.map(RecallCard::code).toSet()
        assertTrue(TransferLab.cards.all { it.id !in oldIds && it.code !in oldPrograms })
    }

    @Test fun prioritizesMissedTopicsWithoutDroppingOrRepeatingProblems() {
        val deck = TransferLab.indicesFor(listOf(RecallTopic.ERRORS, RecallTopic.ERRORS, RecallTopic.TESTING))
        assertEquals(listOf(2, 3, 0, 1), deck.toList())
        assertEquals(listOf(0, 1, 2, 3), TransferLab.indicesFor(emptyList()).toList())
        assertEquals(listOf(1, 0, 2, 3), TransferLab.indicesFor(listOf(RecallTopic.ITERATORS)).toList())
    }

    @Test fun eachChoiceExplainsItsReasoningAndCorrectAnswersRemainPinned() {
        assertEquals(
            listOf("mica / flint", "4 / 3", "parsed.transpose()",
                "Call debit with ID 4 twice; assert balance == 2."),
            TransferLab.cards.map { it.choices[it.correct].text }
        )
        TransferLab.cards.forEach { card ->
            assertEquals(3, card.choices.size)
            assertEquals(3, card.choices.map(RecallChoice::feedback).toSet().size)
            assertTrue(card.choices.all { it.feedback.isNotBlank() })
            assertTrue(card.takeaway.isNotBlank())
        }
    }
}
