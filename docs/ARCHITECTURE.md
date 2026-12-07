# Architecture

## Current implementation

Ferrum Forge is a native Kotlin Android application. Jetpack Compose and Material 3 render the UI. The current source uses one Android app module organized into `data`, `ui`, and `ui.theme` packages; it is an early vertical slice, not yet the final multi-module architecture.

The Academy reads a versioned Kotlin lesson catalog bundled with the app. Lesson completion is stored locally using Preferences DataStore. The editor draft and Cargo project contents are stored beneath Android's app-private `filesDir`. Room stores project metadata and favorites, plus self-reported challenge-completion marks; project discovery reconciles metadata against the private directories. It does not store source files or execute projects.

Bellatrix's first offline implementation is a deterministic rules table. It can explain a small set of introductory Rust concepts and diagnostic patterns. It is not a generative model, full parser, compiler, or language server.

## Data flow

```text
Compose screens
  ├─ bundled LessonCatalog ──> lesson explanations and quiz data
  ├─ ProgressStore/DataStore ──> local completed lesson IDs
  ├─ LocalProjectStore + Room ──> app-private Cargo files and local project metadata/favorites
  ├─ ChallengeProgressStore/Room ──> self-reported project challenge completion
  └─ RustCoach rules ──> explicitly limited offline explanations
```

No code is sent to an external service. The manifest currently requests no Internet permission. Browser links in the Library open only in response to a user tap.

## Adaptive UI

On narrow screens, the app uses bottom navigation for five primary sections and a visible Shell action for Forge Shell. At wider widths, a Navigation Rail exposes all six sections. The ownership diagram is explicitly labeled as a simplified teaching model, not a debugger view of actual memory.

## Planned boundaries

The final design should separate Academy, editor/workbench, project storage, diagnostic knowledge, and compiler runtime into independently testable modules. The compiler interface must report the selected backend, actual toolchain/runtime version, capabilities, cancellation outcome, and whether source left the device. No backend should be selected invisibly.

Robust editor parsing and a verified local execution engine remain future implementation work. Room currently has schema version 1; schema migration and process-recovery coverage must grow with future database changes.
