package com.shamelessabyss.ferrumforge.data

/** Curated teaching only: never compiles, guesses a fix, or sends the input anywhere. */
object RustCoach {
    data class Guidance(
        val code: String?,
        val title: String,
        val explanation: String,
        val nextStep: String,
        val sourceLine: Int? = null
    ) {
        val heading: String get() = listOfNotNull(code, title, sourceLine?.let { "line $it" })
            .joinToString(" · ")

        fun asText(): String = "$heading\n$explanation\nTry this: $nextStep"
    }

    private data class Tip(val title: String, val explanation: String, val nextStep: String)

    private val tips = mapOf(
        "E0004" to Tip(
            "Match does not cover every case",
            "A match must handle every possible value. The compiler names a pattern that can still reach this match.",
            "Write an explicit arm for one missing case. For an Option or Result, decide what absence or failure means here before adding a wildcard."
        ),
        "E0005" to Tip(
            "Binding pattern can fail to match",
            "A plain let pattern must match every possible value. A pattern such as Some(value) skips None, so it cannot be used alone in this binding.",
            "Use match or if let to handle both outcomes, or use let-else with an early return when the unmatched case should stop this function."
        ),
        "E0061" to Tip(
            "Wrong number of arguments",
            "The call supplied a different number of arguments from the function or method signature.",
            "Open the signature and match each argument to its parameter in order. In a method call, the value before the dot already supplies self."
        ),
        "E0106" to Tip(
            "Missing lifetime specifier",
            "Rust cannot tell which input the returned reference borrows from, or how long a stored reference must live.",
            "If you return a borrow, identify its actual owner and make the relationship explicit. If the function creates the value, consider returning an owned value instead."
        ),
        "E0277" to Tip(
            "Trait bound not satisfied",
            "This is an unsatisfied trait-bound diagnostic: the named type does not implement a trait required by this operation.",
            "Find the concrete type and required trait first. Add a generic bound only if that requirement belongs in the function's contract."
        ),
        "E0282" to Tip(
            "Type annotation needed",
            "Several concrete types fit what Rust knows so far.",
            "Annotate the expression or binding with the intended type. For an empty vector, that could be Vec<String> if the elements should be owned strings."
        ),
        "E0308" to Tip(
            "Mismatched types",
            "This is a mismatched-types diagnostic: Rust expected one type and found another.",
            "Compare the expected and found types at the marked expression, then trace where the expected type is required. Convert only when the conversion preserves the meaning."
        ),
        "E0369" to Tip(
            "Operator not supported for these types",
            "The operator has no applicable implementation for the operand types reported by rustc.",
            "Write down both operand types and decide what the operation means. For concatenation, check whether you have owned String values or borrowed &str values before changing either operand."
        ),
        "E0381" to Tip(
            "Possibly uninitialized binding",
            "A path to this read can reach the binding before it has a value.",
            "Make each branch produce a value, or return early in branches that cannot."
        ),
        "E0382" to Tip(
            "Use after move",
            "A non-Copy value has one owner. This move transferred ownership away from the original binding.",
            "Find the earlier move in rustc's notes. If the receiving operation only reads the value, let it take a reference instead of taking ownership."
        ),
        "E0384" to Tip(
            "Cannot reassign this binding",
            "The binding is immutable, so assigning a second value to it is not permitted.",
            "If this is one evolving value, declare the original binding with let mut. If the next value is a new stage with a different meaning or type, consider a new binding instead."
        ),
        "E0412" to Tip(
            "Type not in scope",
            "Rust could not resolve that name as a type in this scope.",
            "Check the spelling, module path and imports. For a type parameter, check that it was declared on the item."
        ),
        "E0425" to Tip(
            "Value not in scope",
            "Rust could not find the named value where this expression uses it.",
            "Check the spelling and the braces around its declaration. If a module owns it, check the path and visibility."
        ),
        "E0499" to Tip(
            "Overlapping mutable borrows",
            "Two exclusive borrows of the same value overlap while still needed.",
            "Finish using the first borrow before taking the second. For two disjoint slice regions, consider split_at_mut rather than taking two indexed borrows."
        ),
        "E0505" to Tip(
            "Cannot move a value while it is borrowed",
            "This operation would transfer ownership before a reference to the value is finished.",
            "Ask whether the receiving function really needs to own the value. If it does, finish using references to the value before transferring it."
        ),
        "E0506" to Tip(
            "Cannot assign while a value is borrowed",
            "This assignment would replace a value while a reference to it is still needed.",
            "Find the last use of the reference. Move the replacement after that use, or copy out only the small independent data that needs to survive."
        ),
        "E0502" to Tip(
            "Shared and mutable borrow overlap",
            "Rust prevents overlapping access through a shared and an exclusive borrow of the same value.",
            "Find the later use that keeps the first borrow alive. Move that use earlier or reorganize the code so reading and mutation happen in separate steps."
        ),
        "E0515" to Tip(
            "Returning a reference to local data",
            "The referenced value is created inside the function and drops when the function returns.",
            "Return an owned value, or return a reference that actually points into an input. A lifetime annotation alone will not keep a local value alive."
        ),
        "E0594" to Tip(
            "Cannot write through this access",
            "The reported assignment target does not offer writable access at this point.",
            "Find the owner and inspect the access path, especially an & parameter or a dereference. If editing is part of the API, pass exclusive &mut access from the owner."
        ),
        "E0596" to Tip(
            "Cannot borrow as mutable",
            "This binding or reference does not let you take exclusive mutable access.",
            "Decide whether mutation is intended. You may need a mutable binding for an owned value, or an &mut parameter instead of & for a borrowed value."
        ),
        "E0597" to Tip(
            "Borrow outlives its owner",
            "The owner is dropped before the last use of a reference into it.",
            "Try keeping the owner in a wider scope, using the reference sooner, or storing an owned value if it must survive the original owner."
        ),
        "E0599" to Tip(
            "Method not available",
            "Rust could not find an applicable method on this receiver type at the call.",
            "Check the receiver's actual type, whether the method is provided by a trait in scope, and whether its trait bounds are satisfied."
        ),
        "E0601" to Tip(
            "Missing binary entry point",
            "A Rust executable needs a main function at the crate root.",
            "For a runnable Forge snippet, check that fn main() is at the top level. If you intended a library, use a library build instead."
        ),
        "E0608" to Tip(
            "This value cannot be indexed that way",
            "Rust cannot use bracket indexing on the receiver with the index type shown.",
            "Inspect the receiver type. If it is Option<Vec<T>>, handle None first. Then use get on the Vec inside Some to handle an out-of-range index explicitly."
        ),
        "E0624" to Tip(
            "Associated item is private",
            "The item exists but this code is outside the scope that can access it.",
            "Look for an existing public method or constructor first. If you own the module, expose only the operation the caller needs rather than making its implementation public."
        ),
        "E0716" to Tip(
            "Temporary dropped while borrowed",
            "The expression creates a temporary owner that is dropped while its borrow is still needed.",
            "Bind the owned result to a local variable in a scope that includes every use, then borrow from that binding."

        )
    )
    private val optionInResult = Tip(
        "Option cannot supply this Result error",
        "Here, ? would need to return a Result error for None, but Option does not carry one.",
        "Give absence a meaning here: use ok_or or ok_or_else with the error this function should return, or match None if absence is part of normal control flow."
    )
    private val resultInOption = Tip(
        "Result error cannot propagate into Option",
        "Here, ? could return an error from the inner Result, but the enclosing Option cannot carry that error.",
        "If the caller needs the error, consider returning a compatible Result. If losing the error is intentional, use ok() or match Err explicitly."
    )
    private val incompatibleError = Tip(
        "The error types do not convert",
        "Here, ? needs to turn the inner error into the enclosing Result's error type. Rust found no conversion.",
        "Compare the two error types in rustc's notes. Use map_err for a deliberate translation at this boundary, or implement From only if the same conversion belongs everywhere."
    )
    private val unsupportedQuestionMarkReturn = Tip(
        "The enclosing return type cannot use ?",
        "The ? operator can return early. Rust says the enclosing function or closure cannot return the failure produced here.",
        "Check the enclosing return type, not just the expression before ?. Return a compatible Result or Option when failure should propagate; otherwise handle the case with match."
    )
    // Refine this broad trait-bound code only for known rustc diagnostic headers.
    private fun questionMarkTip(message: String): Tip? = when {
        message.startsWith("the `?` operator can only be used on `Option`s, not `Result`s", ignoreCase = true) -> resultInOption
        message.startsWith("the `?` operator can only be used on `Result`s, not `Option`s", ignoreCase = true) -> optionInResult
        message.startsWith("`?` couldn't convert the error", ignoreCase = true) -> incompatibleError
        message.startsWith("the `?` operator can only be used in a", ignoreCase = true) -> unsupportedQuestionMarkReturn
        else -> null
    }

