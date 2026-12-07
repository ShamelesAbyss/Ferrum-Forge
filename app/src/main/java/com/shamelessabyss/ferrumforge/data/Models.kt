package com.shamelessabyss.ferrumforge.data

data class RustLesson(
    val id: String,
    val chapter: String,
    val title: String,
    val durationMinutes: Int,
    val concept: String,
    val explanation: String,
    val example: String,
    val expectedBehavior: String,
    val exercise: String,
    val hint: String,
    val quizQuestion: String,
    val quizOptions: List<String>,
    val correctOption: Int
)

data class LocalProject(
    val name: String,
    val folder: String,
    val modifiedAtMillis: Long,
    val isFavorite: Boolean = false
)

data class KnowledgeArticle(
    val title: String,
    val summary: String,
    val url: String? = null
)
