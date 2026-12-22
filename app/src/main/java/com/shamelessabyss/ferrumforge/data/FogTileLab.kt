package com.shamelessabyss.ferrumforge.data

/** One authored ownership contrast; kept outside the lesson and Recall progress stores. */
internal object FogTileLab {
    enum class Misconception(val id: String) {
        ALL_FIELD_BORROWS_OVERLAP("all-field-borrows-overlap"),
        METHOD_BODY_NARROWS_RECEIVER("method-body-narrows-receiver"),
        FIRST_BORROW_ALREADY_ENDED("first-borrow-already-ended")
    }

    data class Option(val label: String, val feedback: String, val misconception: Misconception? = null)
    data class Step(val title: String, val question: String, val options: List<Option>, val correct: Int) {
        fun isCorrect(choice: Int) = choice == correct
    }

    val setup = """
        struct Tile { seen: bool, glow: u8 }

        impl Tile {
            fn brighten(&mut self) { self.glow += 1; }
        }

        fn update(tile: &mut Tile) {
            let flag = &mut tile.seen;
            // Choose one middle statement.
            *flag = true;
        }
    """.trimIndent()

    const val direct = "tile.glow += 1;"
    const val receiver = "tile.brighten();"
    const val fieldOnly = "brighten(&mut tile.glow);"
    const val fieldHelper = "fn brighten(glow: &mut u8) { *glow += 1; }"

    val steps = listOf(
        Step("1. Predict", "Which variant compiles?", listOf(
            Option("Both A and B", "The two operations have different borrow scopes at the call site. A accesses a field; B borrows the receiver.", Misconception.METHOD_BODY_NARROWS_RECEIVER),
            Option("A only", "A works. The direct field edit is permitted; the method call is rejected with E0499."),
            Option("Neither A nor B", "Two fields can be borrowed independently. A does not borrow the whole struct.", Misconception.ALL_FIELD_BORROWS_OVERLAP)
        ), 1),
        Step("2. Explain", "Why does the compiler treat the variants differently?", listOf(
            Option("Direct access targets glow; &mut self targets the whole tile.", "The flag still points into seen because its assignment follows the edit. Named fields are disjoint, but the whole tile includes seen."),
            Option("The compiler checks which field is written inside each method body.", "The caller checks the method signature, not which fields an implementation happens to write today.", Misconception.METHOD_BODY_NARROWS_RECEIVER),
            Option("The flag borrow ended before both edits.", "The later *flag = true uses the first mutable reference after the middle statement, so that borrow is still live there.", Misconception.FIRST_BORROW_ALREADY_ENDED)
        ), 0),
        Step("3. Transfer", "Keep the flag live and move the brightness edit into a reusable helper. Which refactor works?", listOf(
            Option("Keep tile.brighten() and make its method body touch only glow.", "The current method already does that. Its &mut self signature still requires exclusive access to the entire receiver.", Misconception.METHOD_BODY_NARROWS_RECEIVER),
            Option("Pass the whole tile to a free helper: brighten(tile).", "Moving the definition out of impl does not make a whole-tile parameter narrower.", Misconception.METHOD_BODY_NARROWS_RECEIVER),
            Option("Give a free helper &mut u8 and call brighten(&mut tile.glow).", "The caller creates an exclusive borrow only of glow. The existing disjoint flag borrow stays valid and can be used afterwards.")
        ), 2)
    )

    fun followUp(answers: List<Int>): String? {
        val misconception = steps.zip(answers).mapNotNull { (step, answer) ->
            step.options.getOrNull(answer)?.misconception
        }.lastOrNull() ?: return null
        return when (misconception) {
            Misconception.ALL_FIELD_BORROWS_OVERLAP ->
                "Review which path each borrow covers: tile.seen and tile.glow are distinct fields."
            Misconception.METHOD_BODY_NARROWS_RECEIVER ->
                "Read the parameter type before the body: &mut Tile covers both fields, but &mut u8 can cover only glow."
            Misconception.FIRST_BORROW_ALREADY_ENDED ->
                "Mark the last use of flag. Its assignment runs after the middle statement."
        }
    }
}
