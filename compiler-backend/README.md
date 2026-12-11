# Ferrum Forge self-hosted compiler

This optional service compiles one submitted Rust source string with the pinned Rust toolchain to `wasm32-wasip1`. It never executes the program. Ferrum Forge receives the WebAssembly module and runs it on-device through the app's bounded WAMR interpreter.

## Data and consent boundary

The app keeps this backend disabled until the learner enters a server URL and bearer token. Saving settings requires acknowledging that source can leave the device. Every compile/run request then shows a separate confirmation naming the open file, source size, and server host. Only the source snapshot shown by that dialog is sent, and only after the learner chooses **Send source & compile**. The request goes only to the configured endpoint. The app does not silently upload source, sync projects, or alter learner code.

The service writes the submitted source into a private, temporary directory and removes it after compilation. It does not log request bodies or run the program. The rustc child receives a minimal environment and no service token; the service process disables same-UID `/proc` access on Linux. Run this service as a dedicated instance without private host mounts, Docker sockets, or unrelated user data. A Rust compiler is a complex parser; keep the service patched and isolated even though learner code is not executed there.

## What it supports

- One dependency-free `main.rs` file per request.
- Rust editions 2018, 2021, and 2024.
- Actual `rustc` diagnostics and exit status on compilation failure.
- A `wasm32-wasip1` module on success, capped to the app's 16 MiB WASM limit.
- One compile at a time, a 60-second default timeout (maximum 120 seconds), a 1 MiB source limit, and bounded diagnostics.

It does **not** implement Cargo, external crates, build scripts, procedural macros, multi-file projects, or server-side program execution. Do not advertise `cargo check`, `cargo build`, `cargo run`, `cargo test`, or `cargo fmt` as working through this service. Source remains in the app-private project store; the service receives only the confirmed source text.

## Build and test

Install Rust 1.97.1 and its WASI target, then run:

```sh
rustup toolchain install 1.97.1 --profile minimal --target wasm32-wasip1
FERRUM_RUSTC_PATH="$(rustup which rustc --toolchain 1.97.1)" \
  cargo +1.97.1 test --manifest-path compiler-backend/Cargo.toml --locked
```

## Self-host with Docker

Create a private environment file; never commit it:

```sh
umask 077
printf 'FERRUM_COMPILER_TOKEN=%s\n' "$(openssl rand -hex 32)" > .ferrum-compiler.env
chmod 600 .ferrum-compiler.env
docker build -t ferrum-forge-compiler:1.0.0 -f compiler-backend/Dockerfile compiler-backend
docker run -d --name ferrum-forge-compiler --restart unless-stopped \
  --read-only \
  --tmpfs /tmp:rw,noexec,nosuid,nodev,size=512m \
  --cap-drop=ALL --security-opt=no-new-privileges:true \
  --memory=2g --cpus=2 --pids-limit=64 \
  -p 127.0.0.1:8787:8787 \
  --env-file .ferrum-compiler.env \
  ferrum-forge-compiler:1.0.0
```

The service binds to `127.0.0.1:8787` by default outside Docker. The image binds inside its network namespace on port 8787. The published host port above is loopback-only. Put a TLS reverse proxy in front of it for phone/LAN access; the Android release client accepts HTTPS endpoints only. Do not expose this unauthenticated health endpoint or the service port directly to the public internet. In a reverse-proxy setup, keep the backend port private and configure the app with the HTTPS origin (no URL path prefix). Remove the temporary token file after configuring the app securely.

Check health from the host:

```sh
curl -fsS http://127.0.0.1:8787/v1/health
```

The health endpoint reports compiler version and supported capability flags but does not accept or return source. `/v1/compile` requires `Authorization: Bearer <token>` and JSON `{ "source": "...", "edition": "2021" }`. A successful response is raw `application/wasm`; a Rust compile failure is JSON with the compiler's bounded diagnostics. The backend's HTTP listener itself is plain HTTP and is intended to stay behind a local TLS proxy or loopback-only test connection.

## Android emulator integration test

CI starts the compiler on the x86-64 runner, uses `adb reverse` to expose it only to the test emulator, and passes a disposable test token to instrumentation. The debug app permits cleartext only to `localhost`; production release networking remains HTTPS-only. The test compiles fresh Rust source on the self-hosted service, then executes the returned module locally through WAMR and asserts the real stdout and exit code.
