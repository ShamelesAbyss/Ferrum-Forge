#!/usr/bin/env bash
# Called from each independently checked-out tree by Android reproducibility CI.
set -euo pipefail
temp="$(mktemp -d)"
trap 'rm -rf "$temp"' EXIT
log="$temp/first.log"
command=(./gradlew --no-daemon --no-build-cache --max-workers 2)
status=0
"${command[@]}" :app:assembleRelease 2>&1 | tee "$log" || status=$?
if (( status == 0 )); then
  exit 0
fi
# Recovery is scoped to the one proven Maven Central throttle and version.
group_path=org/apache/groovy/groovy/4.0.29
stem=groovy-4.0.29
if ! grep -Fq "Could not GET 'https://repo.maven.apache.org/maven2/$group_path/$stem.pom'" "$log" ||
   ! grep -Fq 'Received status code 429 from server: Too Many Requests' "$log"; then
  exit "$status"
fi
echo "::warning::Maven Central rate-limited locked Groovy 4.0.29. Rebuilding once with verified copies from its alternate official endpoint."
maven_cache="$temp/repository"
asset_dir="$maven_cache/$group_path"
mkdir -p "$asset_dir"
for extension in pom module jar; do
  curl --fail --silent --show-error --max-time 30 \
    "https://repo1.maven.org/maven2/$group_path/$stem.$extension" -o "$asset_dir/$stem.$extension"
done
(
  cd "$asset_dir"
  # All three SHA-256 values were independently matched across both official endpoints.
  sha256sum --check --strict <<'CHECKSUMS'
0b8acbf9063b27e6cc7cda1654311d42cba3b4cf034e7ae1487e1ad962f92eb8  groovy-4.0.29.pom
e7af04464263212199236dd8f136a2ef56662654ff9125fe3573f1968b147738  groovy-4.0.29.module
16b1259f5404bc43bf066556e043769b1f7570b2ca23fdaf169f12499677e936  groovy-4.0.29.jar
CHECKSUMS
)
FERRUM_CI_VERIFIED_GROOVY_REPO="$maven_cache" "${command[@]}" :app:clean :app:assembleRelease
