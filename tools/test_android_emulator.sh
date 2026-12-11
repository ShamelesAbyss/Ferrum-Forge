#!/usr/bin/env bash
set -euo pipefail
mkdir -p app/build/validation-logcat app/build/validation-screenshots
adb logcat -c
trap 'adb logcat -b all -d -v threadtime > app/build/validation-logcat/api36-x86_64-logcat.txt || true' EXIT
# Verify installation and essential offline navigation independently of the debug suite.
(cd ci-signed; sha256sum --strict --check SHA256SUMS.txt)
adb install ci-signed/Ferrum-Forge-v1.0.0-Ignition.apk
python3 tools/verify_ignition_on_device.py
adb exec-out screencap -p >app/build/validation-screenshots/academy-api36-signed.png
adb uninstall com.shamelessabyss.ferrumforge

adb reverse tcp:8787 tcp:8787
./gradlew --no-daemon --stacktrace connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.ferrumResizeEmulator=true \
  -Pandroid.testInstrumentationRunnerArguments.ferrumBackendUrl=http://localhost:8787 \
  -Pandroid.testInstrumentationRunnerArguments.ferrumBackendToken="${FERRUM_TEST_TOKEN:?Test-only compiler token required}"
mkdir -p app/build/validation-screenshots/instrumented
for name in academy-compact editor-compact terminal-compact bellatrix-compact projects-compact \
            workspace-expanded lesson-coding-expanded; do
  adb pull "/sdcard/Download/FerrumForgeCI/$name.png" "app/build/validation-screenshots/instrumented/$name.png"
  test -s "app/build/validation-screenshots/instrumented/$name.png"
done
