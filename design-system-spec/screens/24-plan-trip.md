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

## REQ-PLN-5 — Connected plans (proposed)

> Option A, one page with the next action pinned. Draft until the stage 3 review is approved. Images are in the canvas "Pro Expense — Connected plans (REQ-PLN-5)" and are committed here, light and dark, at stage 4. Where this section conflicts with the states above, this section wins.

| State | Condition | Mockup | Implementation |
|---|---|---|---|
| Over pace | budget, during the trip | `plan-trip-active` | — built in stage 5 |
| No budget | no limit | `plan-trip-nobudget` | — built in stage 5 |
| Before it starts | today before the start | `plan-trip-before` | — built in stage 5 |
| Over the budget | left < 0 | `plan-trip-over` | — built in stage 5 |
| Closed | status closed | `plan-trip-closed` | — built in stage 5 |
| Rate missing | an expense has no usable rate | `plan-trip-norate` | — built in stage 5 |
| Add a rate | sheet, empty | `plan-rate-new` | — built in stage 5 |
| Rate entered | valid rate | `plan-rate-filled` | — built in stage 5 |

- **By day**: newest first, only days up to today; the three latest with **See all N days**; bar scaled to the highest day; red when above the daily budget. Before / After the trip only when not zero.
- **By category**: with a budget "$210 of $300", without one the amount, bar scaled to the highest.
- Bars replace the day-bar chart. A rate counts for this plan only.
