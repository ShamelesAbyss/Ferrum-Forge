package com.shamelessabyss.ferrumforge.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AcademyEvidenceTest {
    @Test
    fun legacyCompletionAndReviewDoNotInventACheck() {
        val evidence = AcademyEvidence.read(
            completed = setOf("first-program"),
            legacyDue = setOf("result"),
            rhythmRecords = setOf("first-program:not-a-record"),
            now = 100L
        )
        val academy = AcademyProgress(LessonCatalog.lessons, evidence.completed, evidence.due, evidence.checked)
        assertEquals(1, academy.completedCount)
        assertEquals(1, academy.reviewCount)
        assertEquals(0, academy.checkedCount)
        assertTrue(academy.isComplete("first-program"))
        assertFalse(academy.hasConceptualCheck("first-program"))
        assertFalse(academy.hasConceptualCheck("result"))
    }

    @Test
    fun completionCheckAndDueAreIndependentAndIgnoreRemovedLessonIds() {
        val evidence = AcademyEvidence.read(
            completed = setOf("first-program"),
            legacyDue = setOf("removed-lesson"),
            rhythmRecords = setOf(
                "result:1:100:999",
                "ownership-intro:0:200:200",
                "removed-lesson:1:200:250"
            ),
            now = 300L
        )
        val academy = AcademyProgress(LessonCatalog.lessons, evidence.completed, evidence.due, evidence.checked)
        assertEquals(1, academy.completedCount)
        assertEquals(2, academy.checkedCount)
        assertEquals(1, academy.reviewCount)
        assertFalse(academy.isComplete("result"))
        assertTrue(academy.hasConceptualCheck("result"))
        assertFalse(academy.needsReview("result"))
        assertTrue(academy.hasConceptualCheck("ownership-intro"))
        assertTrue(academy.needsReview("ownership-intro"))
    }
}
