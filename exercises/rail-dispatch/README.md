# Rail Dispatch: refuse a bad move without losing a train

**75–100 minutes · Intermediate.** Build a six-platform station board that can replay dispatcher commands. If a move is refused, both the moving train and the train already there must still be on the board. Practice ownership boundaries, enums, `Result`, deterministic collections and state-change invariants. Everything is simulated; this is not rail control software.

## Run it

Copy `starter/` into a new writable folder and copy this exercise’s `tests/` into that folder. On a computer with Rust and Cargo, run `cargo test --offline`. The starter compiles; contract failures are intentional. After you finish, run `cargo run --offline`. The third operation returns `Err(Occupied)`, and the final output is `Board: [("B20", 2)]`. Ferrum Forge’s Android shell does not execute Cargo, and these checks do not award in-app progress.

## Implement in four checkpoints

1. **Publish a stable board.** Keep train IDs owned by the board; a command can borrow a temporary name. Return the snapshot sorted lexicographically by train ID. Think about why a reference to a command’s caller-owned String cannot outlive that caller.
2. **Validate before arriving.** IDs contain one or more ASCII uppercase letters or digits; platform numbers are 1–6. Check ID first, platform second, and whether the train already exists third. Check for occupancy last. No error changes the board.
3. **Move and depart.** A valid move/ departure for an unknown train returns `UnknownTrain`. Moving to your current platform succeeds without mutation; moving onto any other occupied platform fails. A departure frees precisely the named train’s platform.
4. **Verify the behavior, not just the printout.** Run the five contract tests and write one additional test for an aborted move followed by a valid arrival. Explain why your rejected command cannot mutate the board. Replay the same command sequence on two fresh boards and compare final snapshots.

### Hint ladder

- Read the current platform with an immutable borrow before taking a mutable reference. Validate only once per command.
- `BTreeMap` already iterates in key order. A snapshot returns owned IDs so it can survive later edits; reading one entry does not require cloning that key.
- Do not remove the train from its old platform until all failure conditions are excluded. You can update its existing value using `get_mut`.
- Only after you’ve tried your own solution, replace the copied `src/lib.rs` with `reference/lib.rs` and rerun the same tests.

### Stretch

Add an all-or-nothing batch of up to eight commands. If the third command fails, the first two cannot remain applied. Start with a staged board, add a batch rollback test, and then discuss why cloning the entire board might be wrong on a larger system.
