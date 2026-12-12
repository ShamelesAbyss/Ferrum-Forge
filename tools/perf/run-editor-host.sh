#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
cache="${GRADLE_USER_HOME:-$HOME/.gradle}/caches/modules-2/files-2.1"
temp="$(mktemp -d)"
trap 'rm -rf "$temp"' EXIT
artifact() {
  local group="$1" module="$2" version="$3" pattern="$4"
  local paths=()
  [[ -d "$cache/$group/$module/$version" ]] &&
    mapfile -t paths < <(find "$cache/$group/$module/$version" -type f -name "$pattern")
  if (( ${#paths[@]} != 1 )); then
    echo "Expected one cached $group:$module:$version ($pattern). Populate the locked Android CI Gradle cache first." >&2
    return 1
  fi
  printf '%s' "${paths[0]}"
}
kotlin=2.4.10
compiler="$(artifact org.jetbrains.kotlin kotlin-compiler-embeddable "$kotlin" '*.jar')"
stdlib="$(artifact org.jetbrains.kotlin kotlin-stdlib "$kotlin" '*.jar')"
reflect="$(artifact org.jetbrains.kotlin kotlin-reflect 1.6.10 '*.jar')"
coroutines="$(artifact org.jetbrains.kotlinx kotlinx-coroutines-core-jvm 1.8.0 '*.jar')"
annotations="$(artifact org.jetbrains annotations 23.0.0 '*.jar')"
collection="$(artifact androidx.collection collection-jvm 1.6.0 '*.jar')"
classpath="$stdlib:$collection"
for module in ui-text ui-graphics ui-geometry ui-unit ui-util; do
  archive="$(artifact androidx.compose.ui "$module-android" 1.11.4 '*.aar')"
  unzip -p "$archive" classes.jar >"$temp/$module.jar"
  classpath="$classpath:$temp/$module.jar"
done
for module in runtime runtime-saveable; do
  archive="$(artifact androidx.compose.runtime "$module-android" 1.11.4 '*.aar')"
  unzip -p "$archive" classes.jar >"$temp/$module.jar"
  classpath="$classpath:$temp/$module.jar"
done
source=app/src/main/java/com/shamelessabyss/ferrumforge/ui/editor/RustEditorBehavior.kt
java -cp "$compiler:$stdlib:$reflect:$coroutines:$annotations" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler \
  -no-stdlib -no-reflect -classpath "$classpath" -d "$temp/editor.jar" "$source" tools/perf/EditorBaseline.kt
java -Xms256m -Xmx512m -cp "$temp/editor.jar:$classpath" com.shamelessabyss.ferrumforge.ui.editor.EditorBaselineKt
