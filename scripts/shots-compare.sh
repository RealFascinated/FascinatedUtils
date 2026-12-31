#!/bin/sh
# Compares two ui-shots runs PNG by PNG using ImageMagick's absolute error (AE) pixel count.
#
# Usage: scripts/shots-compare.sh [--tolerance PIXELS] <golden-dir> <candidate-dir>
#
# Prints one line per scene. Exits 1 when a golden PNG is missing from the candidate, when the candidate holds a PNG
# the golden run does not, when a pair cannot be compared (for example different sizes), or when any AE count is above
# --tolerance (default 1500). Exits 2 on usage errors.
set -eu

TOLERANCE=1500
while [ $# -gt 0 ]; do
    case "$1" in
        --tolerance) TOLERANCE="$2"; shift 2 ;;
        -*) echo "unknown argument: $1" >&2; exit 2 ;;
        *) break ;;
    esac
done
[ $# -eq 2 ] || { echo "usage: $0 [--tolerance PIXELS] <golden-dir> <candidate-dir>" >&2; exit 2; }
GOLDEN_DIR="$1"
CANDIDATE_DIR="$2"

set -- "$GOLDEN_DIR"/*.png
[ -f "$1" ] || { echo "no PNG files in golden dir: $GOLDEN_DIR" >&2; exit 2; }

failed=0
for golden_file in "$GOLDEN_DIR"/*.png; do
    name=$(basename "$golden_file")
    candidate_file="$CANDIDATE_DIR/$name"
    if [ ! -f "$candidate_file" ]; then
        echo "MISSING $name"
        failed=1
        continue
    fi
    # ImageMagick writes "<count> (<normalized>)" to stderr and exits 1 when pixels differ, so the exit status is ignored.
    ae_output=$(magick compare -metric AE "$golden_file" "$candidate_file" null: 2>&1) || true
    ae_count=${ae_output%% *}
    case "$ae_count" in
        ''|*[!0-9.]*)
            echo "ERROR $name cannot be compared: $ae_output"
            failed=1
            continue
            ;;
    esac
    if awk -v count="$ae_count" -v limit="$TOLERANCE" 'BEGIN { exit !(count > limit) }'; then
        echo "DIFF $name AE=$ae_count tolerance=$TOLERANCE"
        failed=1
    else
        echo "OK $name AE=$ae_count"
    fi
done

for candidate_file in "$CANDIDATE_DIR"/*.png; do
    name=$(basename "$candidate_file")
    [ -f "$GOLDEN_DIR/$name" ] || { echo "EXTRA $name not in golden run"; failed=1; }
done

if [ "$failed" -eq 0 ]; then
    echo "PASS all scenes within tolerance $TOLERANCE"
else
    echo "FAIL see lines above"
fi
exit "$failed"
