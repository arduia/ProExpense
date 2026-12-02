#!/bin/bash
#
# Cursor sessionStart hook — bootstrap Android SDK before the agent runs Gradle.
# Mirrors the Claude Code session-start hook, adapted for Cursor's JSON hook protocol.
#
set -euo pipefail

cat > /dev/null

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=ensure-android-sdk.sh
source "${SCRIPT_DIR}/ensure-android-sdk.sh"
ensure_android_sdk

# Bootstrap Android agent skills when missing (see scripts/install-android-skills.sh).
if [ ! -f "${SCRIPT_DIR}/../../.agents/skills/android-cli/SKILL.md" ]; then
  if [ -x "${SCRIPT_DIR}/../../scripts/install-android-skills.sh" ]; then
    "${SCRIPT_DIR}/../../scripts/install-android-skills.sh" >/dev/null 2>&1 || true
  fi
fi

sdk_root="${ENSURE_ANDROID_SDK_ROOT:-}"
status="${ENSURE_ANDROID_SDK_STATUS:-unknown}"

context=""
if [ "${status}" = "installed" ]; then
  context="Android SDK was installed at ${sdk_root} (platform 36, build-tools 35.0.0). Gradle verification is available."
elif [ "${status}" = "existing" ]; then
  context="Android SDK is configured at ${sdk_root}. Gradle verification is available."
fi

tracker=""
if [ -x "${SCRIPT_DIR}/../../scripts/work-tracker.sh" ]; then
  tracker="$("${SCRIPT_DIR}/../../scripts/work-tracker.sh" show 2>/dev/null || true)"
fi
export WORK_TRACKER_TEXT="${tracker}"

python3 - <<PY
import json
import os

payload = {
    "env": {
        "ANDROID_HOME": os.environ.get("ANDROID_HOME", "${sdk_root}"),
        "ANDROID_SDK_ROOT": os.environ.get("ANDROID_SDK_ROOT", "${sdk_root}"),
        "PATH": f"{os.environ.get('ANDROID_HOME', '${sdk_root}')}/cmdline-tools/latest/bin:"
              f"{os.environ.get('ANDROID_HOME', '${sdk_root}')}/platform-tools:"
              + os.environ.get("PATH", ""),
    }
}
context = """${context}"""
tracker = os.environ.get("WORK_TRACKER_TEXT", "")
if tracker:
    context = (context + "\n\n" + tracker).strip()
if context:
    payload["additional_context"] = context
print(json.dumps(payload))
PY
