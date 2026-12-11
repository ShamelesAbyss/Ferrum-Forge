# Ferrum Forge

**Learn. Write. Practice. Create.**

Ferrum Forge is a native Kotlin and Jetpack Compose Rust-learning workspace with a 101-lesson offline-first academy, 20 guided project challenges, Room-backed project metadata and challenge progress, app-private Cargo projects with user-selected ZIP import/export, a draft editor, an offline rule-based Bellatrix companion, and an original source-controlled vector cat mark.

> **Development status — not a stable release.** The app now contains an optional self-hosted `rustc`-to-WASI backend path and local WAMR execution, but that full Android flow has not yet passed API 36 end-to-end validation. No offline compiler is packaged, no production APK has been published, and there is no `v1.0.0` release.

## What works in this source slice

- Native Android UI written in Kotlin with Jetpack Compose and adaptive bottom/rail navigation.
- 101 authored lessons grouped into ten stages, with explanations, examples, expected behavior, exercises, hints, quizzes, and local completion tracking.
- A simplified interactive ownership-transfer diagram, labeled as an educational model rather than runtime memory inspection.
- A multiline editor with bounded line numbers, adjustable font size, undo/redo, case-insensitive search and replace, Rust lexical hints, keyboard shortcuts, and debounced app-private saves. Project mode provides selectable tabs, a supported-text-file picker, and safe nested-file creation; selected excerpts can receive an offline Bellatrix hint. These hints are not compiler diagnostics.
- Local creation of conventional Cargo project folders containing `Cargo.toml`, `src/main.rs`, and `README.md`; files remain app-private unless explicitly exported. The optional compiler transfers only the selected open file after consent and does not perform Cargo dependency resolution or module-aware multi-file builds.
- A local Forge Shell with bounded, path-confined `help`, `clear`, `pwd`, `ls`, `cd`, `cat`, `history`, and `status` commands for the active draft/project. Shell `cargo`/`rustc` commands are unsupported; the separate optional panel compiles one confirmed source file through a user-configured service and runs returned WASI locally.
- User-initiated ZIP project import/export through Android's Storage Access Framework, with traversal, entry-count, and uncompressed-size limits; imports require a top-level `Cargo.toml` and are never executed.
- Room-backed project metadata, favorite ordering, and challenge-completion marks. Lesson completion remains in DataStore.
- 20 offline project briefs with concrete requirements and completion checks. Challenge completion is self-reported; briefs are not compiled or executed projects in this build.
- A limited offline Bellatrix rules engine for introductory concepts and selected diagnostics. It can explain user-selected excerpts through curated rules, is not generative AI, and does not modify code.
- Dark and light palettes and separate navigation for Academy, Forge, Projects, Terminal, Library, and Bellatrix.
- No analytics, advertising SDKs, embedded service credentials, or automatic source upload. The app requests `INTERNET` for the optional compiler; source is sent only to the configured server after a separate confirmation for every compile/run.

## Compiler and execution status

The compiler service is optional and self-hosted: it uses Rust 1.97.1 to compile one dependency-free Rust file to `wasm32-wasip1`, returns real diagnostics or bytecode, and never executes the learner's program on the server. The app passes the returned module to local WAMR. The new Android end-to-end path still awaits a successful API 36 emulator test, so it is implemented but not yet validated for release. Forge never displays simulated compiler output. See [docs/COMPILATION.md](docs/COMPILATION.md).

The previously explored offline Rubrc/WebView compiler route failed during WASM optimization and is not included. The current route requires the learner's own HTTPS backend and explicit per-run source-sharing consent; it is not an offline compiler. Cargo dependencies, multi-file builds, and server-side execution are unsupported.

## Screenshots

No runtime screenshots are included yet. We will add screenshots only after a build has been installed and captured from a validated app; generated artwork and concept images are not represented as application screenshots.

## Build requirements

The project is configured for Android Gradle Plugin 9.5.3, Gradle 9.9.3, JDK 17, compile/target SDK 36, and Android build tools 36.0.0. The checked-in Gradle Wrapper pins the Gradle distribution and verifies its official SHA-256 checksum. Install JDK 17 and the Android SDK components with their official licenses accepted, then run:

```powershell
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug
```

See [docs/BUILDING.md](docs/BUILDING.md) for the current setup and known limitations. Android builds and device tests must run on the x86-64 GitHub-hosted workflow. No production-signed release artifact has been produced or published.

## Repository map

```text
app/                         Native Android app and unit tests
gradle/                       Version catalog and checksum-pinned Gradle Wrapper
compiler-backend/             Optional self-hosted Rust-to-WASI service source
tools/                         Curriculum and WASI fixture validation scripts
docs/                         Architecture, compiler research, curriculum and policy notes
.github/workflows/            Android CI and repository security workflows
```

## Privacy and safety

Drafts, project files, and progress are stored in app-private storage, and backup is disabled. Project archives leave or enter that storage only through a user-selected Storage Access Framework document. No compiler server is preconfigured: source leaves the device only after the learner configures a trusted host and explicitly approves each transfer. The server operator can read submitted source. There is no analytics, advertising SDK, or generative-AI endpoint. See [PRIVACY.md](PRIVACY.md) and [SECURITY.md](SECURITY.md).

## Roadmap

The immediate priorities are hosted Android and compile-to-WAMR validation, a complete Android runtime license audit, external keyboard/mouse review, and production signing. Fold-aware layout and multi-file editing have been added but are not yet validated. Physical ARM64/GrapheneOS testing is unavailable in this task and must be reported as unverified. The remaining release gates are tracked in [docs/ROADMAP.md](docs/ROADMAP.md).

## License

Original source code is licensed under the MIT License. Third-party dependency and content notices are described in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## In Loving Memory

**In Loving Memory of Ashlan Haley Rapponotti**<br>
**June 21, 2003 – November 13, 2026**

*“May the things we create carry a little of the light left behind by those we love.”*

Bellatrix, the little black cat who guides learners through Ferrum Forge, is included in her memory.
