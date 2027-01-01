#!/bin/sh
# Pass rule shared by the client launch scripts: the log must reach ALUMITE_INTEGRATION_DONE, report a passing mixin audit,
# and carry no error markers. Sourced by smoke.sh and boot-release.sh; it is not run on its own.
#
# Usage: check_launch_log <label> <log>
#
#   label  the calling script's name, printed before each message, e.g. smoke
#   log    the launch log to check
#
# Returns 0 when the log passes, 1 when a marker is missing or an error marker was found.

check_launch_log() {
    local label="$1"
    local log="$2"
    local failed=0

    if ! grep -aq 'ALUMITE_INTEGRATION_DONE' "$log"; then
        echo "$label: ALUMITE_INTEGRATION_DONE missing (log $log)" >&2
        failed=1
    fi
    # The launch audits every mixin; a log without its pass line is not a green run.
    if ! grep -aq 'mixin audit passed' "$log"; then
        echo "$label: 'mixin audit passed' missing (log $log)" >&2
        failed=1
    fi
    # Gradle's own task and build summary lines also say FAILED, and the game's crash comes before them in the log. They are
    # dropped here so the report names the game's reason; the crash markers show the exception line that follows them.
    local gradle_summary_pattern='^> Task |^BUILD FAILED|^FAILURE: |^$|^--$'
    local marker reason
    for marker in 'FAILED' 'Mixin apply failed' 'cull pass failed' 'Async particle tick failed' 'Unreported exception' 'Game crashed'; do
        reason=$(grep -aF -A1 -- "$marker" "$log" | sed 's/\x1b\[[0-9;]*m//g' | grep -avE "$gradle_summary_pattern" | head -n 6 || true)
        if [ -n "$reason" ]; then
            echo "$label: found '$marker' (log $log):" >&2
            printf '%s\n' "$reason" >&2
            failed=1
        fi
    done

    return "$failed"
}
