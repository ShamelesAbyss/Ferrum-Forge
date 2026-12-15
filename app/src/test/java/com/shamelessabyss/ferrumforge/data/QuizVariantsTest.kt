package com.shamelessabyss.ferrumforge.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizVariantsTest {
    @Test
    fun savedRotationIsPerLessonAndLegacyStateStartsWithOriginal() {
        val owner = "ownership-intro"
        val result = "result"
        assertEquals(ORIGINAL_QUIZ, preferredQuizVariant(owner, emptySet()))
        val first = recordQuizVariant(emptySet(), owner, ORIGINAL_QUIZ)
        assertEquals("return-owner", preferredQuizVariant(owner, first))
        assertEquals(ORIGINAL_QUIZ, preferredQuizVariant(result, first))
        val both = recordQuizVariant(first, result, ORIGINAL_QUIZ)
        assertEquals("u8-out-of-range", preferredQuizVariant(result, both))
        val resultOnly = recordQuizVariant(both, owner, "return-owner")
        assertEquals(ORIGINAL_QUIZ, preferredQuizVariant(owner, resultOnly))
        assertEquals("u8-out-of-range", preferredQuizVariant(result, resultOnly))
        assertEquals(resultOnly, recordQuizVariant(resultOnly, "unrelated", ORIGINAL_QUIZ))
        assertEquals(ORIGINAL_QUIZ, preferredQuizVariant(owner, setOf("ownership-intro:old-key")))
        assertNull(quizVariant(owner, "old-key"))
    }

    @Test
    fun variantScoringKeepsTheConceptAndUsesItsOwnAnswerContract() {
        val lesson = LessonCatalog.lessons.single { it.id == "result" }
        val id = nextQuizVariant(lesson.id, ORIGINAL_QUIZ)
        val variant = requireNotNull(quizVariant(lesson.id, id))
        val alternate = variant.forLesson(lesson)
        assertEquals(lesson.id, alternate.id)
        assertEquals(lesson.example, alternate.example)
        assertEquals(variant.answers.size, variant.feedback.size)
        assertEquals(1, alternate.correctOption)
        assertTrue(lesson.correctOption != alternate.correctOption)
        assertEquals(emptySet<String>(), updateQuizReview(setOf(lesson.id), alternate, 1))
        assertEquals(setOf(lesson.id), updateQuizReview(emptySet(), alternate, lesson.correctOption))
    }
}
