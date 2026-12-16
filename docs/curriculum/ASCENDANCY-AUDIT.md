# Ascendancy curriculum verification baseline

Source: Quicksilver v1.1.0 annotated tag `c1eca9ab39dd7e91ed8fbc1160e3cb096a058068`, pointing at `37e95c1f14eb577e2441cdbb524a073a32291e05` (also main at audit). The inventory covers all 107 lesson IDs, all ten stages, and the parallel project catalog of 20 briefs. Stage sizes are 10, 10, 10, 10, 10, 11, 10, 10, 10, 16. The original stored answer indices were 71 first, 34 second, and 2 third; that is evidence about the baseline, not the effectiveness of a later quiz.

## Reproduction

From a trusted checkout running the repository toolchain (1.97.1 at this checkpoint):

```sh
python3 tools/generate_lesson_catalog.py --check
python3 tools/verify_academy_curriculum.py --inventory-only
python3 tools/verify_academy_curriculum.py
```

Use the verifier only for reviewed repository-owned examples, never user or compiler-service input. Examples run with timeouts and a fresh temporary workspace. Cargo resolves the self-contained fixtures offline. Pin all three tools (Cargo, rustc, and rustdoc) explicitly because temporary fixture directories sit outside the toolchain file’s scope. The ledger requires exactly one record for every lesson ID. The verifier checks unique IDs, quiz choice shape, and each ledger entry's build mode. It does not prove that quiz explanations or source prose are correct.

On Linux x86-64 with the pinned Rust 1.97.1, edition 2024, all 107 records were checked. Of these, 106 compiled, including compile-only library/FFI examples, native programs, scaffolded statement fragments, Cargo package/profile examples, unit/integration/doc tests, and a split-file module. The single dependency-requiring `dependencies` example is explicitly inventory-only: its illustrative serde manifest has no pinned dependency lock and is not treated as a complete project. Expected stdout is checked for selected programs and meaningful CLI/environment/time cases; other runnable programs are only checked for successful exit. The timing example checks the calculated result, never an elapsed-time threshold. The FFI declaration is compile-only: there is no foreign object to link or execute. Some valid examples require a documented wrapper or splitting their file markers; this is not a guarantee that the whole display can be pasted into one file. No deliberate compile-fail example was identified among the displayed snippets; no coverage of expected diagnostics is claimed from this pass. The existing six-example/Stockroom verifier remains separate.

## Educational priorities identified from the baseline

- The Stage I `mutability` example combines basic reassignment with `Cell` and shared references before the learner gets to borrowing in Stage III. Demonstrate reassignment first; teach interior mutability as a later comparison. The Stage I type-inference demonstration uses `Vec<String>` before Stage V introduces vectors. A primitive or single parse constraint can demonstrate inference without making learners decode generics first.
- `shared-borrow` names its helper `character_count` but calls string `len()`, which returns bytes, not Unicode scalar values or graphemes. Its ASCII example hides the mismatch. The initial Ascendancy correction uses an `&str` and names the helper `utf8_byte_count`; the measured output `café: 5 bytes` makes the difference visible.
- `deadlocks` correctly introduces lock ordering but its helper can be given the same non-reentrant mutex twice. Document that the two locks must be distinct and the order applies across every caller. Do not let a compile-only result imply a proof of concurrent behavior.
- `trait-coherence`'s beginner statement is useful for simple `impl ForeignTrait for ForeignType` examples, but the Reference defines a more precise rule including local types in trait inputs and uncovered type parameters. Distinguish the introductory rule of thumb from the actual coherence rule.
- Stages VI and X mix single-file, multi-file, doctest, and manifest transformations. A student should see names of required files, whether to edit the project, and how to invoke the relevant command. Stage IX's future examples correctly avoid pretending constructed futures are executed; add a separate executor exercise after this boundary.
- The 20 projects have structured requirements, written acceptance checks, and concept tags, but the briefs themselves are not executables. Stockroom is the only bundled starter at this baseline. Use executable check suites as opt-in evidence separately from self-reported project completion; prioritize small, dependency-free functions before expanding project count.

References: [Rust Book: References and Borrowing](https://doc.rust-lang.org/book/ch04-02-references-and-borrowing.html), [standard library: string length](https://doc.rust-lang.org/std/primitive.str.html#method.len), [Rust Reference: implementation coherence](https://doc.rust-lang.org/reference/items/implementations.html#trait-implementation-coherence), [Cargo profiles](https://doc.rust-lang.org/cargo/reference/profiles.html), [rustc E0382](https://doc.rust-lang.org/error_codes/E0382.html). The audit is a complete source inventory and build coverage pass, not a completed educator rewrite, accessibility review, emulator test, or proof of mastery.
