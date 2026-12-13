#!/usr/bin/env bash
# Builds the production release APK and reports its size and native-library share.
# Usage: bash scripts/release-check.sh [--offline]
set -euo pipefail
cd "$(dirname "$0")/.."
GRADLE_ARGS=()
[ "${1:-}" = "--offline" ] && GRADLE_ARGS+=(--offline)

./gradlew "${GRADLE_ARGS[@]}" :app:assembleProductionRelease

APK="$(find app/build/outputs/apk/production/release -name '*.apk' | head -n1)"
if [ -z "$APK" ]; then
  echo "release-check: no production release APK found" >&2
  exit 1
fi

python3 - "$APK" <<'PY'
import sys, zipfile
apk = sys.argv[1]
z = zipfile.ZipFile(apk)
total = sum(i.compress_size for i in z.infolist())
native = sum(i.compress_size for i in z.infolist() if i.filename.startswith("lib/") and i.filename.endswith(".so"))
size = __import__("os").path.getsize(apk)
print(f"apk: {apk}")
print(f"apk size: {size / 1048576:.2f} MiB")
print(f"native libraries: {native / 1048576:.2f} MiB ({native * 100 / max(total, 1):.1f}% of compressed content)")
PY

cat <<'TXT'

Maintainer steps this script cannot do (see docs/release_readiness.md):
  [ ] publish the model release and update the catalog checksum
  [ ] device check: notification-blocked flow on Android 13+
  [ ] device check: reminder worker overnight
  [ ] sign the APK with the release key
TXT
