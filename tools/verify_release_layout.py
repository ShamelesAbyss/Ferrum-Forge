"""Validate the two native ABIs and Android's 16 KiB ELF alignment."""
from pathlib import Path
import struct
import sys
from zipfile import ZipFile

apk = Path(sys.argv[1])
needed = {
    "arm64-v8a": 183,
    "x86_64": 62,
}
with ZipFile(apk) as z:
    libs = [p for p in z.namelist() if p.startswith("lib/") and p.endswith(".so")]
    modes = {p.split("/")[1] for p in libs}
    assert modes == set(needed), f"Unexpected native ABIs: {modes}"
    for abi in needed:
        assert f"lib/{abi}/libferrum_wasi.so" in libs, f"Missing WASI runtime for {abi}"
    for path in libs:
        abi = path.split("/")[1]
        data = z.read(path)
        assert data[:6] == b"\x7fELF\x02\x01", f"{path}: not 64-bit little-endian ELF"
        assert struct.unpack_from("<H", data, 18)[0] == needed[abi], f"{path}: wrong machine"
        table = struct.unpack_from("<Q", data, 32)[0]
        stride, count = struct.unpack_from("<HH", data, 54)
        assert stride >= 56 and table + stride * count <= len(data), f"{path}: invalid ELF table"
        loads = 0
        for index in range(count):
            kind, _, offset, vaddr, _, _, _, align = struct.unpack_from("<IIQQQQQQ", data, table + stride * index)
            if kind == 1:
                loads += 1
                assert align >= 16384 and (offset - vaddr) % 16384 == 0, f"{path}: LOAD must align to 16 KiB"
        assert loads, f"{path}: missing LOAD segments"
        print(f"{path}: x64 ELF and all LOAD segments compatible with 16 KiB pages".replace("x64 ELF", f"{abi} ELF"))
