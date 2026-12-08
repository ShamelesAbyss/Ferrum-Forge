# Testing

## Automated tests in this source milestone

`LessonCatalogTest` checks unique lesson identifiers, minimum catalog count, non-empty exercise fields, valid quiz answer indices, distinct guidance for selected Rust diagnostic codes (including E0382, E0381, E0502, E0308, E0277, and E0599), and the assistant's rule-based scope disclosure.

`ForgeDatabaseTest` uses Robolectric to exercise Room metadata reconciliation, favorite ordering and persistence, stale-project pruning, and self-reported challenge completion validation/clearing. These unit tests do not replace Android-device tests or validate Rust compilation/execution.

The Android GitHub Actions workflow runs unit tests (including Robolectric Room tests), Android lint, and a debug assembly, then uploads generated Room schema JSON for review. Results should be treated as unknown until a workflow run on the pushed commit has completed successfully; the schema artifact must be reviewed and versioned in source control.

## Not yet covered

There are no instrumentation or UI tests yet for navigation, project creation, persistence after process death, rotation, adaptive layouts, font scaling, theme behavior, import/export, external links, low-memory behavior, or accessibility. There are no compiler/execution tests because no compiler backend exists.

## Environment test status

The current Windows computer has no modern JDK/Android SDK and exposes no ADB device. The connected phone is a GrapheneOS device linked only for messaging; no ADB or installation channel is available in this task. No emulator or physical-device execution has been performed. Do not describe this as device-tested.

## Required compiler validation before release

Tests must include previously unseen valid source, syntax/type/ownership/borrowing failures, standard input/output/error, exit status, unit tests, multiple files, Cargo dependencies, cancellation of infinite loops, time and memory limits, output caps, offline operation, and network-failure behavior. Validate the exact production release artifact.
