#!/bin/sh
# Writes the runtime manifest of one target as sorted JSON: modules and their settings, HUD panel ids, keybind names,
# command roots, event-bus subscribers, capability flags, mixin config entries and translation keys that do not resolve.
# Diff two captures from the same target to see what a change moved. The client runs on a hidden screen and closes itself.
#
# Usage: scripts/manifest.sh --target <mc> --out <file>
#
#   --target  the version project to launch, e.g. 26.3 (a versions/targets.json entry); required
#   --out     the JSON file to write; required, keep it outside the repo
#
# Exit 0 pass, 1 failed (the log names the reason), 2 usage error.

# Client runs happen on a hidden screen; see scripts/headless.sh.
headless="$(cd "$(dirname "$0")" && pwd)/headless.sh"
set -eu

usage() {
    sed -n '2,/^set -/p' "$0" | sed '$d; s/^# \{0,1\}//' >&2
    exit 2
}

target=""
out_file=""
while [ $# -gt 0 ]; do
    case "$1" in
        --target | --out)
            [ $# -ge 2 ] || usage
            if [ "$1" = --target ]; then
                target="$2"
            else
                out_file="$2"
            fi
            shift 2
            ;;
        *) usage ;;
    esac
done
[ -n "$target" ] && [ -n "$out_file" ] || usage

repo_root=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
cd "$repo_root"
[ -f "versions/$target/build.gradle" ] || { echo "manifest: unknown target $target (no versions/$target/build.gradle)" >&2; exit 2; }

out_dir=$(mkdir -p "$(dirname -- "$out_file")" && CDPATH= cd -- "$(dirname -- "$out_file")" && pwd)
out_abs="$out_dir/$(basename -- "$out_file")"
log="${TMPDIR:-/tmp}/alumite-manifest-$target.log"
rm -f "$out_abs"

gradle_status=0
sh "$headless" sh ./gradlew "-Pmc=$target" ":versions:$target:runClient" --offline \
    -Dalumite.integration.manifest="$out_abs" > "$log" 2>&1 || gradle_status=$?
if [ "$gradle_status" -ne 0 ]; then
    echo "manifest: gradle exited $gradle_status (the log decides the result)" >&2
fi

failed=0
if [ ! -s "$out_abs" ]; then
    echo "manifest: no manifest written to $out_abs (log $log)" >&2
    failed=1
fi
if ! grep -aq 'ALUMITE_INTEGRATION_DONE' "$log"; then
    echo "manifest: ALUMITE_INTEGRATION_DONE missing (log $log)" >&2
    failed=1
fi
if grep -aq 'FAILED manifest' "$log"; then
    echo "manifest: the game reported a failed manifest (log $log):" >&2
    grep -aF 'FAILED manifest' "$log" | head -n 3 >&2
    failed=1
fi

if [ "$failed" -eq 0 ]; then
    echo "manifest: PASS $target -> $out_abs"
fi
exit "$failed"
