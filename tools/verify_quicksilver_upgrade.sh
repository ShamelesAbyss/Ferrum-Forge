#!/usr/bin/env bash
set -euo pipefail

: "${GITHUB_REPOSITORY:?GitHub repository is required}"
: "${APK_NAME:?Signed APK name is required}"

curl --proto '=https' --proto-redir '=https' -fsSL --retry 3 \
  "https://github.com/$GITHUB_REPOSITORY/releases/download/v1.0.0/Ferrum-Forge-v1.0.0-Ignition.apk" -o ignition.apk
printf '%s\n' 'a7df59467dcbbc9942c689415e2cc38889b6c0d7ed6f30787a0beeca728b23a9  ignition.apk' | sha256sum --strict --check
adb install ignition.apk
python3 tools/verify_ignition_on_device.py
adb install -r "signed/$APK_NAME"
adb shell dumpsys package com.shamelessabyss.ferrumforge > installed-package.txt
grep -Eq '^[[:space:]]*versionName=1\.1\.0$' installed-package.txt
python3 tools/verify_ignition_on_device.py
