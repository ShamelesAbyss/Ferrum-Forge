# Rust compilation and execution

## Implemented architecture

Ferrum Forge includes an **optional, self-hosted Rust compilation path**. There is no default compiler host and configuring a server does not initiate a connection. A learner may configure a server they control, then must approve each source transfer in a separate confirmation dialog. The dialog identifies the open file, UTF-8 source size, and server host. The confirmed single-file source is sent to that server over HTTPS in release builds. HTTP is accepted only for loopback endpoints in debug builds, for emulator development. Redirects are disabled.

The app stores the bearer token using Android Keystore-backed AES-GCM. The app sends one Rust source file and an edition to the backend. The backend invokes the pinned Rust 1.97.1 `rustc` with its `wasm32-wasip1` standard library, and returns a real WebAssembly module or real compiler diagnostics. The service does not execute learner programs. Ferrum Forge validates the response and executes returned WASI bytecode locally through its bounded WAMR JNI runtime. Compilation never edits the source buffer.

Compiler errors use rustc's JSON diagnostic spans: entries with a source line are shown as navigation controls, which return to the active editor and place the caret at that line. The real E0308 end-to-end instrumentation test now exercises this path; Android execution is still pending hosted validation.

The backend has no default public endpoint. The service requires a bearer token of at least 32 characters, accepts one active compilation at a time, limits source input to 1 MiB and returned modules to 16 MiB, and caps captured compiler output. Rust stdout/stderr diagnostics are only returned to the requesting app; the service does not log learner source. Each compile uses an isolated temporary directory. The service supports editions 2018, 2021, and 2024.

## Supported scope and limitations

- One dependency-free Rust source file with a `main` function. Compilation uses `rustc` directly; Cargo is not invoked.
- Cargo dependencies, multiple source files, build scripts, procedural macros, arbitrary build tools, and network/package downloads are unsupported.
- The backend compiles only. It never launches the learner's generated program.
- The generated `wasm32-wasip1` module runs locally in WAMR, with source-level limits on module size, memory, tables, function/section counts, execution time, stdout/stderr, and cancellation. WASM start sections, imported tables, multiple memories, unsupported memory limits, and the potentially blocking `wasi_snapshot_preview1.poll_oneoff` import are rejected. No host filesystem directory is preopened, and guest stdin is `/dev/null`.
- These limits are defense-in-depth controls, not a completed security audit or proof against all malicious WebAssembly. Module loading and instantiation are outside the guest execution watchdog. Do not use the feature with an untrusted compiler host or treat it as a production sandbox without independent review.
- A self-hosted server operator can read source sent to that server. HTTPS protects transit, not the server operator's access. Never send confidential source unless the server is trusted and the per-run disclosure is acceptable.
- No physical ARM64 Android or GrapheneOS execution has been verified. Universal-APK ARM64 compatibility remains expected, not established, until exercised on suitable ARM64 Android hardware.

## Setup and API

Build and test the backend on Linux with the pinned toolchain and target:

```sh
rustup toolchain install 1.97.1 --profile minimal --target wasm32-wasip1
cargo +1.97.1 test --manifest-path compiler-backend/Cargo.toml --locked
```

Choose and securely preserve a random token locally, then run the service bound to loopback behind a TLS reverse proxy such as the included `compiler-backend/Caddyfile.example`:

```sh
export FERRUM_COMPILER_TOKEN="$(openssl rand -hex 32)"
export FERRUM_BIND="127.0.0.1:8787"
cargo +1.97.1 run --release --manifest-path compiler-backend/Cargo.toml --locked
```

The service exposes unauthenticated `GET /v1/health` metadata and authenticated `POST /v1/compile`. Compile requests use JSON with `source` and optional `edition`. Successful responses use `application/wasm` and the `x-ferrum-target: wasm32-wasip1` header. Errors use JSON fields `code`, `message`, optional `diagnostics` and `exit_code`, and `timed_out`. The sample deployment configuration terminates TLS and keeps the Rust service loopback-only; deployment operators must also apply their own access controls, rate limits, monitoring, and backup/secret procedures.

## Validation status

The Rust backend's unit tests and strict Clippy checks passed during development, including bearer-token rejection, genuine Rust-to-WASI compilation, real invalid-source diagnostics, and bounded output capture. On the previous Android API 36 x86-64 run, debug/release variants built and all but one UI test passed; the ownership test opened the wrong lesson, and its target has now been corrected. The WAMR instrumentation process terminated with status `-1`, and that run saved neither a native stack nor logcat, so the root cause remains unknown. The updated CI now captures logcat before emulator teardown and wires a non-skippable end-to-end test that compiles previously unseen source through an isolated local backend and executes the returned module in WAMR. Those gates have not yet passed on the updated source; app-level compile-and-run remains **implemented but not yet validated**.

The earlier offline Rubrc/WebView compiler route was abandoned after its bounded corrective build still failed during `wasm-opt` with `wasm-opt failed with exit code 1` and `wasm-opt fallback is not enabled`. Rubrc is not part of the selected architecture or a release runtime dependency.

## Release and compatibility evidence still required

Before describing release functionality as verified, CI and release engineering must establish all of the following:

1. The actual Android Gradle unit tests, lint, debug/release assembly, and API 36 x86-64 instrumentation suite pass on an asserted x86-64 `ubuntu-24.04` runner.
2. The mandatory app-to-service-to-WAMR test compiles previously unseen Rust source, produces an actual WASI module, and runs it locally with the expected stdout and exit status.
3. The universal production APK contains `arm64-v8a` and `x86_64` native runtime libraries and is production-signed, zip-aligned, installable, non-debuggable, and functionally exercised.
4. ARM64 Android and GrapheneOS are reported as unverified unless tested on a physical or otherwise suitable ARM64 Android environment. Successful x86-64 emulator testing is not evidence of physical ARM64 execution.
5. The distribution includes required third-party licenses/notices and records measured APK size, backend/runtime versions, test coverage, performance observations, and remaining limitations.

See [the backend deployment README](../compiler-backend/README.md) for service operation and hardening guidance.
