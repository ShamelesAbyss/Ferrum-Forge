package com.shamelessabyss.ferrumforge.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ferrumDataStore by preferencesDataStore(name = "ferrum_forge_preferences")

object ProgressStore {
    private val completedLessonsKey = stringSetPreferencesKey("completed_lessons")
    private val reviewLessonsKey = stringSetPreferencesKey("academy_review_lessons")
    private val reviewRhythmKey = stringSetPreferencesKey("academy_review_rhythm_v1")

    fun completedLessons(context: Context): Flow<Set<String>> =
        context.ferrumDataStore.data.map { preferences -> preferences[completedLessonsKey] ?: emptySet() }

    fun reviewLessons(context: Context): Flow<Set<String>> =
        context.ferrumDataStore.data.map { preferences ->
            val now = System.currentTimeMillis()
            preferences[reviewLessonsKey].orEmpty() +
                ReviewRhythm.unpackAll(preferences[reviewRhythmKey].orEmpty())
                    .filterValues { it.isDue(now) }.keys
        }

    private val quizVariantsKey = stringSetPreferencesKey("academy_quiz_variants_v1")

    internal fun quizVariants(context: Context): Flow<Set<String>> =
        context.ferrumDataStore.data.map { it[quizVariantsKey].orEmpty() }

    internal suspend fun recordQuizCheck(context: Context, lesson: RustLesson, chosen: Int, variantId: String) {
        if (chosen !in lesson.quizOptions.indices) return
        val checkedAt = System.currentTimeMillis()
        context.ferrumDataStore.edit { preferences ->
            preferences[quizVariantsKey] = recordQuizVariant(preferences[quizVariantsKey].orEmpty(), lesson.id, variantId)
            preferences[reviewLessonsKey] = updateQuizReview(preferences[reviewLessonsKey].orEmpty(), lesson, chosen)
            preferences[reviewRhythmKey] = ReviewRhythm.recordInSet(
                preferences[reviewRhythmKey].orEmpty(), lesson.id, chosen == lesson.correctOption, checkedAt
            )
        }
    }

    suspend fun markLessonComplete(context: Context, lessonId: String) {
        context.ferrumDataStore.edit { preferences ->
            val current = preferences[completedLessonsKey].orEmpty()
            preferences[completedLessonsKey] = current + lessonId
        }
    }
}
