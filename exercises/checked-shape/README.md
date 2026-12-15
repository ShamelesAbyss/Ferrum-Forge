# Count the elements in a tensor shape

Practice slices, multiplication, `Result`, and overflow. No tensor library, model, or internet is required. A shape gives the lengths along its axes: `[2, 3]` describes six elements. Count elements only; do not allocate the tensor or calculate its storage size.

Implement `elements` in the starter crate without changing its public signature:

1. An empty shape represents one scalar.
2. If any axis length is zero, reject the shape with `ZeroDimension`.
3. Otherwise multiply the lengths. If the product cannot fit into `u64`, return `Overflow`.
4. A zero-length axis takes precedence over overflow even when it occurs last.

In Ferrum Forge’s Checked Shape walkthrough, choose **Save starter and tests** and extract the ZIP on a computer with Rust and Cargo. Or copy `starter/` somewhere writable and copy this exercise's `tests/` into that copy. Run `cargo test --offline` from the copied crate. Initial failures are expected. Do not edit the checks to make them pass.

Hints, in order: What is the identity value for multiplication? Can you check every axis before multiplying? Look up `u64::checked_mul`; decide how to convert `None` into the right error. The reference is visible separately if you choose to reveal it.

This fixture runs actual Rust tests for a defined contract. Passing these examples is not proof of correctness for every input or professional mastery. The Android app does not yet invoke this exercise or award progress for it.
