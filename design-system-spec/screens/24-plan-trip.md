# 24 · Plan · Trip

**Flow:** Plans → Trip  
**Purpose:** Track a trip day by day and by category, with an optional budget, daily budget and pace.  
**Requirements:** [REQ-PLN-2](../../docs/product_requirements/plan/REQ-PLN-2.md) T1–T11, Plan core.  
**Annotations:** added in pipeline stage 4.

---

## States

| State | Light | Dark | Implementation |
|---|---|---|---|
| New trip (budget off) | ![](../screenshots/screens/plan-trip-create-light.png) | ![](../screenshots/screens/plan-trip-create-dark.png) | `GroupScreenshotTest.plan_setup_trip` |
| Detail · no budget | ![](../screenshots/screens/plan-trip-detail-nobudget-light.png) | ![](../screenshots/screens/plan-trip-detail-nobudget-dark.png) | `EventBudgetScreenshotTest.trip_detail_no_budget` |
| Detail · a rate is missing | — no mockup | — no mockup | — no baseline yet: the "No rate" note is covered by unit tests only |
| Budget this trip (sheet) | ![](../screenshots/screens/plan-trip-budget-sheet-light.png) | ![](../screenshots/screens/plan-trip-budget-sheet-dark.png) | `EventBudgetScreenshotTest.trip_budget_sheet` |
| Budget this trip (sheet) · a planned category | — no mockup | — no mockup | `EventBudgetScreenshotTest.trip_budget_sheet_planned` |
| Detail · budget, on pace | ![](../screenshots/screens/plan-trip-detail-budget-light.png) | ![](../screenshots/screens/plan-trip-detail-budget-dark.png) | `EventBudgetScreenshotTest.event_detail` `EventBudgetScreenshotTest.event_detail_dark` |
| Detail · budget, over pace | — no mockup | — no mockup | `EventBudgetScreenshotTest.trip_detail_over_pace` `EventBudgetScreenshotTest.trip_detail_over_pace_dark` |
| Detail · closed | — no mockup | — no mockup | — no baseline yet: a closed trip uses the event closed layout (edge_event_closed) |

## Behavior & interactions

- Create (T1): Name focused, optional Dates (Weekend, 1 week, custom with "N days"), **Add a budget** off by default; a trip without a limit is complete.
- No budget (T4): "N days · $X spent", average per trip day, **By day** (today marked), **Before / After the trip** groups, **By category**; no ring, no status; **Budget this trip** offers the budget.
- Budget sheet (T5): limit, trip currency, "≈ $X a day for N days", planned amounts by category, "Planned amounts are $N over the limit" note. Categories are not listed at first (requester, 2026-12): only categories with a planned amount show, **+ Plan a category** opens chips of the others to add one at a time, and each planned row has a remove button. **Save budget** and **Remove budget** stay pinned at the bottom while the rest scrolls. The approved mockup still lists every category; it predates this change.
- With a budget (T6, T7, T8): ring, Left, "You can spend $X a day for N days", daily budget and pace, **On pace** / **Over pace by $N a day**, daily bars (over-budget days in the danger colour, today outlined, text summary), planned vs spent per category; more than 14 days → bars scroll sideways with an edge fade.
- Missing rate (PC2): the expense is listed with its original amount and a **NO RATE** pill and left out of Spent; a notice row **Set rate** opens the rate screen.
- Closed (T10): result against the limit, average per day, biggest expense, **Reopen plan**.

## Component composition · shared components

| Role | Component | Note |
|---|---|---|
| Summary card | `EventBudgetSummaryCard` | same as Event and Group |
| Day bars | new `PlanDayBars` using `horizontalFadingEdge` from `FadingEdge.kt` | new, with a bounds test |
| Category plan rows | `ProIconTileRow` + progress bar token | |
| Notice row | `NoticeBanner` | rate notice |
| Pill | `ProStatePill` | NO RATE |
| Sheets, chips, fields | as Event | |

## Tokens applied

As the hub; bar height 64dp, bar gap 4dp, over colour `dbar` token, today outline `ptext`; no new colours.

## Edge / error states

Trip without dates: ring, Left and planned vs spent only (T6); before the start: "Starts in N days"; after the end, still Active: result shown (T6, PC7); 30-day trip scroll (stage 4 `long` variant).

---

## REQ-PLN-5 — Connected plans (approved)

> Option A, one page with the next action pinned. Approved. Images are in `design-system-spec/screenshots/screens/`, light and dark. Where this section conflicts with the states above, this section wins.

| State | Condition | Mockup | Implementation |
|---|---|---|---|
| Over pace | budget, during the trip | [light](../screenshots/screens/plan-trip-active-light.png) · [dark](../screenshots/screens/plan-trip-active-dark.png) | — built in stage 5 |
| No budget | no limit | [light](../screenshots/screens/plan-trip-nobudget-light.png) · [dark](../screenshots/screens/plan-trip-nobudget-dark.png) | — built in stage 5 |
| Before it starts | today before the start | [light](../screenshots/screens/plan-trip-before-light.png) · [dark](../screenshots/screens/plan-trip-before-dark.png) | — built in stage 5 |
| Over the budget | left < 0 | [light](../screenshots/screens/plan-trip-over-light.png) · [dark](../screenshots/screens/plan-trip-over-dark.png) | — built in stage 5 |
| Closed | status closed | [light](../screenshots/screens/plan-trip-closed-light.png) · [dark](../screenshots/screens/plan-trip-closed-dark.png) | — built in stage 5 |
| Rate missing | an expense has no usable rate | [light](../screenshots/screens/plan-trip-norate-light.png) · [dark](../screenshots/screens/plan-trip-norate-dark.png) | — built in stage 5 |
| Add a rate | sheet, empty | [light](../screenshots/screens/plan-rate-new-light.png) · [dark](../screenshots/screens/plan-rate-new-dark.png) | — built in stage 5 |
| Rate entered | valid rate | [light](../screenshots/screens/plan-rate-filled-light.png) · [dark](../screenshots/screens/plan-rate-filled-dark.png) | — built in stage 5 |

- **By day**: newest first, only days up to today; the three latest with **See all N days**; bar scaled to the highest day; red when above the daily budget. Before / After the trip only when not zero.
- **By category**: with a budget "$210 of $300", without one the amount, bar scaled to the highest.
- Bars replace the day-bar chart. A rate counts for this plan only.

## Annotations

1. When the trip has no dates or has not started → no per-day amount; earlier expenses are listed as Before the trip (R3).
2. When the rate field is empty, zero or not a number → Save rate stays off; up to 6 decimals are accepted (R11).
3. When a rate is saved → the notice and the new totals change in the same frame (state matrix).
4. When the sheet is dismissed or back is pressed → nothing is saved.
5. When there are more than three days → the three latest, then See all; expanded state survives rotation.
6. When an amount is too long for its place → it shrinks to fit on one line; it is never cut or wrapped (R10, max 999,999,999.99).
7. When font scale is 150 % or more, or the width is under 360 dp → the ring sits above its amount, and a row's second column moves under the name (stage 4 stress).
8. When the content is taller than the screen → everything between header and pinned button scrolls; the pinned button never scrolls away and grows with text (min 52 dp).
