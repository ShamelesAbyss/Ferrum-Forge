package com.shamelessabyss.ferrumforge.data

internal data class ReasoningFrame(
    val code: String,
    val question: String,
    val choices: List<String>,
    val answer: Int,
    val bindings: String,
    val value: String,
    val explanation: String
)

internal data class ReasoningTrace(
    val title: String,
    val subtitle: String,
    val frames: List<ReasoningFrame>
)

internal val reasoningTraces = listOf(
    ReasoningTrace("Follow a move", "Trace owner changes without guessing at copies.", listOf(
        ReasoningFrame(
            "let title = String::from(\"Forge\");",
            "What can read the String after this line?",
            listOf("Only title", "No binding until it is printed", "Every &str in scope"), 0,
            "title owns the String", "\"Forge\"",
            "String owns a growable buffer. This binding owns it as soon as the initializer completes."
        ),
        ReasoningFrame(
            "let edited = title;",
            "Which binding can still be used?",
            listOf("Both, because assignment clones", "Only edited", "Only title, because edited is immutable"), 1,
            "title moved · edited owns the String", "\"Forge\"",
            "Assignment moves a String. The payload is not duplicated. Mutability and ownership are separate: an immutable binding can still own a value."
        ),
        ReasoningFrame(
            "println!(\"{edited}\");",
            "Does formatting take ownership?",
            listOf("Yes, so edited is gone", "It always makes a clone", "No, edited remains usable"), 2,
            "edited still owns the String", "Printed: Forge",
            "This formatting expression borrows the value. You can print it again; if you had printed title instead, rustc would reject the use after move."
        )
    )),
    ReasoningTrace("Find the last borrow", "See why the next edit is allowed, or not.", listOf(
        ReasoningFrame(
            "let mut words = vec![1, 2];\nlet first = &words[0];",
            "What does first hold?",
            listOf("A second Vec", "An immutable reference to the element", "A mutable reference because words is mut"), 1,
            "words owns the Vec · first borrows an element", "[1, 2]",
            "The ampersand here creates a shared reference. The mut on the owner does not turn this reference into a mutable one."
        ),
        ReasoningFrame(
            "println!(\"{first}\");",
            "This is the last use of first. When can that borrow end?",
            listOf("Only at the closing brace", "Only after drop(words)", "After this use, before the next line"), 2,
            "words owns the Vec · first has no later uses", "Printed: 1",
            "The reference can remain in lexical scope without its borrow blocking later edits. This distinction is called non-lexical lifetimes."
        ),
        ReasoningFrame(
            "words.push(3);",
            "Would this compile if a later line printed first again?",
            listOf("No, the shared borrow would still be needed", "Yes, because this push happens first", "Yes, because the numbers are Copy"), 0,
            "In this program, words is exclusively borrowed by push", "[1, 2, 3]",
            "If you use first again, the borrow must remain valid across push. A push may relocate the buffer, so Rust rejects that version even if the Vec happens to have spare capacity."
        )
    )),
    ReasoningTrace("Watch a lazy iterator", "Distinguish building a pipeline from consuming it.", listOf(
        ReasoningFrame(
            "let inputs = [1, 2, 3];\nlet mapped = inputs.iter().map(|n| n * 2);",
            "How many times has the mapping closure run?",
            listOf("Zero", "One", "Three"), 0,
            "inputs still owns the array · mapped borrows it", "No output yet",
            "Creating the adapter records how to transform each element. Nothing asks it for a value until a consumer makes a request."
        ),
        ReasoningFrame(
            "let mut first_two = mapped.take(2);",
            "Where is the new two-element collection?",
            listOf("In a Vec on the heap", "There isn't one", "On the stack beside inputs"), 1,
            "first_two owns the adapter · inputs still owns the array", "No output yet",
            "take stores a limit and wraps the iterator. It is still lazy; it does not collect the prefix into another array or Vec."
        ),
        ReasoningFrame(
            "let first = first_two.next();\nlet second = first_two.next();\nlet end = first_two.next();",
            "What are the three returned values?",
            listOf("Some(1), Some(2), Some(3)", "Some(2), Some(4), Some(6)", "Some(2), Some(4), None"), 2,
            "The original array remains unchanged", "Some(2), Some(4), None",
            "The limit stops the pipeline from requesting a third value. A consumer that stops early need not run every item through its adapters."
        )
    )),
    ReasoningTrace("Trace an early return", "See which statements don't run when ? sees Err.", listOf(
        ReasoningFrame(
            "fn total(text: &str) -> Result<u32, std::num::ParseIntError> {",
            "Who owns the characters passed as text?",
            listOf("The total function", "The caller or another original owner", "The next Result"), 1,
            "text is a shared reference", "Input for this trace: \"rust\"",
            "A &str borrows text. It may refer to a String's buffer or to a string literal; this function does not need to own either."
        ),
        ReasoningFrame(
            "    let amount = text.parse::<u32>()?;",
            "What does ? do on the input \"rust\"?",
            listOf("Sets amount to 0", "Panics", "Returns the error from total"), 2,
            "amount is never initialized", "Err(ParseIntError)",
            "The parse returns Err rather than panicking. The ? operator propagates the compatible error to the caller and does not execute the remainder of the function."
        ),
        ReasoningFrame(
            "    Ok(amount.saturating_add(1))\n}",
            "For the input \"41\", what does the caller get?",
            listOf("Ok(42)", "41 directly", "Err after the addition"), 0,
            "Only the successful path reaches this line", "Ok(42)",
            "For valid input, ? extracts the value and leaves you in the function. The last expression wraps the new value in Ok."
        )
    ))
)
