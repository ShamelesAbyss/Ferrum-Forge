# Can this batch fit in memory?

Check a plan for buffers that must coexist. Do not allocate the buffers. A plan
for 6 and 4 bytes exactly fills a budget of 10 bytes.

Implement `check_budget(budget, buffers)` without changing its signature:

1. Return the total used and remaining bytes when all requests fit. Start by
   implementing the empty slice and exact-fit cases. Zero-byte buffers are valid.
2. If a request does not fit, stop at the first refusal. Return its zero-based
   index, requested bytes, and available bytes immediately before the request.
3. Ensure the function never wraps or panics even when a total would exceed
   `u64::MAX`. Ask what remains after each accepted buffer.
4. Write a test with a zero-byte entry immediately before a refusal. Explain why
   it advances the refusal index without consuming any bytes.

Copy `starter/` to a writable directory and copy this exercise's `tests/`
into the new crate. Edit `src/lib.rs`, not the contract tests. Run
`cargo test --offline` from the crate using an installed Rust 1.85+ toolchain
(edition 2024). The starter compiles but fails the tests until implemented.
Try it independently before reading `reference/lib.rs`.

No external crates required. This is a repository exercise, not an Android
compiler or mastery feature. The checks cover the specified cases, not every
input. Real memory planning may also need alignment and allocator overhead.
