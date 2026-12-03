# PR review sheets

Every PR gets a review workbook (AGENTS.md **Step 7.2**), published as a **private Claude artifact**
titled `PR review — <branch>`. Only the notes are committed here.

| File | Where | What it is |
|------|-------|------------|
| `<branch-slug>.json` | committed, here | Notes the agent writes: PR title and summary, and one entry per changed file (or glob) with a short one-line `summary`, a `changes` list of bullet points, and `critical` + `review` for the files a reviewer must check closely. Text, so it diffs and reviews like code. |
| `<branch-slug>.xlsx` | `build/pr-reviews/<branch-slug>/` (gitignored) → artifact | Generated from the notes and the real `git diff <base>...HEAD`. **Summary** sheet: PR facts and the critical points first. **Files** sheet: one row per changed file — change type, module, lines added/removed, summary, critical flag, review focus — critical rows in red. |
| `index.html` | `build/pr-reviews/<branch-slug>/` (gitignored) → artifact | The artifact page: the same review in the browser (critical points first, full file table, "critical only" filter) and a **Download .xlsx** button. The workbook is embedded in the page, because artifacts do not serve `.xlsx` files — `index.html` is the only file published. |

`<branch-slug>` is the branch name with `/` replaced by `-` (e.g. `refactor-v2-refinement`).

## Build, then publish

```bash
python3 scripts/pr-review-sheet.py --template > docs/pr-reviews/<branch-slug>.json   # first time only
python3 scripts/pr-review-sheet.py                                                 # build both outputs
python3 scripts/pr-review-sheet.py --base <other-base> --pr <PR URL>                # options
```

Then publish `build/pr-reviews/<branch-slug>/index.html` to the branch's artifact with the claude-artifacts
tools — new artifact with `downloads` declared the first time, a `replace` republish afterwards
(exact steps in AGENTS.md Step 7.2). The agent gives the artifact link in the Claude session every time
it publishes, so the review can be opened straight from the conversation. The artifact is private to
its owner, who shares it with reviewers on claude.ai. The artifact link goes in the PR body, never in a committed file: this
repository is public.

The build fails if a changed file has no summary, a summary is longer than one short line
(140 characters), a file has no `changes` bullets, a notes key matches no changed file, or a
critical file has no review focus — so the sheet always covers exactly the PR's diff. The notes
file is excluded from its own file list. Edit the notes and rebuild; never edit the outputs.
Requires `openpyxl`.
