#!/usr/bin/env bash
# Build, start and drive Project-Explore. See ../SKILL.md. Nothing is written inside the repo.
set -euo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO="$(cd "$HERE/../../../.." && pwd)"
ROOT="${PLAY_ROOT:-${TMPDIR:-/tmp}/project-explore-play}"
NAME=play REF="" SIZE=960x540 FPS=60 FRESH="" TIMEOUT=60 EXTRA="" SHOW="" SEED="" ARGS=()

usage() { sed -n 's/^#> \{0,1\}//p' "$0"; }
#> game.sh build [--name N] [--ref BRANCH] [--extra DIR]   compile (default: your working files)
#> game.sh start [--name N] [--size WxH] [--fps N] [--fresh] [--seed N] [--show]
#> game.sh send  [--name N] [--timeout S] "command" ["command" ...]
#> game.sh stop  [--name N]        game.sh log [--name N]        game.sh list
[ $# -gt 0 ] || { usage; exit 2; }
CMD=$1; shift
while [ $# -gt 0 ]; do case $1 in
  --name) NAME=$2; shift 2;; --ref) REF=$2; shift 2;; --size) SIZE=$2; shift 2;; --fps) FPS=$2; shift 2;;
  --timeout) TIMEOUT=$2; shift 2;; --extra) EXTRA=$2; shift 2;; --seed) SEED=$2; shift 2;; --fresh) FRESH=1; shift;; --show) SHOW=1; shift;;
  *) ARGS+=("$1"); shift;; esac; done
[[ $NAME =~ ^[A-Za-z0-9_-]+$ ]] || { echo "--name may only use letters, digits, - and _" >&2; exit 2; }
D="$ROOT/$NAME"; LOG="$D/game.log"; IN="$D/commands.txt"
alive() { [ -f "$D/pid" ] && kill -0 "$(cat "$D/pid")" 2>/dev/null; }

