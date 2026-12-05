# PR review reports

Every PR gets a review report (AGENTS.md **Step 7.2**), built once all changes are complete and
before the PR is opened, published as a **private Claude artifact** — one per PR, titled
`PR review — #<n> <branch>` (`PR review — <branch> (no PR yet)` before the PR exists), so a merged PR
keeps its own review. Only the notes are committed here.

The artifact holds **two reports** — two tabs on the page, matching sheets in the `.xlsx`:

| Report | What it shows |
|--------|---------------|
| **Test cases** | One row per user-story scenario (or `REQ-` case) the PR's tests trace to: ID, scenario, what the tests prove, the tests, outcome (`pass` / `fail` / `gap` / `not-run`). Fail, gap and not-run come first under "Needs attention". |
| **Code changes** | **Security highlights** (checklist risks + per-file security points, most severe first, red), the full **security checklist**, "Review these first" (critical files), **open concerns — for the fix**, "Resolved by agent", then a bare list of every changed file (path, change, module, +/−) with text only where something was raised. |

There is no per-file summary of the change — the diff is the summary; the report carries what a
reviewer acts on.

| File | Where | What it is |
|------|-------|------------|
| `<branch-slug>.json` | committed, here | The notes the agent writes (format below). |
| `<branch-slug>.xlsx` | `build/pr-reviews/<branch-slug>/` (gitignored) → artifact | Sheets **Summary**, **Test cases**, **Code changes**. Red = failing scenario, critical/blocker file or high-severity security; amber = gap/not-run scenario or a raised point. |
| `index.html` | `build/pr-reviews/<branch-slug>/` (gitignored) → artifact | The page: PR facts, then the two tabs, and a **Download .xlsx** button. The workbook is embedded, because artifacts do not serve `.xlsx` files — `index.html` is the only file published. |

`<branch-slug>` is the branch name with `/` replaced by `-` (e.g. `refactor-v2-refinement`).

## Notes format

```json
{
  "title": "Open the Notifications screen from the Home bell",
  "summary": "What the PR does and why, one paragraph.",
  "impact": ["Optional: how the PR affects the rest of the project."],
  "security": {
    "pin-lock":           {"status": "ok", "note": "Overlay is hidden while PIN-locked."},
    "data-export":        {"status": "untouched"},
    "storage":            {"status": "untouched"},
    "network":            {"status": "risk", "note": "FCM token is requested before opt-in.", "severity": "high"},
    "permissions":        {"status": "ok", "note": "POST_NOTIFICATIONS requested only on opt-in."},
    "secrets-config":     {"status": "untouched"},
    "personal-data-logs": {"status": "untouched"},
    "dependencies":       {"status": "untouched"}
  },
  "tests": {
    "scenarios": [
      {
        "id": "US-NOTIF-1 / Scenario 2",
        "scenario": "Bell opens the notifications list",
        "summary": "Tapping the bell shows the overlay above Home; back returns to Home.",
        "tests": ["ExpenseAppNotificationsTest.bellOpensOverlay", "ExpenseAppNotificationsTest.backReturnsHome"],
        "status": "pass"
      },
      {
        "id": "US-NOTIF-1 / Scenario 4",
        "scenario": "Bell is inert while PIN-locked",
        "summary": "No test yet.",
        "status": "gap"
      }
    ]
  },
  "files": {
    "app/src/main/java/com/arduia/expense/ui/ExpenseApp.kt": {
      "security": [{"severity": "high", "point": "Reports and Debt overlays still draw above the PIN lock."}],
      "concerns": ["The overlay wiring has no test; only a host that mirrors it."],
      "resolved": ["Bell stayed tappable while locked → now gated on isLocked."],
      "critical": true,
      "review": "Check the lock condition and that back still returns to Home."
    },
    "app/src/test/screenshots/*.png": {}
  }
}
```

| Field | Rule |
|-------|------|
| `title`, `summary` | Required, non-empty. |
| `impact` | Optional list of points, PR-wide. Also allowed per file. Only when there is a real effect. |
| `security` | Required. **Every** check answered: `pin-lock`, `data-export`, `storage`, `network`, `permissions`, `secrets-config`, `personal-data-logs`, `dependencies`. `status`: `untouched` / `ok` / `risk`; `ok` and `risk` need a `note`. A `risk` is a highlight (optional `severity`, default `medium`). |
| `tests` | Required: a non-empty `scenarios` list **or** `{"none": "<reason>"}` for PRs with no test surface. Each scenario: `id`, `scenario`, `summary`, `status` (`pass` ran green in-session · `fail` · `gap` no test · `not-run` written but not run), and `tests` (required unless `gap`). |
| `files` | Required. Every changed file is matched by a key (path or glob; an exact path wins); every key matches a changed file. `{}` when the file raises nothing. |
| `files.*.security` | Optional list of `{"severity": "high"\|"medium"\|"low", "point": "…"}`. |
| `files.*.concerns` | Optional list of open points for the fix. `"blocker": true` needs concerns. |
| `files.*.resolved` | Optional list: concerns the agent fixed (what was wrong → what changed). |
| `files.*.critical` + `review` | A critical file must say what the reviewer should check. |

The per-file `summary`, `changes`, `verdict`, `judgment` and `light` fields of the first format are
rejected; notes files of PRs merged before this change keep that format as history and are not
rebuilt.

## Build, then publish

```bash
python3 scripts/pr-review-sheet.py --template > docs/pr-reviews/<branch-slug>.json   # first time only
python3 scripts/pr-review-sheet.py                                                 # build both outputs
python3 scripts/pr-review-sheet.py --base <other-base> --pr <PR URL>                # options
```

Then publish `build/pr-reviews/<branch-slug>/index.html` to the branch's artifact with the
claude-artifacts tools — new artifact with `downloads` declared the first time, a `replace`
republish afterwards (exact steps in AGENTS.md Step 7.2). The agent gives the artifact link in the
Claude session every time it publishes. The artifact is private to its owner, who shares it with
reviewers on claude.ai — the agent reminds them when it hands over the link. Agents without the
artifact tools (e.g. Cursor) build the report and leave publishing to a Claude Code session. The
artifact link is given only in the Claude session — never in the PR description or a committed file.

The build fails when the notes break a rule above — so the report always covers exactly the PR's
diff, the whole checklist and the test scenarios. The notes file is excluded from its own file list.
Edit the notes and rebuild; never edit the outputs. Requires `openpyxl`.

## The feedback loop

After building the report, the agent fixes the open concerns (and failing or `gap` scenarios) that
are under its control — inside the PR's scope, no new decision needed, verifiable in-session, not a
security/privacy/money change beyond restoring the intended behaviour — re-verifies, moves each
point from `concerns` to `resolved` (shown as "Resolved by agent"), updates the scenario status, and
rebuilds. At most two rounds; everything else stays open for the user. Security highlights stay in
the report for the user unless the fix only restores what the PR intended.

## The PR description stays short

The GitHub PR description is short notes on the changes: what the PR does and why in a sentence or
two, a few bullets naming the main changes, and the verification result in one line (AGENTS.md
Step 7.2, item 6). It never includes the review report link, the Claude session link or any other
claude.ai link — those are for internal use in the Claude session.

## Tests

`python3 -m unittest discover -s scripts/tests` — validation rules, ordering, artifact titles,
markup safety of the page and the workbook layout. CI runs them in the `review-tooling` job of
`.github/workflows/build-test.yml`.
