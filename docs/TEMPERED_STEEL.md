# Operation Tempered Steel

Development branch based on the reproducible 1.0.1 catalog candidate
(`247843ffb976d4b141094baa4c063b1d95889f4c`). Not a release. Keep the
candidate branch, signing identity, Ignition, original art, and memorial unchanged.

## First development slice

- Academy adds six practice lessons: fallible iterators, map entries, slice
  patterns, checked arithmetic, validated newtypes, and borrowing parser
  fields. Search matches topic words; the progress card resumes the first
  unfinished lesson. A lesson counts after the learner checks the correct
  answer and marks it complete. This is quiz progress, not proof of compiled code.
- The Review filter shows lessons whose latest checked answer was incorrect.
  A checked correct answer clears that lesson from Review without resetting
  completion. Only lesson IDs are saved on-device; picking an option without
  checking it does not change the queue.
- Projects can create editable copies of a dependency-free stockroom Cargo
  workshop. The templates ship as readable source; creating a copy does
  not compile or execute anything. Existing copies are not replaced. Export
  the workspace to use Cargo on a Rust host.
- On larger displays Academy limits line lengths; on compact displays it
  keeps the existing navigation and responsive Forge shell. Physical hinge
  and keyboard behavior still need hands-on Pixel Fold validation.
- Forge handles raw identifiers, lifetimes, literals, comments, and Rust
  numbers more accurately. Tab/Shift+Tab indent and outdent; Esc lets a
  keyboard user leave the editor. Ctrl+Space or the completion button opens a
  limited keyword/library-name list, not semantic autocomplete. Suggestions
  are explicit edits in each file's undo history.
- Switching between recent project tabs retains cursor/selection and undo/redo
  independently. Session history is only in memory, with a count and size cap.
  Reopen uses the saved file text as the source of truth and discards any
  cached history if that file has changed. Undo history does not survive
  an app restart.
- Bellatrix can explain actual compiler diagnostics next to the original
  details in a scrollable results pane, or give a contextual hint for selected Rust. On the Bellatrix page
  the existing mascot briefly moves and the answer is announced to assistive
  technology. It is still a curated local coach and never sends source.

Run `python3 tools/generate_lesson_catalog.py --check` and
`python3 tools/verify_tempered_curriculum.py` with the pinned Rust toolchain.
The second command compiles and runs all six new examples, and runs the
multi-file starter's test and CLI. Neither downloads Cargo dependencies.

## Offline compilation feasibility

The current Android app **executes** the generated WASI locally. It does not
**compile** arbitrary source without its existing optional, explicitly
authorized compiler server. A bundled sample run is not proof of compilation.

A source-built, Android-hosted ARM64 `rustc` with a matching WASI sysroot and
LLD is the candidate to investigate. The upstream
[Rust Android target support](https://doc.rust-lang.org/rustc/platform-support/android.html)
covers Android as a target, not as a distributed rustup host.
[Termux's Rust port](https://github.com/termux/termux-packages/tree/master/packages/rust)
is a useful precedent, not a drop-in trusted worker. Keep Termux's
external-app permission and remote services out of the default flow.

Gate the prototype before integrating it:

1. Demonstrate stock Android installation and startup at API 36, ARM64,
   and 16 KiB pages using PackageManager-managed executable code.
   Do not execute files copied into writable storage or bypass
   [Android restrictions](https://developer.android.com/privacy-and-security/security-best-practices).
2. Prove separation from app-private state using an
   [isolated service](https://developer.android.com/guide/topics/manifest/service-element)
   or a separately installed least-privilege compiler. A named process using
   the main app UID is not isolation. Compiler macros such as
   `include_str!`, `include_bytes!`, and `env!` can read during compilation,
   before any WASI execution boundary takes effect.
3. In airplane mode, compile previously unseen source into WASI and run it in
   WAMR with a known expected result. Verify real diagnostics, cancellation,
   resource limits, and negative tests for private-data and network access.
4. Verify default GrapheneOS protections remain on, prove reproducibility
   separately for every distributed ABI, and audit toolchain size, provenance,
   license notices, and F-Droid compatibility before shipping any binaries.

No offline toolchain or dependency is included in this branch.
