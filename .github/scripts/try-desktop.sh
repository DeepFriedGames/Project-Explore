#!/usr/bin/env bash
# try-desktop.sh ZIP   Opens the download as a player would, with the Java inside it and no saves, and fails if the
# game doesn't get as far as the star map, or freezes there. Works in Windows' Git Bash and on Linux, with a pretend
# screen that keeps its picture in a folder:
#   export SCREEN=$(mktemp -d); xvfb-run -a -s "-screen 0 1280x720x24 -fbdir $SCREEN" try-desktop.sh ZIP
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
trap 'kill -KILL $GAME 2>/dev/null || true' EXIT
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

# The star and its planets always move, so pictures taken a few seconds apart have to differ
case "$(uname)" in
  Linux) look() { md5sum < "${SCREEN:?}/Xvfb_screen0"; };;
  *) look() {   # only the middle of the screen: the clock in the corner always moves
       powershell -NoProfile -Command "
         Add-Type -AssemblyName System.Windows.Forms, System.Drawing
         \$s = [System.Windows.Forms.Screen]::PrimaryScreen.Bounds
         \$b = New-Object System.Drawing.Bitmap \$s.Width, \$s.Height
         [System.Drawing.Graphics]::FromImage(\$b).CopyFromScreen(0, 0, 0, 0, \$b.Size)
         \$b.Save('$(cygpath -w "${PICTURE:?}")')
         \$middle = New-Object System.Drawing.Rectangle (\$s.Width / 2 - 100), (\$s.Height / 2 - 100), 200, 200
         \$b.Clone(\$middle, \$b.PixelFormat).Save('$(cygpath -w "$D/middle.bmp")', [System.Drawing.Imaging.ImageFormat]::Bmp)" > /dev/null
       md5sum < "$D/middle.bmp"
     };;
esac
pictures=""
for _ in 1 2 3 4; do pictures+="$(look)"$'\n'; sleep 2; done
different=$(printf %s "$pictures" | sort -u | wc -l)
if [ "$different" -lt 3 ]; then fail "the star map stands still: $different different picture(s) out of 4"; fi
echo "OPENS: $(basename "$ZIP") reached the star map, which keeps moving"
