#!/usr/bin/env bash
set -euo pipefail
mkdir -p app/build/validation-logcat app/build/validation-screenshots
adb logcat -c
trap 'adb logcat -b all -d -v threadtime > app/build/validation-logcat/api36-x86_64-logcat.txt || true' EXIT
adb reverse tcp:8787 tcp:8787
./gradlew --no-daemon --stacktrace connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.ferrumResizeEmulator=true \
  -Pandroid.testInstrumentationRunnerArguments.ferrumBackendUrl=http://localhost:8787 \
  -Pandroid.testInstrumentationRunnerArguments.ferrumBackendToken="${FERRUM_TEST_TOKEN:?Test-only compiler token required}"
mkdir -p app/build/validation-screenshots/instrumented
adb pull /sdcard/Android/data/com.shamelessabyss.ferrumforge/files/validation-screenshots/. app/build/validation-screenshots/instrumented/
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am force-stop com.shamelessabyss.ferrumforge
adb shell am start -W -n com.shamelessabyss.ferrumforge/.MainActivity
adb exec-out screencap -p >app/build/validation-screenshots/academy-api36-pixel7.png
adb uninstall com.shamelessabyss.ferrumforge
(cd ci-signed; sha256sum --strict --check SHA256SUMS.txt)
adb install ci-signed/Ferrum-Forge-v1.0.0-Ignition.apk
python3 tools/verify_ignition_on_device.py
