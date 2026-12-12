#!/usr/bin/env bash
# Called from each independently checked-out tree by Android reproducibility CI.
set -euo pipefail
log="$(mktemp)"
trap 'rm -f "$log"' EXIT
command=(./gradlew --no-daemon --no-build-cache --max-workers 2)
status=0
"${command[@]}" :app:assembleRelease 2>&1 | tee "$log" || status=$?
if (( status == 0 )); then
  exit 0
fi
# Require both the Maven Central dependency GET and the explicit HTTP 429.
# Never retry an ordinary test/build failure or skip lint, alignment or comparison.
if ! grep -Eq "Could not GET 'https://repo\.maven\.apache\.org/maven2/" "$log" ||
   ! grep -Fq 'Received status code 429 from server: Too Many Requests' "$log"; then
  exit "$status"
fi
echo "::warning::Maven Central rate-limited dependency resolution. Waiting 30s and rebuilding this tree once."
sleep 30
"${command[@]}" :app:clean :app:assembleRelease
