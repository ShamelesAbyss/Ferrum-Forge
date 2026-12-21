package com.shamelessabyss.ferrumforge

import com.shamelessabyss.ferrumforge.data.LessonCatalog
import com.shamelessabyss.ferrumforge.data.RustCoach
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LessonCatalogTest {
    @Test
    fun curriculumContainsAtLeastOneHundredLessonsAcrossElevenStages() {
        val lessons = LessonCatalog.lessons
        val chapters = lessons.map { it.chapter }.distinct()

        assertTrue("Expected at least 100 authored lessons", lessons.size >= 100)
        assertEquals("Expected eleven ordered learning stages", 11, chapters.size)
        assertTrue(chapters.first().startsWith("Stage I ·"))
        assertTrue(chapters.last().startsWith("Stage XI ·"))
    }

    @Test
    fun lessonsHaveUniqueSlugsTitlesAndSubstantiveFields() {
        val lessons = LessonCatalog.lessons
        val slug = Regex("^[a-z0-9]+(?:-[a-z0-9]+)*$")

        assertEquals(lessons.size, lessons.map { it.id }.toSet().size)
        assertEquals(lessons.size, lessons.map { it.title }.toSet().size)
        assertTrue(lessons.all { lesson ->
            slug.matches(lesson.id) && lesson.title.isNotBlank() && lesson.chapter.isNotBlank() &&
                lesson.durationMinutes in 1..60 && lesson.concept.length >= 20 &&
                lesson.explanation.length >= 40 && lesson.example.length >= 10 &&
                lesson.expectedBehavior.length >= 20 && lesson.exercise.length >= 25 &&
                lesson.hint.length >= 10 && lesson.quizQuestion.length >= 10
        })
    }

    @Test
    fun eachQuizHasThreeDistinctChoicesAndAValidAnswerIndex() {
        assertTrue(LessonCatalog.lessons.all { lesson ->
            lesson.quizOptions.size == 3 && lesson.quizOptions.toSet().size == 3 &&
                lesson.quizOptions.all(String::isNotBlank) &&
                lesson.correctOption in lesson.quizOptions.indices
        })
    }

    @Test
    fun ownershipDiagnosticGetsPlainLanguageExplanation() {
        val explanation = RustCoach.explain("error[E0382]: value borrowed after move")
        assertTrue(explanation.contains("ownership", ignoreCase = true))
    }

    @Test
    fun assistantDisclosesItsRuleBasedScope() {
        assertTrue(RustCoach.explain("Can you prove my whole program is correct?").contains("curated rules"))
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

    @Test
    fun commonTypeTraitAndMissingMethodDiagnosticsGetDistinctHints() {
        val mismatch = RustCoach.explain("error[E0308]: mismatched types, expected i32, found &str")
        val traitBound = RustCoach.explain("error[E0277]: trait bound Foo: Debug is not satisfied")
        val missingMethod = RustCoach.explain("error[E0599]: no method named chocolate found for type Mouth")

        assertTrue(mismatch.contains("mismatched-types diagnostic"))
        assertTrue(traitBound.contains("unsatisfied trait-bound diagnostic"))
        assertTrue(missingMethod.contains("receiver type"))
    }
}
