# Curriculum and Project Challenges

## Current lesson catalog

The canonical source is [`curriculum/lessons.json`](curriculum/lessons.json). `tools/generate_lesson_catalog.py` validates its structure and generates the checked-in Kotlin runtime catalog. Its `--check` mode verifies that the generated source is current; Android CI runs that check before build tasks.

The catalog contains 101 authored lessons in ten ordered stages:

1. Stage I — The First Spark
2. Stage II — Shaping the Metal
3. Stage III — The Borrower’s Trial
4. Stage IV — Modeling the World
5. Stage V — Collections and Flow
6. Stage VI — Reliable Programs
7. Stage VII — Reusable Abstractions
8. Stage VIII — Shared Tools
9. Stage IX — Async and I/O
10. Stage X — Finish and Craft

Each lesson includes a concept, explanation, Rust example, expected behavior, exercise, hint, and three-choice knowledge check. Completion is stored locally. Structural tests check the minimum count, ten stages, unique slugs and titles, required fields, quiz option distinctness, and answer indexes.

Examples and expected behavior are instructional content and are not executed automatically. Learners may open an example in Forge and use the optional self-hosted compile/run feature, which sends one dependency-free source file only after per-run confirmation. The ownership illustration is not a runtime memory inspector.

## Project challenges

`ProjectChallengeCatalog.kt` contains 20 distinct guided briefs. Each has a difficulty, time estimate, project brief, at least three build requirements, explicit completion checks, and Rust concepts to practice. The Projects screen displays these as expandable cards.

These are learning specifications, not prebuilt Cargo projects or claims that each brief has been tested by the compiler. Learners can mark a challenge complete; that self-reported progress is persisted locally in Room and is not verified by code execution. No challenge is automatically applied to or allowed to overwrite a learner’s code.
