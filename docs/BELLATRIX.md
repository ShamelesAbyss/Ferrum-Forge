# Bellatrix

Bellatrix is Ferrum Forge’s black-cat companion. The app bundles the original raster at `app/src/main/res/drawable-nodpi/bellatrix_mascot.png`; see [third-party notices](../THIRD_PARTY_NOTICES.md) for the status of artwork provenance.

The current companion interface is a small deterministic rules engine. It includes curated explanations for introductory ownership/move, borrowing, mutability, functions, `Option`, `Result`, and six selected diagnostic codes: E0382, E0381, E0502, E0308, E0277, and E0599. The added type-mismatch, trait-bound, and missing-method hints are based on the [official E0308](https://doc.rust-lang.org/error_codes/E0308.html), [E0277](https://doc.rust-lang.org/error_codes/E0277.html), and [E0599](https://doc.rust-lang.org/error_codes/E0599.html) explanations. In the Forge editor, the user may explicitly request an inline hint for a selected nonblank excerpt of up to 2,000 characters. The excerpt is evaluated by the same local rules; it is not sent off-device and is never edited. Unknown patterns receive a scope disclosure rather than a fabricated answer. The rules do not parse complete Rust syntax or inspect an active compiler, and their hints are not compiler diagnostics.

No source is sent to an AI service. Future generative integrations must be optional, separately labeled, configured by the user, and disabled by default. Proposed code changes should be presented as a diff and require explicit approval before writing.

## Dedication

**In Loving Memory of Ashlan Haley Rapponotti**<br>
**June 21, 2003 – November 13, 2026**

*“May the things we create carry a little of the light left behind by those we love.”*

The Bellatrix companion page displays this dedication in the app. Bellatrix is included in her memory; the dedication should remain dignified and non-promotional.

### Guided diagnosis: E0382

Paste a real E0382 diagnostic (or enter the code) on the Bellatrix tab to
unlock a staged walkthrough. Forge also offers **Open Bellatrix walkthrough**
next to a structured E0382 diagnostic; opening it shares no source code. Trace the transfer first, then read a conceptual
explanation, predict how a related program behaves, and reveal its alternative
only on request. The examples are authored and local; Bellatrix does not check
or modify your program. See the [Rust error index for E0382](https://doc.rust-lang.org/error_codes/E0382.html)
and the [Rust Book on references and borrowing](https://doc.rust-lang.org/book/ch04-02-references-and-borrowing.html).
