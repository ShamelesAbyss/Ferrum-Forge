package com.shamelessabyss.ferrumforge.data

/** Existing local records, read without migration or assumptions about legacy data. */
internal data class AcademyEvidence(
    val completed: Set<String>,
    val checked: Set<String>,
    val due: Set<String>
) {
    companion object {
        fun read(completed: Set<String>, legacyDue: Set<String>, rhythmRecords: Set<String>, now: Long): AcademyEvidence {
            val rhythm = ReviewRhythm.unpackAll(rhythmRecords)
            return AcademyEvidence(
                completed = completed,
                checked = rhythm.keys,
                due = legacyDue + rhythm.filterValues { it.isDue(now) }.keys
            )
        }
    }
}

/** Search the durable curriculum, never a learner's source or conversation history. */
internal class AcademyProgress(
    private val lessons: List<RustLesson>,
    completed: Set<String>,
    review: Set<String> = emptySet(),
    checked: Set<String> = emptySet()
) {
    private val knownIds = lessons.mapTo(mutableSetOf()) { it.id }
    private val completedIds = completed.intersect(knownIds)
    private val reviewIds = review.intersect(knownIds)
    private val checkedIds = checked.intersect(knownIds)
    val completedCount: Int get() = completedIds.size
    val remainingMinutes: Int get() = lessons.filterNot { it.id in completedIds }.sumOf { it.durationMinutes }
    val nextLesson: RustLesson? get() = lessons.firstOrNull { it.id !in completedIds }

    val reviewCount: Int get() = reviewIds.size
    val checkedCount: Int get() = checkedIds.size
    fun hasConceptualCheck(id: String): Boolean = id in checkedIds
    fun isComplete(id: String): Boolean = id in completedIds
    fun needsReview(id: String): Boolean = id in reviewIds

    fun chapters(query: String, unfinishedOnly: Boolean, reviewOnly: Boolean = false): Map<String, List<RustLesson>> {
        val words = query.trim().split(Regex("\\s+")).filter(String::isNotEmpty)
        return lessons.filter { lesson ->
            (!unfinishedOnly || !isComplete(lesson.id)) && (!reviewOnly || needsReview(lesson.id)) && words.all { word ->
                lesson.title.contains(word, ignoreCase = true) ||
                    lesson.concept.contains(word, ignoreCase = true) ||
                    lesson.chapter.contains(word, ignoreCase = true) ||
                    lesson.id.contains(word, ignoreCase = true)
            }
        }.groupBy { it.chapter }
    }
}

internal fun lessonCanBeCompleted(isComplete: Boolean, checked: Boolean, selected: Int, correct: Int): Boolean =
    !isComplete && checked && selected == correct

/** Queue the last checked miss, not every keystroke, guess, or incorrect input. */
internal fun updateQuizReview(review: Set<String>, lesson: RustLesson, chosen: Int): Set<String> = when {
    chosen !in lesson.quizOptions.indices -> review
    chosen == lesson.correctOption -> review - lesson.id
    else -> review + lesson.id
}
