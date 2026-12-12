# Changelog

All notable changes are documented here.

## 1.1.0 — Quicksilver

- Add six Rust Academy lessons, a local missed-quiz review queue, and a multi-file workshop.
- Expand offline Bellatrix diagnostic guidance, Forge completions, indentation, and independent editor-tab sessions.
- Reuse unchanged highlighting and line counts; remove a redundant WASI buffer zero-fill without weakening runtime checks.
- Avoid rewriting an untouched draft on Academy startup; keep real edits and explicit saves intact.
- Document comparable host and emulator measurements, and require an in-place upgrade check from Ignition before publication.

See the [Quicksilver release notes](docs/releases/v1.1.0.md).

## 1.0.1 — qualification candidate (unreleased)

- Explain executable downloads and their trust boundary before each optional compiler request.
- Make release APKs reproducible across source checkout paths and independent builders.
- Keep the existing application ID, local data formats, Bellatrix artwork, and the Ignition signing identity.

## 1.0.0 — Ignition

See the [Ignition release notes](docs/releases/v1.0.0.md).

## Initial source milestone

- Created the native Kotlin/Jetpack Compose Android project with adaptive navigation and dark/light palettes.
- Added seven offline introductory Rust lessons, exercises, hints, expected behavior, quizzes, and lesson progress persistence.
- Added app-private Cargo project creation and an autosaving Rust draft editor.
- Added a simplified ownership teaching diagram and a limited, explicitly rule-based Bellatrix helper.
- Added original Bellatrix artwork and initial architecture, privacy, build, testing, and compilation research documentation.
- Documented that real compilation/execution, Room, SAF import/export, the complete curriculum, device validation, and production signing remain incomplete.
