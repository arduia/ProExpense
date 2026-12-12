#!/usr/bin/env bash
# Builds the On-device AI model release (REQ-PRD-1 R25–R28, decision D19).
#
# Downloads the upstream speech (Vosk small en-US) and text (tessdata_fast eng) models, records each
# file's size and SHA-256, and writes:
#   - feature/logging/src/androidMain/assets/ai-model-catalog.json  (pinned in the app)
#   - build/ai-model/<version>/manifest.json                        (the update manifest)
#   - build/ai-model/<version>/<files>                              (the release assets)
# It uploads nothing. The maintainer reviews the files, then publishes them as GitHub release assets
# with the commands printed at the end. The app downloads only files whose SHA-256 matches the catalog.
#
# Usage: bash scripts/ai-model/build-model-release.sh <version> ["what changed"]
set -euo pipefail

VERSION="${1:?usage: build-model-release.sh <version> [what changed]}"
WHAT_CHANGED="${2:-}"
REPO="arduia/ProExpense"
TAG="ai-model-${VERSION}"
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
OUT="${ROOT}/build/ai-model/${VERSION}"
CATALOG="${ROOT}/feature/logging/src/androidMain/assets/ai-model-catalog.json"

SPEECH_NAME="vosk-model-small-en-us-0.15.zip"
SPEECH_URL="https://alphacephei.com/vosk/models/${SPEECH_NAME}"
TEXT_NAME="eng.traineddata"
TEXT_URL="https://github.com/tesseract-ocr/tessdata_fast/raw/main/${TEXT_NAME}"

mkdir -p "${OUT}"
fetch() {
  local url="$1" dest="$2"
  if [[ ! -s "${dest}" ]]; then
    echo "Downloading ${url}"
    curl --fail --location --retry 3 --output "${dest}" "${url}"
  fi
}
fetch "${SPEECH_URL}" "${OUT}/${SPEECH_NAME}"
fetch "${TEXT_URL}" "${OUT}/${TEXT_NAME}"

python3 - "${OUT}" "${VERSION}" "${WHAT_CHANGED}" "${REPO}" "${TAG}" "${CATALOG}" "${SPEECH_NAME}" "${TEXT_NAME}" <<'PY'
import hashlib, json, os, sys
out, version, what, repo, tag, catalog, *names = sys.argv[1:]
files = []
for name in names:
    path = os.path.join(out, name)
    digest = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            digest.update(chunk)
    files.append({
        "name": name,
        "url": f"https://github.com/{repo}/releases/download/{tag}/{name}",
        "sizeBytes": os.path.getsize(path),
        "sha256": digest.hexdigest(),
    })
release = {"version": version, "whatChanged": what, "files": files}
with open(os.path.join(out, "manifest.json"), "w") as f:
    json.dump(release, f, indent=2)
    f.write("\n")
pinned = dict(release, updateManifestUrl=f"https://github.com/{repo}/releases/download/ai-model/manifest.json")
with open(catalog, "w") as f:
    json.dump(pinned, f, indent=2)
    f.write("\n")
for item in files:
    print(f"{item['name']}: {item['sizeBytes']} bytes, sha256 {item['sha256']}")
PY

cat <<MSG

Wrote ${CATALOG} and ${OUT}/manifest.json.
Review them, then publish (needs a maintainer's GitHub login):

  gh release create ${TAG} --repo ${REPO} --title "On-device AI model ${VERSION}" \\
    "${OUT}/${SPEECH_NAME}" "${OUT}/${TEXT_NAME}"
  gh release create ai-model --repo ${REPO} --title "On-device AI model (latest manifest)" 2>/dev/null || true
  gh release upload ai-model --repo ${REPO} --clobber "${OUT}/manifest.json"

Commit the updated catalog so the next app build offers version ${VERSION}.
MSG
