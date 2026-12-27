#!/usr/bin/env bash
# Install, open, visit each page, and fail if the app crashed.
set -eu
PKG=io.github.nnafis007.easyphone
mkdir -p shots
shot() { sleep 2; adb exec-out screencap -p > "shots/$1.png"; }
adb install -r apk/*.apk
adb shell pm grant $PKG android.permission.CALL_PHONE
adb shell pm grant $PKG android.permission.READ_CONTACTS
adb shell appops set $PKG WRITE_SETTINGS allow
adb logcat -c
adb shell cmd package set-home-activity $PKG/.HomeActivity
adb shell input keyevent KEYCODE_HOME
shot 1-calls
adb shell input swipe 900 1000 150 1000 150
shot 2-videos
adb shell input swipe 900 1000 150 1000 150
shot 3-settings
adb shell input keyevent KEYCODE_HOME
adb shell input tap 540 550
shot 4-people
if adb logcat -d -b crash | grep -q "$PKG"; then adb logcat -d -b crash; exit 1; fi
adb shell pidof $PKG
