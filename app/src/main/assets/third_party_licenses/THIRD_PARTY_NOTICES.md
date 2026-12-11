# Third-party notices

**Distribution status: incomplete.** Ferrum Forge has no stable release. This inventory is not ready to accompany a public APK. The app statically links WAMR, so the previous notice claiming that no WebAssembly runtime was bundled was incorrect.

## Original Ferrum Forge source

Original application source, the vector Bellatrix mark, and the compiler-backend crate are offered under MIT. The repository `LICENSE` identifies the holder as `ShamelesAbyss`; its complete text is included in the APK as `third_party_licenses/FERRUM-FORGE-MIT-LICENSE.txt` and exposed in the offline Library view. Undocumented raster artwork has been removed.

## WebAssembly Micro Runtime

The Android native library statically incorporates WAMR from upstream commit `0fa421193212b3fb45c7f59ec53662cc2851fcc7`. Its pinned root license contains Apache-2.0 and LLVM exception text. The enabled WASI sandboxed-system-primitives source also requires a Nuxi BSD-2-Clause notice; its include tree carries CC0-1.0. Full copies are under `app/src/main/assets/third_party_licenses/` and are available in the in-app Library screen.

Pinned upstream sources:

- [WAMR Apache license and LLVM exception](https://raw.githubusercontent.com/bytecodealliance/wasm-micro-runtime/0fa421193212b3fb45c7f59ec53662cc2851fcc7/LICENSE)
- [WASI sandboxed-system-primitives Nuxi license](https://raw.githubusercontent.com/bytecodealliance/wasm-micro-runtime/0fa421193212b3fb45c7f59ec53662cc2851fcc7/core/iwasm/libraries/libc-wasi/sandboxed-system-primitives/src/LICENSE)
- [WASI sandboxed-system-primitives include license](https://raw.githubusercontent.com/bytecodealliance/wasm-micro-runtime/0fa421193212b3fb45c7f59ec53662cc2851fcc7/core/iwasm/libraries/libc-wasi/sandboxed-system-primitives/include/LICENSE)

The release audit must confirm the exact compiled C/header set and add any further selected licenses.

## Android dependency graph

The app uses AndroidX Compose/Material 3, Activity Compose, Lifecycle, Preferences DataStore, Room, and AndroidX Window. AndroidX Window 1.4.0 is Apache-2.0; a copy of the Apache-2.0 license text is bundled in `app/src/main/assets/third_party_licenses/Apache-2.0.txt` and exposed in the in-app Library notice viewer. See the [AndroidX Window 1.4.0 artifact](https://dl.google.com/dl/android/maven2/androidx/window/window/1.4.0/window-1.4.0.aar).

The complete resolved release-runtime/transitive attribution and license texts have not been generated. Gradle dependency locking and license-report generation are not configured. The in-app notice identifies this gap, which blocks stable distribution; the single AndroidX Window license entry does not close it.

## Optional compiler service

The self-hosted compiler backend is source in `compiler-backend/` and is not bundled in the Android APK. Its dependency versions are locked in `compiler-backend/Cargo.lock`; the crate declares MIT. Generate a package/license report from that lockfile before distributing a backend binary or container. The Docker image also uses a Rust toolchain and Debian base image; their notices and an immutable base digest have not been recorded. Ferrum Forge does not publish a backend image.

## Artwork and original branding

The prior Bellatrix and repository-banner raster images with undocumented provenance have been removed. The in-app and launcher Bellatrix mark is now the original source-controlled vector `app/src/main/res/drawable/bellatrix_mascot.xml`, covered by the repository's MIT license. The README no longer embeds the undocumented banner. Future artwork must carry explicit source and license provenance before distribution.
