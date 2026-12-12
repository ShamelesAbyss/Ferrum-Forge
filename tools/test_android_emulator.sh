#!/usr/bin/env bash
set -euo pipefail
mkdir -p app/build/validation-logcat app/build/validation-screenshots
log_dir=app/build/validation-logcat
timeout 15s adb logcat -c
log_pid=
cleanup() {
  local result=$?
  trap - EXIT
  if [[ -n "$log_pid" ]]; then
    kill "$log_pid" 2>/dev/null || true
    wait "$log_pid" 2>/dev/null || true
  fi
  timeout 20s adb logcat -b all -d -v threadtime > "$log_dir/api36-x86_64-logcat.txt" || true
  if (( result != 0 )); then
    timeout 10s adb shell dumpsys activity instrumentation > "$log_dir/instrumentation-state.txt" || true
    timeout 10s adb shell dumpsys window > "$log_dir/window-state.txt" || true
  fi
  exit "$result"
}
trap cleanup EXIT
# Show the last test started even if Gradle never returns its completed report.
adb logcat -v threadtime TestRunner:I AndroidRuntime:E ActivityManager:W '*:S' &
log_pid=$!
# Verify installation and essential offline navigation independently of the debug suite.
(cd ci-signed; sha256sum --strict --check SHA256SUMS.txt)
adb install ci-signed/ferrum-ci-only.apk
python3 tools/verify_ignition_on_device.py
adb exec-out screencap -p >app/build/validation-screenshots/academy-api36-signed.png
if [[ "${FERRUM_CAPTURE_BASELINE:-false}" == true ]]; then
  bash tools/perf/capture-android.sh emulator ci-signed/ferrum-ci-only.apk app/build/validation-logcat/quicksilver-baseline
fi
adb uninstall com.shamelessabyss.ferrumforge

adb reverse tcp:8787 tcp:8787
result=0
timeout --kill-after=15s 20m ./gradlew --no-daemon --stacktrace --console=plain connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.ferrumResizeEmulator=true \
  -Pandroid.testInstrumentationRunnerArguments.ferrumPerfProbe="${FERRUM_CAPTURE_BASELINE:-false}" \
  -Pandroid.testInstrumentationRunnerArguments.ferrumBackendUrl=http://localhost:8787 \
  -Pandroid.testInstrumentationRunnerArguments.ferrumBackendToken="${FERRUM_TEST_TOKEN:?Test-only compiler token required}" || result=$?
if (( result != 0 )); then
  if (( result == 124 || result == 137 )); then
    echo "::error::Android instrumentation exceeded its 20-minute budget; inspect emulator diagnostics."
  fi
  exit "$result"
fi
if [[ "${FERRUM_CAPTURE_BASELINE:-false}" == true ]]; then
  timeout 15s adb logcat -d -v raw -s FerrumPerf:I '*:S' > "$log_dir/quicksilver-baseline/instrumentation-metrics.txt"
  python3 tools/perf/summarize-android.py "$log_dir/quicksilver-baseline" --require-probes > "$log_dir/quicksilver-baseline/summary.csv"
fi
mkdir -p app/build/validation-screenshots/instrumented
for name in academy-compact editor-compact terminal-compact bellatrix-compact projects-compact \
            workspace-expanded lesson-coding-expanded; do
  adb pull "/sdcard/Download/FerrumForgeCI/$name.png" "app/build/validation-screenshots/instrumented/$name.png"
  test -s "app/build/validation-screenshots/instrumented/$name.png"
done
