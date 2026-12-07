# Implementation — feature/enhancements

> The why and how for this session. Written once at planning time, then amended as decisions
> change. Every plan produced in this session (including plan-mode output) is recorded here, on
> the branch. Live progress goes in `status.md`, not here.

## Goal and scope

Make the Home "Set a monthly budget" card dismissible (× icon) and replace it, once dismissed, with a single-line smaller invitation (REQ-HOME-2 A3–A6).

**Non-goals:** the Monthly budget editor, the ring card, any budget logic.

## Plan

Approved by the user: 2026-12-07 — S1 (requirement + sample) and S3 (`TD-HOME-2` light + mockups) approved in chat.

1. `HomePrefs` + test. 2. Visibility rule + wiring tests. 3. UI (card ×, single line, motion, previews). 4. Roborazzi baselines + detekt baseline regeneration. 5. `verifyAll`, UI audit, review report.

## Design and decisions

| Decision | Choice | Alternatives rejected and why |
|----------|--------|-------------------------------|
| Stress variants (stage 4) | Behaviour contract in the spec; stress renders come from the real Roborazzi tests (font 130/200, short, RTL) | The Home spec already uses this convention ("stress artboards not yet drawn; each screen gets a stress screenshot test"); drawing a second set of fakes first would be worked twice |

## Files and modules

| Path | Change | Why |
|------|--------|-----|
| `app/.../ui/home/HomePrefs.kt` | new | persisted flag |
| `HomeDashboardCards.kt`, `HomeScreen.kt`, `HomeShell.kt`, `ExpenseApp.kt` | changed | card ×, line, wiring |
| strings, previews, screenshot + unit tests, detekt baselines | changed | A3–A6 |

## Story and test traceability

| Story / scenario | Test or check |
|------------------|---------------|
| REQ-HOME-2 A3–A6 / C13–C19 | to be filled at stage 6 |

Write `n/a` for changes with no logic or unit-test surface (docs, config, build files).

## Risks and unverified items

- none

## Decision log

| # | Question | Options | Chosen | Why | Cost to change |
|---|----------|---------|--------|-----|----------------|
| D1 | Draw stress artboards at stage 4? | draw mockups / contract + real renders | contract + real Roborazzi renders | see Design and decisions | none |
| D2 | Where do the invite composables live? | keep in `HomeDashboardCards.kt` / new `HomeBudgetInvite.kt` | new file | detekt `TooManyFunctions` (13 > 11) in the old file; baselining it would hide a real smell | one file move |
| D3 | Fix detekt for the plain `:app:detekt` task | regenerate its baseline / restructure | regenerate `app/detekt-baseline.xml` (signature-only diff reviewed) | same Home signatures as the variant baselines; documented in the lint retrospective | revert the baseline file |
| D4 | The 2 unrelated date-picker baselines `recordRoborazzi` re-recorded | keep / revert | revert | outside this change | none |
| D5 | "+" glyph at large font | fixed 16 dp / scale with the label | scale | auditor finding; the fixed size looked detached at 200% | one line |
| D6 | Maven Central 429 workaround | wait ~2 h / Google mirror | mirror (user approved) | container-local `~/.gradle/init.d` script, not in the repo | delete the file |
