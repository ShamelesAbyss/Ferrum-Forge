# Bellatrix

Bellatrix is Ferrum Forge's original black-cat companion with luminous violet eyes and a silver crescent collar charm. The artwork is stored in `assets/bellatrix-mascot.png`; the Android app uses a density-independent copy in its resources.

The current companion interface is a small deterministic rules engine. It includes curated explanations for introductory ownership/move, borrowing, mutability, functions, `Option`, `Result`, and selected diagnostic codes such as E0382, E0381, and E0502. Unknown prompts receive a scope disclosure rather than a fabricated answer. The rules do not parse complete Rust syntax, inspect an active compiler, generate code, or modify the user's project.

No source is sent to an AI service. Future generative integrations must be optional, separately labeled, configured by the user, and disabled by default. Proposed code changes should be presented as a diff and require explicit approval before writing.

## Dedication

**In Loving Memory of Ashlan Haley Rapponotti**<br>
**June 21, 2003 – November 13, 2026**

*“May the things we create carry a little of the light left behind by those we love.”*

The Bellatrix companion page displays this dedication in the app. Bellatrix is included in her memory; the dedication should remain dignified and non-promotional.
