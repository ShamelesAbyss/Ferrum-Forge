package com.shamelessabyss.ferrumforge.data

import org.junit.Assert.*
import org.junit.Test

class AcademyProgressTest {
    private val lessons = LessonCatalog.lessons

    @Test fun staleIdsDoNotInflateProgressAndNextFollowsCatalogOrder() {
        val progress = AcademyProgress(lessons, setOf(lessons.first().id, "removed-id"))
        assertEquals(1, progress.completedCount)
        assertEquals(lessons[1].id, progress.nextLesson?.id)
        assertEquals(lessons.drop(1).sumOf { it.durationMinutes }, progress.remainingMinutes)
    }

    @Test fun searchFindsIntermediateTopicAndRespectsUnfinishedFilter() {
        val progress = AcademyProgress(lessons, setOf("validated-newtypes"))
        assertTrue(progress.chapters("  INVARIANT   newtype ", false).values.flatten().any { it.id == "validated-newtypes" })
        assertTrue(progress.chapters("invariant newtype", true).values.flatten().none { it.id == "validated-newtypes" })
        assertTrue(progress.chapters("nonexistent steel topic", false).isEmpty())
    }

    @Test fun reviewIgnoresStaleIdsAndCombinesWithSearchAndCompletionFilters() {
        val progress = AcademyProgress(
            lessons, setOf("slice-patterns"), setOf("slice-patterns", "entry-api", "retired-lesson")
        )
        assertEquals(2, progress.reviewCount)
        assertTrue(progress.isComplete("slice-patterns"))
        assertTrue(progress.needsReview("slice-patterns"))
        assertEquals(listOf("slice-patterns"),
            progress.chapters("slice patterns", false, reviewOnly = true).values.flatten().map { it.id })
        assertTrue(progress.chapters("slice patterns", true, reviewOnly = true).isEmpty())
        assertEquals(listOf("entry-api"), progress.chapters("", true, reviewOnly = true).values.flatten().map { it.id })
    }

    @Test fun queueRecordsOnlyCheckedValidMissesAndClearsOnlyTheCorrectedLesson() {
        val lesson = lessons.first { it.id == "slice-patterns" }
        val wrong = lesson.quizOptions.indices.first { it != lesson.correctOption }
        val other = setOf("entry-api")
        val review = updateQuizReview(other, lesson, wrong)
        assertEquals(other + lesson.id, review)
        assertEquals(review, updateQuizReview(review, lesson, wrong))
        assertEquals(review, updateQuizReview(review, lesson, -1))
        assertEquals(other, updateQuizReview(review, lesson, lesson.correctOption))
    }

    @Test fun completionRequiresCheckingTheCorrectAnswer() {
        assertFalse(lessonCanBeCompleted(false, false, 2, 2))
        assertFalse(lessonCanBeCompleted(false, true, 1, 2))
        assertTrue(lessonCanBeCompleted(false, true, 2, 2))
        assertFalse(lessonCanBeCompleted(true, true, 2, 2))
    }
}
