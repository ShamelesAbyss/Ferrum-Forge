# Roadmap and release gates

## Implemented in the current worktree; hosted Android validation pending

- The bundled curriculum contains 101 validated Rust lessons and 20 guided project challenges.
- The native app has app-private Cargo project storage, bounded ZIP import/export, Room project metadata, DataStore lesson progress, offline rule-based Bellatrix hints, and the preserved dedication.
- The editor has bounded line numbers, lexical-only syntax hints, paired-delimiter/indentation handling, search/replace, undo/redo, font controls, keyboard shortcuts, autosave, project-file tabs, safe nested text-file creation, and serialized file switching. The optional compiler still builds only the one active file; Cargo dependencies and module-aware multi-file builds are unsupported.
- The optional self-hosted rustc 1.97.1 / `wasm32-wasip1` backend returns real modules or diagnostics and never executes learner code on the server. The Android client requires encrypted configuration and a separate consent for each source transfer; returned WASI runs locally in WAMR.
- The workspace observes AndroidX Window separating folds and has compact, expanded, vertical-hinge, and horizontal-fold layout branches. API 36 screenshot instrumentation now targets Academy, editor, terminal, Bellatrix, projects, expanded workspace, and side-by-side lesson/coding.
- The above Android UI, file-management, fold, and end-to-end behaviors have **not yet been built or run on the current worktree**. Their presence is not validation evidence.

## P0 — hosted Android and functional validation

- Push the checkpoint to `feature/rust-backend-prototype` and review the complete GitHub-hosted `ubuntu-24.04` x86-64 build, test, lint, release-variant assembly, and API 36 x86-64 emulator reports.
- Diagnose the previous emulator crash from the newly captured logcat/native stack before changing code. The mandatory test must compile novel Rust, run the returned module locally in WAMR, verify real output, and navigate a real rustc diagnostic back to its source line.
- Review the seven instrumented runtime screenshots and confirm they are genuine app captures. Do not describe any unexecuted test as passed.
- Verify the universal APK contains both `arm64-v8a` and `x86_64` WAMR/JNI libraries. x86-64 emulator success is not proof of physical ARM64 or GrapheneOS operation.
- Rerun persistence, archive, editor, tab-switch, shell, cancellation, accessibility, and adaptive-layout tests on the hosted runner. Process-death recovery, physical hinge geometry, external mouse behavior, and physical-device behavior remain unverified unless separately exercised.

## P0 — distribution notices and security

- Complete and review the resolved **release runtime** Android dependency/license inventory and include required texts/notices in the APK and release materials. The current notice explicitly says this inventory is incomplete; AndroidX Window has an individual Apache-2.0 text, but that does not close the graph-wide gap.
- Review the pinned WAMR source/header composition against the bundled Apache-2.0/LLVM exception, Nuxi BSD-2-Clause, and CC0 texts. Preserve the optional compiler-backend crate's dependency notices if distributing a backend binary or image.
- The undocumented raster mascot and banner have been removed; the current original vector mark is repository source covered by MIT. Keep future artwork provenance and license information explicit.
- Complete an application security/privacy review, including WAMR limits, compiler-client cancellation/timeouts, HTTPS enforcement, encrypted token handling, storage boundaries, and source-retention disclosures. Limits are defense-in-depth, not a formal sandbox certification.

## P1 — adaptive usability and recovery

- Verify compact bottom navigation, accessible full-screen editor, collapsible Bellatrix, resizable terminal, expanded project tree/editor/Bellatrix, side-by-side lesson/coding, keyboard navigation, hinge gutters, and orientation/fold state recovery on suitable form factors.
- Add or complete process-death recovery and physical fold/unfold tests. Validate cursor position, active file/project, terminal history/output, and lesson progress after recreation and resizing.
- Measure APK size, startup, memory, backend compilation time, runtime limits, and representative screen usability; publish measurements and unverified compatibility clearly.

## Stable release gate

Do not create or publish `v1.0.0` or a production APK until hosted functional gates, license notices, security review, universal native-library checks, screenshots, and release artifact verification pass. The required release is application ID `com.shamelessabyss.ferrumforge`, version code `1`, production-signed, non-debuggable, zip-aligned, install-verified, and accompanied by a SHA-256 checksum, manifest, and concise stable release notes. Never publish a debug/unsigned APK, placeholder, prerelease, or a partially verified release. Create and preserve the owner-controlled production key securely; never commit or disclose its credentials.
