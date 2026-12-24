#!/usr/bin/env bash
set -euo pipefail
mkdir -p diagnostics
export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$PATH"
if [[ ! -e /dev/kvm ]]; then echo 'KVM unavailable on this runner' | tee diagnostics/install.txt; exit 1; fi
sudo chmod a+rw /dev/kvm
printf 'no\n' | avdmanager create avd --force --name soro_smoke --package 'system-images;android-36;google_apis;x86_64'
emulator -avd soro_smoke -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect > diagnostics/emulator.log 2>&1 &
emu_pid=$!
cleanup() {
  adb logcat -d -t 2000 > diagnostics/logcat.txt 2>&1 || true
  adb emu kill >/dev/null 2>&1 || true
  kill "$emu_pid" 2>/dev/null || true
}
trap cleanup EXIT
ready=0
for i in $(seq 1 150); do
  if [[ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)" == 1 ]]; then ready=1; break; fi
  if ! kill -0 "$emu_pid" 2>/dev/null; then break; fi
  sleep 4
done
if [[ "$ready" != 1 ]]; then echo 'Emulator did not boot' | tee diagnostics/install.txt; exit 1; fi
adb shell input keyevent 82 || true
adb install dist/SoroIndex.apk 2>&1 | tee diagnostics/install.txt
grep -q '^Success' diagnostics/install.txt
adb logcat -c
adb shell am start -W -n ir.soroindex.app/.MainActivity | tee diagnostics/launch.txt
grep -q 'Status: ok' diagnostics/launch.txt
sleep 8
adb shell pidof ir.soroindex.app | tee diagnostics/process.txt
test -s diagnostics/process.txt
adb exec-out screencap -p > diagnostics/screen.png
printf 'Clean installation and launch passed. This is not a Play Protect reputation check.\n' | tee -a diagnostics/install.txt
