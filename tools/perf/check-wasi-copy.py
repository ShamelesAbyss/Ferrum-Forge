"""Flag a possible WASI copy regression in the pinned API 36 emulator experiment."""
import argparse
import csv
from decimal import Decimal, InvalidOperation
from pathlib import Path

# Two main ~2 MiB module groups: same locked Rust toolchain and fixtures.
# Three after-run medians are below 2 ms; both pre-fix medians were above 11 ms.
MIN_SAMPLES = {2_088_213: 30, 2_105_491: 30}
COPY_MEDIAN_LIMIT_NS = Decimal(8_000_000)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("device", type=Path)
    parser.add_argument("stages", type=Path)
    parser.add_argument("--strict", action="store_true",
                        help="fail on the budget; use only on a comparable repeat run")
    args = parser.parse_args()
    device = dict(line.split("=", 1) for line in args.device.read_text().splitlines() if "=" in line)
    expected = {"environment": "emulator", "ro.product.cpu.abi": "x86_64",
                "ro.build.version.sdk": "36"}
    if any(device.get(key) != value for key, value in expected.items()):
        parser.error("expected an x86-64 API 36 emulator; do not apply this budget to other environments")
    medians = {}
    with args.stages.open(newline="") as source:
        try:
            for row in csv.DictReader(source):
                if row["stage"] != "copy":
                    continue
                size = int(row["module_bytes"])
                if size not in MIN_SAMPLES:
                    continue
                median = Decimal(row["median_ns"])
                if (size in medians or int(row["samples"]) < MIN_SAMPLES[size]
                        or not median.is_finite() or median < 0):
                    parser.error(f"duplicate or invalid copy measurements for {size} bytes")
                medians[size] = median
        except (ValueError, TypeError, KeyError, InvalidOperation) as error:
            parser.error(f"invalid WASI stage summary: {error}")
    if medians.keys() != MIN_SAMPLES.keys():
        parser.error("missing pinned WASI workload; verify fixtures before updating the budget")
    over_budget = False
    for size, median in sorted(medians.items()):
        milliseconds = median / 1_000_000
        if median > COPY_MEDIAN_LIMIT_NS:
            over_budget = True
            print(f"::warning::WASI copy median is {milliseconds:.3f} ms for {size} bytes (8 ms budget). "
                  "Confirm on a comparable emulator repeat before treating this as a regression.")
        else:
            print(f"WASI copy median: {milliseconds:.3f} ms for {size} bytes (under budget)")
    return int(args.strict and over_budget)


if __name__ == "__main__":
    raise SystemExit(main())
