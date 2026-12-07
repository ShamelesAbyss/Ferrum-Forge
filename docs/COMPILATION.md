# Rust Compilation and Execution

## Current status

No Rust compiler, Cargo toolchain, WASI runtime, remote build service, or Rust language server is integrated in this source milestone. The Forge editor saves Rust text only. Forge Shell intentionally emits no compiler version, build status, or program output. The current app cannot compile or execute a learner's Rust program.

## Findings from the architecture investigation

Rust documents Android as a cross-compilation target: the listed Android targets are Tier 2 and Android binary builds require the NDK. That is not an upstream guarantee that `rustc` and Cargo can be embedded as Android host tools. Termux demonstrates a real downstream Android Rust package, but its package recipe has Android-specific compiler/linker dependencies and is not the same as an ordinary app embedding an upstream desktop toolchain. [Rust Android support](https://doc.rust-lang.org/rustc/platform-support/android.html) [Termux Rust recipe](https://github.com/termux/termux-packages/blob/master/packages/rust/build.sh)

Android's security guidance states that apps targeting Android 10 / API 29 and later cannot use `exec()` to run files located in their writable app home directory. This prevents the straightforward design “compile a native ELF executable into app storage, then launch it.” Loading a native library and executing a standalone user binary are different cases; neither should be assumed to bypass modern platform or distribution policy. [Android security best practices](https://developer.android.com/privacy-and-security/security-best-practices)

Rust's `wasm32-wasip1` target is a maintained Tier 2 cross-compilation target with a self-contained sysroot for ordinary Rust code. It produces a WebAssembly module that expects the WASI Preview 1 host API. The target has limitations, and Cargo dependencies may include host-executed build scripts or procedural macros. `--offline` restricts Cargo's own dependency access but does not sandbox those build scripts. [Rust WASI Preview 1 target](https://doc.rust-lang.org/rustc/platform-support/wasm32-wasip1.html) [Cargo build scripts](https://doc.rust-lang.org/cargo/reference/build-scripts.html)

The feasibility review found experimental projects that build patched `rustc` as a WASI module, but not a supported, production-ready compiler distribution. The `wasm-rustc` project reports an approximately 80 MB compiler module plus a 144 MB sysroot and currently stops at object files because its flow lacks a linker. `rubrc` is explicitly pre-release and documents limitations around general subprocesses, external Cargo dependencies, and procedural macros. Those projects demonstrate technical experimentation, not an offline Cargo toolchain that can link and run arbitrary learner projects. [Experimental wasm-rustc project][1] [Experimental Rubrc project][2]

Miri interprets Rust MIR for analysis and is not a source compiler or general program runtime. Evcxr is a REPL layer that requires an installed Rust toolchain. mrustc is a separate compiler implementation, but its own project describes it as in progress and not suitable for everyday use; it does not document Android as a supported host. None is a production substitute for the required compiler. [Miri project][3] [Evcxr project][4] [mrustc project][5]

An Android-ABI compiler library called through JNI is technically conceivable, because native libraries packaged in the APK can be loaded into the app process. That is not an existing off-the-shelf Android Rust toolchain. `rustc_driver` is an unstable compiler-internal interface, and a normal Cargo workflow still invokes build scripts, procedural macros, and link tools. Embedding only a compiler driver therefore does not solve the required tool-execution model. [Android JNI guidance][6] [rustc_driver documentation][7] [Cargo build scripts][8]

WAMR is the most promising runtime candidate from the first review because its upstream project documents Android shared-library builds for arm64-v8a, WASI support, instruction-count limits, a fixed runtime memory pool, and an API for asynchronous termination. This still does **not** prove that Ferrum Forge can package an offline `rustc` host compiler, support all Rust/Cargo dependencies, or safely run arbitrary code. Exact WASI imports, standard I/O, cancellation races, per-program memory limits, and release licenses need an implemented prototype and device tests. [WAMR repository](https://github.com/bytecodealliance/wasm-micro-runtime) [WAMR Android guide](https://github.com/bytecodealliance/wasm-micro-runtime/blob/main/product-mini/README.md) [WAMR embedding API](https://github.com/bytecodealliance/wasm-micro-runtime/blob/main/core/iwasm/include/wasm_export.h)

## Current decision

Do not integrate `wasm-rustc`, Rubrc, Miri, mrustc, Evcxr, or a JNI compiler-driver sketch as if any were a complete backend. A future bounded prototype may evaluate a curated compiler/runtime bundle, but it must produce a linked artifact from novel user source and execute that artifact locally before the app exposes Compile or Run. The current editor continues to store source locally and displays no fabricated compiler output.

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

## References

[1]: https://github.com/Mearman/wasm-rustc "Experimental wasm-rustc"
[2]: https://github.com/oligamiq/rubrc "Experimental Rubrc toolchain"
[3]: https://github.com/rust-lang/miri "Miri interpreter"
[4]: https://github.com/evcxr/evcxr "Evcxr Rust REPL"
[5]: https://github.com/thepowersgang/mrustc "mrustc project"
[6]: https://developer.android.com/ndk/guides/jni-tips "Android JNI tips"
[7]: https://doc.rust-lang.org/nightly/nightly-rustc/rustc_driver/ "rustc_driver documentation"
[8]: https://doc.rust-lang.org/cargo/reference/build-scripts.html "Cargo build scripts"
