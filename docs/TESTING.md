# Testing

## Automated tests in this source milestone

`LessonCatalogTest` checks unique lesson identifiers, minimum catalog count, non-empty exercise fields, valid quiz answer indices, distinct guidance for selected Rust diagnostic codes (including E0382, E0381, E0502, E0308, E0277, and E0599), and the assistant's rule-based scope disclosure.

`ForgeDatabaseTest` uses Robolectric to exercise Room metadata reconciliation, favorite ordering and persistence, stale-project pruning, and self-reported challenge completion validation/clearing. These unit tests do not replace Android-device tests or validate Rust compilation/execution.

`MainActivityUiTest` adds emulator-driven Compose coverage for a supported offline E0308 hint and the dedication, the shell's explicit unavailable-backend disclosure, and creating then opening a local Cargo project. The GitHub Actions workflow asserts that both `ubuntu-24.04` jobs are x86-64, runs unit tests, lint, debug and release-variant assembly, then runs the instrumentation suite on an API 36 x86_64 emulator. It captures an Academy screenshot from that emulator after the UI suite passes. Results remain unknown until this updated workflow completes successfully; its CI-only release assembly is not signed or published.

## Not yet covered

The initial UI suite does not cover persistence after process death, rotation, adaptive layouts, font scaling, theme behavior, import/export, external links, low-memory behavior, or accessibility. There are no compiler/execution tests because no compiler backend exists.

## Environment test status

The current development Sandbox is ARM64 and is not used to execute Android SDK binaries. The updated workflow is intended to perform Android compilation and emulator tests on `ubuntu-24.04` x86-64, but that run must pass before its results can be reported. The connected phone is a GrapheneOS device linked only for messaging; no ADB or installation channel is available in this task. No physical-device installation has been performed. Do not describe the app as physical-device-tested.

## Required compiler validation before release

Tests must include previously unseen valid source, syntax/type/ownership/borrowing failures, standard input/output/error, exit status, unit tests, multiple files, Cargo dependencies, cancellation of infinite loops, time and memory limits, output caps, offline operation, and network-failure behavior. Validate the exact production release artifact.
