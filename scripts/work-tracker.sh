#!/bin/bash
#
# Session work tracker — scaffold, print and validate docs/work/<branch-slug>--<session-id>/.
# Standard: docs/work/README.md
#
#   work-tracker.sh new   [--branch B] [--base B] [--session ID]
#   work-tracker.sh show  [--branch B]
#   work-tracker.sh check [folder]
#
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"
WORK_DIR="${ROOT}/docs/work"
TEMPLATES="${WORK_DIR}/_templates"
DEFAULT_BASE="refactor/v2-migration"

GATES=("1" "2" "2.1" "2.25" "2.5" "3" "3.1" "4" "4.5" "5" "6" "6.1" "7" "7.2" "7.5" "8")
# Gates added after the tracker standard first shipped, with the date they were introduced. A session
# folder created before that date may lack the row; it is only required in folders created on/after it.
declare -A GATE_SINCE=(["7.2"]="2026-12-03" ["6.1"]="2026-12-07")

die() { echo "work-tracker: $*" >&2; exit 1; }

current_branch() { git -C "${ROOT}" rev-parse --abbrev-ref HEAD 2>/dev/null || echo unknown; }
slugify() { printf '%s' "$1" | tr '/' '-'; }
now_utc() { date -u +%Y-%m-%dT%H:%MZ; }

short_session_id() {
  local raw="${1#cse_}"
  raw="${raw#session_}"
  printf '%s' "${raw:0:8}"
}

header_value() { # file key
  awk -v key="$2" '
    NR == 1 && $0 != "---" { exit }
    NR > 1 && $0 == "---" { exit }
    index($0, key ":") == 1 { sub("^" key ":[ ]*", ""); print; exit }
  ' "$1"
}

latest_folder() { # branch-slug
  local slug="$1" dir updated
  for dir in "${WORK_DIR}/${slug}"--*/; do
    [ -f "${dir}status.md" ] || continue
    updated="$(header_value "${dir}status.md" updated)"
    printf '%s\t%s\n' "${updated}" "${dir%/}"
  done | sort -r | head -1 | cut -f2
}

cmd_new() {
  local branch base session
  branch="$(current_branch)"
  base="${DEFAULT_BASE}"
  session="${CLAUDE_CODE_REMOTE_SESSION_ID:-}"
  while [ $# -gt 0 ]; do
    case "$1" in
      --branch) branch="$2"; shift 2 ;;
      --base) base="$2"; shift 2 ;;
      --session) session="$2"; shift 2 ;;
      *) die "unknown option: $1" ;;
    esac
  done
  [ -d "${TEMPLATES}" ] || die "templates missing: ${TEMPLATES}"

  local sid session_url
  if [ -n "${session}" ]; then
    sid="$(short_session_id "${session}")"
    session_url="https://claude.ai/code/session_${session#cse_}"
  else
    sid="$(date -u +%Y%m%d%H%M)"
    session_url="none"
  fi

  local slug folder
  slug="$(slugify "${branch}")"
  folder="${WORK_DIR}/${slug}--${sid}"
  [ ! -e "${folder}" ] || die "already exists, not overwriting: ${folder#"${ROOT}/"}"

  mkdir -p "${folder}"
  local name
  for name in status.md implementation.md; do
    sed -e "s|__BRANCH__|${branch}|g" \
        -e "s|__BASE__|${base}|g" \
        -e "s|__SESSION__|${session:-none}|g" \
        -e "s|__SESSION_URL__|${session_url}|g" \
        -e "s|__NOW__|$(now_utc)|g" \
        "${TEMPLATES}/${name}" > "${folder}/${name}"
  done

  local prev
  prev="$(latest_folder "${slug}" | grep -v -F "${folder}" || true)"
  if [ -n "${prev}" ]; then
    echo "work-tracker: earlier session on this branch: $(basename "${prev}")"
    echo "work-tracker: set 'continues:' in the new status.md to that folder name."
  fi
  echo "work-tracker: created ${folder#"${ROOT}/"}"
}

cmd_show() {
  local branch
  branch="$(current_branch)"
  while [ $# -gt 0 ]; do
    case "$1" in
      --branch) branch="$2"; shift 2 ;;
      *) die "unknown option: $1" ;;
    esac
  done
  local folder
  folder="$(latest_folder "$(slugify "${branch}")")"
  if [ -z "${folder}" ]; then
    echo "Work tracker: no session folder for branch '${branch}'. Run: bash scripts/work-tracker.sh new"
    return 0
  fi
  echo "Work tracker: latest session on '${branch}' is ${folder#"${ROOT}/"}"
  echo
  cat "${folder}/status.md"
}

cmd_check() {
  local folder="${1:-}"
  if [ -z "${folder}" ]; then
    folder="$(latest_folder "$(slugify "$(current_branch)")")"
    [ -n "${folder}" ] || die "no session folder for the current branch"
  fi
  [ -d "${folder}" ] || folder="${WORK_DIR}/${folder}"
  [ -d "${folder}" ] || die "no such folder: ${folder}"

  local failed=0 name
  for name in status.md implementation.md; do
    if [ ! -f "${folder}/${name}" ]; then
      echo "FAIL ${name}: missing"; failed=1; continue
    fi
    if grep -n '{{FILL}}' "${folder}/${name}" >/dev/null; then
      echo "FAIL ${name}: unfilled {{FILL}} markers at line(s): $(grep -n '{{FILL}}' "${folder}/${name}" | cut -d: -f1 | paste -sd, -)"
      failed=1
    fi
  done

  # Session folders are local working memory (AGENTS.md): none of their files may be tracked.
  local tracked
  tracked="$(git -C "${ROOT}" ls-files -- "${folder#"${ROOT}/"}" 2>/dev/null || true)"
  if [ -n "${tracked}" ]; then
    echo "FAIL ${folder#"${ROOT}/"}: committed to git — session folders stay local (git rm -r --cached it)"
    failed=1
  fi

  local status="${folder}/status.md" gate state
  if [ -f "${status}" ]; then
    state="$(header_value "${status}" state)"
    local created_day
    created_day="$(header_value "${status}" created)"
    created_day="${created_day%%T*}"
    for gate in "${GATES[@]}"; do
      if ! grep -qE "^\| ${gate//./\\.} \|" "${status}"; then
        local since="${GATE_SINCE[${gate}]:-}"
        if [ -n "${since}" ] && [ -n "${created_day}" ] && [[ "${created_day}" < "${since}" ]]; then
          continue
        fi
        echo "FAIL status.md: gate row ${gate} missing"; failed=1
      elif [ "${state}" = "done" ] && grep -E "^\| ${gate//./\\.} \|" "${status}" | grep -q '⬜'; then
        echo "FAIL status.md: state is done but gate ${gate} is still ⬜"; failed=1
      fi
    done
  fi

  if [ "${failed}" -eq 0 ]; then
    echo "OK ${folder#"${ROOT}/"} (state: ${state:-unknown})"
  else
    return 1
  fi
}

case "${1:-}" in
  new) shift; cmd_new "$@" ;;
  show) shift; cmd_show "$@" ;;
  check) shift; cmd_check "$@" ;;
  *) die "usage: work-tracker.sh new|show|check" ;;
esac
