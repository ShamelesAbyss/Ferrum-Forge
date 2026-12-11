# Testing

## Tests in the repository

`LessonCatalogTest` checks unique lesson identifiers, a minimum catalog count, required exercise fields, quiz answer indices, selected diagnostic guidance, and Bellatrix's rule-based scope disclosure.

`ForgeDatabaseTest` uses Robolectric to test Room metadata reconciliation, favorite ordering, stale-project pruning, and challenge-completion validation and clearing.

`LocalProjectStoreTest` exercises safe project-file creation and atomic save behavior, including invalid paths, protected files, size caps, and symlink traversal. `MainActivityUiTest` covers a supported offline E0308 hint and the dedication, the shell's unsupported-Cargo disclosure and state recovery after Activity recreation, creating/opening a local Cargo project, multi-file tab creation and independently saved file switching, editor text/caret through rotation and route restoration, lesson-demo state, missing-project-source handling, bounded project-tree ordering/truncation, and editor search/replace/undo/redo/font/keyboard controls.

`WorkspaceScreenshotsInstrumentedTest` is intended to capture Academy, editor, terminal, Bellatrix, projects, an expanded landscape workspace, and expanded side-by-side lesson/coding screens on API 36. The workflow copies those genuine emulator captures into the build artifact directory. The test and artifact collection were added but have not run on the current worktree.

`WamrExecutionInstrumentedTest` contains API-device tests for Rust WASI stdout and stderr, nonzero exit status, filesystem isolation, malformed modules, rejected start sections and blocking `poll_oneoff`, preflight caps for attacker-controlled function counts, memory and table limits, imported tables, invalid section order, output truncation, timeout, active-run cancellation, and queued-run cancellation isolation. The suite requires generated WASI fixture modules. `RustCompilerEndToEndTest` requires CI-provided service arguments and exercises newly compiled source through the app client and local WAMR execution, real E0308 diagnostics, and navigation back to the diagnostic source line; these Android tests are currently unvalidated.

## Checks completed in the current Sandbox

The pinned Rust toolchain `1.97.1` compiled six fixtures for `wasm32-wasip1`; their generated SHA-256 values verified successfully. The Rust backend passes four unit tests and strict Clippy, including actual Rust-to-WASI compilation, real invalid-source diagnostics, bearer-token rejection, and bounded pipe draining. A host-only `g++ -fsyntax-only` check passed for the updated JNI source against pinned WAMR headers, and `git diff --check` passed. A source-level WASM inspection confirmed the fixtures do not import `poll_oneoff` and declare bounded tables with explicit maxima.

The Sandbox host is `aarch64`. No Android SDK or Gradle Android build was run here. The C++ syntax check does not test Android linking, JNI loading, emulator execution, or the guest sandbox.

## Required hosted Android validation

The GitHub workflow targets `ubuntu-24.04` and checks that the runner reports `x86_64`. It runs Rust backend formatting, tests and strict Clippy, then Android unit tests, lint, debug and release-variant assembly, API 36 x86-64 emulator instrumentation, screenshot collection, and an app launch. Run `48631352690` on commit `a7d8a5b0945907ea90518092fb8c332c65de8e0a` passed Android unit tests, lint, and debug/release assembly. The emulator suite had an ownership lesson-selection failure, and the WAMR process terminated with status `-1` without a saved crash trace or logcat. The current worktree corrects the lesson selection, captures full logcat before teardown, and wires a mandatory compiler-to-WAMR test plus screenshot instrumentation. These changes still need a fresh hosted run; review its full logs, screenshots, and artifacts before reporting them as validated.

The release workflow must also verify the universal APK contains `arm64-v8a` and `x86_64` libraries, is production-signed and non-debuggable, passes `zipalign` and signature verification, installs and runs on the emulator, and matches its checksum and release manifest.

## Coverage still needed

Current tests do not verify process-death recovery, actual hinge-aware fold/unfold transitions or physical hinge geometry, adaptive panel resizing/accessibility, archive import/export, font scaling, low-memory recovery, external mouse behavior, or physical-device behavior. The orientation test checks editor-buffer visibility, caret/lesson state across route restoration, but not every panel or real form-factor transition. The newly added screenshot test aims to capture the required compact and expanded views, but its execution and resulting images remain unverified until the hosted workflow succeeds.

The product now includes an opt-in remote self-hosted rustc-to-WASI path and a local WAMR runner, but the new app-to-backend-to-runtime integration is not validated until the API 36 end-to-end instrumentation test passes. This architecture is not an offline compiler: source is sent only after per-run confirmation to a user-configured service. Cargo dependencies and multi-file compilation are intentionally unsupported.

## Device compatibility

The connected phone is a GrapheneOS device linked for messaging only. There is no ADB or app-install channel available in this task. Physical ARM64 and GrapheneOS installation and execution are unverified. API 36 x86-64 emulator success, when obtained on the current source, must not be presented as ARM64 device verification.

## Compiler acceptance criteria

Before release, tests must compile previously unseen single-file Rust source and cover syntax, type, ownership, and borrowing diagnostics. They must verify stdout, stderr, exit status, end-of-file stdin behavior, one-file scope, and rejection of Cargo/dependency/multi-file requests. The backend must not fetch packages or run learner code. Runtime tests must cover cancellation, timeout, output caps, memory and table limits, and filesystem isolation. Offline editing and learning should remain usable with the compiler unconfigured. The production release artifact itself must be installed and exercised.
