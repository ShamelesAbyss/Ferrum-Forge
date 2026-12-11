# Privacy Notice

## Local data by default

Ferrum Forge has no account system, analytics, advertising SDK, embedded service credentials, or generative-AI endpoint. Draft source, locally created Cargo project files, and learning progress are stored in app-private storage. Android backup is disabled. Uninstalling the app removes its private files under normal Android behavior.

The app requests Android's `INTERNET` permission for the optional compiler connection described below. No compiler server is preconfigured, and saving a server URL or token does not make a network request. The Library screen's Rust reference links are opened in another application only when tapped; Ferrum Forge does not fetch those pages in the background.

## Optional self-hosted Rust compiler

Rust compilation is optional and requires the learner to configure a server they control. The server URL and bearer token are not included with Ferrum Forge. The token is encrypted with Android Keystore-backed AES-GCM on the device.

Before every compile/run, Ferrum Forge displays a separate confirmation showing the active source file, its UTF-8 byte size, and the configured server host. The complete open file and selected Rust edition are sent to that configured server only after the learner chooses **Send source & compile**. The same confirmation explains that the resulting executable WASI module comes from the configured server and bypasses F-Droid’s checks. Selecting **Keep source local**, dismissing the dialog, or merely saving settings sends no source and downloads no WASI. A server operator can read submitted source, so the learner should use only a trusted server and avoid transmitting confidential code.

The included backend implementation writes the submitted source to a private temporary directory for `rustc`, removes that directory after the request, and does not log request bodies. A different server operated by the learner may follow different retention and logging practices; the learner is responsible for reviewing that service's policy. The service compiles one dependency-free Rust source file to WASI bytecode and does not execute the learner's program. Ferrum Forge receives the bytecode and runs it locally in its WAMR runtime. The app does not modify the source as part of compile/run.

Release builds require HTTPS for compiler endpoints. Debug builds permit HTTP only to loopback hosts for emulator testing. The app disables cleartext traffic in production.

## Contact

For privacy questions or requests, use the contact method listed on the public repository owner's GitHub profile.
