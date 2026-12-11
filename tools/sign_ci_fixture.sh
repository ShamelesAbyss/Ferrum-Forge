#!/usr/bin/env bash
# Temporary CI-only certificate. This script does not read the production signing secret.
set -euo pipefail
umask 077
p="$(mktemp -d "${RUNNER_TEMP:-/tmp}/ferrum-qualify.XXXXXXXX")"
trap 'rm -rf -- "$p"' EXIT
export FERRUM_TEST_KEY_PASSWORD
FERRUM_TEST_KEY_PASSWORD="$(openssl rand -hex 24)"
key=( -storetype PKCS12 -keystore "$p/fixture.p12" -alias ci-only -storepass:env FERRUM_TEST_KEY_PASSWORD )
keytool -genkeypair -keyalg RSA -keysize 2048 -validity 2 -dname CN=Ferrum-CI-Only "${key[@]}"
cert="$(keytool -exportcert "${key[@]}" | sha256sum | cut -d ' ' -f 1)"
tool="${ANDROID_HOME:?Android SDK required}/build-tools/36.0.0"
input=app/build/outputs/apk/release/app-release-unsigned.apk
mkdir ci-signed
apk=ci-signed/ferrum-ci-only.apk
"$tool/zipalign" -c -P 16 4 "$input"
"$tool/apksigner" sign --alignment-preserved true --ks "$p/fixture.p12" --ks-type PKCS12 \
    --ks-key-alias ci-only --ks-pass env:FERRUM_TEST_KEY_PASSWORD --v1-signing-enabled false \
    --v2-signing-enabled true --v3-signing-enabled true --v4-signing-enabled false --out "$apk" "$input"
unset FERRUM_TEST_KEY_PASSWORD
"$tool/apksigner" verify --verbose --print-certs "$apk" >"$p/signature.txt"
grep -Fxq "Signer #1 certificate SHA-256 digest: $cert" "$p/signature.txt"
grep -Fxq 'Number of signers: 1' "$p/signature.txt"
grep -Eq '^Verified using v[23] scheme.*: true$' "$p/signature.txt"
"$tool/zipalign" -c -P 16 4 "$apk"
"$tool/aapt" dump badging "$apk" >"$p/manifest.txt"
grep -Eq "^package: name='com.shamelessabyss.ferrumforge' versionCode='[0-9]+' versionName='[0-9]+\.[0-9]+\.[0-9]+'( |$)" "$p/manifest.txt"
grep -Fxq "sdkVersion:'26'" "$p/manifest.txt"
grep -Fxq "targetSdkVersion:'36'" "$p/manifest.txt"
if grep -q '^application-debuggable' "$p/manifest.txt"; then echo 'Fixture is debuggable' >&2; exit 1; fi
python3 tools/verify_release_layout.py "$apk"
(cd ci-signed; sha256sum ferrum-ci-only.apk > SHA256SUMS.txt)
