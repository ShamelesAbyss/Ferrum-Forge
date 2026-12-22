#!/usr/bin/env bash
set -euo pipefail

: "${GITHUB_REPOSITORY:?GitHub repository is required}"
: "${APK_NAME:?Signed APK name is required}"
: "${ANDROID_HOME:?Android SDK is required}"

baseline=Ferrum-Forge-v1.2.4-Field-Notes.apk
curl --proto '=https' --proto-redir '=https' -fsSL --retry 3 \
  "https://github.com/$GITHUB_REPOSITORY/releases/download/v1.2.4/$baseline" -o "$baseline"
printf '%s  %s\n' 795c658defb9757ef95a4bbff31a8ab02c450ca8a155458c035fb1f20be24fb2 "$baseline" | sha256sum --strict --check
signer() {
  "$ANDROID_HOME/build-tools/36.0.0/apksigner" verify --verbose --print-certs "$1" |
    sed -n 's/^Signer #1 certificate SHA-256 digest: //p'
}
baseline_signer="$(signer "$baseline")"
[[ "$baseline_signer" =~ ^[0-9a-f]{64}$ ]]
test "$baseline_signer" = "$(signer "signed/$APK_NAME")"

adb install "$baseline"
FERRUM_LESSON_COUNT=113 python3 tools/verify_ascendancy_progress.py seed
adb install -r "signed/$APK_NAME"
adb shell dumpsys package com.shamelessabyss.ferrumforge > installed-package.txt
grep -Eq '^[[:space:]]*versionName=1\.2\.5[[:space:]]*$' installed-package.txt
grep -Eq '^[[:space:]]*versionCode=9([[:space:]]|$)' installed-package.txt
FERRUM_LESSON_COUNT=113 python3 tools/verify_ascendancy_progress.py verify
