#!/usr/bin/env bash
# On a dedicated validation device: briefly force-stop Ferrum Forge and reset frame counters.
set -euo pipefail
if [[ $# != 3 || ( "$1" != emulator && "$1" != physical ) ]]; then
  echo "Usage: ANDROID_SERIAL=... bash $0 {emulator|physical} EXACT_INSTALLED_APK NEW_OUTPUT_DIR" >&2
  exit 2
fi
kind="$1"
apk="$2"
out="$3"
test -s "$apk"
mkdir "$out"
package=com.shamelessabyss.ferrumforge
component="$package/.MainActivity"
run() { timeout 30s adb "$@"; }
qemu="$(run shell getprop ro.kernel.qemu | tr -d '\r')"
if [[ "$kind" == emulator && "$qemu" != 1 ]] || [[ "$kind" == physical && "$qemu" == 1 ]]; then
  echo "The requested environment label does not match the device." >&2
  exit 1
fi
installed="$(run shell pm path "$package" | tr -d '\r')"
# The workflow installs a standalone APK. Reject splits and prove this is the exact artifact.
[[ "$installed" == package:* && "$installed" != *$'\n'* ]]
run pull "${installed#package:}" "$out/installed.apk" >/dev/null
cmp "$apk" "$out/installed.apk"
wc -c <"$out/installed.apk" >"$out/apk-and-installed-base-bytes.txt"
sha256sum "$out/installed.apk" | cut -d' ' -f1 >"$out/apk-sha256.txt"
rm "$out/installed.apk"
{
  printf 'environment=%s\n' "$kind"
  for key in ro.build.fingerprint ro.product.model ro.product.cpu.abi ro.build.version.sdk; do
    printf '%s=%s\n' "$key" "$(run shell getprop "$key" | tr -d '\r')"
  done
} >"$out/device.txt"
run shell dumpsys gfxinfo "$package" reset >/dev/null
for i in $(seq 1 12); do
  run shell am force-stop "$package"
  run shell am start -W -n "$component" >"$out/cold-$i.txt"
  grep -q 'Status: ok' "$out/cold-$i.txt"
  run shell input keyevent KEYCODE_HOME
  run shell am start -W -n "$component" >"$out/hot-$i.txt"
  grep -q 'Status: ok' "$out/hot-$i.txt"
done
sleep 10
run shell dumpsys meminfo "$package" >"$out/academy-foreground-meminfo.txt"
run shell dumpsys gfxinfo "$package" framestats >"$out/startup-framestats.txt"
run shell input keyevent KEYCODE_HOME
sleep 10
run shell dumpsys meminfo "$package" >"$out/background-meminfo.txt"
run shell dumpsys cpuinfo >"$out/background-cpuinfo-system-snapshot.txt"
