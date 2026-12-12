"""Validate the emulator idle windows and report process CPU and memory only."""
import argparse
import csv
import statistics
import sys
from pathlib import Path

STAGES = ("bellatrix_visible", "academy_bellatrix_absent", "bellatrix_activity_stopped")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("record", type=Path)
    args = parser.parse_args()
    data = {stage: {} for stage in STAGES}
    with args.record.open(newline="") as source:
        for row in csv.reader(source):
            if not row or row[0] != "idle":
                continue
            _, stage, *fields = row
            i, wall, cpu, pss_start, pss_end, dalvik, native, gc = map(int, fields)
            if stage not in data or i not in range(3) or i in data[stage]:
                parser.error(f"unexpected or duplicate idle window: {stage}/{i}")
            if not 9_900 <= wall <= 25_000 or min(cpu, pss_start, pss_end, dalvik, native) < 0 or gc < -1:
                parser.error(f"invalid idle timing or counters: {stage}/{i}")
            data[stage][i] = (100 * cpu / wall, pss_start, pss_end, dalvik, native, gc)
    for stage, windows in data.items():
        if len(windows) != 3:
            parser.error(f"missing idle observations for {stage}: {len(windows)}/3")
    writer = csv.writer(sys.stdout, lineterminator="\n")
    writer.writerow(("stage", "windows", "median_single_core_cpu_percent", "median_start_pss_kib",
                     "median_end_pss_kib", "median_end_dalvik_pss_kib", "median_end_native_pss_kib",
                     "gc_events_observed"))
    for stage, windows in data.items():
        cpu, start, end, dalvik, native, gc = zip(*windows.values())
        writer.writerow((stage, len(windows), f"{statistics.median(cpu):.3f}", statistics.median(start),
                         statistics.median(end), statistics.median(dalvik), statistics.median(native),
                         sum(gc) if min(gc) >= 0 else "unavailable"))


if __name__ == "__main__":
    main()
