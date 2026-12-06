# Rust Compilation and Execution

## Current status

No Rust compiler, Cargo toolchain, WASI runtime, remote build service, or Rust language server is integrated in this source milestone. The Forge editor saves Rust text only. Forge Shell intentionally emits no compiler version, build status, or program output. The current app cannot compile or execute a learner's Rust program.

## Findings from the architecture investigation

Rust documents Android as a cross-compilation target: the listed Android targets are Tier 2 and Android binary builds require the NDK. That is not an upstream guarantee that `rustc` and Cargo can be embedded as Android host tools. Termux demonstrates a real downstream Android Rust package, but its package recipe has Android-specific compiler/linker dependencies and is not the same as an ordinary app embedding an upstream desktop toolchain. [Rust Android support](https://doc.rust-lang.org/rustc/platform-support/android.html) [Termux Rust recipe](https://github.com/termux/termux-packages/blob/master/packages/rust/build.sh)

Android's security guidance states that apps targeting Android 10 / API 29 and later cannot use `exec()` to run files located in their writable app home directory. This prevents the straightforward design “compile a native ELF executable into app storage, then launch it.” Loading a native library and executing a standalone user binary are different cases; neither should be assumed to bypass modern platform or distribution policy. [Android security best practices](https://developer.android.com/privacy-and-security/security-best-practices)

Rust's `wasm32-wasip1` target is a maintained Tier 2 cross-compilation target with a self-contained sysroot for ordinary Rust code. It produces a WebAssembly module that expects the WASI Preview 1 host API. The target has limitations, and Cargo dependencies may include host-executed build scripts or procedural macros. `--offline` restricts Cargo's own dependency access but does not sandbox those build scripts. [Rust WASI Preview 1 target](https://doc.rust-lang.org/rustc/platform-support/wasm32-wasip1.html) [Cargo build scripts](https://doc.rust-lang.org/cargo/reference/build-scripts.html)

WAMR is the most promising runtime candidate from the first review because its upstream project documents Android shared-library builds for arm64-v8a, WASI support, instruction-count limits, a fixed runtime memory pool, and an API for asynchronous termination. This still does **not** prove that Ferrum Forge can package an offline `rustc` host compiler, support all Rust/Cargo dependencies, or safely run arbitrary code. Exact WASI imports, standard I/O, cancellation races, per-program memory limits, and release licenses need an implemented prototype and device tests. [WAMR repository](https://github.com/bytecodealliance/wasm-micro-runtime) [WAMR Android guide](https://github.com/bytecodealliance/wasm-micro-runtime/blob/main/product-mini/README.md) [WAMR embedding API](https://github.com/bytecodealliance/wasm-micro-runtime/blob/main/core/iwasm/include/wasm_export.h)

A self-hosted remote backend could be a practical advanced-build option, but it would explicitly transmit source code. Any future remote mode must require a user action, disclose the recipient and retention, avoid embedded client secrets, and run both compilation and execution in disposable workers with strict resource controls and default-deny network access. Build scripts execute during compilation, so sandboxing only the final program is insufficient. [Cargo build scripts](https://doc.rust-lang.org/cargo/reference/build-scripts.html) [Firecracker design](https://github.com/firecracker-microvm/firecracker/blob/master/docs/design.md)

## Implementation gate

Before advertising compilation, a prototype must:

1. Build novel Rust source with the genuine pinned compiler.
2. Run the generated artifact in a documented local or explicitly remote backend.
3. Verify stdout, stderr, stdin, exit status, invalid source diagnostics, ownership errors, tests, multi-file layouts, dependency behavior, timeout, cancellation, output caps, and memory limits.
4. Demonstrate offline behavior where claimed, and identify any source transfer before it occurs.
5. Test on supported Android API levels and ABIs; use an emulator/device and label which was used.
6. Record exact toolchain/runtime versions, artifact storage/size, measured memory, timings, dependency licenses, and known unsupported features.

Until that gate passes, compiler controls remain unavailable in the app.
