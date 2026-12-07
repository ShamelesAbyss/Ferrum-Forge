# Ferrum Forge

![Ferrum Forge banner](assets/repository-banner.png)

**Learn. Write. Practice. Create.**

Ferrum Forge is a native Kotlin and Jetpack Compose Rust-learning workspace with a 101-lesson offline-first academy, 20 guided project challenges, Room-backed project metadata and challenge progress, app-private Cargo projects with user-selected ZIP import/export, a draft editor, an offline rule-based Bellatrix companion, and a custom cat mascot named Bellatrix.

> **Development status — not a stable release.** This repository is an early functional slice, not Ferrum Forge 1.0.0. It does not yet include a Rust compiler or execution backend, does not publish an APK, and has not been validated on a physical Android device. There is no `v1.0.0` release.

## What works in this source slice

- Native Android UI written in Kotlin with Jetpack Compose and adaptive bottom/rail navigation.
- 101 authored lessons grouped into ten stages, with explanations, examples, expected behavior, exercises, hints, quizzes, and local completion tracking.
- A simplified interactive ownership-transfer diagram, labeled as an educational model rather than runtime memory inspection.
- A multiline Rust draft editor with debounced app-private autosave, lexical-only syntax hints, in-file search, common-token shortcuts, and an optional offline Bellatrix hint for a selected excerpt. These hints are not compiler diagnostics.
- Local creation of conventional Cargo project folders containing `Cargo.toml`, `src/main.rs`, and `README.md`; project source can be opened into the editor.
- User-initiated ZIP project import/export through Android's Storage Access Framework, with traversal, entry-count, and uncompressed-size limits; imports require a top-level `Cargo.toml` and are never executed.
- Room-backed project metadata, favorite ordering, and challenge-completion marks. Lesson completion remains in DataStore.
- 20 offline project briefs with concrete requirements and completion checks. Challenge completion is self-reported; briefs are not compiled or executed projects in this build.
- A limited offline Bellatrix rules engine for introductory concepts and selected diagnostics. It can explain user-selected excerpts through curated rules, is not generative AI, and does not modify code.
- Dark and light palettes and separate navigation for Academy, Forge, Projects, Terminal, Library, and Bellatrix.
- No analytics, advertising SDKs, API keys, or source-code upload. The app manifest currently requests no network permission.

## Compiler and execution status

Rust compilation is the central product risk and is **not implemented in this source slice**. Forge Shell does not claim a compiler version or display simulated results. The editor cannot compile or run code yet. The compilation investigation is documented in [docs/COMPILATION.md](docs/COMPILATION.md).

The research found that Android's documented security rules block ordinary apps targeting API 29 and above from invoking `exec()` on native executables written into the app's writable home directory. A possible direction is a genuine Rust-to-WASI toolchain with an embedded WebAssembly runtime such as WAMR, but packaging an offline compiler and safely running arbitrary student projects inside this app still requires a working prototype and device testing. Until then, no full Rust execution claim is made.

## Screenshots

No runtime screenshots are included yet. We will add screenshots only after a build has been installed and captured from a validated app; generated artwork and concept images are not represented as application screenshots.

## Build requirements

The project is configured for Android Gradle Plugin 9.5.3, Gradle 9.9.3, JDK 17, compile/target SDK 36, and Android build tools 36.0.0. The checked-in Gradle Wrapper pins the Gradle distribution and verifies its official SHA-256 checksum. Install JDK 17 and the Android SDK components with their official licenses accepted, then run:

```powershell
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug
```

See [docs/BUILDING.md](docs/BUILDING.md) for the current setup and known limitations. The wrapper was verified locally and a separate pure-JVM harness passed the catalog and archive unit tests. GitHub CI validates pushed source; this Sandbox has no Android SDK, so Android build tasks cannot be run locally here. Physical-device validation and a verified production release build are still pending.

## Repository map

```text
app/                         Native Android app and unit tests
gradle/                       Version catalog and checksum-pinned Gradle Wrapper
assets/                       Original Bellatrix and repository artwork
docs/                         Architecture, compiler research, curriculum and policy notes
.github/workflows/            Android CI and repository security workflows
```

## Privacy and safety

The app's source, draft, project files, and progress remain in app-private storage in this build. Project archives leave or enter that storage only through a user-selected Storage Access Framework document. Backup is disabled. There is no compiler backend, remote build service, AI connection, analytics, or network permission. Official documentation links open only when the user taps them. See [PRIVACY.md](PRIVACY.md) and [SECURITY.md](SECURITY.md).

## Roadmap

The immediate priorities are to prototype a real Rust compiler/runtime path, test recovery and adaptive layouts, and validate performance on real supported devices. Room-backed local project metadata and self-reported challenge progress are implemented, but this development slice is not a stable release. The remaining release requirements, including owner-controlled production signing and actual device validation, are tracked in [docs/ROADMAP.md](docs/ROADMAP.md).

## License

Original source code is licensed under the MIT License. Third-party dependency and content notices are described in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## In Loving Memory

**In Loving Memory of Ashlan Haley Rapponotti**<br>
**June 21, 2003 – November 13, 2026**

*“May the things we create carry a little of the light left behind by those we love.”*

Bellatrix, the little black cat who guides learners through Ferrum Forge, is included in her memory.
