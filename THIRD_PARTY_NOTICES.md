# Third-party notices

Ferrum Forge v1.0.0 Ignition is already published upstream. The notices below identify the source and runtime components; the Android catalog artwork provenance review is separate.

## Original Ferrum Forge source

Original application source and the compiler-backend crate are offered under MIT. The repository `LICENSE` identifies the holder as `ShamelesAbyss`; its complete text is included in the APK as `third_party_licenses/FERRUM-FORGE-MIT-LICENSE.txt` and exposed in the offline Library view.

## WebAssembly Micro Runtime

The Android native library statically incorporates WAMR from upstream commit `0fa421193212b3fb45c7f59ec53662cc2851fcc7`. Its pinned root license contains Apache-2.0 and LLVM exception text. The enabled WASI sandboxed-system-primitives source also requires a Nuxi BSD-2-Clause notice; its include tree carries CC0-1.0. Full copies are under `app/src/main/assets/third_party_licenses/` and are available in the in-app Library screen.

Pinned upstream sources:

- [WAMR Apache license and LLVM exception](https://raw.githubusercontent.com/bytecodealliance/wasm-micro-runtime/0fa421193212b3fb45c7f59ec53662cc2851fcc7/LICENSE)
- [WASI sandboxed-system-primitives Nuxi license](https://raw.githubusercontent.com/bytecodealliance/wasm-micro-runtime/0fa421193212b3fb45c7f59ec53662cc2851fcc7/core/iwasm/libraries/libc-wasi/sandboxed-system-primitives/src/LICENSE)
- [WASI sandboxed-system-primitives include license](https://raw.githubusercontent.com/bytecodealliance/wasm-micro-runtime/0fa421193212b3fb45c7f59ec53662cc2851fcc7/core/iwasm/libraries/libc-wasi/sandboxed-system-primitives/include/LICENSE)

The native source is selected by the Android CMake configuration. Recheck this inventory whenever that selection or the pinned revision changes.

## Android dependency graph

The app uses AndroidX Compose/Material 3, Activity Compose, Lifecycle, Preferences DataStore, Room, and AndroidX Window. AndroidX Window 1.4.0 is Apache-2.0; a copy of the Apache-2.0 license text is bundled in `app/src/main/assets/third_party_licenses/Apache-2.0.txt` and exposed in the in-app Library notice viewer. See the [AndroidX Window 1.4.0 artifact](https://dl.google.com/dl/android/maven2/androidx/window/window/1.4.0/window-1.4.0.aar).

The exact Android release compile and runtime graphs are strictly locked in `app/gradle.lockfile`. Android CI records the resolved runtime dependency graph, and the APK preserves dependency-embedded license resources, including the DataStore Protobuf BSD-3-Clause notice. The bundled Apache-2.0 text is not a claim that every third-party source file is Apache-2.0.

## Optional compiler service

The self-hosted compiler backend is source in `compiler-backend/` and is not bundled in the Android APK. Its dependency versions are locked in `compiler-backend/Cargo.lock`; the crate declares MIT. Generate a package/license report from that lockfile before distributing a backend binary or container. The Docker image also uses a Rust toolchain and Debian base image; their notices and an immutable base digest have not been recorded. Ferrum Forge does not publish a backend image.

## Artwork and original branding

Bellatrix’s bundled raster is `app/src/main/res/drawable-nodpi/bellatrix_mascot.png`. The high-resolution `assets/bellatrix-mascot.png` and `assets/repository-banner.png` are repository branding; the latter appears in the README. These files are preserved. Their file-specific origin and permission for third-party catalog distribution still need confirmation. The software license above does not assert rights that have not been verified.
