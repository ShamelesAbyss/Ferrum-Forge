# Ferrum Forge practice projects

These exercises deliberately leave the Android shell alone: copy a starter to a computer with Rust and Cargo installed, then run its real offline checks. A starter building is not the same as its tests passing. The tests intentionally fail until you implement the contract.

| Exercise | What you build | What it teaches |
| --- | --- | --- |
| [Checked Shape](checked-shape/) | A checked tensor-dimension product | Slices, `Result`, overflow |
| [Memory Budget](memory-budget/) | A checked estimate of tensor storage | Composing operations, ranges, checked arithmetic |
| [Rail Dispatch](rail-dispatch/) | A deterministic six-platform station board | Borrowed commands, owned state, validation before mutation |
| [Tide Alert](tide-alert/) | A streaming monitor with understandable data errors | `BufRead`, typed failures, callbacks, and hysteresis |
| [Forge Queue](forge-queue/) | A deterministic build planner that reports blocked targets | Topological ordering, borrowed graphs, and reverse edges |

Start with Rail Dispatch if moves and borrows still feel abstract. Use Tide Alert to transfer the same idea, a failed operation must not modify trusted state, to a stream and a two-state alarm. The five checks in each project are examples of its contract, not an automatic grade or a proof for unseen inputs.
