# Log Inspector: from a brief to tested code

This seed covers the parsing and reporting core of the existing Log Inspector
challenge. It does not cover file I/O, timestamp validation by calendar, or
production log ingestion. Use the synthetic sample; do not share real logs.

## Contract

Each physical line is `timestamp|severity|component|message`. Split at the
first three pipes only: pipes in a message are ordinary text. Trim surrounding
whitespace from every field. Empty fields, missing fields, and severities other
than uppercase INFO, WARN, or ERROR make the line malformed. Timestamps are
nonempty opaque strings for this workshop.

## Build in three small changes

1. Implement `parse_line` in `src/lib.rs`. Run
   `cargo test --offline stage1`. Keep the public interface.
2. Implement `inspect`. Preserve the order of valid records and record the
   original one-based line numbers of invalid records, including blank
   interior lines. An empty input has no records or errors. A trailing
   newline does not create an extra record. Run `cargo test --offline stage2`.
3. Implement `filter` and `counts`. Severity is exact; an optional text term
   searches only the message, ASCII case-insensitively. No term means all
   messages of that severity. Keep source order and do not modify the input.
   `counts` reports all records it receives, including repeated severities.
   Run `cargo test --offline stage3`, then `cargo test --offline`.

The TODO starter compiles but its acceptance tests are intentionally red.
After all three stages, add a regression of your own to
`tests/acceptance.rs`. Review the diff before committing: does the parser
report data problems without silently losing line numbers? An optional
extension is a small CLI that reads a chosen text file using std::fs.
