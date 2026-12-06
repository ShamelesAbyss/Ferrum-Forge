# Contributing

Ferrum Forge is an early-stage educational app. Contributions should keep its offline-first behavior and make a clear distinction between genuinely compiler-backed results and educational hints.

## Development

Use JDK 17, Gradle 9.6.0, Android Gradle Plugin 9.5.3, compile SDK 37, and build tools 36.0.0. Follow [docs/BUILDING.md](docs/BUILDING.md). Before opening a pull request, run unit tests, Android lint, and the debug assembly task on a clean toolchain.

## Contribution rules

- Do not add simulated compiler output, fabricated versions, or unverified feature claims.
- Do not transmit source code or add a remote backend without a user-visible, explicit action and privacy/security review.
- Add tests for lesson validation, project storage, code diagnostics, and any backend behavior.
- Attribute third-party material and verify its license before adding it to the app or README.
- Avoid adding permissions, telemetry, trackers, or secrets without a documented need.
- Keep the memorial dedication respectful and do not add personal details beyond the wording already approved by the repository owner.

## Pull requests

Describe user-visible behavior, tests run, platform coverage, and known limitations. Attach screenshots only from a running build and identify whether they came from an emulator or physical device. Do not submit generated mockups as completed-app screenshots.
