#!/usr/bin/env bash
# Pro Expense — fill ~/.gradle, ~/.m2 (Robolectric runtime jars) and ~/.konan once, so later builds
# reuse them instead of downloading again. For a cloud environment's setup script, whose result is
# saved and reused by new sessions. See docs/dependency_downloads.md.
#
# Usage: bash scripts/warm-gradle-cache.sh [attempts]   (default 3; each keeps what it downloaded)
set -uo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$REPO_ROOT" || exit 1
ATTEMPTS="${1:-3}"

# Name only root groups and :app here: a module that is renamed or missing on some branch makes
# Gradle stop before it downloads anything. The two tests use every Android runtime in the suite.
TASKS=(
  verifyStyle
  verifyIosCompat
  :app:assembleDevDebug
  :app:testDevDebugUnitTest --tests '*RowInsetsTest' --tests '*PinOverlayClickThroughTest'
)

if [[ ! -f local.properties && -z "${ANDROID_HOME:-}" ]]; then
  bash scripts/setup-android-toolchain.sh || exit 1
fi

for ((i = 1; i <= ATTEMPTS; i++)); do
  if ./gradlew --console=plain --quiet --continue "${TASKS[@]}"; then
    echo "==> Gradle cache is warm"
    exit 0
  fi
  echo "==> Attempt $i of $ATTEMPTS failed" >&2
  ((i < ATTEMPTS)) && sleep 30
done

echo "==> Cache is only partly warm: the Gradle error above says why" >&2
exit 1
