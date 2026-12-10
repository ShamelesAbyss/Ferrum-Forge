# Testing

## Tests in the repository

`LessonCatalogTest` checks unique lesson identifiers, a minimum catalog count, required exercise fields, quiz answer indices, selected diagnostic guidance, and Bellatrix's rule-based scope disclosure.

`ForgeDatabaseTest` uses Robolectric to test Room metadata reconciliation, favorite ordering, stale-project pruning, and challenge-completion validation and clearing.

`MainActivityUiTest` covers a supported offline E0308 hint and the dedication, the shell's unavailable-backend disclosure, creating and opening a local Cargo project, editor text across orientation changes, editor caret and lesson-demo state across route changes, missing-project-source handling, and bounded project-tree ordering/truncation.

`WamrExecutionInstrumentedTest` contains API-device tests for Rust WASI stdout and stderr, nonzero exit status, filesystem isolation, malformed modules, rejected start sections and blocking `poll_oneoff`, preflight caps for attacker-controlled function counts, memory and table limits, imported tables, invalid section order, output truncation, timeout, active-run cancellation, and queued-run cancellation isolation. The suite requires generated WASI fixture modules. These Android tests have not been run against the current uncommitted source.

## Checks completed in the current Sandbox

The pinned Rust toolchain `1.97.1` compiled six fixtures for `wasm32-wasip1`; their generated SHA-256 values verified successfully. A host-only `g++ -fsyntax-only` check passed for the updated JNI source against pinned WAMR headers, and `git diff --check` passed. A source-level WASM inspection confirmed these fixtures do not import `poll_oneoff` and declare bounded tables with explicit maxima.

The Sandbox host is `aarch64`. No Android SDK or Gradle Android build was run here. The C++ syntax check does not test Android linking, JNI loading, emulator execution, or the guest sandbox.

## Required hosted Android validation

The GitHub workflow targets `ubuntu-24.04` and checks that the runner reports `x86_64`. It is configured to run unit tests, lint, debug and release-variant assembly, then API 36 x86-64 emulator instrumentation and an app launch. The current local source changes have not yet been pushed to a run of that workflow. Report their build and test results only after the full logs and artifacts have been checked.

The release workflow must also verify the universal APK contains `arm64-v8a` and `x86_64` libraries, is production-signed and non-debuggable, passes `zipalign` and signature verification, installs and runs on the emulator, and matches its checksum and release manifest.

## Coverage still needed

Current tests do not verify process-death recovery, fold/unfold state preservation, adaptive panel accessibility and resizing, archive import/export, font scaling, low-memory recovery, or physical-device behavior. Orientation changes are covered by a UI instrumentation test, but the current source has not yet passed it on an emulator.

The current product cannot compile learner source. No test yet establishes offline cold-start compiler availability, compile diagnostics, network denial, Cargo dependency/build-script rejection, multi-file compilation, or the compile-to-WAMR execution bridge.

## Device compatibility

The connected phone is a GrapheneOS device linked for messaging only. There is no ADB or app-install channel available in this task. Physical ARM64 and GrapheneOS installation and execution are unverified. API 36 x86-64 emulator success, when obtained on the current source, must not be presented as ARM64 device verification.

## Compiler acceptance criteria

Before release, tests must compile previously unseen Rust source and cover syntax, type, ownership, and borrowing errors. They must verify stdin, stdout, stderr, exit status, Rust tests, multiple files, supported and rejected dependency cases, offline operation, and attempted network access. Runtime tests must cover cancellation, timeout, output caps, memory and table limits, and filesystem isolation. The production release artifact itself must be installed and exercised.
