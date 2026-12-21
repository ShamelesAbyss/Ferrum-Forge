package com.shamelessabyss.ferrumforge.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecallLabTest {
    @Test fun coversAllFourTopicsWithoutDuplicateIds() {
        val cards = RecallLab.cards
        assertEquals(12, cards.size)
        assertEquals(cards.size, cards.map(RecallCard::id).toSet().size)
        assertEquals(RecallTopic.entries.toSet(), cards.map(RecallCard::topic).toSet())
        RecallTopic.entries.forEach { topic -> assertEquals(3, cards.count { it.topic == topic }) }
    }

    @Test fun everyCardCanBeScoredAndEveryDistractorGetsFeedback() {
        for (card in RecallLab.cards) {
            assertEquals(3, card.choices.size)
            assertTrue(card.id, card.correct in card.choices.indices)
            assertEquals(3, card.choices.map(RecallChoice::text).toSet().size)
            assertEquals(3, card.choices.map(RecallChoice::feedback).toSet().size)
            assertTrue(card.choices.all { it.text.isNotBlank() && it.feedback.isNotBlank() })
            assertTrue(card.prompt.isNotBlank() && card.code.isNotBlank() && card.takeaway.isNotBlank())
        }
        assertEquals((0..2).toSet(), RecallLab.cards.map(RecallCard::correct).toSet())
    }

    @Test fun keyTrapAnswersStayAttachedToTheirExplanations() {
        val cards = RecallLab.cards.associateBy(RecallCard::id)
        assertAnswer(cards.getValue("take-after-filter"), "6")
        assertAnswer(cards.getValue("map-is-lazy"), "0")
        assertAnswer(cards.getValue("question-mark-stops"), "None")
        assertAnswer(cards.getValue("else-branch-lazy"), "fallback, then 4")
        assertAnswer(cards.getValue("checked-sum-overflow"), "assert_eq!(total(255, 1), None);")
    }

    private fun assertAnswer(card: RecallCard, expected: String) {
        assertEquals(expected, card.choices[card.correct].text)
    }
}
