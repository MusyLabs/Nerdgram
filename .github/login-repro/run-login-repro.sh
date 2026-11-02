#!/bin/sh
# Nerdgram login + bug reproduction (TEST account only).
# Runs inside reactivecircus/android-emulator-runner; everything lives here
# because the runner executes `script:` line-by-line in separate shells.
# Phone inputs come from workflow dispatch inputs via env (never echoed,
# never written to git). The SMS code arrives via .github/login-repro/code.txt
# on dev (polled below) and is deleted right after use.
set -u
mkdir -p caps login-steps

dump_to() {
  adb shell uiautomator dump /sdcard/window_dump.xml > /dev/null 2>&1
  adb pull /sdcard/window_dump.xml "$1" > /dev/null 2>&1
}

cap() {
  adb exec-out screencap -p > "login-steps/$1.png" 2>/dev/null || true
  dump_to "login-steps/$1.xml"
}

tap_text() {
  dump_to /tmp/dump.xml
  if python3 .github/login-repro/ui-tap.py /tmp/dump.xml "$1"; then
    return 0
  fi
  sleep 5
  dump_to /tmp/dump.xml
  if python3 .github/login-repro/ui-tap.py /tmp/dump.xml "$1"; then
    return 0
  fi
  cap "fail-$2"
  return 1
}

# Best-effort: PUT a small marker file to dev via the job token.
api_put() {
  python3 - "$1" "$2" <<'PYEOF' || true
import sys, os, json, base64, urllib.request
name, content = sys.argv[1], sys.argv[2]
url = f"https://api.github.com/repos/akharindefa-bot/Nerdgram/contents/.github/login-repro/{name}"
data = json.dumps({"message": f"login-repro marker {name}", "content": base64.b64encode(content.encode()).decode(), "branch": "dev"}).encode()
req = urllib.request.Request(url, data=data, method="PUT",
    headers={"Authorization": f"Bearer {os.environ['GITHUB_TOKEN']}", "Accept": "application/vnd.github+json", "User-Agent": "nerdgram-login-repro"})
try:
    with urllib.request.urlopen(req) as r:
        print("api_put", name, r.status)
except Exception as e:
    print("api_put FAILED", name, e)
PYEOF
}

# Best-effort: DELETE a file from dev via the job token (needs its SHA).
api_delete() {
  python3 - "$1" <<'PYEOF' || true
import sys, os, json, urllib.request
name = sys.argv[1]
base = f"https://api.github.com/repos/akharindefa-bot/Nerdgram/contents/.github/login-repro/{name}"
hdr = {"Authorization": f"Bearer {os.environ['GITHUB_TOKEN']}", "Accept": "application/vnd.github+json", "User-Agent": "nerdgram-login-repro"}
try:
    with urllib.request.urlopen(urllib.request.Request(base + "?ref=dev", headers=hdr)) as r:
        sha = json.load(r)["sha"]
    data = json.dumps({"message": f"login-repro delete {name}", "sha": sha, "branch": "dev"}).encode()
    req = urllib.request.Request(base, data=data, method="DELETE", headers=hdr)
    with urllib.request.urlopen(req) as r:
        print("api_delete", name, r.status)
except Exception as e:
    print("api_delete FAILED", name, e)
PYEOF
}

echo "login_start_epoch=$(date +%s)" > manifest.txt

# 1. Reassemble + install (same parts as the verified smoke test)
cat .github/smoke-apk/part* > /tmp/app.apk
SIZE=$(stat -c%s /tmp/app.apk)
echo "Reassembled APK size: $SIZE (expected 51529983)"
if [ "$SIZE" != "51529983" ]; then echo "ERROR: size mismatch"; exit 1; fi
adb install -r /tmp/app.apk
adb logcat -c
adb logcat -v threadtime > logcat.txt 2>/dev/null &
LOGCAT_PID=$!
adb shell monkey -p ir.pouyatx.nerdgram -c android.intent.category.LAUNCHER 1
sleep 15
cap 01-launched

# 2. Wait for intro (up to 180s), dismissing system ANR dialogs ("Process
# system isn't responding" can cover the screen on a loaded emulator) and
# relaunching the app if it never came to foreground.
i=0
STARTED=0
while [ $i -lt 36 ]; do
  dump_to /tmp/dump.xml
  echo "loop $i app pid: $(adb shell pidof ir.pouyatx.nerdgram 2>/dev/null || echo none)"
  if grep -q "keeps stopping" /tmp/dump.xml; then
    cap 02-crashed; echo "ERROR: app crashed on launch (keeps stopping dialog)"; kill $LOGCAT_PID 2>/dev/null || true; exit 1
  elif grep -q "isn't responding" /tmp/dump.xml; then
    python3 .github/login-repro/ui-tap.py /tmp/dump.xml "Wait" || true
    sleep 5
  elif grep -q "Start Messaging" /tmp/dump.xml; then
    if python3 .github/login-repro/ui-tap.py /tmp/dump.xml "Start Messaging"; then STARTED=1; break; fi
    sleep 5
  else
    if [ $((i % 3)) -eq 0 ]; then
      adb shell monkey -p ir.pouyatx.nerdgram -c android.intent.category.LAUNCHER 1 > /dev/null 2>&1 || true
    fi
    sleep 5
  fi
  i=$((i+1))
