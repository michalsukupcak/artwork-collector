#!/usr/bin/env bash
# Opens the release build on a connected device or emulator, goes through the main pages and saves a picture of each.
# Stops with an error when a page doesn't show up or the app crashes. Usage: check-on-device.sh app-release-unsigned.apk
set -euo pipefail

app=sk.sukupcak.artworkcollector
work=$(mktemp -d)
mkdir -p screens

# A throwaway key, only for this device.
keytool -genkeypair -keystore "$work/key.jks" -storepass throwaway -alias key -keyalg RSA -validity 2 -dname CN=Test 2>/dev/null
"$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -1)/apksigner" sign --ks "$work/key.jks" --ks-pass pass:throwaway --out "$work/app.apk" "$1"
adb install -r "$work/app.apk"

screen() { adb exec-out uiautomator dump /dev/tty 2>/dev/null | tr -d '\0' || true; }
fail() {
  echo "::error::$1"
  picture failed
  screen > screens/failed.xml
  adb logcat -d > screens/log.txt || true
  echo "On the screen instead:"
  grep -oE '(text|content-desc)="[^"]+"' screens/failed.xml | uniq | head -40 || true
  echo "From the log:"
  grep -E "E AndroidRuntime|ANR in|$app" screens/log.txt | tail -30 || true
  exit 1
}
picture() { adb exec-out screencap -p > "screens/$1.png"; }

# The middle of the first thing on the screen whose text or description is or begins with $1.
place() {
  screen | grep -oE "(text|content-desc)=\"$1[^\"]*\"[^>]*bounds=\"\[[0-9]+,[0-9]+\]\[[0-9]+,[0-9]+\]\"" | head -1 |
    sed -E 's/.*bounds="\[([0-9]+),([0-9]+)\]\[([0-9]+),([0-9]+)\]"/\1 \2 \3 \4/' | awk 'NF { print int(($1 + $3) / 2), int(($2 + $4) / 2) }'
}
wait_for() {
  for _ in $(seq 30); do
    if [ -n "$(place "$1")" ]; then echo "“$1” shows"; return; fi
    sleep 1
  done
  fail "“$1” doesn't show up"
}
tap() { wait_for "$1"; adb shell input tap $(place "$1"); }

size=$(adb shell wm size | tail -1 | grep -oE '[0-9]+x[0-9]+')
middle=$((${size%x*} / 2))
height=${size#*x}
swipe_up() { adb shell input swipe $middle $((height * 3 / 4)) $middle $((height / 4)) 200; sleep 1; }

online() { adb shell dumpsys connectivity | grep "NetworkAgentInfo.*VALIDATED" > /dev/null; }
# Android 8 lets only its administrator do this, which an emulator allows.
connection() { for part in wifi data; do adb shell svc $part "$1" || adb shell su 0 svc $part "$1"; done; }
# A device that has just started takes a while to get its connection.
for _ in $(seq 30); do online && break; sleep 2; done
online || fail "The device has no connection"

adb logcat -b crash -c || true # Old Android versions sometimes refuse, and a new emulator has nothing to clear.
adb shell am start -W -n "$app/.MainActivity"
wait_for "14 painters"
sleep 6
picture 1-artists
tap "Pierre-Jacques Volaire"
wait_for "Browsing"
sleep 3
picture 2-artist
swipe_up
sleep 2
picture 3-artist-scrolled
adb shell input tap $((middle / 2 + middle / 4)) $((height / 2))
wait_for "Details"
sleep 4
picture 4-painting
# On a tablet they are open already.
if [ -z "$(place "Subject")" ]; then tap "Details"; fi
wait_for "Subject"
sleep 1
picture 5-details
adb shell am force-stop "$app"

# Without a connection it opens the saved collection.
connection disable
for _ in $(seq 15); do online || break; sleep 1; done
if online; then fail "The connection doesn't turn off"; fi
adb shell am start -W -n "$app/.MainActivity"
wait_for "14 painters"
sleep 2
picture 6-offline
tap "Gallery"
wait_for "Nothing in Gallery yet"
picture 7-gallery
tap "Timeline"
wait_for "1750"
sleep 1
picture 8-timeline
connection enable

if adb logcat -d -b crash | grep "$app" > /dev/null; then fail "The app crashed"; fi
adb shell dumpsys gfxinfo "$app" | head -40 > screens/speed.txt
echo "All pages opened."
