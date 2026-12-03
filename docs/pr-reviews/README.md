# PR review sheets

Every PR branch carries a review workbook here (AGENTS.md **Step 7.2**):

| File | What it is |
|------|------------|
| `<branch-slug>.json` | Notes the agent writes: PR title and summary, one entry per changed file (or glob) with a `summary`, and `critical` + `review` for the files a reviewer must check closely. Text, so it diffs and reviews like code. |
| `<branch-slug>.xlsx` | Generated from the notes and the real `git diff <base>...HEAD`. **Summary** sheet: PR facts and the critical points first. **Files** sheet: one row per changed file — change type, module, lines added/removed, summary, critical flag, review focus — critical rows highlighted in red. |

`<branch-slug>` is the branch name with `/` replaced by `-` (e.g. `refactor-v2-refinement`).

## Build or refresh

```bash
python3 scripts/pr-review-sheet.py --template > docs/pr-reviews/<branch-slug>.json   # first time only
python3 scripts/pr-review-sheet.py                                                 # build the .xlsx
python3 scripts/pr-review-sheet.py --base <other-base> --pr <PR URL>                # options
```

The build fails if a changed file has no summary, a notes key matches no changed file, or a
critical file has no review focus — so the sheet always covers exactly the PR's diff. The sheet
and its notes file are excluded from their own file list. Edit the notes and rebuild; never edit
the workbook by hand. Requires `openpyxl`.

Sheets are kept after merge as the review record of each PR.
