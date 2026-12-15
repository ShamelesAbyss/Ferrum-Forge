"""Exercise real learner progress on a disposable emulator, through signed UI only."""
import re
import runpy
import sys
import xml.etree.ElementTree as ET

if sys.argv[1:] not in (["seed"], ["verify"]):
    raise SystemExit("usage: verify_ascendancy_progress.py seed|verify")
mode = sys.argv.pop()
ui = runpy.run_path("tools/verify_ignition_on_device.py")
adb = ui["adb"]


def scroll_to(label):
    for _ in range(14):
        adb("shell", "uiautomator", "dump", "/sdcard/ferrum-release-progress.xml")
        root = ET.fromstring(adb("exec-out", "cat", "/sdcard/ferrum-release-progress.xml"))
        for node in root.iter("node"):
            if node.get("package") == ui["PKG"] and " ".join(node.get("text", "").split()) == label:
                return
        dimensions = adb("shell", "wm", "size")
        w, h = map(int, re.findall(r"(\d+)x(\d+)", dimensions)[-1])
        adb("shell", "input", "swipe", str(w // 2), str(h * 3 // 4),
            str(w // 2), str(h // 4), "425")
    raise RuntimeError(f"Missing learner UI: {label}")


def select(label):
    scroll_to(label)
    ui["tap"](label)


if mode == "seed":
    scroll_to("0 of 107 lessons complete")
    select("Continue: Your first Rust program")
    select("It marks the entry point where execution begins when the binary runs.")
    select("Check answer")
    select("Complete lesson")
    scroll_to("Lesson complete")
    ui["launch"]()
    ui["tap"]("Academy")

scroll_to("1 of 107 lessons complete")
select("Your first Rust program")
scroll_to("Lesson complete")
print(f"Signed learner progress UI: {mode} passed")
