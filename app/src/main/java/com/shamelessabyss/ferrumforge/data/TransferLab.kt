package com.shamelessabyss.ferrumforge.data

/** Fresh contexts for checking transfer, kept separate from the core Recall Lab deck. */
internal object TransferLab {
    val cards = listOf(
        RecallCard(
            id = "transfer-detach-labels",
            topic = RecallTopic.OWNERSHIP,
            prompt = "After detaching the label batch, what does the program print?",
            code = """
                let mut pending = vec![String::from("mica")];
                let slot = &mut pending;
                let batch = std::mem::take(slot);
                pending.push(String::from("flint"));
                println!("{} / {}", batch[0], pending[0]);
            """.trimIndent(),
            choices = listOf(
                RecallChoice("mica / flint", "take moves the old Vec out and replaces it with an empty Vec. The later push changes only the replacement."),
                RecallChoice("flint / flint", "batch owns the detached Vec. Neither access points at the other's buffer."),
                RecallChoice("It fails because pending remains borrowed", "slot has no further use after take. Its mutable borrow can end before push.")
            ),
            correct = 0,
            takeaway = "Return or replace a value through &mut when the caller should keep a usable slot."
        ),
        RecallCard(
            id = "transfer-visit-until-match",
            topic = RecallTopic.ITERATORS,
            prompt = "Which numbers does the program print, in order?",
            code = """
                let mut calls = 0;
                let first_ready = [5, 9, 4, 6].into_iter()
                    .inspect(|_| calls += 1)
                    .find(|n| n % 2 == 0);
                println!("{} / {calls}", first_ready.unwrap());
            """.trimIndent(),
            choices = listOf(
                RecallChoice("4 / 4", "find stops at 4, so 6 is never visited."),
                RecallChoice("4 / 3", "inspect visits 5, 9 and 4. The first match ends find before another request."),
                RecallChoice("4 / 1", "inspect comes before find and sees the rejected inputs as well as the match.")
            ),
            correct = 1,
            takeaway = "Track both what the consumer returns and how many upstream values it demands."
        ),
        RecallCard(
            id = "transfer-optional-threshold",
            topic = RecallTopic.ERRORS,
            prompt = "A missing threshold is allowed; a malformed one must return an error. Which expression keeps those cases distinct?",
            code = """
                use std::num::ParseIntError;

                fn threshold(raw: Option<&str>) -> Result<Option<u8>, ParseIntError> {
                    let parsed = raw.map(str::parse::<u8>);
                    // Return parsed in the declared type.
                }
            """.trimIndent(),
            choices = listOf(
                RecallChoice("Ok(parsed.and_then(Result::ok))", "This handles absence, but also erases every parse error."),
                RecallChoice("Ok(parsed.map(Result::unwrap))", "A malformed present value would panic rather than returning Err."),
                RecallChoice("parsed.transpose()", "This maps None to Ok(None), Some(Ok(n)) to Ok(Some(n)), and Some(Err(e)) to Err(e).")
            ),
            correct = 2,
            takeaway = "Keep absence and failure separate when callers need to recover from them differently."
        ),
        RecallCard(
            id = "transfer-idempotent-debit",
            topic = RecallTopic.TESTING,
            prompt = "Contract: retrying the same event ID must not debit twice. Which test catches this implementation?",
            code = """
                fn debit(balance: &mut u32, _event_id: u32) {
                    *balance -= 1;
                }

                // Each test starts with balance = 3.
            """.trimIndent(),
            choices = listOf(
                RecallChoice("Call debit with IDs 4 and 7; assert balance == 1.", "Both are new IDs. Even a correct de-duplicating implementation debits twice."),
                RecallChoice("Call debit with ID 4 twice; assert balance == 2.", "The second ID is a retry. The implementation debits again and leaves 1, exposing the defect."),
                RecallChoice("Call debit with ID 4 once; assert balance == 2.", "The first call is not a retry, so both versions pass.")
            ),
            correct = 1,
            takeaway = "Assert the observable effect at the repeated event, not just an ordinary call."
        )
    )

    fun indicesFor(missedTopics: Iterable<RecallTopic>): IntArray {
        val missed = missedTopics.toSet()
        return cards.indices.sortedBy { if (cards[it].topic in missed) 0 else 1 }.toIntArray()
    }
}
