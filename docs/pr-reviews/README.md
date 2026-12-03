# PR review sheets

Every PR gets a review workbook (AGENTS.md **Step 7.2**), built once all changes are complete and
before the PR is opened, published as a **private Claude artifact**
— one per PR, titled `PR review — #<n> <branch>` (`PR review — <branch> (no PR yet)` before the PR
exists), so a merged PR keeps its own review. Only the notes are committed here.

| File | Where | What it is |
|------|-------|------------|
| `<branch-slug>.json` | committed, here | Notes the agent writes: PR title and summary, and one entry per changed file (or glob) with a short one-line `summary`, a `changes` list of bullet points, the agent's code-review `verdict` (`ok` / `concern` / `blocker`) and `judgment` points (not needed for docs files or comment-only changes, which show "Not reviewed"), optional `impact` points on how the change affects the rest of the project (also allowed once for the whole PR), and `critical` + `review` for the files a human reviewer must check closely. Text, so it diffs and reviews like code. |
| `<branch-slug>.xlsx` | `build/pr-reviews/<branch-slug>/` (gitignored) → artifact | Generated from the notes and the real `git diff <base>...HEAD`. **Summary** sheet: PR facts and the critical points first. **Files** sheet: one row per changed file — path, summary of change, reviewer judgment, review focus, then change type, module and lines added/removed. Critical rows are red and sorted to the top; concern/blocker judgments are amber. |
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
its owner, who shares it with reviewers on claude.ai — the agent reminds them when it hands over
the link. Agents without the artifact tools (e.g. Cursor) build the report and leave publishing to a
Claude Code session. The artifact link is given only in the Claude session — never in the PR description or a
committed file.

The build fails if a changed file has no summary, a summary is longer than one short line
(140 characters), a file has no `changes` bullets, a code/config file has no `verdict`/`judgment`, a notes key matches no changed file, or a
critical file has no review focus — so the sheet always covers exactly the PR's diff. The notes
file is excluded from its own file list. Edit the notes and rebuild; never edit the outputs.
Requires `openpyxl`.

## The PR description stays short

The GitHub PR description is short notes on the changes: what the PR does and why in a sentence or
two, a few bullets naming the main changes, and the verification result in one line (AGENTS.md
Step 7.2, item 6). It never includes the review report link, the Claude session link or any other
claude.ai link — those are for internal use in the Claude session.

## Review in project context

Judgments look past the diff: what the change does to other modules, callers, shared workflows
(AGENTS.md gates, the pipeline skill, the tracker, CI, every agent that follows AGENTS.md) and
product rules. The agent uses what it already knows from the session and project docs, checks only
where a specific effect is suspected, and writes an `impact` point only when there is a real effect.

## Tests

`python3 -m unittest discover -s scripts/tests` — validation, rename parsing, row ordering, artifact
titles, markup safety of the page and the workbook layout. CI runs them in the `review-tooling` job
of `.github/workflows/build-test.yml`.

## Auto-resolving concerns

After building the report, the agent fixes the `concern`/`blocker` points that are under its control
— inside the PR's scope, no new decision needed, verifiable in-session, not a security/privacy/money
change — re-verifies, records each fix in the file's `resolved` list (shown as "Resolved by agent"),
and rebuilds the report. At most two rounds; everything else stays open for the user.
