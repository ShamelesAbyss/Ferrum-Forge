package com.shamelessabyss.ferrumforge

import com.shamelessabyss.ferrumforge.data.LessonCatalog
import com.shamelessabyss.ferrumforge.data.RustCoach
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LessonCatalogTest {
    @Test
    fun lessonsHaveUniqueIdsAndSubstantiveExerciseFields() {
        val lessons = LessonCatalog.lessons
        assertEquals(lessons.size, lessons.map { it.id }.toSet().size)
        assertTrue(lessons.size >= 7)
        assertTrue(lessons.all {
            it.concept.isNotBlank() && it.explanation.isNotBlank() && it.exercise.isNotBlank() &&
                it.hint.isNotBlank() && it.expectedBehavior.isNotBlank() && it.quizQuestion.isNotBlank()
        })
    }

    @Test
    fun quizAnswersPointToValidOptions() {
        assertTrue(LessonCatalog.lessons.all { it.correctOption in it.quizOptions.indices })
    }

    @Test
    fun ownershipDiagnosticGetsPlainLanguageExplanation() {
        val explanation = RustCoach.explain("error[E0382]: value borrowed after move")
        assertTrue(explanation.contains("ownership", ignoreCase = true))
    }

    @Test
    fun assistantDisclosesItsRuleBasedScope() {
        assertTrue(RustCoach.explain("What is a lifetime?").contains("curated rules"))
    }

    @Test
    fun moveAndBorrowDiagnosticsReceiveDifferentGuidance() {
        val move = RustCoach.explain("error[E0382]: use of moved value")
        val borrow = RustCoach.explain("error[E0502]: cannot borrow as mutable")
        assertTrue(move.contains("one owner"))
        assertTrue(borrow.contains("overlapping access"))
    }

    @Test
    fun optionAndResultGuidanceNamesTheirVariants() {
        assertTrue(RustCoach.explain("How do I use Option?").contains("Some(value)"))
        assertTrue(RustCoach.explain("How do I use Result?").contains("Err(error)"))
    }
}
