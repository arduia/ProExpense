# TD-HOME-4 — Dismissible budget invitation on Home

> **Service:** `app` (Home) · **Requirements:** REQ-HOME-2 A3–A6 · **Screens:** 03 Home (no-budget state)
> **Status:** ✅ Implemented  *(light review: UI-only, one local preference)*

## As built

- The invite composables (`HomeNoBudgetCard`, the card and the single line) live in `HomeBudgetInvite.kt`, not `HomeDashboardCards.kt` — the latter would have exceeded detekt's function-count limit.
- The flag is `HomePrefs.loadBudgetInviteDismissed` / `saveBudgetInviteDismissed` (SharedPreferences `home_prefs`), carried to the UI as `HomeUiState.budgetInviteDismissed`.
- The × is a 48 dp `proIconClickable` pulled 12 dp into the card's corner; the title reserves 48 dp so it never runs under it. The "+" glyph is sized from the label's font size so it scales with large text.
- Collapse uses `animateContentSize` with `motion.fadeDurationMillis`, or `snap()` when reduce-motion is on.

## Scope

Covers A3–A6 (× on the card, single-line invitation, persisted dismissal, first-run rule). Not covered: the Monthly budget editor and the ring card.

## Current state

- `HomeNoBudgetCard` (`app/.../ui/home/HomeDashboardCards.kt`) renders the month total and the invitation card; `onSetBudget == null` on first run hides the card.
- `HomeScreen.kt` shows it when `state.budgetLoaded && !state.isLoading && state.pace == null`, passing `onSetBudget.takeUnless { state.isEmpty }`.
- `HomeShell.kt` and `ExpenseApp.kt` thread `onSetBudget`, which sets `showHomeBudget`.
- `QuickAccessPrefs` (SharedPreferences, loaded in `ExpenseApp` with `remember`) is the existing Home preference pattern.

## Options

| Criterion | A — SharedPreferences object (`HomePrefs`) | B — DataStore / `core:storage` setting | C — in-memory only |
|-----------|---------------------------------------------|----------------------------------------|--------------------|
| Architecture fit | Matches `QuickAccessPrefs` | New storage seam for one boolean | Fits, but not persistent |
| iOS compatibility | Android-only, in `app`; no KMP impact | Needs `expect`/`actual` | None |
| Product principles | Local, private | Local, private | Fails A5 (must persist) |
| Blast radius | One new file + Home params | Contracts + both platforms | Home only |
| Risk and reversibility | Low; trivially reversible | Medium | Low |
| Testability | Robolectric context test | Fake at repository boundary | Easy |
| Effort and size | Small | Large | Small |

**Recommended:** A — same pattern as the existing Home preference, smallest change that meets A5. **Rejected:** B — heavier than one boolean needs; revisit if more Home settings appear. C — does not persist.

## Chosen design

- **Module impact** (dependency order): new `HomePrefs.kt` in `app/.../ui/home/` (`loadBudgetInviteDismissed(context)`, `saveBudgetInviteDismissed(context, Boolean)`); `HomeDashboardCards.kt` (`HomeNoBudgetCard` gains `dismissed: Boolean` and `onDismiss`, renders card + × or single line); `HomeScreen.kt` / `HomeShell.kt` (thread `budgetInviteDismissed`, `onDismissBudgetInvite`); `ExpenseApp.kt` (hold the flag with `remember`, load once, save on dismiss); strings (`home_set_budget_dismiss` reuses existing `dismiss`; line text reuses `home_set_budget_title`).
- **Contracts:** none outside `app`. No `feature:*` or `core:*` change.
- **Data:** one boolean in SharedPreferences (`home_prefs` / `budget_invite_dismissed`, default false); never exported, synced or logged.
- **Logic:** visibility = `!state.isEmpty` (A6) × `dismissed` (card vs line); the rule is a pure function of `HomeUiState` and the flag, unit-testable.
- **UI architecture:** stateless content composables; flag hoisted in `ExpenseApp` like `quickAccessVisible`; × via `ProIconGlyph.Close` + `proIconClickable`; line via `ProTextAction` with a leading add glyph; collapse animated through the project's motion tokens and `rememberProReduceMotion()`.
- **Platform seams and iOS:** none; Android UI shell only.
- **Errors and edge handling:** a failed prefs read falls back to not dismissed (card shown); rapid double tap on × is idempotent.
- **Security and privacy:** local flag only, no network, no PII.

