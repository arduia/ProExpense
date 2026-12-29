#!/usr/bin/env bash
# Fails if a file that must stay private or unreviewed agent instructions would become part of this public
# repository. Coding agents obey files such as AGENTS.md or .claude/ automatically, so nobody may add one.
#   bash scripts/check-private-files.sh [BASE]     BASE also checks the commit messages since it
# In CI, PR_TITLE and PR_BODY are checked too. Uses the index, so staged files count.
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"

agent_files='(^|/)(agents|agent|claude|claude\.local|gemini)\.md$'
agent_files+='|(^|/)\.(agents|agent-kit|claude|cursor|codex|gemini|windsurf|clinerules|roo|kiro|junie|continue)(/|$)'
agent_files+='|(^|/)\.(cursorrules|windsurfrules|aider[^/]*|mcp\.json)$|(^|/)skill\.md$'
agent_files+='|^\.github/(copilot-instructions\.md|instructions/|prompts/|agents/|chatmodes/|skills/)'
agent_files+='|^docs/(work|pr-reviews)/|(^|/)brainstorm-(stage-|reviews/)'
id='BRN-[A-Z]+-[0-9]+'
allowed_ids='BRN-(LOG-1|X-2)([^0-9]|$)'   # invented examples
# Published before this rule; do not extend this list.
legacy='^(docs/product_requirements/plan/(REQ-PLN-[123]|index)\.md|docs/product_requirements/product/REQ-PRD-1\.md|docs/technical_designs/product/TD-PRD-1\.md)$'
fail=0
report() { echo "check-private-files: $1" >&2; fail=1; }

while IFS= read -r file; do
  report "agent or private file is tracked: $file"
done < <(git ls-files | grep -i -E "$agent_files" || true)

while IFS= read -r file; do
  [[ "$file" =~ $legacy ]] && continue
  if git show ":$file" | grep -a -o -E "$id" | grep -v -q -E "$allowed_ids"; then
    report "names a private document: $file"
  fi
done < <(git grep --cached -l -I -E "$id" || true)

names_private() { grep -o -E "$id" <<<"$1" | grep -v -q -E "$allowed_ids"; }

if [ -n "${1:-}" ]; then
  messages=$(git log --format=%B "$1..HEAD")
  if names_private "$messages"; then report "a commit message since $1 names a private document"; fi
fi
if names_private "${PR_TITLE:-} ${PR_BODY:-}"; then report "the PR title or description names a private document"; fi

if [ "$fail" -eq 0 ]; then echo "check-private-files: OK"; fi
exit "$fail"
