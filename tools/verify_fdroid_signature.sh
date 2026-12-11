#!/usr/bin/env bash
# Independently rebuild signed bytes from a source-built APK; no private key is used.
set -euo pipefail
umask 077
if [[ $# != 2 && $# != 3 ]]; then
    echo "Usage: $0 REBUILT-UNSIGNED.apk UPSTREAM-SIGNED.apk [EXPECTED-CERT-SHA256]" >&2
    exit 2
fi
unsigned=$1
signed=$2
pin=${3:-}
tool="${ANDROID_HOME:?Android SDK required}/build-tools/36.0.0"
p="$(mktemp -d "${RUNNER_TEMP:-/tmp}/ferrum-apk-compare.XXXXXXXX")"
trap 'rm -rf -- "$p"' EXIT

"$tool/apksigner" verify --verbose --print-certs "$signed" >"$p/upstream-cert.txt"
grep -Fxq 'Number of signers: 1' "$p/upstream-cert.txt"
grep -Eq '^Verified using v[23] scheme.*: true$' "$p/upstream-cert.txt"
actual="$(sed -n 's/^Signer #1 certificate SHA-256 digest: //p' "$p/upstream-cert.txt")"
[[ "$actual" =~ ^[0-9a-f]{64}$ ]]
if [[ -n "$pin" && "$actual" != "$pin" ]]; then
    echo 'The upstream APK does not use the required certificate.' >&2
    exit 1
fi
"$tool/zipalign" -c -P 16 4 "$unsigned"
"$tool/zipalign" -c -P 16 4 "$signed"
apksigcopier copy --v1-only auto "$signed" "$unsigned" "$p/rebuilt.apk"
"$tool/apksigner" verify --verbose "$p/rebuilt.apk"
cmp "$signed" "$p/rebuilt.apk"
echo "Exact signed APK reproduced; signer SHA-256: $actual"
sha256sum "$signed"
