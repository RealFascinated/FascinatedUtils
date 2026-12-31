#!/bin/sh
# Runs a command on a hidden virtual KDE screen that renders on the real GPU, so client runs open no window on the desktop.
# Usage: scripts/headless.sh <command> [arguments]
# Set ALUMITE_VISIBLE=1 to run on the desktop instead. Without kwin_wayland the command also runs on the desktop.
# Gradle passes these display variables on to the client it launches.

if [ "${ALUMITE_VISIBLE:-0}" = "1" ] || ! command -v kwin_wayland >/dev/null 2>&1; then
    exec "$@"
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
    --socket "$socket" --exit-with-session "$session" >"$state/kwin.log" 2>&1 &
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

DISPLAY="$virtual_display" XAUTHORITY="$virtual_authority" WAYLAND_DISPLAY="$socket" "$@"
