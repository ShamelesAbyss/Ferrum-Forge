#!/usr/bin/env python3
"""Compile and run the new complete lesson examples and test the Cargo starter."""
import json
import os
from pathlib import Path
import shutil
import subprocess
import tempfile

root = Path(__file__).resolve().parents[1]
expected = {
    "iterator-errors": "invalid record\n",
    "entry-api": "2\n",
    "slice-patterns": "",
    "checked-arithmetic": "",
    "validated-newtypes": "",
    "borrowed-parsers": "",
}
lessons = {lesson["id"]: lesson for lesson in json.loads((root / "docs/curriculum/lessons.json").read_text(encoding="utf-8"))}
with tempfile.TemporaryDirectory() as temporary:
    work = Path(temporary)
    for lesson_id, output in expected.items():
        source = work / "example.rs"
        binary = work / "example"
        source.write_text(lessons[lesson_id]["example"], encoding="utf-8")
        subprocess.run([os.getenv("FERRUM_RUSTC_PATH", "rustc"), "--edition=2024", "-Dwarnings", str(source), "-o", str(binary)], check=True, timeout=30)
        actual = subprocess.check_output([str(binary)], text=True, timeout=5)
        if actual != output:
            raise ValueError(f"{lesson_id}: expected {output!r}, got {actual!r}")
        print(f"PASS: {lesson_id}", flush=True)
    starter = work / "stockroom"
    shutil.copytree(root / "app/src/main/assets/academy/starters/stockroom", starter)
    cargo = os.getenv("FERRUM_CARGO_PATH", "cargo")
    subprocess.run([cargo, "test", "--offline"], cwd=starter, check=True, timeout=30)
    actual = subprocess.check_output([cargo, "run", "--offline", "--quiet"], cwd=starter, text=True, timeout=30)
    if actual != "Remaining: 2\n":
        raise ValueError(f"Unexpected stockroom output: {actual!r}")
    print("PASS: stockroom starter", flush=True)
