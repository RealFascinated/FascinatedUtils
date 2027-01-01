#!/bin/sh
# Runs a command on a hidden screen that renders on the real GPU, so client runs open no window on the desktop: a virtual KDE screen on Linux, a separate invisible desktop on Windows.
# Usage: scripts/headless.sh <command> [arguments]
# Set ALUMITE_VISIBLE=1 to run on the desktop instead. On Linux without kwin_wayland the command also runs on the desktop.
# Gradle passes these display variables on to the client it launches.
# Every run takes a machine-wide lock shared by all worktrees, so only one client runs at a time. It waits, with a message, while another run holds it.
# Set ALUMITE_NO_CLIENT_LOCK=1 to skip the lock for a deliberate second client.
# The command is stopped after ALUMITE_CLIENT_TIMEOUT (any timeout(1) duration, default 20m) and killed 15 seconds later if it ignores TERM. Waiting for the lock does not count.

lock_file="${XDG_RUNTIME_DIR:-/tmp}/alumite-client.lock"
client_timeout="${ALUMITE_CLIENT_TIMEOUT:-20m}"

# Windows has no KWin or flock: a separate invisible desktop hosts the client, and the helper holds the machine-wide lock.
case "$(uname -s)" in
    MINGW* | MSYS*)
        if [ "${ALUMITE_VISIBLE:-0}" = "1" ]; then
            exec timeout --foreground --kill-after=15 "$client_timeout" "$@"
        fi
        case "$client_timeout" in
            *h) timeout_seconds=$((${client_timeout%h} * 3600)) ;;
            *m) timeout_seconds=$((${client_timeout%m} * 60)) ;;
            *) timeout_seconds=${client_timeout%s} ;;
        esac
        state=$(mktemp -d "${TMPDIR:-/tmp}/alumite-headless.XXXXXX") || exit 1
        trap 'rm -rf "$state"' EXIT
        {
            printf 'PATH=%s\nexport PATH\n' "$(printf '%s' "$PATH" | sed "s/'/'\\\\''/g; s/^/'/; s/\$/'/")"
            printf 'exec'
            for argument in "$@"; do
                printf " '%s'" "$(printf '%s' "$argument" | sed "s/'/'\\\\''/g")"
            done
            printf " </dev/null >'%s/output.log' 2>&1\n" "$state"
        } >"$state/session.sh"
        # A reused Gradle daemon would open the client on the desktop it was started from, so the run gets its own.
        GRADLE_OPTS="${GRADLE_OPTS:-} -Dorg.gradle.daemon=false"
        export GRADLE_OPTS
        # An open game with the same LWJGL version locks the natives in the default folder, so runs extract their own.
        JAVA_TOOL_OPTIONS="${JAVA_TOOL_OPTIONS:-} -Dorg.lwjgl.system.SharedLibraryExtractDirectory=lwjgl_alumite_headless"
        export JAVA_TOOL_OPTIONS
        set --
        if [ "${ALUMITE_NO_CLIENT_LOCK:-0}" = "1" ]; then
            set -- -NoLock
        fi
        helper="$(cygpath -w "$(cd "$(dirname "$0")" && pwd)/lib/hidden-desktop.ps1")"
        status=0
        powershell.exe -NoProfile -ExecutionPolicy Bypass -File "$helper" -Shell "$(cygpath -w "$(command -v sh)")" \
            -Session "$(cygpath -w "$state/session.sh")" -TimeoutSeconds "$timeout_seconds" "$@" || status=$?
        cat "$state/output.log"
        if [ "$status" -eq 124 ]; then
            echo "headless: the command was stopped after the $client_timeout limit" >&2
        fi
        exit "$status"
        ;;
esac

# A nested call inherits the lock from its parent run, and flock would block on the parent's own lock otherwise.
if [ "${ALUMITE_CLIENT_LOCK_HELD:-0}" != "1" ] && [ "${ALUMITE_NO_CLIENT_LOCK:-0}" != "1" ]; then
    exec 9>"$lock_file"
    if ! flock -n 9; then
        echo "headless: waiting for another client run to finish (lock: $lock_file)" >&2
        flock 9
    fi
    ALUMITE_CLIENT_LOCK_HELD=1
    export ALUMITE_CLIENT_LOCK_HELD
fi

# Closing fd 9 for the command keeps a Gradle daemon or other background child from holding the lock after this script exits.
report_timeout() {
    if [ "$1" -eq 124 ]; then
        echo "headless: the command was stopped after the $client_timeout limit" >&2
    fi
    return "$1"
}

if [ "${ALUMITE_VISIBLE:-0}" = "1" ] || ! command -v kwin_wayland >/dev/null 2>&1; then
    timeout --foreground --kill-after=15 "$client_timeout" "$@" 9>&-
    report_timeout $?
    exit
fi

state=$(mktemp -d "${TMPDIR:-/tmp}/alumite-headless.XXXXXX") || exit 1
session="$state/session.sh"
cat >"$session" <<EOF
#!/bin/sh
printf '%s\n%s\n' "\$DISPLAY" "\$XAUTHORITY" >'$state/environment.part'
mv '$state/environment.part' '$state/environment'
exec sleep 7200
EOF
chmod +x "$session"

socket="alumite-headless-$$"
setsid dbus-run-session kwin_wayland --virtual --width 1920 --height 1080 --xwayland --no-lockscreen \
    --socket "$socket" --exit-with-session "$session" >"$state/kwin.log" 2>&1 9>&- &
compositor=$!

cleanup() {
    kill -TERM -- "-$compositor" 2>/dev/null
    rm -rf "$state"
}
trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

waited=0
while [ ! -f "$state/environment" ]; do
    if [ "$waited" -ge 150 ] || ! kill -0 "$compositor" 2>/dev/null; then
        echo "headless: the hidden screen did not start" >&2
        tail -n 20 "$state/kwin.log" >&2
        exit 1
    fi
    sleep 0.2
    waited=$((waited + 1))
done

{
    read -r virtual_display
    read -r virtual_authority
} <"$state/environment"

timeout --foreground --kill-after=15 "$client_timeout" env DISPLAY="$virtual_display" XAUTHORITY="$virtual_authority" WAYLAND_DISPLAY="$socket" "$@" 9>&-
report_timeout $?
