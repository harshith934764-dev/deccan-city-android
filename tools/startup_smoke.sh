#!/usr/bin/env bash
set -euo pipefail
apk="$1"
sdk="$ANDROID_HOME"
export PATH="$sdk/platform-tools:$sdk/emulator:$sdk/cmdline-tools/latest/bin:$PATH"
image='system-images;android-35;google_apis;x86_64'
if [ ! -d "$sdk/system-images/android-35/google_apis/x86_64" ]; then
  sdkmanager "$image"
fi
echo no | avdmanager create avd --force --name deccan40 --package "$image" --device pixel_5
emulator -avd deccan40 -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect -memory 2048 > /tmp/emulator40.log 2>&1 &
emulator_pid=$!
cleanup(){ adb logcat -d -s DECCAN_BOOT:I AndroidRuntime:E || true; tail -60 /tmp/emulator40.log || true; kill "$emulator_pid" 2>/dev/null || true; }
trap cleanup EXIT
timeout 150 adb wait-for-device
for i in $(seq 1 90); do
    if [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = 1 ]; then break; fi
    sleep 3
done
test "$(adb shell getprop sys.boot_completed | tr -d '\r')" = 1
adb shell input keyevent 82 || true
adb install "$apk"
adb logcat -c
adb shell am start -W -n in.theveter.deccancity/.MainActivity
sleep 3
adb shell pidof in.theveter.deccancity
adb logcat -d -s DECCAN_BOOT:I | grep 'Native launcher ready'
for i in 1 2 3; do
    adb shell uiautomator dump /sdcard/deccan.xml >/dev/null 2>&1 && break
    sleep 2
done
adb pull /sdcard/deccan.xml /tmp/deccan.xml >/dev/null
coords=$(python3 - <<'PY'
import xml.etree.ElementTree as ET,re
for node in ET.parse('/tmp/deccan.xml').iter('node'):
    if 'Compatibility 3D' in node.get('text',''):
        x,y,X,Y=map(int,re.findall(r'\d+',node.attrib['bounds']))
        print((x+X)//2,(y+Y)//2)
        break
else: raise SystemExit('Compatibility button not found')
PY
)
adb shell input tap $coords
ready=0
for i in $(seq 1 30); do
    if adb logcat -d -s DECCAN_BOOT:I | grep -q 'Game lobby ready: compatible'; then ready=1; break; fi
    sleep 2
done
test "$ready" = 1
adb shell pidof in.theveter.deccancity
echo 'ANDROID SMOKE PASS: native launcher and compatibility WebView lobby'
