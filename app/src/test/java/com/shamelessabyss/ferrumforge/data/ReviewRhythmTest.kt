package com.shamelessabyss.ferrumforge.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewRhythmTest {
    private val start = 1_800_000_000_000L
    private val day = 86_400_000L

    @Test fun repeatedSuccessBeforeDueDoesNotEarnAnotherInterval() {
        var rhythm = ReviewRhythm.record(null, correct = true, start)!!
        assertEquals(1, rhythm.stage)
        assertEquals(start + day, rhythm.dueAtMillis)
        assertFalse(rhythm.isDue(start + day - 1))
        assertTrue(rhythm.isDue(start + day))
        assertEquals(rhythm, ReviewRhythm.record(rhythm, true, start + 1))
        for ((nextStage, delay) in listOf(2 to 3, 3 to 7, 4 to 14, 5 to 30, 5 to 30)) {
            val due = rhythm.dueAtMillis
            rhythm = ReviewRhythm.record(rhythm, true, due)!!
            assertEquals(nextStage, rhythm.stage)
            assertEquals(due + delay * day, rhythm.dueAtMillis)
        }
    }

    @Test fun missedCheckIsDueAndRelearnedAtFirstInterval() {
        val correct = ReviewRhythm.record(null, true, start)!!
        val wrong = ReviewRhythm.record(correct, false, start + 1000)!!
        assertEquals(0, wrong.stage)
        assertTrue(wrong.isDue(start + 1000))
        assertEquals(1, ReviewRhythm.record(wrong, true, start + 1001)?.stage)
        assertEquals(wrong, ReviewRhythm.record(wrong, true, start - 1000))
        assertNull(ReviewRhythm.record(null, false, 0))
    }

    @Test fun newLedgerDoesNotInferMasteryOrReviewDateFromLegacyProgress() {
        val corrupt = setOf("old-lesson", "quiz-pass", "also-odd:99:1000:1234", "unknown:0:1000:1234")
        assertTrue(ReviewRhythm.unpackAll(corrupt).isEmpty())
        val first = ReviewRhythm.recordInSet(corrupt, "ownership-intro", true, start)
        val next = ReviewRhythm.recordInSet(first, "borrowing", false, start + 1000)
        assertTrue(next.containsAll(corrupt))
        assertEquals(setOf("ownership-intro", "borrowing"), ReviewRhythm.unpackAll(next).keys)
        assertEquals(next, ReviewRhythm.recordInSet(next, "bad:id", true, start))
    }

    @Test fun boundaryArithmeticAndCorruptDuplicateSelectionStayConservative() {
        val clockEnd = Long.MAX_VALUE - 1
        assertEquals(Long.MAX_VALUE, ReviewRhythm.record(null, true, clockEnd)?.dueAtMillis)
        assertEquals(
            ReviewRhythm(0, start, start),
            ReviewRhythm.unpackAll(setOf("test:0:$start:$start", "test:2:$start:${start + day}"))["test"]
        )
    }
}
