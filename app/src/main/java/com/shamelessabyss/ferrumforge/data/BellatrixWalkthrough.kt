package com.shamelessabyss.ferrumforge.data

/** Authored diagnostic exercises; never generates edits to learner code. */
internal object BellatrixWalkthrough {
    data class Step(val title: String, val text: String, val code: String? = null)
    data class Guide(val code: String, val title: String, val steps: List<Step>)

    private val moveGuide = Guide(
        "E0382", "Trace a moved String", listOf(
            Step(
                "Find the handoff",
                "Find the first line that transfers a value, then the later line that tries to reuse the old binding. Does the receiving function need to keep the String, or only read it?"
            ),
            Step(
                "Explain the move",
                "A String is not Copy. Passing an owned String to a parameter of type String moves it. If the function only reads the text, a shared reference can let the caller keep ownership."
            ),
            Step(
                "Try a related example",
                "Predict why this example cannot print the label twice. Read the parameter type and trace which binding is still usable after show returns.",
                """
                    fn show(label: String) {
                        println!("{label}");
                    }

                    fn main() {
                        let label = String::from("forge");
                        show(label);
                        println!("{label}");
                    }
                """.trimIndent()
            ),
            Step(
                "One possible solution",
                "Use &str when show only needs to read the text. If the function must keep the value, borrowing may not fit; instead decide who should own it.",
                """
                    fn show(label: &str) {
                        println!("{label}");
                    }

                    fn main() {
                        let label = String::from("forge");
                        show(&label);
                        println!("{label}");
                    }
                """.trimIndent()
            )
        )
    )
    fun forDiagnosticCode(code: String?): Guide? = moveGuide.takeIf { it.code == code }

    fun forInput(input: String): Guide? =
        moveGuide.takeIf { guide -> RustCoach.pastedDiagnostics(input).any { it.code == guide.code } }
}
