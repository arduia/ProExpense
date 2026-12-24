#!/usr/bin/env bash
# Install or update the official Android agent skills this project uses, from
# https://github.com/android/skills, into .agents/skills/ and link them for Claude Code.
#
#   scripts/install-android-skills.sh           install/update every skill in SKILLS
#   scripts/install-android-skills.sh --check   exit 1 if a skill or its Claude Code link is missing
set -euo pipefail

# Only skills the app has a use for; .agents/skills/README.md says why and what was left out.
SKILLS=(
  adaptive
  android-cli
  android-intent-security
  android-permissions-security
  android-profiler
  anr-audit-and-fix
  edge-to-edge
  jetpack-compose-performance
  navigation-3
  navigation-event
  play-policy-insights
  r8-analyzer
  testing-setup
)

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DEST="${ROOT}/.agents/skills"
LINKS="${ROOT}/.claude/skills"
REPO="${ANDROID_SKILLS_REPO:-https://github.com/android/skills.git}"

if [ "${1:-}" = "--check" ]; then
  missing=0
  for skill in "${SKILLS[@]}"; do
    for dir in "${DEST}" "${LINKS}"; do
      if [ ! -f "${dir}/${skill}/SKILL.md" ]; then
        echo "missing: ${dir#"${ROOT}"/}/${skill}" >&2
        missing=1
      fi
    done
  done
  exit "${missing}"
fi

tmp="$(mktemp -d)"
trap 'rm -rf "${tmp}"' EXIT
git clone --quiet --depth 1 "${REPO}" "${tmp}/skills"

# Resolve every skill before replacing any, so a renamed one leaves the installed set intact.
sources=()
for skill in "${SKILLS[@]}"; do
  source="$(find "${tmp}/skills" -path "*/${skill}/SKILL.md" -print -quit)"
  if [ -z "${source}" ]; then
    echo "error: '${skill}' is no longer in ${REPO}; update SKILLS in $0" >&2
    exit 1
  fi
  sources+=("$(dirname "${source}")")
done

mkdir -p "${DEST}" "${LINKS}"
for i in "${!SKILLS[@]}"; do
  skill="${SKILLS[$i]}"
  rm -rf "${DEST:?}/${skill}"
  cp -R "${sources[$i]}" "${DEST}/${skill}"
  ln -sfn "../../.agents/skills/${skill}" "${LINKS}/${skill}"
done
echo "Installed ${#SKILLS[@]} Android skills from $(git -C "${tmp}/skills" log -1 --format='%h (%cs)')."
