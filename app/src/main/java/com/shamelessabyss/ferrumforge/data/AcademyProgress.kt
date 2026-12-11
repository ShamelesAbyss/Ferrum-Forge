package com.shamelessabyss.ferrumforge.data

/** Search the durable curriculum, never a learner's source or conversation history. */
internal class AcademyProgress(private val lessons: List<RustLesson>, completed: Set<String>) {
    private val completedIds = completed.intersect(lessons.mapTo(mutableSetOf()) { it.id })
    val completedCount: Int get() = completedIds.size
    val remainingMinutes: Int get() = lessons.filterNot { it.id in completedIds }.sumOf { it.durationMinutes }
    val nextLesson: RustLesson? get() = lessons.firstOrNull { it.id !in completedIds }

    fun isComplete(id: String): Boolean = id in completedIds

    fun chapters(query: String, unfinishedOnly: Boolean): Map<String, List<RustLesson>> {
        val words = query.trim().split(Regex("\\s+")).filter(String::isNotEmpty)
        return lessons.filter { lesson ->
            (!unfinishedOnly || !isComplete(lesson.id)) && words.all { word ->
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
