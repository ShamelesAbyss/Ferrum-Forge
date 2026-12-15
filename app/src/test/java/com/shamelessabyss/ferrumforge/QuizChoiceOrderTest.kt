package com.shamelessabyss.ferrumforge

import com.shamelessabyss.ferrumforge.data.quizChoiceOrder
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizChoiceOrderTest {
    @Test
    fun eachAttemptMapsEveryDisplayedSlotToTheOriginalIdentity() {
        val options = listOf("same wording", "same wording", "other")
        val correct = 1
        val observedPositions = (0..31).map { seed ->
            val shuffled = quizChoiceOrder(options.size, Random(seed))
            assertEquals(options.indices.toSet(), shuffled.toSet())
            val position = shuffled.indexOf(correct)
            assertEquals(correct, shuffled[position])
            assertTrue(shuffled.indexOf(0) != position)
            position
        }
        assertEquals(options.indices.toSet(), observedPositions.toSet())
    }

    @Test
    fun emptyAndSingleChoiceInputsAreBounded() {
        assertEquals(emptyList<Int>(), quizChoiceOrder(0).toList())
        assertEquals(listOf(0), quizChoiceOrder(1).toList())
    }
}
