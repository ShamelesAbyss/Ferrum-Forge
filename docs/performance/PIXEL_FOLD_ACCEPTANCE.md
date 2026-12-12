# Pixel 10 Pro Fold · Quicksilver acceptance

Use comparable builds and record the exact Git SHA, APK SHA-256, GrapheneOS build, refresh rate, screen state and whether battery saver is on. Use synthetic files, not your existing lessons or source. Do not uninstall the published app to make a CI-only key fit. A production upgrade requires your separately authorized production-signed APK and a verified certificate match. A disposable test profile with no existing Ferrum data is suitable for an isolated test build.

1. **Cover display:** Cold-start the app after a force-stop. Open Academy, scroll a lesson, then open Forge with a small, medium and near-limit Rust file. Type, paste Unicode, move the caret, search, undo, and show/hide the keyboard.
2. **Unfolded display:** Repeat with the same files. Open two independent tabs and leave different selections and edits in each. With the keyboard visible, unfold, refold, rotate, and resize the workspace. Verify the editor remains usable, the hinge does not cover essential controls, and content/caret/undo stay with the correct tab.
3. **Execution and recovery:** With a prebuilt local WASI fixture, verify stdout, then run and cancel a bounded test. Check that a subsequent run works. If testing the optional compiler, preserve its disclosure and consent flow; no network is needed for a local WASI execution check.
4. **Idle:** Leave Academy foregrounded, then put the app in the background. Check for visible animation only while foregrounded. For measurements, record each timed window and the same initial conditions; do not infer battery life from CPU snapshots.

Use the [performance observatory](QUICKSILVER.md) for exact-APK startup and memory capture if you have an authorized ADB test setup. Keep cover and unfolded data separate. A working emulator result is not a Pixel result. Do not report high-refresh, thermal or battery gains until measured on hardware.
