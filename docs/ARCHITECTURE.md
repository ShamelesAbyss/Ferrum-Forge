# Architecture

## Current implementation

Ferrum Forge is a native Kotlin Android application. Jetpack Compose and Material 3 render the UI. The app module is organized into `data`, `ui`, and `ui.theme` packages. Room stores project metadata and favorites, plus self-reported challenge-completion marks; project discovery reconciles metadata against app-private directories. DataStore holds lesson completion and the local editor draft. Android backup is disabled.

The Academy uses a versioned Kotlin lesson catalog generated from the canonical JSON curriculum. Bellatrix's offline implementation is a deterministic rules table that explains a limited set of introductory Rust concepts and diagnostics. It is not a generative model, full parser, compiler, or language server.

The editor saves a single active draft or app-private project file locally, applies lexical-only syntax highlighting, supports paired delimiters/indentation, line numbers, bounded undo/redo, search and replace, font controls, and common-token snippets. Project files can be listed, opened in tabs, and created as bounded, validated text files; save/open operations keep the active project-relative path explicit. Project storage and import/export remain separate from the compiler's intentionally single-file interface. Cargo dependencies and multi-file compiler input are not supported.

## Data flow

```text
Compose screens
  ├─ bundled LessonCatalog ──> lesson explanations, exercises, quizzes
  ├─ ProgressStore/DataStore ──> local completed lesson IDs
  ├─ LocalProjectStore + Room ──> app-private project files and local metadata/favorites
  ├─ ChallengeProgressStore/Room ──> self-reported challenge completion
  ├─ RustCoach rules ──> limited offline explanations
  └─ explicit per-run consent
       └─ configured HTTPS compiler ──> rustc 1.97.1 / wasm32-wasip1
            └─ WASI bytecode + diagnostics ──> local WAMR JNI execution
```

No compiler endpoint is preconfigured. Saving settings does not contact a server. The app asks before each compile/run and sends only the open source snapshot after the learner chooses to proceed. A server operator can read submitted source. The backend compiles one dependency-free Rust file; it does not execute learner code or run Cargo. The app receives the WASI module and executes it locally. The `INTERNET` permission is used for this explicitly configured feature; release builds require HTTPS while debug loopback HTTP is confined to emulator development. See the [privacy notice](../PRIVACY.md) and [compilation architecture](COMPILATION.md).

## Adaptive UI and state

The workspace switches from compact navigation to a project-tree/editor/terminal/Bellatrix layout at a width breakpoint. It has compact bottom navigation, collapsible Bellatrix and terminal panels, an adjustable terminal height, lesson/coding panes, and saveable route/editor/selection state. AndroidX Window layout information is observed for separating vertical and horizontal folds; a vertical hinge gutter is reserved between workspace panels, and horizontal folds use a stacked workspace arrangement. The activity allows normal orientation recreation, and editor text autosaves to app-private storage. These fold-specific branches and new file-management flows are implemented but have not yet passed hosted Android build/instrumentation validation.

This is not yet a verified foldable product. Process-death recovery, fold/unfold state preservation, physical hinge geometry, external mouse behavior, and phone/tablet/foldable layouts are not yet validated. The orientation test checks source and caret state through rotation/recreation; API 36 screenshot instrumentation has been added for compact and expanded screens but has not run on the current worktree.

## Remaining boundaries

The compiler API and runtime still need a successful Android end-to-end run, additional adversarial testing, measured resource limits, and production artifact verification. The app does not claim to support Cargo compilation, dependencies, multi-file builds, server-side program execution, or a packaged offline compiler. Editor behavior, file-management safety, keyboard shortcuts, and fold-aware layout remain subject to hosted validation.
