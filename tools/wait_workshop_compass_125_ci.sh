#!/usr/bin/env bash
# Print the exact reproducible build ID and Android CI ID once both pass.
set -euo pipefail

: "${SOURCE:?Exact source commit is required}"
: "${GITHUB_REPOSITORY:?GitHub repository is required}"
test "$GITHUB_REPOSITORY" = ShamelesAbyss/Ferrum-Forge
[[ "$SOURCE" =~ ^[0-9a-f]{40}$ ]]
test "${GITHUB_REF:-}" = refs/heads/main
test "${GITHUB_SHA:-}" = "$SOURCE"

root="repos/$GITHUB_REPOSITORY"
query="head_sha=$SOURCE&branch=main&event=push"
run_state() {
    local workflow="$1"
    gh api "$root/actions/workflows/$workflow/runs?$query" |
        jq -er --arg src "$SOURCE" --arg repo "$GITHUB_REPOSITORY" --arg path ".github/workflows/$workflow" '
            [.workflow_runs[] | select(.head_sha == $src and .head_branch == "main"
                and .event == "push" and .path == $path and .repository.full_name == $repo
                and .head_repository.full_name == $repo)] |
            if any(.[]; .status == "completed" and .conclusion == "success") then
                first(.[] | select(.status == "completed" and .conclusion == "success") | .id)
            elif length > 0 and all(.[]; .status == "completed") then "failed"
            else "waiting" end
        '
}

# Give the same push runs time to register, queue, and finish; never use a previous SHA.
deadline=$((SECONDS + 2400))
while (( SECONDS < deadline )); do
    test "$(git ls-remote origin refs/heads/main | cut -f1)" = "$SOURCE" || {
        echo "Main advanced; refusing to qualify an older commit." >&2
        exit 1
    }
    repro="$(run_state reproducible-android.yml)"
    android="$(run_state android.yml)"
    if [[ "$repro" =~ ^[0-9]+$ && "$android" =~ ^[0-9]+$ ]]; then
        printf '%s\n' "$repro" "$android"
        exit 0
    fi
    if [[ "$repro" = failed || "$android" = failed ]]; then
        printf 'Required exact-main CI did not succeed (repro=%s, android=%s).\n' "$repro" "$android" >&2
        exit 1
    fi
    sleep 30
done
echo "Timed out waiting for both required exact-main CI runs." >&2
exit 1
