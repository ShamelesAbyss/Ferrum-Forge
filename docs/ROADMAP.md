# Roadmap

## P0 — make the source build verifiable

- Run CI on the current commit and resolve every compile, test, lint, and dependency-resolution failure.
- Keep the checked-in Gradle Wrapper and its distribution checksum validated.
- Run and resolve Compose UI, persistence, and archive tests; review adaptive layouts and accessibility.
- The 101-lesson catalog and generator consistency check are present, and Android CI runs `python3 tools/generate_lesson_catalog.py --check` before the build; keep it required and verify builds on clean runners.

## P0 — genuine Rust execution feasibility

- Feasibility review found patched rustc-in-WASM projects, but no production-ready offline Cargo toolchain that links and runs learner projects; see `docs/COMPILATION.md` before selecting a prototype.
- Prototype must demonstrate novel Rust source becoming a linked artifact with a genuine pinned compiler and the chosen local execution runtime. A WASM runtime alone, Miri, syntax coloring, and mocked output do not satisfy this gate.
- Evaluate WAMR only as a candidate execution runtime once the exact compiler output format and linker path are established; connect stdin/stdout/stderr, exit status, host capability grants, termination, and resource caps.
- Decide honestly whether compilation occurs inside the app, in a separately installed environment, or in an explicit self-hosted service. No route may be silently substituted.
- Test on supported API levels and actual Android devices. Do not ship an execution screen until novel user-authored Rust is compiled by real rustc and executed by the documented backend.

## P1 — complete local application foundations

- Room now stores project metadata, favorites, and self-reported challenge completion; keep file contents in app-private storage and lesson progress in DataStore.
- Test bounded Storage Access Framework ZIP import/export, restore/recovery, archive edge cases, and behavior across process interruption.
- The editor now has tested lexical syntax hints, safe delimiter/indent behavior, case-insensitive in-file search, and a horizontally scrollable Rust shortcut row. Remaining work includes line numbers, fuller tab/indent navigation, and genuine compiler-backed diagnostics; do not present lexical colors as compiler diagnostics.
- The app now contains 20 distinct project briefs with requirements and completion checks, plus Room-backed self-reported completion marks; validate the UI on phone, tablet, and foldable layouts.
- The Forge editor now offers an explicit, inline Bellatrix hint for a selected excerpt, and its offline rule map covers six selected diagnostic codes. Remaining Bellatrix work includes broader progressive hints and accessible animation settings; these hints are not compiler analysis.

## P1 — security and release readiness

- Perform dependency/license and secret-scanning audits.
- Define and test the source-code sandbox, network default-deny behavior, quotas, cancellation, and storage retention.
- Produce actual screenshots from a running build and validate foldable/tablet layouts on appropriate infrastructure.
- Benchmark startup, APK size, toolchain storage, memory use, and compile performance; report only measured values.
- Create an owner-controlled production signing key through a secure process; retain owner access and never commit the key.
- Build, zip-align, sign, verify, and install the final release APK before creating a non-draft, non-prerelease stable tag.

## Stable release gate

Do not publish `v1.0.0` or a production APK until real Rust compilation/execution, automated tests, security/privacy review, actual screenshots, owner-controlled signing, signature verification, checksum generation, and exact artifact installation have all passed. The current repository does not satisfy this gate.
