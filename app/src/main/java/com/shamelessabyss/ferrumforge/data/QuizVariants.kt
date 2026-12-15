package com.shamelessabyss.ferrumforge.data

internal const val ORIGINAL_QUIZ = "original"

internal data class QuizVariant(
    val id: String,
    val question: String,
    val code: String,
    val answers: List<String>,
    val correct: Int,
    val feedback: List<String>
) {
    fun forLesson(lesson: RustLesson): RustLesson = lesson.copy(
        quizQuestion = question, quizOptions = answers, correctOption = correct
    )
}

private val alternatives = mapOf(
    "ownership-intro" to QuizVariant(
        id = "return-owner",
        question = "Which binding can print the String after hand_back returns?",
        code = """
            fn hand_back(text: String) -> String { text }

            let original = String::from("ore");
            let returned = hand_back(original);
        """.trimIndent(),
        answers = listOf("Only original", "Only returned", "Both original and returned"),
        correct = 1,
        feedback = listOf(
            "Passing original by value moves it into text. Returning that String does not reinitialize original.",
            "The String moves into text, then into returned. Only returned owns it after the call.",
            "There is no clone here. Passing and returning a String moves one value, rather than making a second owner."
        )
    ),
    "result" to QuizVariant(
        id = "u8-out-of-range",
        question = "Which line prints, and can the program continue after this match?",
        code = """
            match "256".parse::<u8>() {
                Ok(_) => println!("accepted"),
                Err(_) => println!("out of range"),
            }
        """.trimIndent(),
        answers = listOf(
            "accepted, then the program continues",
            "out of range, then the program continues",
            "Nothing: parse panics before match"
        ),
        correct = 1,
        feedback = listOf(
            "256 is valid decimal text, but u8 only holds 0 through 255. The parse returns Err.",
            "The value is too large for u8, so match runs the Err arm. That arm handles the error and execution continues.",
            "This parse returns a Result rather than panicking. The Err arm handles its failure without unwrap."
        )
    )
)

internal fun quizVariant(lessonId: String, variantId: String): QuizVariant? =
    alternatives[lessonId]?.takeIf { it.id == variantId }

internal fun nextQuizVariant(lessonId: String, checkedId: String): String =
    if (checkedId == ORIGINAL_QUIZ) alternatives[lessonId]?.id ?: ORIGINAL_QUIZ else ORIGINAL_QUIZ

internal fun preferredQuizVariant(lessonId: String, saved: Set<String>): String =
    alternatives[lessonId]?.id?.takeIf { "$lessonId:$it" in saved } ?: ORIGINAL_QUIZ

internal fun recordQuizVariant(saved: Set<String>, lessonId: String, checkedId: String): Set<String> {
    if (lessonId !in alternatives) return saved
    val next = nextQuizVariant(lessonId, checkedId)
    val remaining = saved.filterNot { it.substringBefore(':') == lessonId }.toSet()
    return if (next == ORIGINAL_QUIZ) remaining else remaining + "$lessonId:$next"
}
