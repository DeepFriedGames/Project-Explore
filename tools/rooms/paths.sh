#!/usr/bin/env bash
# paths.sh [--dir FOLDER] [ROOM...]   Maps every way through halls and shafts, and says which parts have no point.
#   paths.sh acid-crumble shaft3      rooms in android/assets/map
#   paths.sh --dir /my/drafts         all rooms of another folder, against the game's own door pieces
#   paths.sh --quick acid-crumble    while drafting: leaves out doors in the floor and ceiling, which take longest
#   paths.sh --pairs shaft3           only put the shaft above and below every one in the game
set -euo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"; REPO="$(cd "$HERE/../.." && pwd)"
MAP="$REPO/android/assets/map"; DIR="$MAP"; ROOMS=()
while [ $# -gt 0 ]; do case $1 in --dir) DIR=$2; shift 2;; -h|--help) sed -n 2,6p "$0"; exit;; *) ROOMS+=("$1"); shift;; esac; done
OUT="$(mktemp -d)"; trap 'rm -rf "$OUT"' EXIT; GEN="$REPO/mapgeneration/src/main/java/com/deepfried/mapgeneration"
# check_rooms.py reads the rooms and the legend, and writes them as plain text. These three stand in for the game's own
# classes, so the game and its libraries needn't be built
python3 "$HERE/check_rooms.py" --plain "$OUT/map"; python3 "$HERE/check_rooms.py" --dir "$DIR" --plain "$OUT/rooms"
STUBS="$OUT/com/shdwfghtr/explore"; mkdir -p "$STUBS"
echo 'package com.shdwfghtr.explore; public class Sector { public static final int WIDTH = 17, HEIGHT = 14; }' > "$STUBS/Sector.java"
SOLID="$(python3 "$HERE/check_rooms.py" --solid)"
echo "package com.shdwfghtr.explore; public class Tile { public static boolean isSolid(char c) { return \"${SOLID//\\/\\\\}\".indexOf(c) >= 0; } }" > "$STUBS/Tile.java"
cat > "$STUBS/RoomFile.java" <<'JAVA'
package com.shdwfghtr.explore;
public class RoomFile {
    public final char[][] tiles = new char[Sector.HEIGHT][];
    public final int doors = 15; // RoomPaths reads them itself
    public final String group;
    public RoomFile(String name, java.io.Reader reader) {
        java.util.Scanner lines = new java.util.Scanner(reader);
        for (int y = 0; y < tiles.length; y++) tiles[y] = lines.nextLine().toCharArray();
        lines.nextLine(); group = lines.nextLine();
    }
}
JAVA
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS # they only add noise to the report
javac -nowarn -d "$OUT" "$STUBS"/*.java "$GEN"/{JumpCheck,Layouts,Rooms}.java "$HERE/RoomPaths.java" "$HERE/Jumps.java"
java -cp "$OUT" RoomPaths "$OUT/map" "$OUT/rooms" ${ROOMS[@]+"${ROOMS[@]}"}
