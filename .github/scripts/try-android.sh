#!/usr/bin/env bash
# try-android.sh APK PICTURE   Installs the game on a pretend phone and fails if it closes within half a minute.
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
sleep 30
"$ADB" exec-out screencap -p > "$PICTURE"
if "$ADB" shell pidof $APP && ! "$ADB" logcat -d | grep -q "FATAL EXCEPTION"; then
  echo "OPENS: the game kept running for 30 seconds"
else
  echo "FAILED: the game closed"; "$ADB" logcat -d | grep -E "AndroidRuntime|libc|DEBUG" | tail -60; exit 1
fi
