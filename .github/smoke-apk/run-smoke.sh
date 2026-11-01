#!/bin/sh
# Emulator smoke test for the verified server APK.
# NOTE: reactivecircus/android-emulator-runner executes the workflow `script`
# input line-by-line, each line in its own `sh -c` process, so shell variables
# do NOT survive between lines. That is why this whole test lives in one file
# instead of inline in the workflow.
set -u
cat .github/smoke-apk/part* > /tmp/app.apk
SIZE=$(stat -c%s /tmp/app.apk)
echo "Reassembled APK size: $SIZE (expected 51881936)"
if [ "$SIZE" != "51881936" ]; then
  echo "ERROR: size mismatch, reassembly failed"
  exit 1
fi
adb install -r /tmp/app.apk
adb logcat -c
adb shell monkey -p ir.pouyatx.nerdgram -c android.intent.category.LAUNCHER 1
sleep 30
adb logcat -d > logcat.txt || true
if grep -q "FATAL EXCEPTION" logcat.txt; then
  echo "FATAL EXCEPTION found in logcat:"
  grep -A 30 "FATAL EXCEPTION" logcat.txt | head -60
  exit 1
fi
PID=$(adb shell pidof ir.pouyatx.nerdgram || true)
echo "App PID: $PID"
if [ -z "$PID" ]; then
  echo "ERROR: app process ir.pouyatx.nerdgram is not alive after 30s"
  exit 1
fi
echo "Smoke test PASSED: app installed, launched, no FATAL EXCEPTION, process alive"
