# Building

## Requirements

- JDK 17 (the Android Gradle Plugin 9.5.x requirement)
- Android SDK Platform 36
- Android SDK Build Tools 36.0.0
- Internet access during the first Gradle dependency resolution unless dependencies are pre-cached

The checked-in Gradle Wrapper downloads Gradle 9.6.0 and verifies its official SHA-256 checksum; no system Gradle installation is required. The version choices follow the [AGP 9.5 release notes](https://developer.android.com/build/releases/agp-9-5-0-release-notes) and [Compose compiler setup guidance](https://developer.android.com/develop/ui/compose/setup-compose-dependencies-and-compiler). Compose is configured with the Kotlin Compose compiler Gradle plugin.

The dependency catalog pins Compose BOM 2026.06.01, Activity Compose 1.12.0, and Lifecycle Compose 2.10.0 for the API 36 build. A prior CI attempt with the newer catalog resolved Compose 1.13.1, Material 3 1.5.0, Core 1.19.0, and Lifecycle 2.11.1 artifacts whose AAR metadata required API 37 or 37.1. The API 36 target was kept rather than bypassing AAR checks; the selected Compose 1.11.4 and Material 3 1.4.0 AARs declare a minimum compile SDK of 35. CI must still pass before this dependency set is considered build-verified.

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

## Current environment limitation

The computer used to create this initial source milestone has only Java 8 on PATH, no JDK 17, no installed Android SDK/platforms/build tools, and no connected ADB device. Although a checked-in Gradle Wrapper is now present, it cannot run with Java 8. Therefore no local compile, lint, emulator install, physical-device install, or performance benchmark has been claimed. GitHub Actions is configured to test on a clean Linux runner.

## Release signing

No signing key is present in this repository and no production APK has been created. Do not commit a keystore or signing password. Production signing requires a secure owner-controlled key-generation and handoff process after the app is release-ready.
