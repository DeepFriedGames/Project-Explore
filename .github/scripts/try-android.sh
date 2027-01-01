#!/usr/bin/env bash
# try-android.sh APK PICTURE   Installs the game on a pretend phone and fails if it closes within 40 seconds,
# freezes, or has a sky behind the star map that isn't dark.
# Needs ANDROID_HOME, and a computer that can run the emulator (KVM).
set -euo pipefail
APK="$1"; PICTURE="$2"; APP=com.shdwfghtr.explore; IMAGE="system-images;android-30;default;x86_64"
TOOLS="$ANDROID_HOME/cmdline-tools/latest/bin"; ADB="$ANDROID_HOME/platform-tools/adb"
export ANDROID_AVD_HOME="$HOME/.android/avd"; mkdir -p "$ANDROID_AVD_HOME"   # or the two tools look in different places
(yes 2> /dev/null || true) | "$TOOLS/sdkmanager" --install emulator platform-tools "$IMAGE" > /dev/null
echo no | "$TOOLS/avdmanager" create avd --force --name phone --package "$IMAGE" > /dev/null
"$ANDROID_HOME/emulator/emulator" -avd phone -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect > emulator.log 2>&1 &
trap '"$ADB" emu kill > /dev/null 2>&1 || true' EXIT
timeout 300 "$ADB" wait-for-device shell 'while [ "$(getprop sys.boot_completed)" != 1 ]; do sleep 2; done' || { tail -20 emulator.log; exit 1; }

"$ADB" install "$APK"
"$ADB" logcat -c
"$ADB" shell am start -W -n $APP/.AndroidLauncher
# Space has to stay dark. Its glow comes and goes in 36 seconds, and once turned the whole sky white for half of them
bright=""; pictures=""; raw="$(mktemp)"
for _ in $(seq 8); do
  sleep 5
  # the first dot of the screen, after the 16 bytes in front of the picture: red, green and blue
  "$ADB" exec-out screencap > "$raw"
  dot=$(od -An -tu1 -j16 -N3 "$raw" 2> /dev/null || true)
  echo "Top left corner:$dot"
  if [ -z "$dot" ]; then echo "FAILED: no picture of the screen"; exit 1; fi
  for part in $dot; do if [ "$part" -gt 80 ]; then bright=1; fi; done
  pictures+="$(md5sum < "$raw")"$'\n'
done
"$ADB" exec-out screencap -p > "$PICTURE"
if [ -n "$bright" ]; then echo "FAILED: the sky behind the star map isn't dark"; exit 1; fi
# the star and its planets always move, so nearly every picture has to be a new one
different=$(printf %s "$pictures" | sort -u | wc -l)
if [ "$different" -lt 6 ]; then echo "FAILED: the game stands still: $different different picture(s) out of 8"; exit 1; fi
"$ADB" logcat -d > phone.log
if "$ADB" shell pidof $APP && ! grep -q "FATAL EXCEPTION" phone.log; then
  echo "OPENS: the game kept running for 40 seconds, kept moving, and its sky stayed dark"
else
  echo "FAILED: the game closed"; grep -E "AndroidRuntime|libc|DEBUG" phone.log | tail -60; exit 1
fi
