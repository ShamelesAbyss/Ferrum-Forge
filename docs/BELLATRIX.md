# Bellatrix

Bellatrix is Ferrum Forge's black-cat companion mark, drawn as an original source-controlled Android vector in `app/src/main/res/drawable/bellatrix_mascot.xml`. Its obsidian silhouette, violet eyes, and molten-orange accents are part of the repository's MIT-licensed original source. The earlier raster mascot with undocumented provenance has been removed from the distributable tree.

The current companion interface is a small deterministic rules engine. It includes curated explanations for introductory ownership/move, borrowing, mutability, functions, `Option`, `Result`, and six selected diagnostic codes: E0382, E0381, E0502, E0308, E0277, and E0599. The added type-mismatch, trait-bound, and missing-method hints are based on the [official E0308](https://doc.rust-lang.org/error_codes/E0308.html), [E0277](https://doc.rust-lang.org/error_codes/E0277.html), and [E0599](https://doc.rust-lang.org/error_codes/E0599.html) explanations. In the Forge editor, the user may explicitly request an inline hint for a selected nonblank excerpt of up to 2,000 characters. The excerpt is evaluated by the same local rules; it is not sent off-device and is never edited. Unknown patterns receive a scope disclosure rather than a fabricated answer. The rules do not parse complete Rust syntax or inspect an active compiler, and their hints are not compiler diagnostics.

No source is sent to an AI service. Future generative integrations must be optional, separately labeled, configured by the user, and disabled by default. Proposed code changes should be presented as a diff and require explicit approval before writing.

## Dedication

**In Loving Memory of Ashlan Haley Rapponotti**<br>
**June 21, 2003 – November 13, 2026**

*“May the things we create carry a little of the light left behind by those we love.”*

The Bellatrix companion page displays this dedication in the app. Bellatrix is included in her memory; the dedication should remain dignified and non-promotional.
