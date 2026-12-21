#!/usr/bin/env python3
"""Compile starters, check intentional failures, then verify reference contracts and CLI behavior."""

from pathlib import Path
from shutil import copytree, which
import os
import subprocess
from tempfile import TemporaryDirectory

ROOT = Path(__file__).resolve().parents[1]
FIXTURES = {
    "rail-dispatch": ("implement dispatch", None,
                      'Board: [("B20", 2)]', "Err(Occupied)", None),
    "tide-alert": ("checkpoint 1", "0,115\n1,120\nwrong,20\n2,112\n3,100\n",
                   "4 accepted, 1 rejected, peak=Some(120), alert_open=false",
                   "cleared at minute 3", "line 3: Minute"),
    "forge-queue": ("implement the build planner", None,
                    "Build order: assets -> types -> core -> render -> test",
                    "types -> core", None),
}


def run(cargo, crate, *args, input_text=None):
    return subprocess.run(
        [cargo, *args, "--offline"], cwd=crate, input=input_text, encoding="utf-8",
        capture_output=True, timeout=120,
        env={**os.environ, "CARGO_TARGET_DIR": str(crate / "target"),
             "CARGO_TERM_COLOR": "never"},
    )


def require(condition, context, result):
    if not condition:
        raise SystemExit(f"{context}\n{result.stdout}\n{result.stderr}")


def main():
    cargo = which("cargo")
    if cargo is None:
        raise SystemExit("Install Rust/Cargo before running the offline workshop checks.")
    with TemporaryDirectory(prefix="ferrum-workshops-") as work:
        for name, (marker, input_text, summary, event, diagnostic) in FIXTURES.items():
            source = ROOT / "exercises" / name
            crate = Path(work) / name
            copytree(source / "starter", crate)
            copytree(source / "tests", crate / "tests")
            build = run(cargo, crate, "check", "--all-targets")
            require(build.returncode == 0, f"{name}: starter did not compile", build)
            starter = run(cargo, crate, "test")
            require(starter.returncode != 0 and marker in starter.stdout + starter.stderr,
                    f"{name}: wrong starter result", starter)
            (crate / "src/lib.rs").write_bytes((source / "reference/lib.rs").read_bytes())
            reference = run(cargo, crate, "test")
            require(reference.returncode == 0 and "5 passed" in reference.stdout,
                    f"{name}: reference contract failure", reference)
            cli = run(cargo, crate, "run", "--quiet", input_text=input_text)
            require(cli.returncode == 0 and summary in cli.stdout and event in cli.stdout
                    and (diagnostic is None or diagnostic in cli.stderr),
                    f"{name}: reference CLI behavior changed", cli)
            print(f"{name}: starter builds and fails intentionally; 5 reference checks and CLI passed")


if __name__ == "__main__":
    main()
