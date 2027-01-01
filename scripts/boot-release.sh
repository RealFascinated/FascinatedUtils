#!/bin/sh
# Boots one target's shipped release jar in a real client, runs the devtools quick scenario (it joins a world and runs the
# idle, entity and particle checks), and passes only when the log reached ALUMITE_INTEGRATION_DONE, reported a passing mixin
# audit and carried no error markers. Gradle's exit status is not the pass rule: the log is.
#
# Usage: scripts/boot-release.sh --target <mc> [--log <file>]
#
#   --target  the version project to boot, e.g. 26.4.1 (a versions/targets.json entry); required
#   --log     check this existing log instead of booting the game
#
# Every target boots on Loom's production client (the bootReleaseClient task in build-logic alumite.mc.gradle). The client
# loads the shipped jar from build/libs (remapped for obfuscated targets) beside Fabric API, Sodium and Iris, and the
# devtools harness as its own mod jar that never reaches build/libs. The client runs in a fresh game directory under
# versions/<mc>/build/boot-release/game.
#
# The launch log is written to ${TMPDIR:-/tmp}/alumite-boot-<mc>.log.
#
# Exit 0 pass, 1 failed (the log names the missing marker or the error found), 2 usage error.

# Client runs happen on a hidden screen; see scripts/headless.sh.
headless="$(cd "$(dirname "$0")" && pwd)/headless.sh"
set -eu

usage() {
    sed -n '2,/^set -/p' "$0" | sed '$d; s/^# \{0,1\}//' >&2
    exit 2
}

target=""
log_file=""
# The client exits by itself when the scenario ends; this bound only stops a hung client from blocking the script.
boot_timeout="${ALUMITE_BOOT_TIMEOUT:-480}"
while [ $# -gt 0 ]; do
    case "$1" in
        --target | --log)
            [ $# -ge 2 ] || usage
            if [ "$1" = --target ]; then
                target="$2"
            else
                log_file="$2"
            fi
            shift 2
            ;;
        *) usage ;;
    esac
done
[ -n "$target" ] || usage

repo_root=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
cd "$repo_root"
[ -f "versions/$target/build.gradle" ] || { echo "boot-release: unknown target $target (no versions/$target/build.gradle)" >&2; exit 2; }

if [ -n "$log_file" ]; then
    log="$log_file"
else
    log="${TMPDIR:-/tmp}/alumite-boot-$target.log"
    # The production run's game directory is fresh per boot; bootReleaseClient writes its options.txt.
    rm -rf "$repo_root/versions/$target/build/boot-release/game"
    game_status=0
    sh "$headless" timeout --kill-after=15 "$boot_timeout" sh ./gradlew "-Pmc=$target" ":versions:$target:bootReleaseClient" \
        > "$log" 2>&1 || game_status=$?
    if [ "$game_status" -ne 0 ]; then
        echo "boot-release: the client exited $game_status (the log decides the result)" >&2
    fi
fi

[ -f "$log" ] || { echo "boot-release: no log at $log" >&2; exit 1; }

failed=0
if ! grep -aq 'ALUMITE_INTEGRATION_DONE' "$log"; then
    echo "boot-release: ALUMITE_INTEGRATION_DONE missing (log $log)" >&2
    failed=1
fi
if ! grep -aq 'mixin audit passed' "$log"; then
    echo "boot-release: 'mixin audit passed' missing (log $log)" >&2
    failed=1
fi
# Gradle's own task and build summary lines also say FAILED, and the game's crash comes before them in the log. They are
# dropped here so the report names the game's reason; the crash markers show the exception line that follows them.
gradle_summary_pattern='^> Task |^BUILD FAILED|^FAILURE: |^$|^--$'
for marker in 'FAILED' 'Mixin apply failed' 'cull pass failed' 'Async particle tick failed' 'Unreported exception' 'Game crashed'; do
    reason=$(grep -aF -A1 -- "$marker" "$log" | sed 's/\x1b\[[0-9;]*m//g' | grep -avE "$gradle_summary_pattern" | head -n 6 || true)
    if [ -n "$reason" ]; then
        echo "boot-release: found '$marker' (log $log):" >&2
        printf '%s\n' "$reason" >&2
        failed=1
    fi
done

if [ "$failed" -eq 0 ]; then
    echo "boot-release: PASS $target (log $log)"
fi
exit "$failed"
