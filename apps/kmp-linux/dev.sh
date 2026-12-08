#!/usr/bin/env bash
#
# Run or package the KMP build, isolated from the shipping Electron app.
#
# One dev build. It installs as /opt/clipmer-dev/bin/clipmer — the binary name
# the GNOME paste helper demands (it checks /proc/<pid>/exe for exactly
# "clipmer"), under a prefix and a package name that cannot collide with the
# Electron build in /opt/Clipmer. All of its state lives under clipmer-dev:
#
#   ~/.config/clipmer-dev/        instead of ~/.config/clipmer/
#   clipmer-dev-toggle            instead of the clipmer-toggle GNOME binding
#   Ctrl+Shift+J                  instead of Ctrl+Shift+D
#
#   ./dev.sh            run it from source
#   ./dev.sh update     rebuild, then install over the installed copy
#   ./dev.sh paths      print exactly what it touches
#   ./dev.sh test       unit tests
#   ./dev.sh reset      delete its data (never production's)
#   ./dev.sh package    build the .deb without installing
#   ./dev.sh stop       stop a running dev build
#
set -euo pipefail
cd "$(dirname "$0")"

# No JDK on PATH on this machine; Android Studio ships a JetBrains Runtime 25.
# Note that JBR has no jpackage — build.gradle.kts points packaging at a JDK
# that does (clipmer.jpackageHome).
: "${JAVA_HOME:=/opt/android-studio/jbr}"
export JAVA_HOME
if [[ ! -x "$JAVA_HOME/bin/java" ]]; then
  echo "No JDK at JAVA_HOME=$JAVA_HOME. Set JAVA_HOME to a JDK 21+ and retry." >&2
  exit 1
fi

# Only this build's JVMs, matched on the installed launcher path and on the main
# class for a Gradle run. Deliberately not `pkill -f clipmer-dev`, which also
# matches the shell running this script and the gradle command line.
# The `|| true` is load-bearing. With `set -euo pipefail`, grep finding nothing
# fails the pipeline, which fails the $(...) that calls this, which aborts the
# whole script — silently. So `./dev.sh update` quit before building whenever no
# dev build happened to be running, which is the common case.
dev_pids() {
  ps -eo pid=,comm=,args= \
    | awk '$2 == "java" || $2 == "clipmer"' \
    | grep -E "/opt/clipmer-dev/bin/clipmer|app\.clipmer\.MainKt" \
    | awk '{print $1}' || true
}

stop_dev() {
  local pids
  pids=$(dev_pids)
  if [[ -z "$pids" ]]; then
    echo "No dev build running."
    return 0
  fi
  echo "Stopping dev build (pid: $pids)"
  # SIGTERM so the shutdown hook runs: it flushes pending history, removes the
  # toggle FIFO and unregisters the GNOME keybinding.
  kill -TERM $pids 2>/dev/null || true
  for _ in 1 2 3 4 5 6 7 8 9 10; do
    [[ -z "$(dev_pids)" ]] && return 0
    sleep 1
  done
  echo "Did not exit in 10s; forcing."
  kill -9 $(dev_pids) 2>/dev/null || true
}

case "${1:-run}" in
  paths) exec ./gradlew -q profileInfo --console=plain ;;
  stop)  stop_dev ;;
  update)
    # Stop first: the running copy keeps the old inode after dpkg replaces the
    # file, so without this you would still be using the previous build and
    # wondering why your change was not there.
    stop_dev
    ./gradlew packageDeb --console=plain
    deb=$(find build/compose/binaries/main/deb -name 'clipmer-dev_*.deb' | head -1)
    if [[ -z "$deb" ]]; then
      echo "Build produced no .deb." >&2
      exit 1
    fi
    echo
    echo "Installing $deb"
    sudo dpkg -i "$deb"
    echo
    echo "Done. Start it from the menu, or: /opt/clipmer-dev/bin/clipmer &"
    ;;
  test)  exec ./gradlew jvmTest --console=plain ;;
  package)
    ./gradlew packageDeb --console=plain
    find build/compose/binaries/main/deb -name '*.deb' -printf '\n%p\n'
    echo "  install with: sudo dpkg -i \$(pwd)/\$(cd build/compose/binaries/main/deb && ls *.deb)"
    ;;
  reset)
    dir="$HOME/.config/clipmer-dev"
    # Guard rather than trust the variable: this must never be able to delete
    # ~/.config/clipmer, which holds the real history.
    if [[ "$dir" != *-dev ]]; then
      echo "Refusing to delete '$dir' — not the dev profile directory." >&2
      exit 1
    fi
    rm -rf "$dir"
    rm -f "${XDG_RUNTIME_DIR:-/tmp}/clipmer-dev.toggle"
    echo "Dev profile reset. Production data in ~/.config/clipmer is untouched."
    ;;
  run)
    echo "Starting Clipmer (dev). Production app is unaffected."
    echo "Toggle: echo t > ${XDG_RUNTIME_DIR:-/tmp}/clipmer-dev.toggle"
    echo
    echo "NOTE: run from Gradle, /proc/<pid>/exe is .../bin/java, so the paste"
    echo "      helper will refuse auto-paste. It needs the installed package:"
    echo "      ./dev.sh package"
    exec ./gradlew run --console=plain
    ;;
  *) echo "usage: $0 [run|paths|reset|test|package]" >&2; exit 2 ;;
esac
