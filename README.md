# Ferrum Forge

![Ferrum Forge banner](assets/repository-banner.png)

**Learn. Write. Practice. Create.**

Ferrum Forge is a native Kotlin and Jetpack Compose Rust-learning workspace with a 113-lesson offline-first academy, 22 guided project challenges, Room-backed project metadata and challenge progress, app-private Cargo projects with user-selected ZIP import/export, a draft editor, an offline rule-based Bellatrix companion, and a custom cat mascot named Bellatrix.

> **Stable: [Ascendancy v1.2.1](https://github.com/ShamelesAbyss/Ferrum-Forge/releases/tag/v1.2.1).** The Teaching Forge changes below are development work, not a signed release.

## What works

- Native Android UI written in Kotlin with Jetpack Compose and adaptive bottom/rail navigation.
- 113 authored lessons grouped into eleven stages, with explanations, examples, expected behavior, exercises, hints, quizzes, and local completion tracking.
- A local Review queue for missed quizzes, a multi-file Stockroom Cargo workshop, and a simplified interactive ownership-transfer diagram, labeled as an educational model rather than runtime memory inspection.
- **Reasoning and Recall Labs:** predict ownership changes, iterator behavior, and error paths; learn from the result, then retry missed questions offline.
- **The Repair Bench:** six hands-on lessons from disjoint borrows to atomic updates and regression tests. Practice on full Cargo projects with [Rail Dispatch and Tide Alert](exercises/README.md).
- **Workshop terminal:** quick local file commands, quoted paths and bounded output. Forge has Go to Line on touch and Ctrl+G on keyboards.
- A multiline Rust draft editor with debounced app-private autosave, lexical-only syntax hints, in-file search, isolated tab undo, limited completions, and an optional offline Bellatrix hint for a selected excerpt. These hints are not compiler diagnostics.
- Local creation of conventional Cargo project folders containing `Cargo.toml`, `src/main.rs`, and `README.md`; project source can be opened into the editor.
- User-initiated ZIP project import/export through Android's Storage Access Framework, with traversal, entry-count, and uncompressed-size limits; imports require a top-level `Cargo.toml` and are never executed.
- Room-backed project metadata, favorite ordering, and challenge-completion marks. Lesson completion remains in DataStore.
- 20 offline project briefs with concrete requirements and completion checks. Challenge completion is self-reported; briefs are not compiled or executed projects in this build.
- A limited offline Bellatrix rules engine for introductory concepts and selected diagnostics. It can explain user-selected excerpts through curated rules, is not generative AI, and does not modify code.
- Dark and light palettes and separate navigation for Academy, Forge, Projects, Shell, Library, and Bellatrix.
- No analytics or advertising. The network permission is used for an explicitly configured compile request; course work and editing remain offline.

## Compile and run Rust

Start learning, writing and saving offline. To **Compile & run**, configure your own HTTPS compiler from **Shell → Settings**. Given your confirmation, Ferrum Forge sends the selected, supported single-file source to the pinned Rust compiler. It verifies the response and runs the resulting WASI program locally in its bounded interpreter. No compile operation is simulated.

The mobile shell is intentionally limited to project navigation and inspection. It neither invokes arbitrary commands nor runs Cargo from the phone. There is no built-in hosted endpoint or offline rustc. See [the actual compiler path and limits](docs/COMPILATION.md) or [run your own service](compiler-backend/README.md).

## Screenshots

No runtime screenshots are included yet. We will add screenshots only after a build has been installed and captured from a validated app; generated artwork and concept images are not represented as application screenshots.

## Build requirements

The project is configured for Android Gradle Plugin 9.5.3, Gradle 9.9.3, JDK 21, compile/target SDK 36, and Android build tools 36.0.0. The checked-in Gradle Wrapper pins the Gradle distribution and verifies its official SHA-256 checksum. Install JDK 21, NDK 27.2.12479018, CMake 3.22.1, and the Android SDK components with their official licenses accepted, then run:

```powershell
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug
```

See [building](docs/BUILDING.md) and [owner signing](docs/SIGNING.md). The Gradle Wrapper pins its distribution SHA-256; CI builds on x86-64, checks the two native Android ABIs and uses an Android 16 emulator. Real-device behavior on the Pixel 10 Pro Fold is not established by emulator tests.

## Repository map

```text
app/                         Native Android app and unit tests
gradle/                       Version catalog and checksum-pinned Gradle Wrapper
assets/                       Original Bellatrix and repository artwork
compiler-backend/             Opt-in Rust compiler service
docs/                         Curriculum, architecture, release and policy notes
.github/workflows/            Android CI and repository security workflows
```

## Privacy and safety

Drafts, projects, quizzes and progress stay in app-private storage. Import and export use only a document you select. Backup is disabled. A compiler token is stored with Android Keystore-backed encryption; it is not included in project exports. Source is submitted only after you confirm a request to your own HTTPS endpoint. The WASI runner does not grant filesystem or networking capabilities. See [privacy](PRIVACY.md) and [security](SECURITY.md).

## Roadmap

Read the [roadmap](docs/ROADMAP.md) for longer-term compiler, device and curriculum work. Ignition does not make a grading, full Cargo, or offline compiler claim.

## License

Original source code is licensed under the MIT License. Third-party dependency and content notices are described in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## In Loving Memory

**In Loving Memory of Ashlan Haley Rapponotti**<br>
**June 21, 2003 – November 13, 2026**

*“May the things we create carry a little of the light left behind by those we love.”*

Bellatrix, the little black cat who guides learners through Ferrum Forge, is included in her memory.
