# Verification — feature/enhancements · REQ-HOME-2 (A3–A6)

## Requirement matrix

| Requirement / case | Test or manual check | Result |
|--------------------|----------------------|--------|
| A3 / C13 — card with × and Set budget | `HomeScreenNavigationWiringTest.noBudgetCard_showsDismissControl_andSetBudget`; baselines `home_casual`, `home_casual_dark`, `home_casual_font200`, `home_casual_rtl`, `home_casual_compactPhone` | ✅ pass |
| A4 / C14 — × invokes the dismissal | `tappingDismiss_invokesOnDismissBudgetInvite` | ✅ pass |
| A4 / C14, C15 — dismissed: single line, no card; line opens the editor | `dismissed_showsSingleLine_withoutCard_andLineOpensEditor`; baselines `home_casual_dismissed`, `_dark`, `_font200`, `_rtl` | ✅ pass |
| A5 / C16 — persists across restart | `HomePrefsTest` (default false, round trip, reset) — the flag is read from SharedPreferences when `ExpenseApp` first composes | ✅ pass |
| A5 / C18 — not reset by clearing the budget | `dismissed_thenBudgetCleared_showsLine_notCard`; the flag is only ever written by the dismissal; nothing in budget set/clear touches it (code read: `ExpenseApp.kt` `onBudgetChanged`/`monthlyBudget` paths) | ✅ pass (UI transition) + code read (flag has one writer) |
| A6 / C19 — first run shows neither | `firstRun_showsNeitherCardNorLine_evenWhenDismissed`, existing `firstRun_hidesSetBudgetInvitation` | ✅ pass |
| A6 / C17 — budget set shows neither | `withBudget_showsNeitherCardNorLine` | ✅ pass |

## Required verification

| Item | How proven | Result |
|------|------------|--------|
| Unit tests for the dismissal state | `HomePrefsTest` 3/3 | ✅ |
| Home wiring tests | `HomeScreenNavigationWiringTest` 14/14 (6 new) | ✅ |
| Roborazzi baseline per designed state, plus dark and large font | 5 new baselines, 8 existing no-budget baselines re-recorded; `verifyAll` includes verify | ✅ |
| `compose-product-auditor` pass | see UI audits | ✅ |
| Navigation check | see matrix | ✅ |

## Navigation matrix

| Screen | Entered from | On-screen back → | System back → | Same? | Proof |
|--------|--------------|------------------|---------------|-------|-------|
| Home | tab root | n/a | exit (root rule) | n/a | unchanged; no back handler touched (`git diff` shows only the new `onDismissBudgetInvite` argument in `ExpenseApp.kt`) |
| Monthly budget overlay | Home *Set budget* or the dismissed line | Home | Home | ✅ | both entry points call the same `onSetBudget` → `showHomeBudget`; wiring tests prove each fires it once |

Root rule: unchanged code path; nothing new draws above the PIN lock.

## Shared components

| Role | Shared component | Screens using it | Measured | Hand-built copies | Result |
|------|------------------|------------------|----------|-------------------|--------|
| Dismiss control | `ProIcon(Close)` + `proIconClickable` | Home card, `NoticeBanner` | same glyph size (iconNav) and muted tint; 48 dp target | none added | ✅ |
| Single-line action | `ProTextAction` | Home | 48 dp tall, ripple hugs the label | none | ✅ |
| Card, button | `ProCard`, `ProButton` | Home | unchanged | none | ✅ |

## Commands

| Command | Outcome |
|---------|---------|
| `./gradlew :app:compileDevDebugKotlin` | ✅ |
| `./gradlew :app:testDevDebugUnitTest --tests *HomePrefsTest --tests *HomeScreenNavigationWiringTest` | ✅ 17/17 |
| `./gradlew :app:recordRoborazziDevDebug` | ✅ (2 unrelated date-picker baselines it also changed were reverted) |
| `./gradlew verifyAll` | ✅ BUILD SUCCESSFUL, exit 0 (3m 44s, on the pushed code) |

## UI audits

- `compose-product-auditor` (post-implementation): 3 Low findings. Fixed: the "+" glyph did not scale at 200% font (now sized from the label's font size, re-rendered); no RTL baseline for the dismissed state (added and reviewed). Deferred: `proClickable` and `proCircularRippleClickable` default to no `Role`, so TalkBack does not announce "button" for the × and the line — shared helper behaviour on every `ProTextAction` and `proIconClickable`, out of this change's scope.
- Design conformance: the new states have no canvas artboard (the stage 1 sample was rendered from the Home baseline), so the render-and-compare ran against the approved before → after mockups instead: card, dismissed line, light, dark — match. Not run against `scripts/canvas-render/` for those states.

## Rounds (5 ⇄ 6)

| Round | Findings returned | Fix commit | Re-verification | Count |
|-------|-------------------|------------|-----------------|-------|
| 1 | detekt: plain `:app:detekt` unbaselined (found by `verifyAll`) | `e80a74dd` | `verifyAll` ✅ | 1 |
| 1 | auditor: "+" glyph size, RTL baseline | `e80a74dd` | re-rendered, `verifyAll` ✅ | 1 |
| 2 | review report: C18 proven by reading only | this commit | wiring tests 14/14 ✅ | 1 |

## Escalations

none

## Deviations from the technical design

- The invite composables moved to a new file `HomeBudgetInvite.kt` instead of staying in `HomeDashboardCards.kt` (detekt `TooManyFunctions`).
- none other.
