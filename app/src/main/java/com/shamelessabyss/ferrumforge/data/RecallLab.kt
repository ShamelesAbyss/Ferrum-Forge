package com.shamelessabyss.ferrumforge.data

internal enum class RecallTopic(val label: String) {
    OWNERSHIP("Ownership"), ITERATORS("Iterators"), ERRORS("Errors"), TESTING("Testing")
}

internal data class RecallChoice(val text: String, val feedback: String)

internal data class RecallCard(
    val id: String,
    val topic: RecallTopic,
    val prompt: String,
    val code: String,
    val choices: List<RecallChoice>,
    val correct: Int,
    val takeaway: String
)

/** Original, offline exercises. Code snippets are read-only and are never run by the app. */
internal object RecallLab {
    private fun card(
        id: String, topic: RecallTopic, prompt: String, code: String, correct: Int, takeaway: String,
        vararg choices: Pair<String, String>
    ) = RecallCard(id, topic, prompt, code.trimIndent(),
        choices.map { (text, feedback) -> RecallChoice(text, feedback) }, correct, takeaway)

    val cards = listOf(
        card("move-into-function", RecallTopic.OWNERSHIP,
            "Which change lets the caller keep using the String without copying its contents?",
            """
                fn show(s: String) { println!("{s}"); }
                let title = String::from("Forge");
                show(title);
                println!("{title}");
            """, 1, "Borrow read-only inputs when the caller keeps ownership.",
            "Call show(title.clone())" to "Cloning compiles, but it allocates and copies the String contents.",
            "Change the parameter to &str and call show(&title)" to "The function reads borrowed text. The owned String stays with the caller.",
            "Declare let mut title" to "Mutability permits edits. It does not prevent a move."),
        card("borrow-then-grow", RecallTopic.OWNERSHIP,
            "Which fix keeps the old length and does not clone the entire vector?",
            """
                let mut labels = vec![String::from("ion")];
                let old = &labels[0];
                labels.push(String::from("ash"));
                println!("{}", old.len());
            """, 2, "Extract the small value you need before a mutation that may move storage.",
            "Use &mut labels[0] instead" to "That reference still remains active across push, which also needs exclusive access.",
            "Reserve capacity before taking old" to "Capacity does not change the signature of push or make overlapping borrows legal.",
            "Store labels[0].len() in old_len before push" to "The length is a usize value. No reference remains in use across push."),
        card("copy-and-move", RecallTopic.OWNERSHIP,
            "What happens at the final println!?",
            """
                let note = String::from("ash");
                let count = 3;
                let pair = (note, count);
                println!("{count} / {}", pair.0);
            """, 0, "A move of one value says nothing about whether a different operand is Copy.",
            "It prints 3 / ash" to "The integer is copied into the tuple. The String is moved and then read via the tuple.",
            "It fails because count moved into pair" to "Integers implement Copy. The source variable remains available.",
            "It fails because pair.0 was moved when pair was created" to "The String moved into pair. Accessing it through its new owner is allowed."),
        card("take-after-filter", RecallTopic.ITERATORS,
            "What does this print?",
            """
                let xs = [1, 3, 2, 4, 6];
                let sum: i32 = xs.iter().copied()
                    .filter(|n| n % 2 == 0)
                    .take(2).sum();
                println!("{sum}");
            """, 2, "Read iterator adapters in order: take counts items yielded by the previous adapter.",
            "0" to "That would happen here if take(2) came before filter.",
            "12" to "That adds every even number. take(2) cuts off the third.",
            "6" to "Filtering yields 2, 4, 6, and take passes the first two to sum."),
        card("map-is-lazy", RecallTopic.ITERATORS,
            "What does this print?",
            """
                let mut calls = 0;
                {
                    let _work = [2, 4, 6].into_iter().map(|n| {
                        calls += 1;
                        n + 1
                    });
                }
                println!("{calls}");
            """, 1, "Building an iterator is not the same as consuming it. Use a terminal operation to do work.",
            "3" to "That counts all input values, but no one asks this iterator for a value.",
            "0" to "The closure is never run: _work is dropped without being consumed.",
            "It fails because calls is borrowed forever" to "The iterator and its closure are dropped at the end of the inner block."),
        card("collect-drop-errors", RecallTopic.ITERATORS,
            "How do you keep every valid number while ignoring bad input?",
            """
                let raw = ["5", "?", "7"];
                let parsed = raw.into_iter().map(str::parse::<u32>);
            """, 0, "Choose explicitly whether a bad row fails the whole operation or gets skipped.",
            "parsed.filter_map(Result::ok).collect::<Vec<_>>()" to "ok converts Err to None. filter_map skips it and keeps 5 and 7.",
            "parsed.collect::<Result<Vec<_>, _>>()" to "Collecting a Result stops at the first error instead of keeping later successes.",
            "parsed.map(Result::unwrap).collect::<Vec<_>>()" to "unwrap panics on the bad row."),
        card("question-mark-stops", RecallTopic.ERRORS,
            "What is the result of first(&[\"bad\", \"17\"])?",
            """
                fn first(items: &[&str]) -> Option<u32> {
                    for item in items {
                        let n = item.parse::<u32>().ok()?;
                        return Some(n);
                    }
                    None
                }
            """, 2, "On Option, ? returns None from the enclosing function, not just from the current iteration.",
            "Some(17)" to "Reaching 17 would require skipping the first None rather than propagating it.",
            "It panics" to "ok converts the parse error to None. The code does not use unwrap.",
            "None" to "The first parse error becomes None and ? returns before reaching 17."),
        card("result-empty-string", RecallTopic.ERRORS,
            "Which expression falls back to 42 only when parsing fails?",
            """
                let raw = "0";
                let parsed = raw.parse::<u32>();
            """, 1, "Keep a legitimate zero distinct from a parse error.",
            "parsed.unwrap_or(0).max(42)" to "max raises every valid value smaller than 42, including zero.",
            "parsed.unwrap_or(42)" to "An Ok retains its number, including zero. Only an Err yields 42.",
            "parsed.ok().filter(|&n| n != 0).unwrap_or(42)" to "The filter turns a legitimate zero into None."),
        card("else-branch-lazy", RecallTopic.ERRORS,
            "What is printed, in order?",
            """
                fn fallback() -> u32 {
                    println!("fallback");
                    9
                }
                let ready = Some(4u32);
                println!("{}", ready.unwrap_or(fallback()));
            """, 0, "Use unwrap_or_else(fallback) for a fallback you only want to execute when needed.",
            "fallback, then 4" to "The fallback argument is evaluated first, although unwrap_or returns the Some value.",
            "Only 4" to "That would be the result with unwrap_or_else instead.",
            "fallback, then 9" to "The fallback runs, but it cannot replace Some(4)."),
        card("upper-bound-counterexample", RecallTopic.TESTING,
            "Contract: both endpoints count as inside. Which test catches the bug?",
            """
                fn inside(value: i32, low: i32, high: i32) -> bool {
                    value >= low && value < high
                }
            """, 2, "Probe n−1, n and n+1 around a boundary. Interior samples miss off-by-one errors.",
            "assert!(inside(4, 3, 5));" to "Four is strictly inside. Both the correct and faulty functions accept it.",
            "assert!(inside(3, 3, 5));" to "The lower bound already uses >=, so this test passes in both versions.",
            "assert!(inside(5, 3, 5));" to "Five is the inclusive upper endpoint. The faulty function rejects it."),
        card("order-sensitive-contract", RecallTopic.TESTING,
            "Which input catches loss of order in this ascending-sorted implementation of a first-seen list?",
            """
                fn first_seen(xs: &[u32]) -> Vec<u32> {
                    let mut out = xs.to_vec();
                    out.sort_unstable();
                    out.dedup();
                    out
                }
            """, 1, "A regression example should distinguish the buggy algorithm from the specification.",
            "assert_eq!(first_seen(&[1, 1, 2]), vec![1, 2]);" to "First-seen and ascending order agree for that input.",
            "assert_eq!(first_seen(&[3, 1, 3]), vec![3, 1]);" to "This keeps the first 3 ahead of 1. Sorting would reverse those two.",
            "assert_eq!(first_seen(&[]), Vec::<u32>::new());" to "Empty input checks a useful edge, but neither one has an order to violate."),
        card("checked-sum-overflow", RecallTopic.TESTING,
            "The function must return None on overflow, even in optimized builds. Which test pins the bug?",
            """
                fn total(a: u8, b: u8) -> Option<u8> {
                    Some(a.wrapping_add(b))
                }
            """, 0, "Check observable failure at the type boundary, not whether a debug build happens to panic.",
            "assert_eq!(total(255, 1), None);" to "The sum is out of range. wrapping_add returns 0, while checked_add returns None.",
            "assert_eq!(total(254, 1), Some(255));" to "That sum still fits. Both implementations pass.",
            "assert_eq!(total(0, 0), Some(0));" to "Ordinary zero is legitimate and does not expose overflow.")
    )
}
