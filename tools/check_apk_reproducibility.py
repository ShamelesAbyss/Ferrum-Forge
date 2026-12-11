#!/usr/bin/env python3
"""Fail closed if two independently built unsigned APKs differ."""
import hashlib
import pathlib
import sys
import zipfile

if len(sys.argv) != 3:
    raise SystemExit("Usage: check_apk_reproducibility.py FIRST_UNSIGNED.apk SECOND_UNSIGNED.apk")

files = [pathlib.Path(arg) for arg in sys.argv[1:]]
payloads = [path.read_bytes() for path in files]
for path, data in zip(files, payloads):
    print(f"{hashlib.sha256(data).hexdigest()}  {path}")
if payloads[0] == payloads[1]:
    print("Unsigned APKs are byte-identical on this toolchain.")
    raise SystemExit(0)

with zipfile.ZipFile(files[0]) as first, zipfile.ZipFile(files[1]) as second:
    names = (set(first.namelist()), set(second.namelist()))
    delta = sorted(names[0] ^ names[1])
    for name in delta:
        print(f"Entry not present in both builds: {name}")
    changed = [name for name in sorted(names[0] & names[1]) if first.read(name) != second.read(name)]
    for name in changed:
        print(f"Entry content differs: {name}")
    if not delta and not changed:
        print("Entry payloads match; ZIP container representation differs.")
raise SystemExit("APK reproducibility check failed.")
