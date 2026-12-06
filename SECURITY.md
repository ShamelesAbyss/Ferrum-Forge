# Security Policy

Ferrum Forge is not yet a production release. The current source does not execute Rust code and has no remote compiler or model connection.

## Reporting a vulnerability

Please use GitHub's private vulnerability reporting / Security Advisories feature for this repository rather than posting exploit details in a public issue. Include the affected commit or release, Android version/device class, reproduction steps, and impact. Do not include private source projects, credentials, or personal data in a report unless strictly necessary.

## Current security boundaries

- No INTERNET permission, analytics, advertising SDK, API secret, or remote source upload is included.
- Rust project files and drafts are written to app-private storage.
- Android backup is disabled for this application.
- No untrusted Rust source is compiled or executed by the app.

These facts describe the current source only. They are not a claim that future compiler/runtime integration is safe. Before adding execution, review Cargo build scripts and procedural macros as untrusted host code, define a capability/resource boundary, test cancellation and output limits, and document any remote data transfer.
