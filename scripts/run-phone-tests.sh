#!/usr/bin/env bash
# Runs the tests in app/src/androidTest against the real app; see docs/phone_tests.md.
#   bash scripts/run-phone-tests.sh                  on Google's ApkSim, without an emulator
#   bash scripts/run-phone-tests.sh --device SERIAL  on an emulator or phone (clears the dev app's data on it!)
#   CLASS=PinAfterRestartTest bash scripts/run-phone-tests.sh   one class only
# Every class starts with an empty app and every test method runs in a new process, so that the methods of a
# class are steps with a real restart in between.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."

app=com.arduia.expense.dev
runner=$app.test/androidx.test.runner.AndroidJUnitRunner
apks=app/build/outputs/apk
out=build/phone-tests
step_timeout=120

serial=
case "${1:-}" in
  '') ;;
  --device) serial=${2:?--device needs a serial, see: adb devices} ;;
  *) sed -n '2,7p' "$0"; exit 2 ;;
esac

rm -rf "$out"
mkdir -p "$out"

./gradlew --console=plain :app:assembleDevDebug :app:assembleDevDebugAndroidTest

sdk=$(sed -n 's/^sdk\.dir=//p' local.properties 2>/dev/null || true)
adb=${sdk:-${ANDROID_HOME:-}}/platform-tools/adb
[ -x "$adb" ] || adb=$(command -v adb)

start_apksim() {
  local cli=${APKSIM_CLI:-$HOME/.cache/proexpense/android} port=${APKSIM_PORT:-5601} platform
  case "$(uname -s) $(uname -m)" in
    'Linux x86_64') platform=linux_x86_64 ;;
    'Darwin arm64') platform=darwin_arm64 ;;
    *) echo "ApkSim needs Linux x86_64 or an Apple Silicon Mac; use --device SERIAL." >&2; exit 2 ;;
  esac
  if [ ! -x "$cli" ]; then
    mkdir -p "$(dirname "$cli")"
    curl -fsSL --retry 3 "https://dl.google.com/android/cli/latest/$platform/android" -o "$cli.part"
    chmod +x "$cli.part"
    mv "$cli.part" "$cli"
  fi
  export ANDROID_CLI_APKSIM=1
  # The first call downloads ApkSim itself (about 320 MB).
  "$cli" --no-metrics apksim -- version </dev/null | tee "$out/apksim-version.txt"
  set -m # The CLI starts further processes; as one group they can be stopped together.
  "$cli" --no-metrics apksim -- adbd --port "$port" --instance proexpense-tests --headless \
    </dev/null >"$out/apksim.log" 2>&1 &
  apksim=$!
  set +m
  serial=127.0.0.1:$port
  trap '"$adb" disconnect "$serial" >/dev/null 2>&1 || true; kill -- "-$apksim" 2>/dev/null || true' EXIT
  for _ in $(seq 30); do
    "$adb" connect "$serial" >/dev/null 2>&1 || true
    [ "$("$adb" -s "$serial" get-state 2>/dev/null)" = device ] && return
    sleep 1
  done
  echo "ApkSim did not start:" >&2
  tail -20 "$out/apksim.log" >&2
  exit 1
}

[ -n "$serial" ] || start_apksim
limit=()
command -v timeout >/dev/null && limit=(timeout "$step_timeout") # not on every Mac
phone() { "$adb" -s "$serial" "$@" </dev/null; }

phone install -r "$apks/dev/debug/app-dev-debug.apk"
phone install -r "$apks/androidTest/dev/debug/app-dev-debug-androidTest.apk"

only=()
[ -z "${CLASS:-}" ] || only=(-e class "com.arduia.expense.$CLASS")
# The runner names its tests in the order in which it would run them.
phone shell am instrument -w -r -e log true ${only[@]+"${only[@]}"} "$runner" | tr -d '\r' >"$out/tests.txt"
tests=$(awk -F= '/STATUS: class=/{c=$2} /STATUS: test=/{t=$2} /STATUS_CODE: 1$/{print c "#" t}' "$out/tests.txt")
[ -n "$tests" ] || { echo "No tests found:" >&2; cat "$out/tests.txt" >&2; exit 1; }

failed=0
previous=
for test in $tests; do
  class=${test%#*}
  phone shell am force-stop "$app"
  if [ "$class" != "$previous" ]; then
    phone shell pm clear "$app" >/dev/null
    previous=$class
  fi
  log=$out/${test##*.}.txt
  started=$SECONDS
  ${limit[@]+"${limit[@]}"} "$adb" -s "$serial" shell am instrument -w -e class "'$test'" "$runner" \
    </dev/null >"$log" 2>&1 || true
  # am instrument exits 0 for a failed test as well.
  if grep -q '^OK (1 test)' "$log"; then
    echo "PASS  ${test##*.}  $((SECONDS - started))s"
  else
    echo "FAIL  ${test##*.}  $((SECONDS - started))s"
    head -40 "$log"
    failed=$((failed + 1))
  fi
done

echo "$(wc -w <<<"$tests" | tr -d ' ') tests, $failed failed; output in $out"
[ "$failed" -eq 0 ]
