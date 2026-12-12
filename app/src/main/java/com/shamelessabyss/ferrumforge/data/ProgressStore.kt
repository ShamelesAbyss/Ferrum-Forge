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

    fun completedLessons(context: Context): Flow<Set<String>> =
        context.ferrumDataStore.data.map { preferences -> preferences[completedLessonsKey] ?: emptySet() }

    fun reviewLessons(context: Context): Flow<Set<String>> =
        context.ferrumDataStore.data.map { preferences -> preferences[reviewLessonsKey].orEmpty() }

    internal suspend fun recordQuizCheck(context: Context, lesson: RustLesson, chosen: Int) {
        context.ferrumDataStore.edit { preferences ->
            preferences[reviewLessonsKey] = updateQuizReview(preferences[reviewLessonsKey].orEmpty(), lesson, chosen)
        }
    }

    suspend fun markLessonComplete(context: Context, lessonId: String) {
        context.ferrumDataStore.edit { preferences ->
            val current = preferences[completedLessonsKey].orEmpty()
            preferences[completedLessonsKey] = current + lessonId
        }
    }
}
