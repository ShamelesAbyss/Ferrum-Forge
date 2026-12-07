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

The active Sandbox currently has JDK 21; the Gradle 9.9.3 wrapper's `help` task succeeds. This ARM Sandbox has no compatible Android SDK platform/build tools; Android tasks cannot be verified here. A separate pure-JVM harness passed 16 lesson-catalog, challenge-catalog, and archive-helper tests before the Room changes, but that does not compile the Android UI, Room processor, or SAF integration. The Room implementation passed Android CI's unit tests, lint, and debug assembly; CodeQL and Dependency Review also passed on the latest validated source commit. Its CI-generated version-1 Room schema is checked in under `app/schemas/`. No ADB connection to the GrapheneOS phone is available, so there has been no emulator or physical-device install, screenshot capture, or performance measurement.

## Release signing

No signing key is present in this repository and no production APK has been created. Do not commit a keystore or signing password. Production signing requires a secure owner-controlled key-generation and handoff process after the app is release-ready.