    private val textIndexing = Tip(
        "Text indexing needs a byte or character decision",
        "Rust strings are UTF-8. A whole number does not say whether you want a raw byte, a Unicode scalar value, or a user-visible character.",
        "Use as_bytes().get(i) for one byte or chars().nth(i) for one Unicode scalar value. For a byte-range slice, use get(start..end) to check both bounds and character boundaries."
    )
    private val missingDebug = Tip(
        "The type has no Debug representation",
        "An operation requires Debug: for example, debug formatting with {:?} or a function that declares a Debug bound.",
        "Check the diagnostic notes for who requires Debug. If you own a struct and its fields implement Debug, derive(Debug) can provide a developer-facing representation. Otherwise choose a field or another representation that already supports it."
    )
    private val missingDisplay = Tip(
        "The type has no Display representation",
        "An operation requires Display: for example, user-facing formatting with {} or a function that declares a Display bound.",
        "Decide who will read this output. For user-facing text, format specific fields or implement Display for your own type. Use {:?} only when you need debug output and the type implements Debug."
    )
    private val missingFormattingTrait = Regex(
        """^`[^`\r\n]{1,240}` doesn't implement `(?:(?:std|core)::fmt::)?(Debug|Display)`$"""
    )
    private fun traitBoundTip(message: String): Tip? {
        val header = message.trimStart()
        questionMarkTip(header)?.let { return it }
        if (header.startsWith("the type `str` cannot be indexed by `")) return textIndexing
        return when (missingFormattingTrait.matchEntire(header)?.groupValues?.get(1)) {
            "Debug" -> missingDebug
            "Display" -> missingDisplay
            else -> null
        }
    }

