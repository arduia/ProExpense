#!/usr/bin/env bash
# Fails if a real Firebase config is committed (REQ-NOTIF-1 R1): the repo is public, so only the
# dummy app/google-services.json may be tracked; real ones live in gitignored app/src/<variant>/.
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"

fail=0
root=app/google-services.json
python3 - "$root" <<'PY' || fail=1
import json, sys
c = json.load(open(sys.argv[1]))
bad = []
if c["project_info"]["project_id"] != "proexpense-dummy":
    bad.append("project_id is not proexpense-dummy")
for client in c["client"]:
    for key in client.get("api_key", []):
        if "DUMMY" not in key.get("current_key", ""):
            bad.append("api key is not a DUMMY placeholder")
for b in bad:
    print(f"check-dummy-firebase-config: {sys.argv[1]}: {b}", file=sys.stderr)
sys.exit(1 if bad else 0)
PY

tracked=$(git ls-files 'app/src/*/google-services.json' 'app/src/*/*/google-services.json')
if [ -n "$tracked" ]; then
  echo "check-dummy-firebase-config: real Firebase config must not be committed: $tracked" >&2
  fail=1
fi

[ "$fail" -eq 0 ] && echo "check-dummy-firebase-config: OK (dummy config only)"
exit "$fail"