case $CMD in
build)
  if alive; then echo "'$NAME' is running: stop it first" >&2; exit 1; fi
  command -v gradle >/dev/null || { echo "Needs Gradle on the PATH" >&2; exit 1; }
  mkdir -p "$D"; rm -rf "${D:?}/core" "${D:?}/android" "${D:?}/driver"; mkdir -p "$D/driver"
  if [ -n "$REF" ]; then git -C "$REPO" archive "$REF" core/src android/assets | tar -x -C "$D"
  else tar -C "$REPO" -cf - core/src android/assets | tar -x -C "$D"; fi
  cp "$HERE/build.gradle" "$D/"; cp "$HERE/GameDriver.java" "$D/driver/"; echo "rootProject.name='play'" > "$D/settings.gradle"
  if [ -n "$EXTRA" ]; then cp "$EXTRA"/*.java "$D/driver/"; fi
  if (cd "$D" && gradle --console=plain -q writeClasspath) > "$D/build.log" 2>&1; then echo "BUILT $NAME from ${REF:-working files}"
  else grep -E 'error:|went wrong|Could not' -A2 "$D/build.log" | head -40 || true; echo "BUILD FAILED, full log: $D/build.log" >&2; exit 1; fi;;
start)
  [ -f "$D/classpath.txt" ] || { echo "Nothing built as '$NAME': run build first" >&2; exit 1; }
  if alive; then echo "'$NAME' is already running" >&2; exit 1; fi
  if [ -n "$FRESH" ]; then rm -rf "${D:?}/saves"; fi
  if [ -n "$SEED" ]; then # a new game with a known star system
    [[ $SEED =~ ^[0-9]+$ ]] || { echo "--seed must be a whole number" >&2; exit 2; }
    rm -rf "${D:?}/saves"; mkdir -p "$D/saves/.prefs"
    printf '<?xml version="1.0" encoding="UTF-8" standalone="no"?>\n<!DOCTYPE properties SYSTEM "http://java.sun.com/dtd/properties.dtd">\n<properties>\n<entry key="seed">%s</entry>\n</properties>\n' "$SEED" > "$D/saves/.prefs/data"
  fi
  mkdir -p "$D/saves"; : > "$IN"; : > "$LOG"; rm -f "$D/display" "$D/xpid"
  if [ -z "$SHOW" ] && [ "$(uname)" = Linux ]; then
    command -v Xvfb >/dev/null || { echo "Needs Xvfb, or use --show with a real screen" >&2; exit 1; }
    Xvfb -displayfd 3 -screen 0 1920x1080x24 +extension GLX 3>"$D/display" >/dev/null 2>&1 < /dev/null & echo $! > "$D/xpid"
    for _ in $(seq 50); do [ -s "$D/display" ] && break; sleep 0.1; done
    DISPLAY=":$(cat "$D/display")"; export DISPLAY LIBGL_ALWAYS_SOFTWARE=1
  fi
  MAC=(); if [ "$(uname)" = Darwin ]; then MAC=(-XstartOnFirstThread); fi
  cd "$D/android/assets"
  nohup java ${MAC[@]+"${MAC[@]}"} -Duser.home="$D/saves" -cp "$(cat "$D/classpath.txt")" GameDriver "$IN" "${SIZE%x*}" "${SIZE#*x}" "$FPS" >> "$LOG" 2>&1 < /dev/null &
  echo $! > "$D/pid"
  for _ in $(seq 300); do
    if grep -q '^READY' "$LOG"; then echo "STARTED $NAME (${SIZE}, ${FPS} fps)"; exit 0; fi
    alive || break; sleep 0.1
  done
  tail -25 "$LOG"; echo "GAME DID NOT START" >&2; exit 1;;
send)
  if ! alive; then tail -20 "$LOG" 2>/dev/null || true; echo "GAME IS NOT RUNNING" >&2; exit 1; fi
  from=$(($(wc -c < "$LOG") + 1)); id="$$-$RANDOM"
  { printf '%s\n' "${ARGS[@]}"; echo "mark $id"; } >> "$IN"
  # Driver replies and crash traces in full; the game's own repeated chatter as counted one-liners
  show() { tail -c "+$from" "$LOG" | awk '
    /^DONE /{next} /^Exception in thread/{crash=1} crash{if(++n<=25)print; next}
    /^(STATE|MAP|WORLD|ROOM|DOORS|ENTITY|UI|PLANET|LANDED|GOTO|SHOT|BOSS|AUTO|ERROR|SOAK)/{print; trace=/^ERROR/; t=0; next}
    /^[ \t]+at |^Caused by/{if(trace&&++t<=8)print; next} trace&&t==0{print; next}
    NF{trace=0; if(!c[$0]++)o[++k]=$0}
    END{for(i=1;i<=k&&i<=12;i++)printf "  game log x%d: %s\n",c[o[i]],substr(o[i],1,160); if(k>12)printf "  ...and %d more kinds of line (game.sh log)\n",k-12}'; }
  for _ in $(seq $((TIMEOUT * 10))); do
    if grep -q "^DONE $id" "$LOG"; then
      show; if tail -c "+$from" "$LOG" | grep -qE '^(ERROR|Exception in thread)'; then echo "FINISHED WITH ERRORS" >&2; exit 1; fi; exit 0
    fi
    if ! alive; then show; echo "GAME CRASHED OR EXITED" >&2; exit 1; fi
    sleep 0.1
  done
  show; echo "TIMED OUT after ${TIMEOUT}s (the game is still running)" >&2; exit 1;;
stop)
  if alive; then kill "$(cat "$D/pid")" 2>/dev/null || true; fi
  if [ -f "$D/xpid" ]; then kill "$(cat "$D/xpid")" 2>/dev/null || true; fi
  rm -f "$D/pid" "$D/xpid"; echo "STOPPED $NAME";;
log) cat "$LOG";;
list) for p in "$ROOT"/*/; do [ -d "$p" ] || continue; NAME=$(basename "$p"); D="$p"; if alive; then echo "$NAME running"; else echo "$NAME stopped"; fi; done;;
*) usage; exit 2;;
esac
