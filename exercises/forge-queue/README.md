# Forge Queue: plan a build before doing work

**75–95 minutes · Advanced.** A small build system must run each job exactly once, after everything it needs, and explain why a proposed graph cannot finish. Build the planner only; it does not execute commands or touch build files. Practice borrowed data, deterministic ordered collections, Kahn's algorithm, and meaningful error reports.

## Run it

Copy `starter/` into a new writable folder and copy this exercise’s `tests/` into that folder. Run `cargo test --offline` on a computer with Rust and Cargo. The initial contract failures are intentional. After implementation, `cargo run --offline` should print:

```text
Build order: assets -> types -> core -> render -> test
```

Ferrum Forge's Android shell does not execute Cargo, and these checks do not award in-app progress.

## Checkpoints

1. **Index and validate.** Walk job definitions in input order: reject blank names and duplicate names. Other names are exact and case-sensitive; never silently trim a valid name into a different key. Then walk each job's dependencies in their input order: reject unknown names and repeated dependencies. All input validation takes precedence over cycle detection. Test: `cargo test --offline validation_precedes`.
2. **Order ready jobs.** Each job starts with a count of unmet needs; zero means ready. Always take the lexicographically smallest ready name. After taking one job, decrement only the jobs that depend on it; insert freshly ready jobs before choosing again. Jobs must appear once and an empty list returns an empty plan. Tests: `cargo test --offline diamond_dependencies` and `cargo test --offline a_newly_ready`.
3. **Explain the halt.** If ready jobs run out early, return a sorted list of all blocked jobs, including jobs downstream of a cycle. Do not claim every blocked job participates in a cycle. Test: `cargo test --offline cycle_reports`.
4. **Prove it to yourself.** Run the whole suite. Draw the dependency arrows and trace the ready set on paper for the diamond test. Write a test in which a ready job with a large name remains queued while two small names become ready one at a time.

### Hint ladder

- Inputs are borrowed, and so are the returned names. The output allocates its vector, not fresh strings. Distinguish dependency counts from the lifetimes of names.
- Store a reverse edge `dependency -> jobs waiting for it`. Otherwise each completed job forces you to scan all jobs again.
- A FIFO queue gets a valid order but not the required smallest-name order. A `BTreeSet` provides `pop_first` and deterministic selection.
- A count can reach zero only once. If it underflows, inspect duplicate edges and double completions instead of adding a saturating subtraction.
- After trying all checkpoints, replace the copied `src/lib.rs` with `reference/lib.rs` and rerun the tests.

### Stretch

Add a second error variant that gives one *actual* cycle path, keeping the full set of blocked targets. A dependent that cannot finish is not necessarily in that cycle. Include a self-edge and a cycle feeding a diamond in your tests.
