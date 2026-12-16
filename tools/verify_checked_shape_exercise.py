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
EXERCISE = ROOT / "exercises/checked-shape"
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
    if version.returncode or version.stdout.split()[1] != PINNED:
        raise SystemExit(f"Expected Cargo {PINNED}; got {version.stdout} {version.stderr}")
    compiler = ENV.get("RUSTC", "rustc")
    observed = subprocess.check_output([compiler, "--version"], cwd=ROOT, env=ENV,
                                       text=True, timeout=20)
    if observed.split()[1] != PINNED:
        raise SystemExit(f"Expected rustc {PINNED}; got {observed}")
    cases = ("scalar_and_unit_axes", "rectangle_and_volume", "rejects_zero_at_any_position",
             "never_wraps_an_overflowing_product", "zero_error_precedes_overflow")
    for label in ("starter", "reference"):
        with tempfile.TemporaryDirectory() as path:
            crate = Path(path) / "shape"
            shutil.copytree(EXERCISE / "starter", crate)
            shutil.copytree(EXERCISE / "tests", crate / "tests")
            if label == "reference":
                shutil.copyfile(EXERCISE / "reference/lib.rs", crate / "src/lib.rs")
            result = run("test", "--offline", "--test", "contract", cwd=crate)
            status = "FAILED" if label == "starter" else "ok"
            if ((result.returncode != 0) != (label == "starter") or
                    not all(f"test {name} ... {status}" in result.stdout for name in cases)):
                raise SystemExit(f"{label}: unexpected test result\n{result.stdout}\n{result.stderr}")
            if label == "starter" and "not yet implemented: Implement checked shape multiplication" not in result.stdout:
                raise SystemExit("Starter did not fail for the intended exercise stub")
            print(json.dumps({"fixture": label, "tests": len(cases), "result": status,
                              "edition": 2024, "rust": PINNED}))


if __name__ == "__main__":
    main()
