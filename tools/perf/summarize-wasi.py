"""Validate and summarize debug WAMR stage observations by module size."""
import argparse
import csv
import math
import statistics
import sys
from collections import defaultdict
from pathlib import Path

STAGES = ("copy", "preflight", "setup", "load", "instantiate", "execute", "cleanup", "total")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("capture", type=Path)
    args = parser.parse_args()
    samples = defaultdict(list)
    with args.capture.open(newline="") as source:
        for line in csv.reader(source):
            if not line or line[0] != "wasi_stages":
                continue
            values = list(map(int, line[1:]))
            if len(values) != len(STAGES) + 1 or values[0] <= 0 or min(values[1:]) < 0:
                parser.error("invalid WASI stage observation")
            size, *stages = values
            if abs(sum(stages[:-1]) - stages[-1]) > len(STAGES):
                parser.error("WASI stage durations do not sum to total")
            samples[size].append(stages)

    if sum(len(group) for group in samples.values()) < 60:
        parser.error("too few completed WASI observations for the two CI workloads")
    writer = csv.writer(sys.stdout, lineterminator="\n")
    writer.writerow(("module_bytes", "stage", "samples", "median_ns", "p95_ns"))
    for size, group in sorted(samples.items()):
        for stage, durations in zip(STAGES, zip(*group)):
            ordered = sorted(durations)
            n = len(ordered)
            p95 = ordered[math.ceil(n * 0.95) - 1] if n >= 10 else ""
            writer.writerow((size, stage, n, statistics.median(ordered), p95))


if __name__ == "__main__":
    main()
