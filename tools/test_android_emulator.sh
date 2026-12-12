#!/usr/bin/env bash
set -euo pipefail
mkdir -p app/build/validation-logcat app/build/validation-screenshots
log_dir=app/build/validation-logcat
timeout 15s adb logcat -c
log_pid=
wasi_profile_changed=false
wasi_profile_previous=
cleanup() {
  local result=$?
  trap - EXIT
  if [[ -n "$log_pid" ]]; then
    kill "$log_pid" 2>/dev/null || true
    wait "$log_pid" 2>/dev/null || true
  fi
  if [[ "$wasi_profile_changed" == true ]]; then
    timeout 10s adb shell "setprop log.tag.FerrumWasiPerf '$wasi_profile_previous'" || true
  fi
  timeout 20s adb logcat -b all -d -v threadtime > "$log_dir/api36-x86_64-logcat.txt" || true
  if (( result != 0 )); then
    timeout 10s adb shell dumpsys activity processes > "$log_dir/instrumentation-state.txt" || true
    timeout 10s adb shell dumpsys window > "$log_dir/window-state.txt" || true
  fi
  exit "$result"
}
trap cleanup EXIT
# Show the last test started even if Gradle never returns its completed report.
adb logcat -v threadtime TestRunner:I FerrumRotation:I AndroidRuntime:E ActivityManager:W '*:S' &
log_pid=$!
# Verify installation and essential offline navigation independently of the debug suite.
(cd ci-signed; sha256sum --strict --check SHA256SUMS.txt)
adb install ci-signed/ferrum-ci-only.apk
if python3 tools/verify_ignition_on_device.py; then
  :
else
  smoke_status=$?
  timeout 10s adb shell dumpsys window > "$log_dir/signed-smoke-first-window.txt" || true
  # Retry the exact smoke check only for a focused, proven emulator OS blocker.
  if [[ "$(timeout 10s adb shell getprop ro.kernel.qemu | tr -d '\r')" != 1 ]]; then
    exit "$smoke_status"
  fi
  first_window="$log_dir/signed-smoke-first-window.txt"
  if grep -Eq 'mCurrentFocus=.*Application Not Responding: com\.android\.launcher3[}]' "$first_window"; then
    echo "::warning::Launcher3 ANR obscured the signed smoke test. Restarting the emulator launcher once."
    timeout 10s adb shell am force-stop com.android.launcher3
    timeout 20s adb shell am start -W -a android.intent.action.MAIN -c android.intent.category.HOME \
      > "$log_dir/launcher-recovery.txt"
    grep -q 'Status: ok' "$log_dir/launcher-recovery.txt"
  elif grep -Eq 'mCurrentFocus=.*Application Not Responding: com\.android\.systemui[}]' "$first_window" &&
       grep -Eq 'mFocusedApp=.*com\.shamelessabyss\.ferrumforge/\.MainActivity' "$first_window"; then
    echo "::warning::System UI ANR obscured Ferrum. Rebooting this CI emulator once without clearing data."
    # A reboot also clears logcat. Keep the actual first-failure log.
    timeout 15s adb logcat -b all -d -v threadtime > "$log_dir/signed-smoke-first-logcat.txt" || true
    old_boot="$(timeout 10s adb shell cat /proc/sys/kernel/random/boot_id | tr -d '\r')"
    [[ "$old_boot" =~ ^[a-f0-9-]{36}$ ]]
    timeout 20s adb reboot
    boot_ready=false
    for ((attempt = 0; attempt < 30; attempt++)); do
      new_boot="$(timeout 4s adb shell cat /proc/sys/kernel/random/boot_id 2>/dev/null | tr -d '\r' || true)"
      if [[ "$new_boot" =~ ^[a-f0-9-]{36}$ && "$new_boot" != "$old_boot" &&
            "$(timeout 4s adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)" == 1 ]]; then
        boot_ready=true
        break
      fi
      sleep 2
    done
    [[ "$boot_ready" == true ]]
    timeout 10s adb shell input keyevent 82
  else
    exit "$smoke_status"
  fi
  python3 tools/verify_ignition_on_device.py
fi
adb exec-out screencap -p >app/build/validation-screenshots/academy-api36-signed.png
if [[ "${FERRUM_CAPTURE_BASELINE:-false}" == true ]]; then
  bash tools/perf/capture-android.sh emulator ci-signed/ferrum-ci-only.apk app/build/validation-logcat/quicksilver-baseline
fi
if [[ "${FERRUM_QUICKSILVER_CHECKPOINT:-false}" == true ]]; then
  test "$(git rev-parse HEAD)" = "$(cat quicksilver-signed/SOURCE-COMMIT.txt)"
  (cd quicksilver-signed; sha256sum --strict --check SHA256SUMS.txt)
  adb install quicksilver-signed/ferrum-quicksilver-test.apk
  adb shell pm path com.shamelessabyss.ferrumforge | grep -q '^package:'
  adb shell pm path com.shamelessabyss.ferrumforge.quicksilver | grep -q '^package:'
  python3 tools/verify_ignition_on_device.py --quicksilver
  adb uninstall com.shamelessabyss.ferrumforge.quicksilver
fi
adb uninstall com.shamelessabyss.ferrumforge

adb reverse tcp:8787 tcp:8787
if [[ "${FERRUM_CAPTURE_BASELINE:-false}" == true ]]; then
  wasi_profile_previous="$(timeout 10s adb shell getprop log.tag.FerrumWasiPerf | tr -d '\r')"
  [[ "$wasi_profile_previous" =~ ^[A-Za-z0-9_]*$ ]]
  wasi_profile_changed=true
  timeout 10s adb shell setprop log.tag.FerrumWasiPerf INFO
fi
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
  timeout 15s adb logcat -d -v raw -s FerrumWasiPerf:I '*:S' > "$log_dir/quicksilver-baseline/wasi-stages-raw.txt"
  python3 tools/perf/summarize-wasi.py "$log_dir/quicksilver-baseline/wasi-stages-raw.txt" > "$log_dir/quicksilver-baseline/wasi-stages.csv"
  python3 tools/perf/summarize-android.py "$log_dir/quicksilver-baseline" --require-probes > "$log_dir/quicksilver-baseline/summary.csv"
  python3 tools/perf/summarize-idle.py "$log_dir/quicksilver-baseline/instrumentation-metrics.txt" > "$log_dir/quicksilver-baseline/idle-summary.csv"
  python3 tools/perf/check-wasi-copy.py "$log_dir/quicksilver-baseline/device.txt" \
    "$log_dir/quicksilver-baseline/wasi-stages.csv" | tee "$log_dir/quicksilver-baseline/wasi-copy-budget.txt"
fi
mkdir -p app/build/validation-screenshots/instrumented
for name in academy-compact editor-compact terminal-compact bellatrix-compact projects-compact \
            workspace-expanded lesson-coding-expanded; do
  adb pull "/sdcard/Download/FerrumForgeCI/$name.png" "app/build/validation-screenshots/instrumented/$name.png"
  test -s "app/build/validation-screenshots/instrumented/$name.png"
done
