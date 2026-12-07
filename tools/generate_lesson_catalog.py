#!/usr/bin/env python3
"""Validate docs/curriculum/lessons.json and generate the bundled Kotlin catalog."""

from __future__ import annotations

import argparse
import json
import re
import sys
from pathlib import Path
from typing import Any

ROOT = Path(__file__).resolve().parents[1]
INPUT_PATH = ROOT / "docs" / "curriculum" / "lessons.json"
OUTPUT_PATH = (
    ROOT
    / "app"
    / "src"
    / "main"
    / "java"
    / "com"
    / "shamelessabyss"
    / "ferrumforge"
    / "data"
    / "LessonCatalog.kt"
)

TEXT_MINIMUMS = {
    "concept": 20,
    "explanation": 40,
    "example": 10,
    "expectedBehavior": 20,
    "exercise": 25,
    "hint": 10,
    "quizQuestion": 10,
}


def validate(lessons: Any) -> list[dict[str, Any]]:
    if not isinstance(lessons, list) or len(lessons) < 100:
        raise ValueError("The catalog must be a JSON array containing at least 100 lessons.")

    ids: set[str] = set()
    titles: set[str] = set()
    required = set(TEXT_MINIMUMS) | {
        "id",
        "chapter",
        "title",
        "durationMinutes",
        "quizOptions",
        "correctOption",
    }

    for index, lesson in enumerate(lessons, start=1):
        if not isinstance(lesson, dict):
            raise ValueError(f"Lesson {index} must be a JSON object.")
        missing = required - lesson.keys()
        if missing:
            raise ValueError(f"Lesson {index} is missing fields: {sorted(missing)}")

        lesson_id = lesson["id"]
        title = lesson["title"]
        if not isinstance(lesson_id, str) or not re.fullmatch(r"[a-z0-9]+(?:-[a-z0-9]+)*", lesson_id):
            raise ValueError(f"Lesson {index} has an invalid slug ID: {lesson_id!r}")
        if lesson_id in ids:
            raise ValueError(f"Duplicate lesson ID: {lesson_id}")
        ids.add(lesson_id)

        if not isinstance(title, str) or not title.strip():
            raise ValueError(f"Lesson {lesson_id} has an empty title.")
        if title in titles:
            raise ValueError(f"Duplicate lesson title: {title}")
        titles.add(title)

        if not isinstance(lesson["chapter"], str) or not lesson["chapter"].strip():
            raise ValueError(f"Lesson {lesson_id} has an empty chapter.")
        for field, minimum in TEXT_MINIMUMS.items():
            value = lesson[field]
            if not isinstance(value, str) or len(value.strip()) < minimum:
                raise ValueError(f"Lesson {lesson_id} has insufficient {field} content.")

        duration = lesson["durationMinutes"]
        if type(duration) is not int or not 1 <= duration <= 60:
            raise ValueError(f"Lesson {lesson_id} has an invalid duration: {duration!r}")

        options = lesson["quizOptions"]
        if (
            not isinstance(options, list)
            or len(options) != 3
            or any(not isinstance(option, str) or not option.strip() for option in options)
            or len(set(options)) != 3
        ):
            raise ValueError(f"Lesson {lesson_id} must have three distinct, non-empty quiz options.")
        correct = lesson["correctOption"]
        if type(correct) is not int or not 0 <= correct < len(options):
            raise ValueError(f"Lesson {lesson_id} has an invalid quiz answer index: {correct!r}")

    return lessons


def kotlin_string(value: str) -> str:
    # Kotlin regular strings share JSON's quote, slash, and control-character escapes.
    # Dollar signs need an additional escape to prevent accidental interpolation.
    return json.dumps(value, ensure_ascii=False).replace("$", r"\$")


def render(lessons: list[dict[str, Any]]) -> str:
    lines = [
        "package com.shamelessabyss.ferrumforge.data",
        "",
        "/**",
        " * Bundled curriculum generated from docs/curriculum/lessons.json.",
        " * Regenerate with: python3 tools/generate_lesson_catalog.py",
        " * Lesson examples are instructional text; this catalog does not compile or execute Rust.",
        " */",
        "object LessonCatalog {",
        "    val lessons: List<RustLesson> = listOf(",
    ]

    fields = (
        "id",
        "chapter",
        "title",
        "durationMinutes",
        "concept",
        "explanation",
        "example",
        "expectedBehavior",
        "exercise",
        "hint",
        "quizQuestion",
    )
    for lesson_index, lesson in enumerate(lessons):
        lines.append("        RustLesson(")
        for field in fields:
            value = lesson[field]
            literal = str(value) if field == "durationMinutes" else kotlin_string(value)
            lines.append(f"            {field} = {literal},")
        options = ", ".join(kotlin_string(option) for option in lesson["quizOptions"])
        lines.append(f"            quizOptions = listOf({options}),")
        lines.append(f"            correctOption = {lesson['correctOption']}")
        lines.append("        )" + ("," if lesson_index < len(lessons) - 1 else ""))
    lines.extend(("    )", "}", ""))
    return "\n".join(lines)


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--check",
        action="store_true",
        help="fail if the checked-in Kotlin catalog differs from the generated output",
    )
    args = parser.parse_args()

    try:
        lessons = validate(json.loads(INPUT_PATH.read_text(encoding="utf-8")))
        generated = render(lessons)
        if args.check:
            if not OUTPUT_PATH.is_file() or OUTPUT_PATH.read_text(encoding="utf-8") != generated:
                print("LessonCatalog.kt is stale; run python3 tools/generate_lesson_catalog.py.", file=sys.stderr)
                return 1
            print(f"Catalog is current: {len(lessons)} validated lessons.")
            return 0
        OUTPUT_PATH.write_text(generated, encoding="utf-8")
        print(f"Generated {OUTPUT_PATH.relative_to(ROOT)} with {len(lessons)} validated lessons.")
        return 0
    except (OSError, json.JSONDecodeError, ValueError) as error:
        print(f"Catalog generation failed: {error}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
