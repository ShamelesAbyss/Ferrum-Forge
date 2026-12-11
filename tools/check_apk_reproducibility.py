#!/usr/bin/env python3
"""Fail closed if two independently built unsigned APKs differ."""
import hashlib
import json
import pathlib
import sys
import zipfile

if len(sys.argv) == 3 and sys.argv[1] == "--manifest":
    apk = pathlib.Path(sys.argv[2])
    with zipfile.ZipFile(apk) as archive:
        entries = {entry.filename: {
            "sha256": hashlib.sha256(archive.read(entry)).hexdigest(),
            "zip_offset": entry.header_offset,
            "compressed_size": entry.compress_size,
            "extra": entry.extra.hex(),
            "date_time": entry.date_time,
            "external_mode": entry.external_attr,
        } for entry in archive.infolist()}
    print(json.dumps({"apk": hashlib.sha256(apk.read_bytes()).hexdigest(), "entries": entries}, sort_keys=True))
    raise SystemExit(0)

if len(sys.argv) == 4 and sys.argv[1] == "--compare-manifests":
    left, right = [json.loads(pathlib.Path(arg).read_bytes()) for arg in sys.argv[2:]]
    print(f"Runner A: {left['apk']}\nRunner B: {right['apk']}")
    if left["apk"] == right["apk"]:
        print("Unsigned APKs match across independent runners.")
        raise SystemExit(0)
    for name in sorted(left["entries"].keys() | right["entries"].keys()):
        a = left["entries"].get(name)
        b = right["entries"].get(name)
        if a != b:
            reason = "payload" if a is None or b is None or a["sha256"] != b["sha256"] else "container layout"
            print(f"{reason} differs: {name}")
    raise SystemExit("APK digest differs across independent runners.")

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