### Class relationships

```mermaid
classDiagram
  class ExpenseApp
  class HomePrefs {
    <<object, new>>
    +loadBudgetInviteDismissed(Context) Boolean
    +saveBudgetInviteDismissed(Context, Boolean)
  }
  class HomeShell
  class HomeScreenContent
  class HomeNoBudgetCard {
    <<changed>>
  }
  ExpenseApp --> HomePrefs
  ExpenseApp --> HomeShell
  HomeShell --> HomeScreenContent
  HomeScreenContent --> HomeNoBudgetCard
```

### Database schema

**No schema change:** one SharedPreferences boolean; Room is untouched.

## Navigation stack

| Screen | Entered from | On-screen back → | System back → | `BackHandler` owner · order |
|--------|--------------|------------------|---------------|-----------------------------|
| Home | tab root | n/a (tab) | exit via root rule | unchanged |
| Monthly budget (overlay) | Home card button or line | Home | Home | unchanged (`showHomeBudget`) |

Root rule: tab → Home → exit. PIN lock covers everything; nothing new draws above it.

## Shared components

| UI role | Reuse / extract / new | Component (`ui/design/`) | Screens using it |
|---------|-----------------------|--------------------------|------------------|
| Dismiss control | reuse close glyph + `proIconClickable` (extract only if a second hand-built copy appears; `NoticeBanner` has its own today) | `ProIcon` / `proIconClickable` | Home card; `NoticeBanner` |
| Single-line action | reuse | `ProTextAction` | Home |
| Card surface, button | reuse | `ProCard`, `ProButton` | Home |

## Engineering trade-offs

| # | Decision | Options and their cost | Recommended | Why |
|---|----------|------------------------|-------------|-----|
| 1 | Where the flag lives | A prefs / B DataStore / C memory | A | see Options |
| 2 | Reset on budget change | reset / keep | keep (A5) | the user already dismissed once |
| 3 | Share `NoticeBanner`'s dismiss control | extract now / reuse parts | reuse parts | one more hand-built copy would be the second; extract only if a third appears |

## Impact and side effects

| Affected | Evidence | Protected by |
|----------|----------|--------------|
| `HomeNoBudgetCard` callers | only `HomeScreen.kt:274` and its preview | compile + previews |
| `HomeScreenContent` / `HomeShell` signatures | called from `ExpenseApp.kt`, `UiCatalogContent.kt`, `HomeScreenNavigationWiringTest`, screenshot tests | default params keep callers compiling |
| detekt baselines | entries keyed on these long signatures change | regenerate per `kotlin-lint-style` |
| Screenshot baselines | `home_casual*` (no-budget) change | Roborazzi record + verify |
| Existing test `tappingSetBudget_invokesOnSetBudget` | still valid for the card | kept |

## Build plan · Test plan

1. `HomePrefs` + test (default false, save/load round trip) — A5.
2. Visibility rule + Home wiring tests (× hides card, line opens editor, first run neither, budget set → ring) — C13–C19.
3. UI: card ×, single line, animation, previews per state.
4. Roborazzi baselines: card, dismissed, dark, 130% / 200% font.
5. `./gradlew verifyAll`.

## Risks · Assumptions · Open questions

- Risk: detekt baseline churn from signature changes (mechanical).
- Assumption: dismissal is device-wide, not per-profile (the app has one local profile).
