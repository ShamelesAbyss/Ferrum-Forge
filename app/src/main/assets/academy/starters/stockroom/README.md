# Stockroom workshop

This dependency-free starter opens in Forge as an editable copy. Start in
`src/inventory.rs` and add a `restock` method with `checked_add`. Write one
test for overflow and one for an ordinary restock. A failed restock must
not change the stored quantity.

The current Ferrum compiler accepts one source file, not a Cargo project.
Export this project and use `cargo test --offline` on a machine with Rust
installed to verify all modules together.
