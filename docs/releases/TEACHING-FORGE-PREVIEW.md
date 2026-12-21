# Teaching Forge · development preview

Ascendancy v1.2.1 remains the signed release. This change does not replace its APK, signing keys, package identity, or persistence formats.

## What's new

- **The Repair Bench** adds six authored lessons to the Academy, bringing it to 113 lessons in eleven stages. Work through disjoint mutable slices, ownership returned on rejection, line-aware parsing, lazy short-circuiting, atomic batch updates, and boundary tests.
- **Rust Reasoning Lab** offers four three-step traces. Predict first, then inspect bindings and values. These are offline, authored simulations of specific examples, not a general-purpose Rust interpreter.
- **Recall Lab** presents twelve diagnostic and output-prediction exercises, with focused feedback and the option to retry only misses. The deck does not mark Academy lessons as complete.
- **Rail Dispatch and Tide Alert** create editable starter copies. Their test contracts and reference solutions travel with the exported Cargo project. Run the full project with Cargo on a Rust host; the Android compiler path is still single-file.
- **Forge** adds Go to Line on touch or Ctrl+G, a lighter line number gutter, and easier movement from examples to exercises. Short-window layouts give a visible lower panel more room; folding geometry still uses the physical hinge.
- **Workshop terminal** adds quick commands, quoted paths, bounded rendered output, and a compact compiler panel. It does not launch a system shell. File transcripts stay in memory, and each compiler transfer still needs explicit consent.
- **Bellatrix** covers more authentic rustc errors and explains common question-mark propagation mismatches. It does not change the learner's code.

## Qualification

Before turning this into a signed release, verify Academy, Shell and Forge on compact and wide Android layouts; repeat with the keyboard open, after rotation, and across physical Fold transitions. Confirm upgrade retention for lesson progress, distinct code copies and local projects. Check the offline journey without an endpoint, then verify opt-in compile, cancel, WASI result, and diagnostic line navigation with a personal HTTPS compiler. Host geometry and source checks are not physical-device performance evidence.
