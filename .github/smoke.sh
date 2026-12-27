#!/usr/bin/env bash
# Install, fill with sample data, visit every page, and fail if the app crashed.
set -eu
PKG=io.github.nnafis007.easyphone
DATA=/data/data/$PKG
mkdir -p shots
shot() { sleep "${2:-3}"; adb exec-out screencap -p > "shots/$1.png"; }
tap() { python3 .github/tap.py "$1"; }
home() { adb shell input keyevent KEYCODE_HOME; sleep 2; }
load() {
  adb shell am force-stop $PKG
  adb push "seed-$1.xml" $DATA/shared_prefs/easyphone.xml
  adb shell "chown -R \$(stat -c %u:%g $DATA) $DATA/shared_prefs $DATA/files; restorecon -R $DATA"
  home
}
python3 .github/seed.py
curl -sfL -o thumb.jpg https://i.ytimg.com/vi/aqz-KE-bpKQ/hqdefault.jpg || true
adb root; sleep 3; adb wait-for-device
adb install -r apk/*.apk
adb shell pm grant $PKG android.permission.CALL_PHONE
adb shell pm grant $PKG android.permission.READ_CONTACTS
adb shell appops set $PKG WRITE_SETTINGS allow
adb logcat -c
# A freshly booted emulator can refuse this for a few seconds.
for try in 1 2 3 4 5 6; do
  adb shell cmd package set-home-activity $PKG/.HomeActivity && break
  [ "$try" = 6 ] && exit 1
  sleep 10
done
home
adb shell mkdir -p $DATA/shared_prefs $DATA/files
if [ -s thumb.jpg ]; then adb push thumb.jpg $DATA/files/pic_101.jpg; fi

load en
shot 01-call
tap Phone;            shot 02-phone-people
home; tap WhatsApp;   sleep 2; tap Salma; shot 03-whatsapp-person
home
adb shell input swipe 900 1200 150 1200 150
shot 04-videos
tap "Big Buck Bunny"; shot 05-player 15
adb shell input keyevent KEYCODE_BACK; sleep 2
tap Settings;         shot 06-settings
tap Flashlight; sleep 1; tap "Ring loudly"; sleep 1
tap Wi-Fi;            shot 07-wifi
home; tap Settings; sleep 1
tap "Family settings"; sleep 2
adb shell input text 1234; tap OK
shot 08-family
tap Rahim;            shot 09-edit-person
home; tap Phone; sleep 2; tap Rahim; shot 10-calling 5
adb shell input keyevent KEYCODE_ENDCALL; sleep 2

load bn
shot 11-bangla-call
adb shell input swipe 900 1200 150 1200 150; sleep 1
adb shell input swipe 900 1200 150 1200 150
shot 12-bangla-settings

adb logcat -d > shots/logcat.txt
if adb logcat -d -b crash | grep -q "$PKG"; then adb logcat -d -b crash; exit 1; fi
adb shell pidof $PKG
