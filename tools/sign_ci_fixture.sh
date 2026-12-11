#!/usr/bin/env bash
# CI qualification only; neither the fixture certificate nor APK is for distribution.
set -euo pipefail
umask 077
p="$(mktemp -d "${RUNNER_TEMP:-/tmp}/ferrum-qualify.XXXXXXXX")"
trap 'rm -rf -- "$p"' EXIT
export FERRUM_TEST_KEY_PASSWORD
FERRUM_TEST_KEY_PASSWORD="$(openssl rand -hex 24)"
key=( -storetype PKCS12 -keystore "$p/fixture.p12" -alias ci-only -storepass:env FERRUM_TEST_KEY_PASSWORD )
keytool -genkeypair -keyalg RSA -keysize 2048 -validity 2 -dname CN=Ferrum-CI-Only "${key[@]}"
export FERRUM_SIGNING_CERT_SHA256
FERRUM_SIGNING_CERT_SHA256="$(keytool -exportcert "${key[@]}" | sha256sum | cut -d ' ' -f 1)"
export FERRUM_APK_SIGNING
FERRUM_APK_SIGNING="$(python3 - "$p/fixture.p12" <<'PY'
import base64,json,os,pathlib,sys
pw = os.environ["FERRUM_TEST_KEY_PASSWORD"]
print(json.dumps({"pkcs12":base64.b64encode(pathlib.Path(sys.argv[1]).read_bytes()).decode(),
                  "alias":"ci-only", "store_password":pw, "key_password":pw}))
PY
)"
unset FERRUM_TEST_KEY_PASSWORD
bash tools/sign_ignition.sh app/build/outputs/apk/release/app-release-unsigned.apk ci-signed
