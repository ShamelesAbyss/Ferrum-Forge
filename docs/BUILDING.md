# Building

## Requirements

- JDK 21 for Robolectric API 36 tests (Android Gradle Plugin 9.5.x itself requires at least JDK 17)
- Android SDK Platform 36
- Android SDK Build Tools 36.0.0
- Internet access during the first Gradle dependency resolution unless dependencies are pre-cached

The checked-in Gradle Wrapper downloads Gradle 9.9.3 and verifies its official SHA-256 checksum; no system Gradle installation is required. The version choices follow the [AGP 9.5 release notes](https://developer.android.com/build/releases/agp-9-5-0-release-notes) and [Compose compiler setup guidance](https://developer.android.com/develop/ui/compose/setup-compose-dependencies-and-compiler). Compose is configured with the Kotlin Compose compiler Gradle plugin.

The dependency catalog pins Compose BOM 2026.06.01, Activity Compose 1.12.0, Lifecycle Compose 2.10.0, Room 2.8.5, KSP 2.3.15, and Robolectric 4.18.1 for the API 36 build. Room schemas are exported under `app/schemas/`; keep versioned schemas in source control and add migrations/tests whenever the database version changes. A prior CI attempt with the newer Compose catalog resolved artifacts requiring API 37 or 37.1. The API 36 target was kept rather than bypassing AAR checks. In run `48631352690`, the verify job passed with this dependency set and compile SDK combination, but the overall workflow failed during emulator tests.

## Build and test

From the repository root, after installing and accepting the Android SDK package licenses:

```powershell
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug
```

On Linux or macOS, use:

```sh
./gradlew testDebugUnitTest lintDebug assembleDebug
```

The expected debug output is `app/build/outputs/apk/debug/app-debug.apk`. It is a development artifact and is **not** a production release APK.

## Current verification status

The Android workflow is configured to run on GitHub-hosted `ubuntu-24.04` and asserts `uname -m` is `x86_64` before building. It installs JDK 21 and Android SDK Platform 36 / Build Tools 36.0.0, then runs unit tests, lint, and debug and release variant assembly. The release assembly is a CI-only compile check; it is not signed, uploaded, or published. A dependent job runs the Compose instrumentation suite on an API 36 x86_64 emulator, captures logcat before emulator teardown, and currently saves only an Academy screenshot after successful tests.

The last relevant run was `48631352690` on commit `a7d8a5b0945907ea90518092fb8c332c65de8e0a`. Unit tests, lint, and debug/release assembly passed. The API 36 emulator suite had one Academy lesson-selection failure, and the WAMR instrumentation process stopped with status `-1`; that run did not retain logcat or a native stack. The ownership test now selects the intended lesson, and the workflow changes capture logcat and add the compiler-to-WAMR path. Those worktree changes have not yet run in CI. Android SDK binaries are not run on this ARM64 Sandbox. No ADB app-install connection to the GrapheneOS phone is available, so there is no physical-device install or on-device performance measurement.

## Release signing

No signing key is present in this repository and no production APK has been created. The owner has authorized generating a dedicated production key locally after the implementation and validation gates pass. Do not commit a keystore or signing password. Preserve the key for owner access through a separate secure handoff. No APK from the CI release-variant assembly is uploaded or published.
