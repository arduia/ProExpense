#!/usr/bin/env bash
# Fails if brainstorm content would become public (AGENTS.md "Brainstorm content stays private").
# Run before every commit or push of a session that held a brainstorm:
#   bash scripts/check-brainstorm-private.sh [BASE]     BASE also checks the commit messages since it
# In CI, PR_TITLE and PR_BODY are checked too. Uses the index, so staged files count.
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"

example='.agents/skills/brainstorm/examples/BRN-LOG-1/'
id='BRN-[A-Z]+-[0-9]+'
allowed_ids='BRN-(LOG-1|X-2)([^0-9]|$)'   # the invented worked example and a test placeholder
# Published before this rule; do not extend this list.
legacy='^(docs/pr-reviews/feature-prd-1-capture-and-people\.json|docs/product_requirements/plan/(REQ-PLN-[123]|index)\.md|docs/product_requirements/product/REQ-PRD-1\.md|docs/technical_designs/product/TD-PRD-1\.md)$'
fail=0
report() { echo "check-brainstorm-private: $1" >&2; fail=1; }

while IFS= read -r file; do
  case "$file" in
    "$example"*|.agents/skills/brainstorm/templates/*|.agents/skills/brainstorm/references/*) continue ;;
  esac
  case "$file" in
    */brainstorm-stage-*|brainstorm-stage-*|*/brainstorm-reviews/*) report "brainstorm document is tracked: $file" ;;
  esac
done < <(git ls-files)

while IFS= read -r file; do
  [[ "$file" =~ $legacy ]] && continue
  if git show ":$file" | grep -a -o -E "$id" | grep -v -q -E "$allowed_ids"; then
    report "names a brainstorm: $file"
  fi
done < <(git grep --cached -l -I -E "$id" || true)

names_brainstorm() { grep -o -E "$id" <<<"$1" | grep -v -q -E "$allowed_ids"; }

if [ -n "${1:-}" ]; then
  messages=$(git log --format=%B "$1..HEAD")
  if names_brainstorm "$messages"; then report "a commit message since $1 names a brainstorm"; fi
fi
if names_brainstorm "${PR_TITLE:-} ${PR_BODY:-}"; then report "the PR title or description names a brainstorm"; fi

if [ "$fail" -eq 0 ]; then echo "check-brainstorm-private: OK"; fi
exit "$fail"
