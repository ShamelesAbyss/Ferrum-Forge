#!/usr/bin/env python3
"""Generate or verify the offline Cargo practice starter assets."""
import argparse
from io import BytesIO
from pathlib import Path
import zipfile

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "exercises/checked-shape"
ASSET = ROOT / "app/src/main/assets/academy/practice/checked-shape.zip"

FILES = {
    "Cargo.toml": "starter/Cargo.toml",
    "src/lib.rs": "starter/src/lib.rs",
    "tests/contract.rs": "tests/contract.rs",
}
README = """# Checked Shape

Implement elements in src/lib.rs with the existing signature. See tests/contract.rs.
An empty shape is one scalar. A zero axis takes precedence over overflow.
With no zero axes, return Overflow if the product cannot fit in u64.

Extract the ZIP into a new directory and run cargo test --offline there.
The five tests should fail until the implementation is written. The solution is not included.
"""


BUDGET_README = """# Memory Budget

Implement check_budget in src/lib.rs without changing its signature.
If all buffers fit, return used and remaining bytes. Empty plans and zero-byte
buffers are allowed. An exact fit succeeds. Otherwise return the first rejected
request's zero-based index, requested bytes, and bytes available just before it.
Would-be u64 overflow is still a refusal, not a panic or wrap.

Extract the ZIP into a new directory. With Rust 1.85+ and Cargo already installed,
run cargo test --offline there. The five tests should fail until implementation.
Do not edit the tests to make them pass. The solution is not included.
"""


def bundle(source=SOURCE, readme=README):
    out = BytesIO()
    with zipfile.ZipFile(out, "w", compression=zipfile.ZIP_STORED) as zf:
        files = {path: (source / fixture).read_bytes() for path, fixture in FILES.items()}
        files["README.md"] = readme.encode("utf-8")
        for path in sorted(files):
            item = zipfile.ZipInfo(path)
            item.create_system = 3
            item.external_attr = 0o100644 << 16
            zf.writestr(item, files[path])
    return out.getvalue()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true")
    options = parser.parse_args()
    for title, asset, data in (
        ("Checked Shape", ASSET, bundle()),
        ("Memory Budget", ASSET.with_name("memory-budget.zip"),
         bundle(SOURCE.with_name("memory-budget"), BUDGET_README)),
    ):
        if options.check:
            if not asset.is_file() or asset.read_bytes() != data:
                raise SystemExit(f"{title} starter does not match its reviewed Cargo fixtures.")
        else:
            asset.parent.mkdir(parents=True, exist_ok=True)
            asset.write_bytes(data)
        print(f"{title} starter: four exact files, no solution included")


if __name__ == "__main__":
    main()
