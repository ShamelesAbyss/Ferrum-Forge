# Tide Alert: turn noisy data into an alarm you can trust

**90–120 minutes · Intermediate to advanced.** Build an offline stream processor for a fictional marsh observation station. A single noisy sensor should not flip the alarm on and off near the threshold, and a rejected record should not corrupt the clock. Practice enums, borrowed text, iterators, callback ownership, `Option` and error boundaries. This is a programming exercise, not a real warning system.

## Run it

Copy `starter/` into a new writable folder and copy this exercise’s `tests/` into that folder. On a computer with Rust and Cargo, run `cargo test --offline`. Starter failures are intentional. After implementation, run `cargo run --offline` and feed records through standard input. Example:

```sh
printf '0,115\n1,120\nwrong,20\n2,112\n3,100\n' | cargo run --offline
```

Expect “opened at minute 1” and “cleared at minute 3” on standard output; line 3 reports `Minute` on standard error. The summary is `4 accepted, 1 rejected, peak=Some(120), alert_open=false`. The relative ordering of stdout and stderr is not a contract. Ferrum Forge’s Android shell does not execute Cargo, and these checks do not award in-app progress.

## Build it in three checkpoints

1. **Decode one row.** There must be exactly one comma. Trim each field. Accept only nonempty ASCII decimal digits, minute 0–1439 and depth 0–3000 cm. Fail with `Format`, then `Minute`, then `Depth` in that order.
2. **Stream and retain provenance.** Skip blank/whitespace lines, but preserve one-based physical line numbers in rejections. Accept only minutes strictly newer than the last accepted minute. A rejected row never changes the previous minute, peak or alarm. Use `Option` to distinguish no measurements from zero depth. A read or UTF-8 decoding failure is an I/O error, not a rejected row. Do not load the entire file or accumulate events inside `inspect`.
3. **Apply hysteresis.** Open when a trusted reading reaches 120 cm, clear when it falls to 100 cm or below. Values in between do not change the alarm. Emit only transitions through the callback, as they happen; use the same callback to report rejected rows.

### Hint ladder

- `split_once` separates two fields, but still check that its second result doesn’t contain an extra comma.
- Apply `enumerate()` before dropping blank lines; otherwise the line number contradicts the input.
- Graduate beyond `if depth > threshold`: match on the current alarm state and the depth range together.
- A good learner test asks whether two bad rows can sneak past the time check if they bear a later timestamp. Compare the same fresh stream with those rows removed.
- If you are stuck, replace the copied `src/lib.rs` with `reference/lib.rs` and rerun the tests. Read the reference only after trying the checkpoints.

### Stretch

Add a maximum row length without allocating arbitrarily large strings from external files. Prefer a fixed-size reader window that can skip the rest of an overlong row and retain its line number. Make the bound and behavior explicit in a new contract test.
