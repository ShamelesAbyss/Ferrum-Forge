# Building

## Requirements

- JDK 21 for Robolectric API 36 tests (Android Gradle Plugin 9.5.x itself requires at least JDK 17)
- Android SDK Platform 36
- Android SDK Build Tools 36.0.0
- Internet access during the first Gradle dependency resolution unless dependencies are pre-cached

The checked-in Gradle Wrapper downloads Gradle 9.9.3 and verifies its official SHA-256 checksum; no system Gradle installation is required. The version choices follow the [AGP 9.5 release notes](https://developer.android.com/build/releases/agp-9-5-0-release-notes) and [Compose compiler setup guidance](https://developer.android.com/develop/ui/compose/setup-compose-dependencies-and-compiler). Compose is configured with the Kotlin Compose compiler Gradle plugin.

The dependency catalog pins Compose BOM 2026.06.01, Activity Compose 1.12.0, Lifecycle Compose 2.10.0, Room 2.8.5, KSP 2.3.15, and Robolectric 4.18.1 for the API 36 build. Room schemas are exported under `app/schemas/`; keep versioned schemas in source control and add migrations/tests whenever the database version changes. A prior CI attempt with the newer Compose catalog resolved artifacts requiring API 37 or 37.1. The API 36 target was kept rather than bypassing AAR checks; the latest successful Android CI run verified this dependency set and compile SDK combination.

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

The Android workflow is configured to run on GitHub-hosted `ubuntu-24.04` and asserts `uname -m` is `x86_64` before building. It installs JDK 21 and Android SDK Platform 36 / Build Tools 36.0.0, then runs unit tests, lint, and debug and release variant assembly. The release assembly is a CI-only compile check; it is not signed, uploaded, or published. A dependent job runs the Compose instrumentation suite on an API 36 x86_64 emulator and captures an actual Academy screenshot only after the tests pass.

The latest successful Android CI and CodeQL runs before this workflow change were on commit `0c7b56d`; they covered the previous unit-test, lint, debug-assembly, and static-analysis configuration. The newly added release-variant and emulator checks remain unverified until the workflow completes successfully. Android SDK binaries are not run on this ARM64 Sandbox. No ADB connection to the GrapheneOS phone is available, so there is still no physical-device install or on-device performance measurement.

## Release signing

No signing key is present in this repository and no production APK has been created. Do not commit a keystore or signing password. Production signing requires a secure owner-controlled key-generation and handoff process after the app is release-ready. No APK from the CI release-variant assembly is uploaded or published.
