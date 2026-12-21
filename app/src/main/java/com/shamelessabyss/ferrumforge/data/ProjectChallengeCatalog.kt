package com.shamelessabyss.ferrumforge.data

/** A local learning brief; challenges are prompts, not executable projects or compiler results. */
data class ProjectChallenge(
    val id: String,
    val title: String,
    val difficulty: String,
    val estimatedMinutes: Int,
    val brief: String,
    val requirements: List<String>,
    val acceptanceChecks: List<String>,
    val concepts: List<String>
)

object ProjectChallengeCatalog {
    val challenges = listOf(
        ProjectChallenge(
            "habit-tracker", "Habit Tracker", "Starter", 45,
            "Design a weekly habit tracker that makes missed days visible without losing the learner's history.",
            listOf("Model a habit and its dated completion records.", "Support adding, renaming, and archiving a habit.", "Summarize completed days and the current streak for a selected week."),
            listOf("An unknown habit ID returns a clear error.", "Completing the same habit twice on one date does not double-count.", "An empty tracker prints a helpful empty-state message."),
            listOf("structs", "Vec", "Option", "date-like values")
        ),
        ProjectChallenge(
            "unit-converter", "Unit Converter", "Starter", 40,
            "Build a precise temperature and distance converter that validates user-entered numbers instead of silently coercing them.",
            listOf("Convert Celsius and Fahrenheit in both directions.", "Convert kilometres and miles in both directions.", "Keep conversion formulas in small named functions and format results to a chosen precision."),
            listOf("Malformed, infinite, or out-of-range input is reported as an error.", "Round-trip conversions stay within a documented tolerance.", "The menu rejects unknown conversion choices without panicking."),
            listOf("functions", "Result", "floating-point arithmetic")
        ),
        ProjectChallenge(
            "stockroom-planner", "Stockroom Reorder Planner", "Starter", 55,
            "Help a small shop decide which products need reordering while keeping quantities and thresholds consistent.",
            listOf("Store products with a SKU, description, quantity, and reorder point.", "Record stock received and stock removed through validated operations.", "Produce a sorted report of items at or below their reorder points."),
            listOf("A removal larger than the available quantity is rejected.", "Duplicate SKUs are detected rather than creating ambiguous records.", "The reorder report is deterministic and excludes healthy stock."),
            listOf("structs", "HashMap", "ownership", "validation")
        ),
        ProjectChallenge(
            "word-frequency", "Word-Frequency Explorer", "Starter", 60,
            "Analyze a user-provided passage and produce a stable, readable summary of its most frequent words.",
            listOf("Normalize case and define how punctuation and Unicode letters are handled.", "Count total words, distinct words, and occurrences per normalized token.", "Show the top five words with deterministic tie-breaking."),
            listOf("An empty or whitespace-only passage has a safe result.", "Words tied in frequency always appear in the same order.", "The report's counts add up to the number of accepted tokens."),
            listOf("String", "iterators", "HashMap", "sorting")
        ),
        ProjectChallenge(
            "contact-book", "Contact Book", "Builder", 70,
            "Create a small contact directory with predictable search behavior and careful handling of duplicate identities.",
            listOf("Add, edit, remove, and list contacts with name, email, and optional phone.", "Search names case-insensitively by partial match.", "Prevent duplicate normalized email addresses and validate required fields."),
            listOf("Editing one contact does not change another contact with a similar name.", "A missing contact returns a useful not-found result.", "Search results are ordered consistently regardless of insertion order."),
            listOf("structs", "Vec", "iterators", "Result")
        ),
        ProjectChallenge(
            "recipe-scaler", "Recipe Scaler", "Builder", 55,
            "Scale a recipe from its original serving count while preserving units and clearly flagging amounts that need human judgment.",
            listOf("Represent ingredient name, amount, and unit separately.", "Scale each amount using a positive target serving count.", "Format common fractional quantities in a readable way and mark unusual quantities."),
            listOf("Zero or negative serving counts are rejected.", "Units and ingredient names remain unchanged during scaling.", "A recipe with no ingredients produces a clear empty state."),
            listOf("structs", "Vec", "numeric types", "formatting")
        ),
        ProjectChallenge(
            "expense-splitter", "Expense Splitter", "Builder", 75,
            "Split shared expenses among friends without floating-point cent drift or hidden rounding differences.",
            listOf("Store all money as integer cents and associate each expense with a payer.", "Split an expense evenly across selected participants.", "Calculate each participant's net balance and a concise settlement suggestion."),
            listOf("The sum of allocated shares exactly equals the original expense.", "Remainder cents are assigned by a documented deterministic rule.", "Unknown participants and invalid negative charges are rejected."),
            listOf("integer arithmetic", "HashMap", "enums", "invariants")
        ),
        ProjectChallenge(
            "gradebook", "Gradebook Summary", "Builder", 65,
            "Turn a set of student submissions into an auditable summary that distinguishes missing work from a zero score.",
            listOf("Represent students and optional assignment scores.", "Compute per-student totals, averages, and class-level statistics.", "Support a documented policy for missing assignments and letter-grade boundaries."),
            listOf("An absent score is not accidentally treated as a submitted zero.", "Empty classes and students with no scores are handled explicitly.", "Boundary scores map to exactly one documented grade band."),
            listOf("Option", "iterators", "aggregation", "boundary testing")
        ),
        ProjectChallenge(
            "library-checkout", "Library Checkout Desk", "Builder", 80,
            "Model book circulation with explicit loan states so that a copy cannot be borrowed by two people at once.",
            listOf("Track books by copy ID, title, and availability state.", "Check out and return copies while recording the borrower and due-day number.", "List overdue loans and available copies for a title."),
            listOf("Checking out an unavailable copy fails without changing its state.", "Returning a copy that is not on loan is rejected.", "Overdue results exclude returned copies and are sorted predictably."),
            listOf("enums", "state transitions", "Result", "collections")
        ),
        ProjectChallenge(
            "event-planner", "Event Conflict Planner", "Builder", 75,
            "Help a community group schedule rooms by identifying overlapping time ranges and explaining each conflict.",
            listOf("Represent events with a room and start/end minute offsets for a single day.", "Reject invalid ranges and detect overlaps per room.", "Suggest a conflict-free room or time from a provided availability table."),
            listOf("Events that only touch at an endpoint follow a stated non-overlap rule.", "Events in different rooms do not conflict.", "Invalid or missing room availability is reported rather than guessed."),
            listOf("structs", "sorting", "interval logic", "Result")
        ),
        ProjectChallenge(
            "log-inspector", "Log Inspector", "Builder", 85,
            "Parse a compact text log format into structured records and summarize useful diagnostics without discarding malformed lines.",
            listOf("Parse timestamp, severity, component, and message fields.", "Filter by severity and an optional case-insensitive message term.", "Report malformed line numbers and counts by severity."),
            listOf("A malformed record is reported with its original line number.", "Filtering does not mutate or reorder the source log unexpectedly.", "An empty log yields zero counts and no panic."),
            listOf("String parsing", "enums", "Result", "iterators")
        ),
        ProjectChallenge(
            "checklist-parser", "Markdown Checklist", "Builder", 70,
            "Read a simple Markdown checklist, preserve task text, and calculate progress without rewriting unknown lines.",
            listOf("Recognize checked and unchecked task markers with indentation.", "Preserve non-task lines and task descriptions containing punctuation.", "Summarize completed, remaining, and total tasks."),
            listOf("Unknown Markdown lines remain distinguishable from tasks.", "A file with no tasks reports zero progress safely.", "Nested tasks are either consistently supported or explicitly rejected."),
            listOf("pattern matching", "enums", "String", "iterators")
        ),
        ProjectChallenge(
            "package-tracker", "Package Tracking State Machine", "Builder", 80,
            "Track parcels through a small set of allowed delivery states and prevent impossible status jumps.",
            listOf("Define explicit states from accepted through delivered, including exception and return paths.", "Implement allowed transitions in one reviewed state-transition function.", "Keep an append-only history with a short explanation for each status change."),
            listOf("A delivered parcel cannot silently return to an earlier transit state.", "Rejected transitions leave the current state and history unchanged.", "The latest status can be summarized without scanning presentation strings."),
            listOf("enums", "state machines", "Result", "Vec")
        ),
        ProjectChallenge(
            "mini-search", "Mini Search Index", "Advanced", 100,
            "Build an in-memory search index for a small set of notes and rank results using a transparent, deterministic scoring rule.",
            listOf("Tokenize and normalize each note while retaining its document ID.", "Map terms to the notes and positions where they occur.", "Search for multiple terms and rank matches by documented frequency and tie-breaking rules."),
            listOf("A term absent from the index returns no result rather than an error.", "Repeated indexing of the same document replaces or updates it consistently.", "Equal scores have a stable deterministic order."),
            listOf("HashMap", "ownership", "tokenization", "sorting")
        ),
        ProjectChallenge(
            "config-loader", "Resilient Config Loader", "Advanced", 95,
            "Design a small configuration parser that combines defaults and a user file while reporting every invalid setting clearly.",
            listOf("Parse key/value lines with comments and whitespace rules.", "Apply explicit defaults and validate typed settings such as a port and retry count.", "Collect line-numbered parse errors instead of stopping at the first malformed setting."),
            listOf("Unknown keys are either preserved or rejected according to a documented policy.", "Invalid values never silently become defaults.", "The final configuration is produced only when required fields validate."),
            listOf("Result", "Option", "parsing", "error aggregation")
        ),
        ProjectChallenge(
            "retry-queue", "Retryable Work Queue", "Advanced", 105,
            "Model background work in memory with bounded retries and a clear distinction between pending, running, and permanently failed items.",
            listOf("Give each task an ID, attempt count, and retry limit.", "Implement queue operations that move tasks through explicit states.", "Produce a report of completed, retryable, and exhausted tasks."),
            listOf("No task exceeds its retry limit.", "A task cannot be completed twice or requeued from an invalid state.", "An empty queue and a zero retry limit have documented behavior."),
            listOf("enums", "VecDeque", "state machines", "invariants")
        ),
        ProjectChallenge(
            "wallet-ledger", "Wallet Ledger Simulator", "Advanced", 90,
            "Create an educational, in-memory ledger that makes every balance change traceable and rejects overdrafts.",
            listOf("Represent deposits and withdrawals as immutable transaction records in integer cents.", "Calculate balances from the ledger and reject withdrawals that would go below zero.", "Filter history by a selected date-like sequence number and show a running balance."),
            listOf("A rejected withdrawal does not append a transaction.", "The running balance equals the sum of accepted ledger entries.", "Negative amounts and integer overflow are handled explicitly."),
            listOf("structs", "enums", "integer arithmetic", "checked operations")
        ),
        ProjectChallenge(
            "expression-evaluator", "Arithmetic Expression Evaluator", "Advanced", 120,
            "Parse and evaluate a deliberately small arithmetic language with clear errors and conventional operator precedence.",
            listOf("Support integer literals, parentheses, addition, subtraction, multiplication, and division.", "Separate tokenization, parsing, and evaluation into understandable steps.", "Return errors for malformed syntax, division by zero, and overflow."),
            listOf("Multiplication binds more tightly than addition.", "Unmatched parentheses and trailing tokens are rejected with positions.", "Evaluation never panics on invalid user input."),
            listOf("enums", "Result", "recursive descent", "checked arithmetic")
        ),
        ProjectChallenge(
            "grid-pathfinder", "Grid Path Finder", "Advanced", 110,
            "Find a shortest route across a small grid while respecting blocked cells and reporting when the goal cannot be reached.",
            listOf("Represent the grid and validate start/goal coordinates.", "Use breadth-first search with a queue and predecessor map.", "Return the path length and an ordered path, or a no-route result."),
            listOf("A blocked start or goal is rejected.", "The returned path uses only adjacent traversable cells.", "A start equal to the goal returns a valid zero-step path."),
            listOf("VecDeque", "HashMap", "Option", "graph traversal")
        ),
        ProjectChallenge(
            "shop-order", "Small-Shop Order Processor", "Advanced", 110,
            "Process a basket against a product catalogue while preserving stock, price, and receipt invariants.",
            listOf("Model products, basket lines, and a small set of explicit discount rules.", "Validate requested quantities and calculate totals in integer cents.", "Produce a receipt with line totals, discounts, and final amount due."),
            listOf("A failed order leaves stock unchanged.", "A discount cannot reduce a line below zero.", "The receipt total equals the sum of its displayed lines and discounts."),
            listOf("structs", "enums", "Result", "transactional updates")
        ),
        ProjectChallenge(
            "rail-dispatch", "Rail Dispatch", "Builder", 90,
            "Build a six-platform station board that replays borrowed commands, owns train IDs, and never loses a train when refusing a move.",
            listOf("Represent arrival, move and departure as separate enum variants.", "Validate the whole command before changing platform occupancy.", "Return a deterministic snapshot by train identifier."),
            listOf("An occupied target rejects a move without releasing its original platform.", "Replaying the same commands produces the same sorted snapshot.", "An existing train remains registered after its original name string is dropped."),
            listOf("ownership", "borrowed commands", "BTreeMap", "state invariants")
        ),
        ProjectChallenge(
            "tide-alert", "Tide Alert", "Advanced", 105,
            "Process a fictional station’s stream of water-height measurements and report trustworthy alarm transitions without hiding malformed input.",
            listOf("Parse and validate minute and depth without reading the whole input.", "Track the original line number on each rejected record.", "Use separate alarm thresholds for opening and clearing."),
            listOf("An invalid reading does not advance the last accepted timestamp.", "The alarm does not flip inside the gap between thresholds.", "Input I/O failures are not counted as rejected measurements."),
            listOf("BufRead", "Result", "Option", "callbacks", "hysteresis")
        ),
        ProjectChallenge(
            "forge-queue", "Forge Queue", "Advanced", 90,
            "Build a deterministic planner for a dependency graph. Run each target once after its requirements, or explain why work cannot start.",
            listOf("Validate job names and references before planning.", "Take the smallest ready job after every state change.", "Tell blocked targets apart from nodes proven to be in a cycle."),
            listOf("A diamond dependency schedules each target exactly once.", "A newly ready job is compared against all queued jobs.", "Invalid dependencies are reported before a cycle result."),
            listOf("graph traversal", "BTreeSet", "borrowed names", "typed errors")
        )
    )
}
