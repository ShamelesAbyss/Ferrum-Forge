#!/usr/bin/env bash
set -euo pipefail
umask 077
if [[ $# != 2 ]]; then echo "Usage: bash tools/sign_workshop_compass_125.sh UNSIGNED.apk OUTPUT_DIR" >&2; exit 2; fi
input=$1
out=$2
tool="${ANDROID_HOME:?Android SDK required}/build-tools/36.0.0"
[[ -f "$input" ]]
[[ ! -e "$out" ]]
if [[ ! ${FERRUM_SIGNING_CERT_SHA256:-} =~ ^[0-9a-f]{64}$ || -z ${FERRUM_APK_SIGNING:-} ]]; then
  echo "Owner-managed APK signing is not configured. See docs/SIGNING.md." >&2
  exit 1
fi
p="$(mktemp -d "${RUNNER_TEMP:-/tmp}/ferrum-sign.XXXXXXXX")"
trap 'rm -rf -- "$p"' EXIT
python3 - "$p" <<'PY'
import base64, binascii, json, os, pathlib, re, sys
try:
    v = json.loads(os.environ["FERRUM_APK_SIGNING"])
    k = base64.b64decode(v["pkcs12"], validate=True)
    if not 1000 <= len(k) <= 24576:
        raise ValueError
    if not re.fullmatch("[A-Za-z0-9_.-]{1,80}", v["alias"]):
        raise ValueError
    if not all(isinstance(v[n], str) and 6 <= len(v[n]) <= 256 and re.fullmatch(r"[ -~]+", v[n]) for n in ("store_password", "key_password")):
        raise ValueError
except (KeyError, TypeError, ValueError, binascii.Error):
    sys.exit("Invalid owner signing secret. No build was signed.")
p = pathlib.Path(sys.argv[1])
for name, value in (("key.p12", k), ("key-alias", v["alias"].encode()), ("store-pass", v["store_password"].encode()), ("key-pass", v["key_password"].encode())):
    (p / name).write_bytes(value + (b"" if name == "key.p12" else b"\n"))
PY
unset FERRUM_APK_SIGNING
"$tool/zipalign" -P 16 -f 4 "$input" "$p/aligned.apk"
mkdir -- "$out"
apk="$out/Ferrum-Forge-v1.2.5-Workshop-Compass.apk"
"$tool/apksigner" sign --alignment-preserved true --ks "$p/key.p12" --ks-type PKCS12 --ks-key-alias "$(cat "$p/key-alias")" \
  --ks-pass "file:$p/store-pass" --key-pass "file:$p/key-pass" --v4-signing-enabled false \
  --out "$apk" "$p/aligned.apk"
"$tool/apksigner" verify --verbose --print-certs "$apk" >"$p/signature.txt"
actual="$(sed -n 's/^Signer #1 certificate SHA-256 digest: //p' "$p/signature.txt")"
test "$actual" = "$FERRUM_SIGNING_CERT_SHA256"
grep -Fxq 'Number of signers: 1' "$p/signature.txt"
grep -Eq '^Verified using v[23] scheme.*: true$' "$p/signature.txt"
"$tool/zipalign" -c -P 16 4 "$apk"
"$tool/aapt" dump badging "$apk" >"$p/manifest.txt"
grep -Eq "^package: name='com.shamelessabyss.ferrumforge' versionCode='9' versionName='1\.2\.5'" "$p/manifest.txt"
grep -Fxq "sdkVersion:'26'" "$p/manifest.txt"
grep -Fxq "targetSdkVersion:'36'" "$p/manifest.txt"
if grep -q '^application-debuggable' "$p/manifest.txt"; then echo "Release artifact is debuggable" >&2; exit 1; fi
python3 tools/verify_release_layout.py "$apk"
echo "Verified pinned release signer: $actual"
(
    cd "$out"
    sha256sum Ferrum-Forge-v1.2.5-Workshop-Compass.apk > SHA256SUMS.txt
)
