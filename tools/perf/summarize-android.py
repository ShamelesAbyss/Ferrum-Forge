"""Summarize a Quicksilver capture directory without guessing missing launch states."""
import argparse
import csv
import math
import re
import statistics
import sys
from pathlib import Path


def rows(capture):
    launches = {}
    unclassified = 0
    for file in sorted(capture.glob("*.txt")):
        if not re.fullmatch(r"(cold|warm|hot)-[0-9]+\.txt", file.name):
            continue
        report = file.read_text()
        state = re.search(r"^LaunchState:\s+(COLD|WARM|HOT)\s*$", report, re.M)
        elapsed = re.search(r"^TotalTime:\s+(\d+)\s*$", report, re.M)
        expected = file.name.split("-", 1)[0]
        same_process = re.search(r"^SameProcess: yes\s*$", report, re.M)
        if not (state and elapsed and state[1].lower() == expected and (expected != "warm" or same_process)):
            unclassified += 1
            continue
        launches.setdefault(expected, []).append(int(elapsed[1]))
    for state, samples in sorted(launches.items()):
        yield statistic(f"start_{state}", "ms", samples)
    if unclassified:
        yield "start_unclassified", "", unclassified, "", ""

    metrics = capture / "instrumentation-metrics.txt"
    if not metrics.is_file():
        return
    groups = {}
    with metrics.open(newline="") as source:
        for row in csv.reader(source):
            if not row or row[0] != "sample":
                continue
            _, operation, index, workload, elapsed = row
            index, workload, elapsed = map(int, (index, workload, elapsed))
            group = groups.setdefault(operation, {})
            if index in group or min(index, workload, elapsed) < 0:
                raise ValueError(f"Duplicate or invalid sample: {row}")
            group[index] = elapsed
    for operation, group in sorted(groups.items()):
        if set(group) != set(range(len(group))):
            raise ValueError(f"Missing {operation} samples")
        yield statistic(operation, "ns", group.values())


def statistic(name, unit, values):
    ordered = sorted(values)
    n = len(ordered)
    # A tiny group is diagnostic rather than a meaningful tail estimate.
    p95 = ordered[math.ceil(n * 0.95) - 1] if n >= 10 else ""
    return name, unit, n, statistics.median(ordered), p95


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("capture", type=Path)
    parser.add_argument("--require-probes", action="store_true")
    args = parser.parse_args()
    capture = args.capture
    if not (capture / "device.txt").is_file():
        parser.error("capture directory is missing device metadata")
    summary = list(rows(capture))
    if args.require_probes:
        counts = {row[0]: row[2] for row in summary}
        expected = {
            "forge_input_to_semantics": 16,
            "forge_tab_to_asserted_source": 12,
            "forge_project_open_to_semantics": 1,
            "wasi_execute_smoke": 30,
            "wasi_execute_nonzero": 30,
        }
        for operation, count in expected.items():
            if counts.get(operation) != count:
                parser.error(f"expected {count} samples for {operation}; got {counts.get(operation, 0)}")
        if not counts.get("forge_frame_total"):
            parser.error("missing Forge Window frame observations")
    writer = csv.writer(sys.stdout, lineterminator="\n")
    writer.writerow(("operation", "unit", "samples", "median", "p95"))
    writer.writerows(summary)


if __name__ == "__main__":
    main()
