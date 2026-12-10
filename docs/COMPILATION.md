# Rust compilation and execution

## Current status

Rust compilation is not available in Ferrum Forge. The editor cannot compile or run learner source, and the app does not show simulated compiler output.

Forge Shell currently provides only `help`, `clear`, `pwd`, `ls`, `cd`, `cat`, `history`, and `status` over the active app-private draft or project. `cat` reads bounded UTF-8 files through canonical-path checks; commands do not launch subprocesses or modify project files. `cargo` and `rustc` commands return an explicit unavailable message and are not run. The shell does not accept program stdin because no program execution backend is connected.

The repository contains a prototype JNI runner built around WebAssembly Micro Runtime (WAMR). It accepts a precompiled WebAssembly module and is intended for WASI Preview 1 modules. Source-level protections include module-size, memory, table, vector-count, output, timeout, and cancellation limits, rejection of start sections and imported tables, and no filesystem preopens. It also rejects `wasi_snapshot_preview1.poll_oneoff`: WAMR's configured single-thread WASI implementation can block in a host sleep that its terminate API does not interrupt. Such modules receive an explicit error rather than running without a reliable cancellation bound. This runner has not yet passed an Android build or emulator test for the current changes. It is not connected to the editor.

## Selected architecture

The selected design compiles locally with the pinned Rubrc WebAssembly Rust toolchain inside a packaged WebView, then passes the resulting `wasm32-wasip1` module to the JNI WAMR runner. User source must remain on-device. No compiler or source code is sent to a service.

Rubrc is pinned to `8c012fc2db16782271a8b91def1ccca8d117b057`. That upstream revision describes itself as pre-release software. Its production web runtime defaults to a remote crates proxy. Ferrum Forge must remove that path and deny WebView network access before bundling it. External Cargo dependencies, build scripts, and procedural macros remain unsupported unless separately sandboxed and tested.

The checked-in Rubrc compiler modules are approximately 215 MiB before the WebView bundle, Rust source archive, target sysroot, and application overhead. The offline package is not built. The Rubrc root declares `MIT OR Apache-2.0`, but the pinned tree lacks the corresponding license and notice files. License texts, bundled compiler-module rights, and all transitive notices must be resolved before distribution.

WAMR is pinned to `0fa421193212b3fb45c7f59ec53662cc2851fcc7`. CMake configures `arm64-v8a` and `x86_64`. The Android build and runtime are not validated for either ABI. A host-only C++ syntax check does not establish Android compatibility.

## Runner controls in source

The current JNI prototype rejects modules larger than 16 MiB, WASM start sections, imported tables, multiple memories, unsupported memory limits, tables whose effective growth ceiling could exceed 65,536 elements, duplicate or out-of-order sections, `poll_oneoff`, excessive function/type/section-vector counts, and initial memory above the requested page limit. It supplies `/dev/null` as stdin, configures no filesystem preopens or environment variables, captures stdout and stderr in bounded pipes, and caps output at 64 KiB. It also implements a 512 KiB guest stack, an 8 MiB host-managed heap, a 120-second maximum execution watchdog, per-run identifiers, and coroutine cancellation. The watchdog starts after module loading and instantiation; those bounded preparatory stages are not covered by the guest execution timer.

These controls describe source code only. Their behavior, bypass resistance, and memory accounting must be verified with adversarial modules on Android. The filesystem-denial and resource-limit fixtures must pass on the API 36 x86-64 emulator. Network-denial behavior must be established before the compiler bridge is enabled.

## Required integration and release tests

Before advertising compilation, the implementation must:

1. Build a packaged, cold-start offline compiler using the pinned compiler and complete Rust `wasm32-wasip1` sysroot.
2. Remove all remote crate-proxy and asset-fetch paths. Verify WebView resource requests fail closed and source never leaves the device.
3. Reject unsupported Cargo manifests, dependency declarations, build scripts, and procedural macros before invoking compilation.
4. Pass diagnostics and compiler exit status to the UI. Transfer successful WASI output to `WamrExecutor` without changing user source.
5. Verify ordinary programs, syntax/type/ownership errors, stdout, stderr, exit status, invalid modules, filesystem and network denial, cancellation, timeout, output caps, memory and table limits, and multi-file behavior.
6. Run the actual Android Gradle build, unit tests, lint, and API 36 x86-64 emulator suite on GitHub-hosted `ubuntu-24.04`. Verify the runner architecture is x86-64.
7. Check both native libraries in the universal APK. Report ARM64 Android and GrapheneOS as unverified unless compilation and execution are tested on suitable ARM64 Android infrastructure.
8. Record exact versions, licenses, offline bundle size, cold-start and compile timings, peak memory, supported Rust features, and known limitations.
9. Validate the production-signed release artifact, install it, exercise compile/run in the app, and retain screenshots and test reports.

Until these gates pass, keep Rust compile/run controls unavailable and describe Bellatrix guidance as curated offline assistance rather than compiler or LSP analysis.

## Background references

Rust documents `wasm32-wasip1` as a Tier 2 target with a standard library sysroot. Cargo build scripts and procedural macros can execute host code, so Cargo's offline flag alone is not a sandbox. [Rust WASI Preview 1 target](https://doc.rust-lang.org/rustc/platform-support/wasm32-wasip1.html) [Cargo build scripts](https://doc.rust-lang.org/cargo/reference/build-scripts.html)

Android's security guidance explains restrictions on executing writable native binaries in apps targeting API 29 and later. WAMR documents Android shared-library builds and WASI APIs, but packaging and runtime support must be validated in Ferrum Forge. [Android security best practices](https://developer.android.com/privacy-and-security/security-best-practices) [WAMR](https://github.com/bytecodealliance/wasm-micro-runtime)
