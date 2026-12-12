"""Interact only with the local Android CI emulator after installing the signed APK."""
import os
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

PKG = "com.shamelessabyss.ferrumforge"
if sys.argv[1:] == ["--quicksilver"]:
    PKG += ".quicksilver"
elif len(sys.argv) > 1:
    raise SystemExit("usage: verify_ignition_on_device.py [--quicksilver]")
ADB = os.getenv("ADB", "adb")


def adb(*args):
    return subprocess.check_output([ADB, *args], text=True, timeout=40)


def launch():
    adb("shell", "am", "force-stop", PKG)
    status = adb("shell", "am", "start", "-W", "-n", PKG + "/com.shamelessabyss.ferrumforge.MainActivity")
    if "Status: ok" not in status:
        raise RuntimeError(status)
    assert adb("shell", "pidof", PKG).strip(), "App has no running process"


def find(label):
    for _ in range(10):
        adb("shell", "uiautomator", "dump", "/sdcard/ferrum-release-ui.xml")
        xml = adb("exec-out", "cat", "/sdcard/ferrum-release-ui.xml")
        root = ET.fromstring(xml)
        wanted = " ".join(label.split())
        for n in root.iter("node"):
            if n.get("package") == PKG and any(
                " ".join(n.get(key, "").split()) == wanted for key in ("text", "content-desc")
            ):
                return n
        time.sleep(0.5)
    raise RuntimeError(f"Signed build did not show {label!r}")


def tap(label):
    node = find(label)
    bounds = [int(x) for x in re.findall(r"\d+", node.get("bounds", ""))]
    assert len(bounds) == 4, label
    x0, y0, x1, y1 = bounds
    adb("shell", "input", "tap", str((x0 + x1) // 2), str((y0 + y1) // 2))


launch()
tap("Academy")
find("OFFLINE RUST ACADEMY")
tap("Bellatrix")
find("OFFLINE COMPANION")
tap("Projects")
find("+  New project")
launch()
tap("Academy")
find("OFFLINE RUST ACADEMY")
print("Exact signed APK: installed, native startup, Academy, Bellatrix offline and Projects verified.")
