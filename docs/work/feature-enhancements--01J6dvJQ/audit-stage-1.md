# Audit — Stage 1: Requirement & design sample

> Run: feature/enhancements · Requirement: REQ-HOME-2 (amended, A3–A6) · Size: small · Canvas: none — the sample is a rendered before → after of the current Home baseline (no Design canvas for this small change) · Audit setting: default

## 1. Request → interpretation

- **Original request:** "let's make the set budget option as optional with the close icon, so that it won't show always. we will replace with single like (smaller version) after discarded."
- **Understood as:** the Home "Set a monthly budget" card gets a close (×) icon. Dismissing it removes the card; a single-line, smaller version of the invitation takes its place, so the budget stays reachable without a large card on screen all the time.
- **Classification:** change to existing behaviour (REQ-HOME-2 A1).

## 2. Where it lives

Service `app` (Home). Extends REQ-HOME-2 A1 (no-budget state) and A2 (editor). Screen: 03 Home, no-budget state. Code today: `HomeNoBudgetCard` (`app/.../ui/home/HomeDashboardCards.kt`), shown from `HomeScreen.kt` when `state.pace == null`; the editor opens via `onSetBudget` → `showHomeBudget` in `ExpenseApp.kt`.

## 3. Change summary versus today

| Kind | Behaviour |
|------|-----------|
| Added | × control on the card; a dismissed state with a single-line invitation; a device-local "dismissed" flag |
| Changed | the card is no longer always visible while no budget exists |
| Removed | nothing |
| Unchanged but affected | first run (no entries) shows neither; ring card once a budget is set; More → Monthly budget editor |

## 4. The requirement (summary — amended in `docs/product_requirements/app-shell/REQ-HOME-2.md`)

**Intent:** the budget invitation is optional and ignorable; once ignored it should cost almost no screen space (philosophy: simplicity, no clutter).

| ID | Rule |
|----|------|
| A3 | The card carries a × at its top-right (≥ 48 dp target, accessible name "Dismiss"). |
| A4 | Tapping × hides the card and shows a single-line "+ Set a monthly budget" text action under the month total; tapping it opens the same editor as *Set budget*. |
| A5 | The dismissal persists on the device across restarts, is never synced or exported, and is not reset by setting or removing the budget (removing a budget shows the line, not the card). |
| A6 | Neither card nor line shows on first run (no entries) or before Home has loaded; setting a budget replaces either with the ring card. |

**Cases:** C13 card + × shown · C14 × → single line, content moves up · C15 line opens editor · C16 persists across restart · C17 budget set → ring · C18 budget cleared after dismiss → line · C19 first run → neither.

**Required verification:** unit tests for the dismissal state (persist/load, default false) and for the Home wiring (× hides the card and shows the line; line and button open the editor; first run shows neither); a Roborazzi baseline per designed state (card with ×, dismissed line, plus dark and large font for the touched states); the `compose-product-auditor` pass; navigation check (the editor opens and closes back to Home).

## 5. The design sample

**Screens:** updated Home (no-budget state, two sub-states) · unchanged but affected Home with budget, Home first run, Monthly budget editor
**Navigation:** unchanged — × and the line stay on Home; the line and *Set budget* both open the existing editor.

| Before (today) | After — card with × | After — dismissed (single line) |
|----------------|---------------------|---------------------------------|
| ![](design/asis-home.png) | ![](design/home-card-dismissible-light.png) | ![](design/home-dismissed-light.png) |

- **How it works:** the card is unchanged except for a quiet × (muted, circular). × collapses it into one accent-colored text line directly under "spent this month", sized as body text; the week chart and everything below move up by about 120 dp.
- **Strengths:** reclaims the largest low-value block on Home; the budget stays one tap away; no new screens or tokens.
- **Trade-offs / cost:** one small piece of persisted state; a user who dismisses by accident has the line (and More → Monthly budget) to recover, so no undo toast is proposed.

*Sample is illustrative: rendered from the current Home baseline, light theme, sample data; the real states are drawn with the app's own components in stage 2.*

### Recommendation

One option — it is a small change with a single natural direction.

### Screen map

| Requirement | Screen |
|-------------|--------|
| A3 | Home · card with × |
| A4 | Home · dismissed (single line) |
| A5, A6 | Home (no visible difference; behaviour) |

## 6. Design-system delta

None expected: existing `ProCard`, `ProIcon` (close glyph), a text action (`ProTextAction`) and tokens. Whether a shared dismiss control already exists (`NoticeBanner` has one) is decided in stage 3 so the same role is not hand-built twice.

## 7. Assumptions & sources · Open questions

| Assumption | Source |
|------------|--------|
| "Single like (smaller version)" means a **single line** of text with an add affordance, not a smaller card | request wording; philosophy (simplicity) |
| Dismissal persists on the device and survives budget changes | "after discarded" implies a lasting choice; `QuickAccessPrefs` already stores Home preferences locally; privacy-first (local only) |
| Not shown on first run | existing code comment: first run has its own "Log your first expense" action |

| Question | Proposed default |
|----------|------------------|
| Should removing the budget bring the full card back? | No — keep the line (A5, C18) |
| Should the dismissal be undoable from Home? | No; the line and More → Monthly budget remain |

## 8. Impact and recommendations

- Screens / modules: Home only (`app`); no `feature:*` or KMP change; no iOS impact.
- Other requirements: REQ-HOME-2 amended; legacy `US-HOME-5` Scenario 7 (no budget) wording stays valid.
- Stages 2 and 4 (mockups and design detail): needed — Home screen changes.
- Stage 3 (technical design): light review — UI-only with one local preference, no contract or data-model change; the mockups are approved there.

## 9. Decision requested

☐ **Approve the requirement and design** ☐ **Changes requested** — answer the open questions inline if you can. Please also say which model should implement (the current one continues if you don't).
