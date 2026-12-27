#!/usr/bin/env bash
# Install, fill with sample data, visit every page, and fail if the app crashed.
set -eu
PKG=io.github.nnafis007.easyphone
DATA=/data/data/$PKG
mkdir -p shots
shot() { sleep "${2:-3}"; adb exec-out screencap -p > "shots/$1.png"; }
tap() { python3 .github/tap.py "$@"; }
home() { adb shell input keyevent KEYCODE_HOME; sleep 2; }
load() {
  adb shell am force-stop $PKG
  adb push "seed-$1.xml" $DATA/shared_prefs/easyphone.xml
  adb shell "chown -R \$(stat -c %u:%g $DATA) $DATA/shared_prefs $DATA/files; restorecon -R $DATA"
  home
}
python3 .github/seed.py
while read -r id v; do curl -sfL -o "pic_$id.jpg" "https://i.ytimg.com/vi/$v/hqdefault.jpg" || rm -f "pic_$id.jpg"; done < films.txt
adb root; sleep 3; adb wait-for-device
adb install given/EasyPhone-1.0.apk
adb install -r apk/*.apk && echo "UPDATE OVER 1.0 OK"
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
for f in pic_*.jpg; do [ -s "$f" ] && adb push "$f" $DATA/files/; done

load en
shot 01-call
tap Phone;            shot 02-phone-people
home; tap WhatsApp;   sleep 2; tap Salma; shot 03-whatsapp-person

# WhatsApp calls, against the stand-in chat app. Each person has a different button layout.
adb install -r standin/*.apk
adb shell settings put secure enabled_accessibility_services $PKG/$PKG.CallHelper
adb shell settings put secure accessibility_enabled 1
wacall() {  # person, button, expected log line
  home; tap WhatsApp; sleep 2; tap "$1"; sleep 2
  adb logcat -c
  tap "$2" 4   # reading the screen pauses the helper, so give it time to come back
  sleep 9
  adb logcat -d -s FAKECHAT | grep -q "$3" || { echo "FAILED: $1 $2"; adb logcat -d -s FAKECHAT CallHelper AndroidRuntime; sleep 8; adb shell cat $DATA/shared_prefs/easyphone.xml; adb exec-out screencap -p > shots/failed.png; exit 1; }
  if adb logcat -d -s FAKECHAT | grep -q WRONG; then echo "Pressed something else for $1"; exit 1; fi
  [ "$(adb logcat -d -s FAKECHAT | grep -c CALL)" = 1 ]
  echo "PASSED: $1 $2"
}
wacall Rahim  "Call"       "CALL voice 8801700000001"
wacall Rahim  "Video call" "CALL video 8801700000001"
wacall Salma  "Call"       "CALL voice 8801700000002"
wacall Salma  "Video call" "CALL video 8801700000002"
wacall Tanvir "Call"       "CALL voice 8801700000003"
wacall Tanvir "Video call" "CALL video 8801700000003"
shot 13-whatsapp-stand-in
# Nobody asked for a call: opening a chat directly must not start one.
adb logcat -c
adb shell am start -a android.intent.action.VIEW -d https://wa.me/8801700000001 com.whatsapp; sleep 8
if adb logcat -d -s FAKECHAT | grep -qE 'CALL|WRONG'; then echo "Helper acted on its own"; exit 1; fi
# No call button: must stop, explain, and leave a report.
home; tap WhatsApp; sleep 2; tap Karim; sleep 2; adb logcat -c; tap Call 4; sleep 18
if adb logcat -d -s FAKECHAT | grep -qE 'CALL|WRONG'; then exit 1; fi
home; adb shell input swipe 540 1500 540 500 200; shot 14-app-drawer
adb shell input swipe 540 700 540 1700 200; sleep 2
tap Contacts;         shot 15-contacts 6
home; tap Messenger;  shot 18-messenger-people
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
tap "Right square"; shot 16-choose-square
adb shell input keyevent KEYCODE_BACK; sleep 1
tap Rahim;            shot 09-edit-person
home; tap Phone; sleep 2; tap Rahim; shot 10-calling 5
adb shell input keyevent KEYCODE_ENDCALL; sleep 2

home; tap Settings; sleep 1; tap 'Family settings'; sleep 2; adb shell input text 1234; tap OK; sleep 2
for i in 1 2 3; do adb shell input swipe 540 1900 540 400 200; sleep 1; done; sleep 1
tap 'Last WhatsApp call'; shot 17-call-report

load bn
shot 11-bangla-call
adb shell input swipe 900 1200 150 1200 150; sleep 1
adb shell input swipe 900 1200 150 1200 150
shot 12-bangla-settings

adb logcat -d > shots/logcat.txt
if adb logcat -d -b crash | grep -q "$PKG"; then adb logcat -d -b crash; exit 1; fi
adb shell pidof $PKG
adb shell cat $DATA/shared_prefs/easyphone.xml | grep -o 'Call button not found[^<]*' | head -12
