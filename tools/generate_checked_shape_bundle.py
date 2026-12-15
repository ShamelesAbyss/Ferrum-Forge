#!/usr/bin/env python3
"""Generate or verify the offline Checked Shape starter asset."""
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


def bundle():
    out = BytesIO()
    with zipfile.ZipFile(out, "w", compression=zipfile.ZIP_STORED) as zf:
        files = {path: (SOURCE / source).read_bytes() for path, source in FILES.items()}
        files["README.md"] = README.encode("utf-8")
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
    data = bundle()
    if options.check:
        if not ASSET.is_file() or ASSET.read_bytes() != data:
            raise SystemExit("Checked Shape starter does not match its reviewed Cargo fixtures.")
    else:
        ASSET.parent.mkdir(parents=True, exist_ok=True)
        ASSET.write_bytes(data)
    print("Checked Shape starter: four exact files, no solution included")


if __name__ == "__main__":
    main()
