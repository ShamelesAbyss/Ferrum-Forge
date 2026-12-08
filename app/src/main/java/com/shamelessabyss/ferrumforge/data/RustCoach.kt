package com.shamelessabyss.ferrumforge.data

/** Curated, offline rules. This is not a generative model or a Rust compiler. */
object RustCoach {
    fun explain(question: String): String {
        val text = question.lowercase()
        return when {
            "e0382" in text || "moved" in text || "move" in text ->
                "This looks like a moved-value question. A non-Copy value such as String has one owner. Assignment or passing it by value can transfer ownership, so the previous binding cannot be used afterward. Consider borrowing with & when the callee only needs temporary access."
            "e0502" in text || "borrow" in text || "borrowing" in text ->
                "Rust prevents overlapping access that could make data inconsistent. In general, you may have many shared references (&T), or one exclusive mutable reference (&mut T), but not both at the same time. Check how long each reference is used."
            "e0381" in text || "uninitialized" in text ->
                "The compiler cannot prove that this binding has a value on every path before it is read. Initialize it earlier, or structure the branches so every path produces a value."
            "e0308" in text ->
                "This is a mismatched-types diagnostic: Rust expected one type here but received another. Compare the expected and found types in the message, then check the function parameter or return type and the expression at the marked location. Use a conversion only when it preserves the intended meaning."
            "e0277" in text ->
                "This is an unsatisfied trait-bound diagnostic. The operation requires the concrete type to implement a trait. Check which trait and type the full message names; in generic code, add a bound only when every intended type argument should satisfy it, or use a type that already implements the trait."
            "e0599" in text ->
                "No matching method is available for this receiver type at that point. Check the receiver's inferred type and whether the method is inherent or comes from a trait that is in scope. If it should be your own method, define it on the intended type."
            "semicolon" in text || ";" in text ->
                "A semicolon turns an expression into a statement and discards its value. The final expression in a function can be returned by leaving off the semicolon."
            "mut" in text || "mutable" in text ->
                "Bindings are immutable by default. Add mut in the let binding only when you need to assign a new value to that same binding."
            "string" in text && ("clone" in text || "copy" in text) ->
                "String owns heap-allocated text and is not Copy. Cloning duplicates its contents; borrowing with &str or &String can avoid that allocation when ownership need not transfer."
            "function" in text || "fn " in text ->
                "A function is declared with fn. Give each parameter a type, and use -> Type for a return type. The final expression is returned when it has no trailing semicolon."
            "option" in text || "none" in text || "some" in text ->
                "Option<T> represents a value that may be present: Some(value) or absent: None. Match both cases or use another explicit handling method before using the inner value."
            "result" in text || "error" in text ->
                "Result<T, E> represents success as Ok(value) and failure as Err(error). Match both outcomes or propagate an error with ? from a function that returns a compatible Result."
            else ->
                "I can help with introductory Rust topics such as let, mutability, functions, String ownership, borrowing, Option, Result, and selected diagnostic codes E0382, E0381, E0502, E0308, E0277, and E0599. This offline companion uses curated rules, not generative AI. Try asking about one of those topics or paste a short compiler message."
        }
    }
}