    private val missingSemicolon = Tip(
        "Expected a semicolon",
        "Rust reached the next token before the preceding statement was complete.",
        "Check the preceding statement at the marked position. Keep a function's final expression semicolon-free if you intend to return its value."
    )
    private val unclosedDelimiter = Tip(
        "Unclosed delimiter",
        "An opening brace, bracket or parenthesis does not have the closing token rustc expected.",
        "Start at the opening token shown in the diagnostic and match pairs inward. Correct the first malformed pair before interpreting later errors."
    )
    private val fallback = "I use curated rules for selected Rust diagnostics and topics offline, but I can't diagnose arbitrary source. Paste a rustc error header or ask a specific question about ownership, borrowing, lifetimes or a Rust type."

    private val exactCode = Regex("E[0-9]{4}", RegexOption.IGNORE_CASE)
    private val terminalHeader = Regex(
        """^error(?:\[(E[0-9]{4})])?:\s+(.+)$""",
        RegexOption.IGNORE_CASE
    )
    private val location = Regex("""^\s*-->\s+.+:([1-9][0-9]*):[1-9][0-9]*\s*$""")
    private val explicitCodes = Regex(
        """(?i)^(?:(?:(?:please\s+)?explain|what\s+is|why|rustc|error(?:\s+code)?|diagnostic(?:\s+code)?)\s+)?E[0-9]{4}(?:(?:\s*,\s*|\s+and\s+)E[0-9]{4})*[?.]?\s*$"""
    )
    private val topicWords = Regex("""[a-z]+""")
    private val ansi = Regex("""\u001B\[[0-9;]*m""")
    private const val MAX_PASTE_CHARS = 32 * 1024
    private const val MAX_GUIDANCE = 5

    /** Call with the actual compiler fields, not source text or WASI stdout. */
    fun forDiagnostic(code: String?, message: String, sourceLine: Int? = null): Guidance {
        val normalized = code?.trim()?.takeIf(exactCode::matches)?.uppercase()
        val tip = when {
            normalized == "E0277" -> traitBoundTip(message) ?: tips[normalized]
            normalized != null -> tips[normalized]
            message.startsWith("expected `;`", ignoreCase = true) -> missingSemicolon
            message.startsWith("this file contains an unclosed delimiter", ignoreCase = true) ||
                message.startsWith("mismatched closing delimiter", ignoreCase = true) -> unclosedDelimiter
            else -> null
        } ?: Tip(
            "No curated explanation yet",
            "Bellatrix does not recognize this diagnostic. The compiler message is the source of truth.",
            "Read the marked expression and any note or help lines. If rustc provided a code, look it up in the official Rust Error Index."
        )
        return Guidance(normalized, tip.title, tip.explanation, tip.nextStep, sourceLine?.takeIf { it > 0 })
    }

    /** Reads pasted human-readable rustc output, or a question explicitly asking about error codes. */
    fun pastedDiagnostics(input: String): List<Guidance> {
        val text = ansi.replace(input.take(MAX_PASTE_CHARS), "").trim()
        if (text.length <= 500 && explicitCodes.matches(text)) {
            return exactCode.findAll(text).map { forDiagnostic(it.value, "") }.distinct().take(MAX_GUIDANCE).toList()
        }
        val results = linkedSetOf<Guidance>()
        var pending: Pair<String?, String>? = null
        var sourceLine: Int? = null

        fun collectPending() {
            pending?.let { (code, message) ->
                results += forDiagnostic(code, message, sourceLine)
            }
            pending = null
            sourceLine = null
        }

        for (line in text.lineSequence()) {
            val header = terminalHeader.matchEntire(line)
            if (header != null) {
                collectPending()
                if (results.size == MAX_GUIDANCE) return results.toList()
                val message = header.groupValues[2]
                val code = header.groups[1]?.value
                if (code != null || !message.startsWith("aborting due to ")) pending = code to message
            } else if (pending != null && sourceLine == null) {
                sourceLine = location.matchEntire(line)?.groupValues?.get(1)?.toIntOrNull()
            }
        }
        collectPending()
        return results.take(MAX_GUIDANCE)
    }

