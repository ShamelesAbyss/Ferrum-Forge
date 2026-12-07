# Building

## Requirements

- JDK 17 (the Android Gradle Plugin 9.5.x requirement)
- Android SDK Platform 36
- Android SDK Build Tools 36.0.0
- Internet access during the first Gradle dependency resolution unless dependencies are pre-cached

The checked-in Gradle Wrapper downloads Gradle 9.9.3 and verifies its official SHA-256 checksum; no system Gradle installation is required. The version choices follow the [AGP 9.5 release notes](https://developer.android.com/build/releases/agp-9-5-0-release-notes) and [Compose compiler setup guidance](https://developer.android.com/develop/ui/compose/setup-compose-dependencies-and-compiler). Compose is configured with the Kotlin Compose compiler Gradle plugin.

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

## Current verification status

JDK 17 is available in the active Sandbox, and the Gradle 9.9.3 wrapper starts successfully. This Sandbox has no Android SDK, platform packages, or build tools; `testDebugUnitTest` therefore stops during Android Gradle configuration with “SDK location not found.” A separate pure-JVM harness passed 16 lesson-catalog, challenge-catalog, and archive-helper tests, but that does not compile the Android UI or SAF integration. The merged main commit’s Android CI and CodeQL checks passed; changes on a feature branch still require their own CI result. No ADB connection to the GrapheneOS phone is available, so there has been no emulator or physical-device install, screenshot capture, or performance measurement.

## Release signing

No signing key is present in this repository and no production APK has been created. Do not commit a keystore or signing password. Production signing requires a secure owner-controlled key-generation and handoff process after the app is release-ready.
