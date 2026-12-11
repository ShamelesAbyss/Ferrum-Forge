# Security Policy

Ferrum Forge is still under development and is not a stable production release. The current source includes an optional, self-hosted Rust compiler path and a local WASM runtime; app-level compile-and-run has not yet passed the required API 36 emulator end-to-end test. No production APK has been published.

## Reporting a vulnerability

Please use GitHub's private vulnerability reporting / Security Advisories feature for this repository rather than posting exploit details in a public issue. Include the affected commit or release, Android version/device class, reproduction steps, and impact. Do not include private source projects, credentials, or personal data in a report unless strictly necessary.

## Current security boundaries

- The app requests `INTERNET` permission but has no default compiler endpoint, account service, analytics, advertising SDK, embedded bearer token, or background source synchronization.
- Source is sent only to the learner-configured compiler host after a separate per-run confirmation. The configured server operator can read it. Release builds require HTTPS; only debug builds allow loopback HTTP.
- Compiler tokens are stored as Android Keystore-backed AES-GCM ciphertext. App backup is disabled.
- The included compiler service invokes pinned `rustc` to compile one dependency-free source file. It does not execute learner programs, run Cargo, fetch dependencies, or accept build scripts or procedural macros. It requires a bearer token and applies bounded input, output, concurrency, and timeout controls.
- Returned WASI bytecode is executed locally by WAMR. The runtime has source-level module, memory, table, output, timeout, cancellation, and filesystem-preopen restrictions. These controls have not been independently audited and are not proof of complete sandbox isolation.
- Learners should configure only a trusted server. The backend should be isolated, patched, TLS-protected, and operated without unrelated host data or elevated privileges. The server operator can inspect submitted source despite HTTPS.

## Validation gaps

The API 36 x86-64 emulator has not yet completed the WAMR instrumentation suite for the current source. A prior run stopped during the first WAMR instrumentation test with status `-1` and did not retain logcat or a native stack; the workflow is being updated to capture those diagnostics. Physical ARM64/GrapheneOS execution, process-death recovery, hinge-aware foldable behavior, and adversarial WAMR sandbox resistance remain unverified. Do not advertise those properties as verified until evidence is recorded.
