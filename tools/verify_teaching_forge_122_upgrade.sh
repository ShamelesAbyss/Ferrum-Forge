#!/usr/bin/env bash
set -euo pipefail

: "${GITHUB_REPOSITORY:?GitHub repository is required}"
: "${APK_NAME:?Signed APK name is required}"
: "${ANDROID_HOME:?Android SDK is required}"

baseline=Ferrum-Forge-v1.2.1-Ascendancy.apk
curl --proto '=https' --proto-redir '=https' -fsSL --retry 3 \
  "https://github.com/$GITHUB_REPOSITORY/releases/download/v1.2.1/$baseline" -o "$baseline"
printf '%s  %s\n' 02961e357b8b04949134e2b1a10486107a53e619a2399c3e96132bcad14bbccb "$baseline" | sha256sum --strict --check
signer() {
  "$ANDROID_HOME/build-tools/36.0.0/apksigner" verify --verbose --print-certs "$1" |
    sed -n 's/^Signer #1 certificate SHA-256 digest: //p'
}
baseline_signer="$(signer "$baseline")"
[[ "$baseline_signer" =~ ^[0-9a-f]{64}$ ]]
test "$baseline_signer" = "$(signer "signed/$APK_NAME")"

adb install "$baseline"
FERRUM_LESSON_COUNT=107 python3 tools/verify_ascendancy_progress.py seed
adb install -r "signed/$APK_NAME"
adb shell dumpsys package com.shamelessabyss.ferrumforge > installed-package.txt
grep -Eq '^[[:space:]]*versionName=1\.2\.2[[:space:]]*$' installed-package.txt
grep -Eq '^[[:space:]]*versionCode=6([[:space:]]|$)' installed-package.txt
FERRUM_LESSON_COUNT=113 python3 tools/verify_ascendancy_progress.py verify
