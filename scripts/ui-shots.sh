#!/bin/sh
# Takes one PNG per UI scene (mod screens, inventory, HUD overlays) from the real game, for UI/UX review.
#
# Usage: scripts/ui-shots.sh --target <mc> [--scenes a,b] [--gui-scale N (default 2)] [--size WxH] [--out DIR]
#
#   --target  the version project to capture, e.g. 26.3 (a versions/targets.json entry); required
#   --out     output folder (default build/ui-shots/<mc>)
#
# Opens a throwaway singleplayer world via scripts/headless.sh. Writes DIR/<scene id>.png and prints each path.
# Scene ids: see `PerfSceneRegistry` (e.g. screen.settings, screen.hud_editor).
set -eu

cd "$(dirname "$0")/.."
TARGET=""
OUT=""
SCENES=""
GUI_SCALE="2"
SIZE="1920x1080"
while [ $# -gt 0 ]; do
    case "$1" in
        --target) TARGET="$2"; shift 2 ;;
        --scenes) SCENES="$2"; shift 2 ;;
        --gui-scale) GUI_SCALE="$2"; shift 2 ;;
        --size) SIZE="$2"; shift 2 ;;
        --out) OUT="$(realpath -m "$2")"; shift 2 ;;
        *) echo "unknown argument: $1" >&2; exit 2 ;;
    esac
done

[ -n "$TARGET" ] || { echo "usage: scripts/ui-shots.sh --target <mc> [options]" >&2; exit 2; }
[ -f "versions/$TARGET/build.gradle" ] || { echo "unknown target: $TARGET (no versions/$TARGET/build.gradle)" >&2; exit 2; }
[ -n "$OUT" ] || OUT="$PWD/build/ui-shots/$TARGET"

rm -rf "$OUT"
mkdir -p "$OUT"
LOG="$OUT/run.log"

set -- -Dalumite.perf.scenario=shots -Dalumite.perf.shots="$OUT" -Dalumite.perf.exit=true -Dalumite.perf.shots.size="$SIZE"
[ -n "$SCENES" ] && set -- "$@" -Dalumite.perf.scenes="$SCENES"
[ -n "$GUI_SCALE" ] && set -- "$@" -Dalumite.perf.shots.guiScale="$GUI_SCALE"

# A fixed offline profile selects the same vanilla fallback skin on every launch.
sh scripts/headless.sh sh ./gradlew ":versions:$TARGET:runClient" --offline --args="--username AlumiteShots" "$@" >"$LOG" 2>&1 || true
grep -a "ALUMITE_PERF" "$LOG" | sed 's/\x1b\[[0-9;]*m//g' | grep -E "shot |FAILED" || true
if ! grep -aq "ALUMITE_PERF_DONE" "$LOG"; then
    echo "run did not finish, see $LOG" >&2
    exit 1
fi
# A scene that failed still lets the run reach ALUMITE_PERF_DONE, so its FAILED line decides the exit status here.
if grep -a "ALUMITE_PERF" "$LOG" | grep -aq "FAILED"; then
    echo "ui-shots: a scene failed, see $LOG" >&2
    exit 1
fi
