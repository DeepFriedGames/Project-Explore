#!/usr/bin/env bash
# try-desktop.sh ZIP   Opens the download as a player would, with the Java inside it and no saves, and fails if the
# game doesn't get as far as the star map. Works on Linux (needs a screen, such as xvfb-run) and in Windows' Git Bash.
set -euo pipefail
ZIP="$(realpath "$1")"; D="$(mktemp -d)"; cd "$D"; mkdir home
if command -v unzip > /dev/null; then unzip -q "$ZIP"; else 7z x "$ZIP" > /dev/null; fi   # Windows only has 7z
case "$(uname)" in
  Linux) EXE="$D/ProjectExplore/bin/ProjectExplore"; HOME_FOLDER="$D/home"; CLEAN_PATH=/nowhere;;
  *) EXE="$D/ProjectExplore/ProjectExplore.exe"; HOME_FOLDER="$(cygpath -m "$D/home")"; CLEAN_PATH="$PATH"
     # GitHub's Windows has no graphics card. MESA is a folder with drivers that draw without one, only for this test
     if [ -n "${MESA:-}" ]; then cp "$MESA"/*.dll "$D/ProjectExplore/"; fi;;
esac
PATH="$CLEAN_PATH" JAVA_HOME="" JAVA_TOOL_OPTIONS="-Duser.home=$HOME_FOLDER" "$EXE" > log.txt 2>&1 &
GAME=$!
trap 'kill $GAME 2>/dev/null || true' EXIT
fail() { echo "FAILED: $1"; cat log.txt; exit 1; }

# the game writes this file when everything is loaded, just before it shows the star map
for _ in $(seq 60); do
  if [ -s home/.prefs/data ]; then break; fi
  kill -0 $GAME 2>/dev/null || fail "the game closed while it was starting"
  sleep 1
done
[ -s home/.prefs/data ] || fail "the star map didn't open within a minute"
sleep 10
kill -0 $GAME 2>/dev/null || fail "the game closed on the star map"
if grep -q "Exception in thread" log.txt; then fail "the game reported an error"; fi
if [ -n "${PICTURE:-}" ]; then powershell -NoProfile -Command "
  Add-Type -AssemblyName System.Windows.Forms, System.Drawing
  \$s = [System.Windows.Forms.Screen]::PrimaryScreen.Bounds
  \$b = New-Object System.Drawing.Bitmap \$s.Width, \$s.Height
  [System.Drawing.Graphics]::FromImage(\$b).CopyFromScreen(0, 0, 0, 0, \$b.Size)
  \$b.Save('$(cygpath -w "$PICTURE")')" || echo "::warning::No picture of the screen"; fi
echo "OPENS: $(basename "$ZIP") reached the star map and kept running"
