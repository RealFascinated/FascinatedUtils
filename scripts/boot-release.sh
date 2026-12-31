#!/bin/sh
# Boots one target's built release jar in a real client, runs the devtools quick scenario (it joins a world and runs the
# idle, entity and particle checks), and passes only when the log reached ALUMITE_PERF_DONE, reported a passing mixin
# audit and carried no error markers. Gradle's exit status is not the pass rule: the log is.
#
# Usage: scripts/boot-release.sh --target <mc> [--log <file>]
#
#   --target  the version project to boot, e.g. 26.4.1 (a versions/targets.json entry); required
#   --log     check this existing log instead of booting the game
#
# The release jar replaces the project's own classes on the dev client's classpath, so the run uses the exact jar
# the build produces. The devtools harness still loads beside it: it is the only place the mixin audit and the
# scenario live. The run needs one earlier runClient (scripts/smoke.sh) so Loom has written its run classpath.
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
    if grep -q '^obfuscated=true' "versions/$target/gradle.properties"; then
        # Obfuscated targets boot on Loom's production client, the way a player's client runs the remapped jar. The
        # dev client's named runtime cannot read the remapped jar's intermediary class tweakers.
        # The production run's game directory is fresh per boot, and the accessibility onboarding flag is set in it as
        # the dev run task does, or the title screen never shows.
        production_game_dir="$repo_root/versions/$target/build/boot-release/game"
        rm -rf "$production_game_dir"
        mkdir -p "$production_game_dir"
        printf 'onboardAccessibility:false\n' > "$production_game_dir/options.txt"
        game_status=0
        sh "$headless" timeout --kill-after=15 "$boot_timeout" sh ./gradlew ":versions:$target:bootReleaseClient" \
            > "$log" 2>&1 || game_status=$?
        if [ "$game_status" -ne 0 ]; then
            echo "boot-release: the client exited $game_status (the log decides the result)" >&2
        fi
    else
    release_jar="$repo_root/versions/$target/build/libs/alumite-dev.jar"
    argument_file="$repo_root/versions/$target/build/loom-cache/argFiles/runClient"
    [ -f "$argument_file" ] || {
        echo "boot-release: no Loom run classpath at $argument_file; run scripts/smoke.sh --target $target first" >&2
        exit 1
    }

    # Obfuscated targets ship the remapped jar (libs/); the plain jar task only writes the -dev intermediate to devlibs/.
    jar_task=jar
    if grep -q '^obfuscated=true' "versions/$target/gradle.properties"; then
        jar_task=remapJar
    fi
    build_status=0
    sh ./gradlew ":versions:$target:$jar_task" --offline > "$log.build" 2>&1 || build_status=$?
    if [ "$build_status" -ne 0 ]; then
        echo "boot-release: release jar build failed (log $log.build)" >&2
        exit 1
    fi
    [ -f "$release_jar" ] || { echo "boot-release: no release jar at $release_jar" >&2; exit 1; }

    # The run classpath is the dev client's: its second line is the classpath. The project's own main classes are
    # swapped for the release jar; the devtools source set and every library stay as the dev client had them.
    classpath=$(sed -n 2p "$argument_file" | tr ':' '\n' \
        | grep -v -E "/versions/$target/build/(classes/java/main|resources/main|generated/lang)\$" \
        | paste -sd: -)
    classpath="$release_jar:$classpath"

    assets="${GRADLE_USER_HOME:-$HOME/.gradle}/caches/fabric-loom/assets"
    asset_index=$(ls "$assets/indexes/$target"-*.json 2>/dev/null | head -n 1)
    [ -n "$asset_index" ] || { echo "boot-release: no asset index for $target under $assets/indexes" >&2; exit 1; }
    asset_index_id=$(basename "$asset_index" .json)

    # A fresh game directory per boot keeps the world and options from earlier runs out of the result.
    game_dir="${TMPDIR:-/tmp}/alumite-boot-$target/game"
    rm -rf "$game_dir"
    mkdir -p "$game_dir"
    if [ -d "versions/$target/run/mods" ]; then
        cp -r "versions/$target/run/mods" "$game_dir/mods"
    fi
    # A fresh options.txt makes the client open the accessibility onboarding screen after the reload, which stops the
    # title screen from ever showing. The dev run task writes this same line (build-logic alumite.mc.gradle).
    printf 'onboardAccessibility:false\n' > "$game_dir/options.txt"
    # The client writes config/ and logs/ into its working directory; keep those in the game directory, not the repo.
    cd "$game_dir"

    # Loom's classpath carries the fabric-api modules, and Fabric only discovers classpath mods when it runs with
    # fabric.development=true. Without it the client loads 21 mods instead of the dev client's 71.
    java_command="${JAVA_HOME:+$JAVA_HOME/bin/}java"
    game_status=0
    sh "$headless" timeout --kill-after=15 "$boot_timeout" "$java_command" -classpath "$classpath" \
        -Dfabric.development=true -Dalumite.perf.scenario=quick -Dalumite.perf.exit=true -Dalumite.perf.mixinAudit=true \
        net.fabricmc.loader.impl.launch.knot.KnotClient \
        --version "$target" --gameDir "$game_dir" --assetsDir "$assets" --assetIndex "$asset_index_id" \
        --uuid 00000000-0000-0000-0000-000000000000 --accessToken 0 --username Dev > "$log" 2>&1 || game_status=$?
    if [ "$game_status" -ne 0 ]; then
        echo "boot-release: the client exited $game_status (the log decides the result)" >&2
    fi
    fi
fi

[ -f "$log" ] || { echo "boot-release: no log at $log" >&2; exit 1; }

failed=0
if ! grep -aq 'ALUMITE_PERF_DONE' "$log"; then
    echo "boot-release: ALUMITE_PERF_DONE missing (log $log)" >&2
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
