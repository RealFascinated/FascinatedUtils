#!/bin/sh
# Launches the client integration suite for one target and passes only when the game reached ALUMITE_INTEGRATION_DONE with no
# error markers in its log. Gradle's exit status is not the pass rule: the log is.
#
# Usage: scripts/smoke.sh --target <mc> [--suite quick|gui|full] [--scenes <ids>] [--log <file>]
#
#   --target  the version project to launch, e.g. 26.3 (a versions/targets.json entry); required
#   --suite   quick (default), gui for screens and input, or full for every scene
#   --scenes  run only these comma-separated scene ids, overriding suite selection
#   --log     check this existing log instead of launching the game
#
# The launch log is written to ${TMPDIR:-/tmp}/alumite-smoke-<mc>.log.
#
# Exit 0 pass, 1 failed (the log names the missing ALUMITE_INTEGRATION_DONE or the marker found), 2 usage error.

# Client runs happen on a hidden screen; see scripts/headless.sh.
headless="$(cd "$(dirname "$0")" && pwd)/headless.sh"
set -eu

usage() {
    sed -n '2,/^set -/p' "$0" | sed '$d; s/^# \{0,1\}//' >&2
    exit 2
}

suite=quick
scenes=""
target=""
log_file=""
while [ $# -gt 0 ]; do
    case "$1" in
        --scenes) [ "$#" -ge 2 ] && [ -n "$2" ] || usage; scenes="$2"; shift 2 ;;
        --suite) [ "$#" -ge 2 ] || usage; suite="$2"; shift 2 ;;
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
case "$suite" in quick|gui|full) ;; *) usage ;; esac

repo_root=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
cd "$repo_root"
[ -f "versions/$target/build.gradle" ] || { echo "smoke: unknown target $target (no versions/$target/build.gradle)" >&2; exit 2; }

if [ -n "$log_file" ]; then
    log="$log_file"
else
    log="${TMPDIR:-/tmp}/alumite-smoke-$target.log"
    gradle_status=0
    set -- "-Dalumite.integration.scenario=$suite"
    if [ -n "$scenes" ]; then
        set -- "$@" "-Dalumite.integration.scenes=$scenes"
    fi
    # Keep the real sound engine running on machines without an audio device.
    ALSOFT_DRIVERS=null sh "$headless" sh ./gradlew "-Pmc=$target" ":versions:$target:runClient" \
        "$@" > "$log" 2>&1 || gradle_status=$?
    if [ "$gradle_status" -ne 0 ]; then
        echo "smoke: gradle exited $gradle_status (the log decides the result)" >&2
    fi
fi

[ -f "$log" ] || { echo "smoke: no log at $log" >&2; exit 1; }

failed=0
if ! grep -aq 'ALUMITE_INTEGRATION_DONE' "$log"; then
    echo "smoke: ALUMITE_INTEGRATION_DONE missing (log $log)" >&2
    failed=1
fi
# The launch audits every mixin; a log without its pass line is not a green run.
if ! grep -aq 'mixin audit passed' "$log"; then
    echo "smoke: 'mixin audit passed' missing (log $log)" >&2
    failed=1
fi
# Gradle's own task and build summary lines also say FAILED, and the game's crash comes before them in the log. They are
# dropped here so the report names the game's reason; the crash markers show the exception line that follows them.
gradle_summary_pattern='^> Task |^BUILD FAILED|^FAILURE: |^$|^--$'
for marker in 'FAILED' 'Mixin apply failed' 'cull pass failed' 'Async particle tick failed' 'Unreported exception' 'Game crashed'; do
    reason=$(grep -aF -A1 -- "$marker" "$log" | sed 's/\x1b\[[0-9;]*m//g' | grep -avE "$gradle_summary_pattern" | head -n 6 || true)
    if [ -n "$reason" ]; then
        echo "smoke: found '$marker' (log $log):" >&2
        printf '%s\n' "$reason" >&2
        failed=1
    fi
done

if [ "$failed" -eq 0 ]; then
    echo "smoke: PASS $target (log $log)"
fi
exit "$failed"