done
if [ "$STARTED" != "1" ]; then cap 02-start-fail; echo "ERROR: Start Messaging not found after 180s"; exit 1; fi
sleep 3
cap 02-start-messaging

# 3. Country picker: tap the country row, search, pick.
if ! tap_text "United States" 03-country; then
  echo "WARN: United States row not found, trying topmost row"
  if ! tap_text "__TOPROW__" 03-country-top; then echo "ERROR: country row not found"; exit 1; fi
fi
sleep 2
cap 03-country-picker
if ! tap_text "Search" 03-search; then echo "ERROR: country search field not found"; exit 1; fi
adb shell input text "$PHONE_COUNTRY_NAME"
sleep 2
if ! tap_text "$PHONE_COUNTRY_NAME" 03-pick; then echo "ERROR: country result not found"; exit 1; fi
sleep 2
cap 04-country-picked

# 4. Phone field + number + Next
if ! tap_text "__EDIT__" 05-phone; then
  if ! tap_text "Phone number" 05-phone-text; then echo "ERROR: phone field not found"; exit 1; fi
fi
adb shell input text "$PHONE_NATIONAL_NUMBER"
sleep 1
cap 05-number-entered
if ! tap_text "Next" 06-next; then echo "ERROR: Next button not found"; exit 1; fi
sleep 3
cap 06-after-next
api_put "code-needed.txt" "epoch=$(date +%s) run=$GITHUB_RUN_ID"

# 5. Wait for SMS code file (poll every 15s, up to 10 min)
CODE=""
i=0
while [ $i -lt 40 ]; do
  git fetch --depth=1 origin dev > /dev/null 2>&1 || true
  CODE=$(git show FETCH_HEAD:.github/login-repro/code.txt 2>/dev/null | tr -d ' \n\r' || true)
  if [ -n "$CODE" ]; then break; fi
  sleep 15
  i=$((i+1))
done
if [ -z "$CODE" ]; then echo "ERROR: no SMS code received in 10 min"; cap 07-no-code; exit 1; fi
echo "code received, deleting marker best-effort"
api_delete "code.txt"

# 6. Enter code
if ! tap_text "__EDIT__" 08-code-field; then
  if ! tap_text "Code" 08-code-text; then echo "ERROR: code field not found"; exit 1; fi
fi
adb shell input text "$CODE"
sleep 3
cap 08-code-entered

# 7. Wait for chat list (up to 120s)
i=0
LOGIN_DONE=""
while [ $i -lt 24 ]; do
  dump_to /tmp/dump.xml
  if grep -q "Search" /tmp/dump.xml; then LOGIN_DONE=$(date +%s); break; fi
  if grep -qi "Two-Step Verification\|Enter your password" /tmp/dump.xml; then
    cap 09-twofa; echo "ERROR: 2FA password screen appeared"; exit 1
  fi
  sleep 5
  i=$((i+1))
done
if [ -z "$LOGIN_DONE" ]; then cap 09-no-login; echo "ERROR: chat list not reached"; exit 1; fi
echo "login_done_epoch=$LOGIN_DONE" >> manifest.txt
api_put "ready.txt" "login_done_epoch=$LOGIN_DONE run=$GITHUB_RUN_ID"
cap 09-logged-in

# 8. Capture phase: 15 min of logcat + screencaps/dumps
echo "repro_start_epoch=$(date +%s)" >> manifest.txt
END=$(( $(date +%s) + 900 ))
OPENED=0
N=0
while [ $(date +%s) -lt $END ]; do
  EPOCH=$(date +%s)
  adb exec-out screencap -p > "caps/cap_$EPOCH.png" 2>/dev/null || true
  dump_to "caps/cap_$EPOCH.xml"
  if [ "$OPENED" = "0" ] && grep -q "repro ping" "caps/cap_$EPOCH.xml" 2>/dev/null; then
    if python3 .github/login-repro/ui-tap.py "caps/cap_$EPOCH.xml" "repro ping"; then OPENED=1; fi
  fi
  sleep 3
  N=$((N+1))
done
kill $LOGCAT_PID 2>/dev/null || true
echo "repro_end_epoch=$(date +%s)" >> manifest.txt
echo "caps_taken=$N opened=$OPENED" >> manifest.txt
echo "DONE"
