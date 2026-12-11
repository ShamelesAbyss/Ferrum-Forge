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

    @Test fun completionRequiresCheckingTheCorrectAnswer() {
        assertFalse(lessonCanBeCompleted(false, false, 2, 2))
        assertFalse(lessonCanBeCompleted(false, true, 1, 2))
        assertTrue(lessonCanBeCompleted(false, true, 2, 2))
        assertFalse(lessonCanBeCompleted(true, true, 2, 2))
    }
}
