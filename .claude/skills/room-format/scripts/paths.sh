#!/usr/bin/env bash
# paths.sh [--dir FOLDER] [ROOM...]   Maps every way through halls and shafts, and says which parts have no point.
#   paths.sh hall39 shaft3            rooms in android/assets/map
#   paths.sh --dir /my/drafts         all rooms of another folder, against the game's own door pieces
#   paths.sh --quick hall39          while drafting: leaves out doors in the floor and ceiling, which take longest
#   paths.sh --pairs shaft3           only put the shaft above and below every one in the game
set -euo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"; REPO="$(cd "$HERE/../../../.." && pwd)"
MAP="$REPO/android/assets/map"; DIR="$MAP"; ROOMS=()
while [ $# -gt 0 ]; do case $1 in --dir) DIR=$2; shift 2;; -h|--help) sed -n 2,6p "$0"; exit;; *) ROOMS+=("$1"); shift;; esac; done
OUT="$(mktemp -d)"; trap 'rm -rf "$OUT"' EXIT; GEN="$REPO/mapgeneration/src/main/java/com/deepfried/mapgeneration"
# Rooms.java only needs the size of a room from the game, so the game and its libraries needn't be built
mkdir -p "$OUT/com/shdwfghtr/explore"
echo 'package com.shdwfghtr.explore; public class Sector { public static final int WIDTH = 17, HEIGHT = 14; }' > "$OUT/com/shdwfghtr/explore/Sector.java"
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS # they only add noise to the report
javac -nowarn -d "$OUT" "$OUT/com/shdwfghtr/explore/Sector.java" "$GEN"/{JumpCheck,Layouts,Rooms}.java "$HERE/RoomPaths.java" "$HERE/../../soak-worlds/scripts/Jumps.java"
java -cp "$OUT" RoomPaths "$MAP" "$DIR" ${ROOMS[@]+"${ROOMS[@]}"}
