#!/usr/bin/env python3
"""Verify reviewed repository-owned exercise fixtures; never execute learner files here."""
from pathlib import Path
import json
import os
import re
import shutil
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[1]
EXERCISE = ROOT / "exercises/memory-budget"
PINNED = re.search(r'^channel\s*=\s*"([^"]+)"',
                   (ROOT / "rust-toolchain.toml").read_text(encoding="utf-8"), re.M)[1]
CARGO = os.environ.get("FERRUM_CARGO_PATH", "cargo")
ENV = {k: os.environ[k] for k in ("PATH", "HOME", "CARGO_HOME", "RUSTUP_HOME",
                                  "FERRUM_RUSTC_PATH", "SYSTEMROOT") if k in os.environ}
if os.getenv("FERRUM_RUSTC_PATH"):
    ENV["RUSTC"] = os.environ["FERRUM_RUSTC_PATH"]
ENV.update(RUSTUP_TOOLCHAIN=PINNED, CARGO_NET_OFFLINE="true")


def run(*args, cwd):
    return subprocess.run([CARGO, *args], cwd=cwd, env=ENV, timeout=45,
                          capture_output=True, text=True, encoding="utf-8")


def main():
    version = run("--version", cwd=ROOT)
    if version.returncode or version.stdout.split()[1:2] != [PINNED]:
        raise SystemExit(f"Expected Cargo {PINNED}; got {version.stdout} {version.stderr}")
    compiler = ENV.get("RUSTC", "rustc")
    observed = subprocess.check_output([compiler, "--version"], cwd=ROOT, env=ENV,
                                       text=True, timeout=20)
    if observed.split()[1:2] != [PINNED]:
        raise SystemExit(f"Expected rustc {PINNED}; got {observed}")
    cases = ("empty_preserves_budget", "totals_and_remainder", "exact_fit_and_zero_budget",
             "first_refusal_in_order", "would_be_sum_overflow_is_a_refusal")
    for label in ("starter", "reference"):
        with tempfile.TemporaryDirectory() as path:
            crate = Path(path) / "memory-budget"
            shutil.copytree(EXERCISE / "starter", crate)
            shutil.copytree(EXERCISE / "tests", crate / "tests")
            if label == "reference":
                shutil.copyfile(EXERCISE / "reference/lib.rs", crate / "src/lib.rs")
            result = run("test", "--offline", "--test", "contract", cwd=crate)
            status = "FAILED" if label == "starter" else "ok"
            expected_exit = 101 if label == "starter" else 0
            expected_rows = {f"test {name} ... {status}" for name in cases}
            actual_rows = {line for line in result.stdout.splitlines() if line.startswith("test ") and " ... " in line}
            if result.returncode != expected_exit or actual_rows != expected_rows:
                raise SystemExit(f"{label}: unexpected test result\n{result.stdout}\n{result.stderr}")
            if label == "starter" and result.stdout.count("not yet implemented: Implement the budget contract") != len(cases):
                raise SystemExit("Starter did not fail for the intended exercise stub")
            print(json.dumps({"fixture": label, "tests": len(cases), "result": status,
                              "edition": 2024, "rust": PINNED}))


if __name__ == "__main__":
    main()
