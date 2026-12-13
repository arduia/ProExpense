# PR review reports

Every PR gets a review report (AGENTS.md **Step 7.2**), built once all changes are complete and
before the PR is opened, published as a **private Claude artifact** — one per PR, titled
`#<n> PR Report: <branch>` (`PR Report: <branch> (no PR yet)` before the PR exists), so a merged PR
keeps its own review. Only the notes are committed here.

The artifact holds **four tabs**, in review order, with matching sheets in the `.xlsx`:

| Tab | What it shows |
|-----|---------------|
| **Overview** (opens first) | A plain-language page for someone who has not read the code, in the style of the pipeline audits: **What this PR does** (the `summary`, plus what is not included), **Key points**, **What users will see** (up to six screenshots), **What it touches** (modules, effects on the rest of the project, files to look at first), and **Other things to know** (privacy and security in words, risks and open points, how it was checked). The dense facts are folded under "Technical details". Write the notes text in plain, short sentences — no jargon or class names where a user-facing word exists. |
| **Code changes** | **Security highlights** (checklist risks + per-file security points, most severe first, red), the full **security checklist**, "Review these first" (critical files), **open concerns — for the fix**, "Resolved by agent", then a bare list of every changed file (path, change, module, +/−) with text only where something was raised. |
| **Changed screens** | Every screenshot baseline (`*/src/test/screenshots/*.png`) the PR creates, updates or removes, grouped by screen (screenshot test class) and state (test method), each with a **Created / Updated / Removed** tag, its one-line description from the notes, and before → after images. |
| **Test cases** | The requirements the PR adds or updates: one row per requirement (user story or `REQ-`) mapped requirement → scenario → related test cases, with its change kind and a verdict — `covered`, `partial`, `uncovered` or `failing` (worst first). Then one row per scenario: requirement, scenario, the tests, outcome (`pass` / `fail` / `gap` / `not-run`). Fail, gap and not-run come first under "Needs attention". |

There is no per-file summary of the change — the diff is the summary; the report carries what a
reviewer acts on.

| File | Where | What it is |
|------|-------|------------|
| `<branch-slug>.json` | committed, here | The notes the agent writes (format below). |
| `<branch-slug>.xlsx` | `build/pr-reviews/<branch-slug>/` (gitignored) → artifact | Sheets **Summary**, **Code changes**, **Changed screens** (text only), **Test cases**, **Requirements** (the coverage matrix). Red = failing scenario, critical/blocker file or high-severity security; amber = gap/not-run scenario or a raised point. |
| `index.html` | `build/pr-reviews/<branch-slug>/` (gitignored) → artifact | The page: PR facts, then the four tabs, and a **Download .xlsx** button. The workbook is embedded, because artifacts do not serve `.xlsx` files. |
| `screens/before/*.png`, `screens/after/*.png` | `build/pr-reviews/<branch-slug>/` (gitignored) → artifact | The changed baselines at the PR base and at `HEAD` (no before for a created screen, no after for a removed one), shown on the Changed screens tab. |
| `publish-files.txt` | `build/pr-reviews/<branch-slug>/` (gitignored) | The files to publish: `index.html` plus every `screens/` image. |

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
    "requirements": [
      {"id": "US-NOTIF-1", "title": "Open notifications from the Home bell", "source": "docs/user_stories/notifications/US-NOTIF-1.md"}
    ],
    "scenarios": [
      {
        "id": "US-NOTIF-1 / Scenario 2",
        "scenario": "Bell opens the notifications list",
        "tests": ["ExpenseAppNotificationsTest.bellOpensOverlay", "ExpenseAppNotificationsTest.backReturnsHome"],
        "status": "pass"
      },
      {
        "id": "US-NOTIF-1 / Scenario 4",
        "scenario": "Bell is inert while PIN-locked",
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
  },
  "screens": {
    "app/src/test/screenshots/com.arduia.expense.ui.home.HomeScreenshotTest.home_default.png": {
      "description": "Bell icon added to the Home header, with an unread dot."
    },
    "app/src/test/screenshots/*NotificationsScreenshotTest*.png": {
      "screen": "Notifications",
      "description": "New notifications list: empty, unread and read states."
    }
  }
}
```

| Field | Rule |
|-------|------|
| `title`, `summary` | Required, non-empty. |
| `overview` | Optional plain-language block for the Overview tab: `not_included` (text: what the PR deliberately leaves out), `key_points` (list: 3–6 short points a non-developer understands), `risks` (list: risks that are not already an open file concern), `checked` (text: how it was verified beyond the test count, e.g. "not yet tried on a device"). `summary` is the opening description, so write it for a reader outside the team. |
| `impact` | Optional list of points, PR-wide. Also allowed per file. Only when there is a real effect. |
| `security` | Required. **Every** check answered: `pin-lock`, `data-export`, `storage`, `network`, `permissions`, `secrets-config`, `personal-data-logs`, `dependencies`. `status`: `untouched` / `ok` / `risk`; `ok` and `risk` need a `note`. A `risk` is a highlight (optional `severity`, default `medium`). |
| `tests` | Required: a non-empty `scenarios` list **or** `{"none": "<reason>"}` for PRs with no test surface. Each scenario: `id`, `scenario`, optional `verifies` (one line, ≤200 chars: what the related tests verify — the behaviour or outcome checked, not how; shown in the requirement view instead of test names), `status` (`pass` ran green in-session · `fail` · `gap` no test · `not-run` written but not run), and `tests` (required unless `gap`). |
| `tests.requirements` | Optional list of the requirements the PR implements or changes: `id`, `title`, `change` (`added` or `updated`, default `updated`), optional `source` (story or PRD path). A scenario belongs to the requirement named by its optional `requirement` field, else by the id before ` / ` (`US-LOG-2 / Scenario 3` → `US-LOG-2`). When the list is present every scenario's requirement must be declared, and a declared requirement with no scenario shows as **uncovered** — list the requirements the change *should* prove, so a missing test is visible instead of absent. Without the list the matrix is derived from the scenario ids. |
| `files` | Required. Every changed file is matched by a key (path or glob; an exact path wins); every key matches a changed file. `{}` when the file raises nothing. |
| `files.*.security` | Optional list of `{"severity": "high"\|"medium"\|"low", "point": "…"}`. |
| `files.*.concerns` | Optional list of open points for the fix. `"blocker": true` needs concerns. |
| `files.*.resolved` | Optional list: concerns the agent fixed (what was wrong → what changed). |
| `files.*.critical` + `review` | A critical file must say what the reviewer should check. |
| `screens` | Required when a screenshot baseline changed, otherwise leave it out. Keys: path or glob (an exact path wins); every changed baseline is matched and every key matches one. Value: `description` — one line, at most 140 characters, what changed on that screen for the user (from the test name and the Compose files changed beside it) — and an optional `screen` display name (default: the test class name without `ScreenshotTest`). |

The per-file `summary`, `changes`, `verdict`, `judgment` and `light` fields of the first format are
rejected; notes files of PRs merged before this change keep that format as history and are not
rebuilt.

## Build, then publish

```bash
python3 scripts/pr-review-sheet.py --template > docs/pr-reviews/<branch-slug>.json   # first time only
python3 scripts/pr-review-sheet.py                                                 # build both outputs
python3 scripts/pr-review-sheet.py --base <other-base> --pr <PR URL>                # options
```

Then publish the files listed in `build/pr-reviews/<branch-slug>/publish-files.txt` (`index.html`
and the `screens/` images) to the branch's artifact with the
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
