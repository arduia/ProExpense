# Audit — Stage 3: Technical solution and mockup review

> Run: feature/enhancements · Requirement: REQ-HOME-2 (A3–A6) · Technical design: `docs/technical_designs/app-shell/TD-HOME-2.md` · Review: light · Approved design option: the stage 1 before → after sample (no Design canvas for this small change)

# Part A — Technical solution (for approval)

## 1. Requirement → solution

Home's "Set a monthly budget" card gets a × (A3); × collapses it into a single "+ Set a monthly budget" line (A4); the choice is stored in one local SharedPreferences boolean, loaded once in `ExpenseApp` like `QuickAccessPrefs` (A5); first run shows neither (A6). UI-only, in `app`.

## 2. Options and recommendation

| Criterion | A — SharedPreferences (`HomePrefs`) | B — DataStore / `core:storage` | C — in-memory |
|-----------|-------------------------------------|---------------------------------|---------------|
| Architecture fit | Same as `QuickAccessPrefs` | New seam for one boolean | Not persistent |
| iOS compatibility | None (app-only) | `expect`/`actual` | None |
| Blast radius | One file + Home params | Contracts, both platforms | Home only |
| Risk and reversibility | Low | Medium | Low |
| Effort | Small | Large | Small |

**Recommended:** A — existing pattern, smallest change that persists. **Rejected:** B — heavier than one boolean; C — breaks A5.

## 3. Planned technical design

New `HomePrefs.kt`; `HomeNoBudgetCard` gains `dismissed` and `onDismiss`; params threaded through `HomeScreenContent` and `HomeShell`; `ExpenseApp` holds and saves the flag. × is the close glyph with `proIconClickable` (48 dp) in a row with the title; the line is `ProTextAction` with a leading add glyph; collapse is animated and respects reduce-motion. No `feature:*`/`core:*` change, no iOS impact, no network, no PII.

## 4. Class relationships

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

## 5. Database schema

**No schema change:** one SharedPreferences boolean (`budget_invite_dismissed`, default false); Room untouched.

## 5a. Navigation stack and shared components

| Screen | Entered from | On-screen back → | System back → | `BackHandler` owner · order |
|--------|--------------|------------------|---------------|-----------------------------|
| Home | tab root | n/a | exit (root rule) | unchanged |
| Monthly budget overlay | Home button or line | Home | Home | unchanged |

| UI role | Reuse / extract / new | Component | Screens |
|---------|-----------------------|-----------|---------|
| Dismiss control | reuse | close glyph + `proIconClickable` | Home card, `NoticeBanner` |
| Single-line action | reuse | `ProTextAction` | Home |
| Card, button | reuse | `ProCard`, `ProButton` | Home |

## 6. Engineering trade-offs

| # | Decision | Options | Recommended | Why |
|---|----------|---------|-------------|-----|
| 1 | Where the flag lives | prefs / DataStore / memory | prefs | existing pattern |
| 2 | Reset on budget change | reset / keep | keep | user already dismissed |
| 3 | Share `NoticeBanner`'s dismiss | extract / reuse parts | reuse parts | extract at a third copy |

## 7. Impact and side effects

| Affected | Evidence | Protected by |
|----------|----------|--------------|
| `HomeNoBudgetCard` | one caller (`HomeScreen.kt:274`) + preview | compile, previews |
| `HomeScreenContent` / `HomeShell` | `ExpenseApp.kt`, `UiCatalogContent.kt`, wiring and screenshot tests | default params |
| detekt baselines | long-signature entries re-key | regenerate per `kotlin-lint-style` |
| `home_casual*` baselines | no-budget Home changes | Roborazzi record + verify |

## 8. Build plan · Test plan

Prefs + test → visibility rule and wiring tests (C13–C19) → UI, previews → Roborazzi baselines (card, dismissed, dark, 130%/200% font) → `verifyAll`. Required verification as in the requirement summary.

## 9. Risks · Assumptions · Open questions

- Risk: mechanical detekt baseline churn. Assumption: dismissal is device-wide (single local profile).

| Question | Proposed default |
|----------|------------------|
| Animate the collapse? | Yes, reduce-motion aware |

*Approving this review approves every proposed default; after approval I apply them and any later decision without asking, and list them at the manual audit.*

# Part B — Mockup design (for approval)

## 10. Deviations from the approved sample

None — light and dark states added inside the approved direction.

## 11. Mockups — every screen and state

### Home — card with × (case C13)

| Light | Dark |
|-------|------|
| ![light](design/home-card-dismissible-light.png) | ![dark](design/home-card-dismissible-dark.png) |

### Home — dismissed, single line (cases C14–C18)

| Light | Dark |
|-------|------|
| ![light](design/home-dismissed-light.png) | ![dark](design/home-dismissed-dark.png) |

First run (C19) is unchanged: neither card nor line, as in the existing empty Home.

## 12. Design-system delta · Auditor verdict · Design open questions

Design-system delta: none. `compose-product-auditor` (planning): clean, four flags carried into the build (× in the title row; line wraps at 200% font; animated shift with reduce-motion; flag read before first draw). Full report: `design/design-report.md`. Draft spec: `design-system-spec/screens/03-home.md` state ⑥.

# Decision requested

☐ **Approve the solution and the mockups**  ☐ **Changes requested** — to the solution, or to the mockups (Part B). Please also name the implementation model, or the current one continues.