    private val selectionStart = Regex(
        """^(?:pub(?:\([a-z:]+\))?\s+)?(?:async\s+)?(?:const\s+)?(fn|let|match|impl|trait|struct|enum|use)\b"""
    )
    private val mutableReferenceStart = Regex("""^&\s*mut\b""")

    /** The user selected source rather than asking a question. Only label visible syntax. */
    fun explainSelection(source: String): String {
        if (source.length > 2_000) return "Select a shorter Rust expression or declaration for an offline hint."
        val text = source.trimStart()
        if (mutableReferenceStart.containsMatchIn(text)) {
            return "`&mut` is an exclusive borrow. Identify the owner and the point where the borrow is last used. This hint does not check whether the borrow is valid."
        }
        return when (selectionStart.find(text)?.groupValues?.get(1)) {
            "fn" -> "This starts a function. Look for the input types in parentheses, the optional return type after `->`, and the final expression in the body."
            "let" -> "This starts a binding. Look for the name or pattern before `=`, the value after it, and `mut` only if the binding must be mutable."
            "match" -> "This starts a match expression. Read the input first, then each pattern and its result after `=>`. Rust checks that every possible case is covered."
            "impl" -> "This starts an implementation. `impl Type` adds methods to the type; `impl Trait for Type` describes how the type fulfills that trait."
            "trait" -> "This starts a trait. Look for methods a type must provide and any default implementations it can reuse."
            "struct" -> "This starts a structure that groups fields. Check each field's type and consider which pieces should be public."
            "enum" -> "This starts an enum, whose values are one of several named variants. A match lets you handle what each variant carries."
            "use" -> "This starts an import. Read the module path and check whether it brings a type, function or trait into scope."
            else -> "No supported Rust construct was identified at the start of this selection. Select a declaration or a match, or paste a real rustc error in Bellatrix. No code was analyzed or changed."
        }
    }

    fun explain(question: String): String {
        val diagnostics = pastedDiagnostics(question)
        if (diagnostics.isNotEmpty()) return diagnostics.joinToString("\n\n", transform = Guidance::asText)

        // Treat multiline snippets and compiler excerpts as source, not as natural-language keywords.
        if (question.length > 500) return fallback
        val prompt = question.trim()
        if ('\n' in prompt || prompt.startsWith("```")) return fallback
        val words = topicWords.findAll(prompt.lowercase()).map { it.value }.toSet()
        fun about(vararg choices: String) = choices.any(words::contains)
        return when {
            about("borrow", "borrows", "borrowing", "borrowed") ->
                "Rust permits many shared references (&T) or one exclusive reference (&mut T) to the same value while they are in use. To trace a conflict, mark where each reference is created and where it is last used."
            about("ownership", "move", "moves", "moved") ->
                "Moving a non-Copy value such as String transfers ownership. If the next operation only needs to read it, try an &str parameter and pass a borrow instead."
            about("lifetime", "lifetimes") ->
                "A lifetime relates how long references can be used; an annotation does not extend the life of the owned value. Ask which input the output borrows from, and keep that owner alive while the reference is used."
            about("semicolon", "semicolons") ->
                "A semicolon makes an expression into a statement and discards its value. Leave it off the final expression when you intend to return that expression's value."
            about("mut", "mutable", "mutability") ->
                "Bindings are immutable by default. Use let mut when reassigning a binding or taking a mutable borrow from it. That is distinct from types that permit interior mutability through a shared reference."
            "string" in words && about("clone", "copy", "cloning") ->
                "String owns heap-allocated text and is not Copy. Cloning duplicates the text; borrowing as &str avoids that allocation when ownership need not transfer."
            about("functions", "function", "fn") ->
                "Declare a function with fn. Each parameter has a type, and -> Type declares the return type. The final expression is returned if it has no trailing semicolon."
            about("option") ->
                "Option<T> is Some(value) or None. Use match, if let, or a method like map to handle presence deliberately rather than assuming a value exists."
            about("result") ->
                "Result<T, E> is Ok(value) or Err(error). Match both outcomes, or use ? to return an error from a function with a compatible return type."
            else -> fallback
        }
    }
}
