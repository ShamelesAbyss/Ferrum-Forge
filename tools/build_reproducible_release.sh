#!/usr/bin/env bash
# Called from each independently checked-out tree by Android reproducibility CI.
set -euo pipefail
temp="$(mktemp -d)"
trap 'rm -rf "$temp"' EXIT
log="$temp/first.log"
command=(./gradlew --no-daemon --no-build-cache --max-workers 2)
case "${1:-}" in
  '') tasks=(:app:assembleRelease) ;;
  lintRelease) tasks=(:app:lintRelease :app:assembleRelease) ;;
  *) echo "Expected lintRelease or no arguments." >&2; exit 2 ;;
esac
[[ "$#" -le 1 ]]
status=0
"${command[@]}" "${tasks[@]}" 2>&1 | tee "$log" || status=$?
if (( status == 0 )); then
  exit 0
fi
# Only the proven Maven Central throttle on these exact lint paths can enter
# recovery. Do not turn an unrelated compiler or lint error into a retry.
if ! grep -Eq "Could not GET 'https://repo\.maven\.apache\.org/maven2/(org/apache/groovy/groovy/4\.0\.29/groovy-4\.0\.29|org/apache/groovy/groovy-bom/4\.0\.29/groovy-bom-4\.0\.29|org/jetbrains/kotlin/kotlin-reflect/2\.2\.10/kotlin-reflect-2\.2\.10)\.pom'" "$log" ||
   ! grep -Fq 'Received status code 429 from server: Too Many Requests' "$log"; then
  exit "$status"
fi
echo "::warning::Maven Central rate-limited locked lint dependencies. Rebuilding once with SHA-256-verified copies."
maven_cache="$temp/repository"
while read -r digest group module version file; do
  group_path="${group//.//}/$module/$version"
  asset_dir="$maven_cache/$group_path"
  gradle_store="${GRADLE_USER_HOME:-$HOME/.gradle}/caches/modules-2/files-2.1/$group/$module/$version"
  mkdir -p "$asset_dir"
  target="$asset_dir/$file"
  # Cache contents, directory names and remote responses are not trusted.
  for cached in "$gradle_store"/*/"$file"; do
    [[ -f "$cached" ]] || continue
    if printf '%s  %s\n' "$digest" "$cached" | sha256sum --check --strict --status; then
      cp -- "$cached" "$target"
      echo "Reusing pinned $file from the Gradle artifact store."
      break
    fi
  done
  if [[ ! -f "$target" ]]; then
    # Fetch only these pinned files; default Maven repositories are unchanged.
    # https://docs.cloud.google.com/docs/buildpacks/java#configure_the_maven_central_mirror
    curl --proto '=https' --fail --silent --show-error --retry 2 --retry-delay 10 --retry-max-time 50 --max-time 20 \
      "https://maven-central.storage-download.googleapis.com/maven2/$group_path/$file" -o "$target"
  fi
  printf '%s  %s\n' "$digest" "$target" | sha256sum --check --strict
done <<'CHECKSUMS'
0b8acbf9063b27e6cc7cda1654311d42cba3b4cf034e7ae1487e1ad962f92eb8  org.apache.groovy  groovy  4.0.29  groovy-4.0.29.pom
e7af04464263212199236dd8f136a2ef56662654ff9125fe3573f1968b147738  org.apache.groovy  groovy  4.0.29  groovy-4.0.29.module
16b1259f5404bc43bf066556e043769b1f7570b2ca23fdaf169f12499677e936  org.apache.groovy  groovy  4.0.29  groovy-4.0.29.jar
c24277dec93f146bcda25f5ae4391d6527e384e2132efa32184c1e852b42bca9  org.apache.groovy  groovy-bom  4.0.29  groovy-bom-4.0.29.pom
2392853c20ff3b7474791d66f831909f25396cb397cf63bf15e1998a5c0b82fc  org.apache.groovy  groovy-bom  4.0.29  groovy-bom-4.0.29.module
ae46614906414404cefc41a467435205d6dee67a2390598328a639ad2bacbd11  org.jetbrains.kotlin  kotlin-reflect  2.2.10  kotlin-reflect-2.2.10.pom
c48db4f8cd1bfd67f72d59255065fb41bfda43ca2942dac4d9deb897aa126ba4  org.jetbrains.kotlin  kotlin-reflect  2.2.10  kotlin-reflect-2.2.10.jar
CHECKSUMS
FERRUM_CI_VERIFIED_LINT_REPO="$maven_cache" "${command[@]}" :app:clean "${tasks[@]}"
