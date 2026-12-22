# 22 · Plans hub

**Flow:** Plans (tab `Budget` → label "Plans")  
**Purpose:** One place for every plan — Events, Trips and Group costs — with an at-a-glance limit status per plan.  
**Requirements:** [Plan core](../../docs/product_requirements/plan/index.md) PC1–PC14 (this screen: PC5, PC6, PC7, PC10). Replaces `07-event-budget.md`.  
**Annotations:** added in pipeline stage 4.

---

## States

| State | Light | Dark | Implementation |
|---|---|---|---|
| Content (all three types, an over-limit event, a trip without a budget, New plan tile) | ![](../screenshots/screens/plan-hub-content-light.png) | ![](../screenshots/screens/plan-hub-content-dark.png) | `EventBudgetScreenshotTest.event_list` `EventBudgetScreenshotTest.event_list_dark` |
| Empty (three type cards, plans are optional) | ![](../screenshots/screens/plan-hub-empty-light.png) | ![](../screenshots/screens/plan-hub-empty-dark.png) | `EventBudgetScreenshotTest.event_empty` `EventBudgetScreenshotTest.event_empty_dark` |
| Loading | ![](../screenshots/screens/plan-hub-loading-light.png) | ![](../screenshots/screens/plan-hub-loading-dark.png) | `EventBudgetScreenshotTest.event_loading` |
| All filter with archived plans row | ![](../screenshots/screens/plan-hub-all-archived-light.png) | ![](../screenshots/screens/plan-hub-all-archived-dark.png) | — the All filter is screen state no capture can set; HubArchiveTest proves the archived row by interaction |
| Archived plans list | — no mockup | — no mockup | `HubArchiveTest.archivedListBaseline` |
| Plan actions sheet | ![](../screenshots/screens/plan-plan-actions-light.png) | ![](../screenshots/screens/plan-plan-actions-dark.png) | `EventBudgetScreenshotTest.plan_actions_sheet` |

## Behavior & interactions

- Filters **Active** (default), **Closed**, **All** (PC5). Active is sorted by end date soonest first, then plans without dates by latest expense; Closed by closed date, newest first.
- Card summary by type (PC5): Event — ring, percent, "$N left" or "$N over"; Trip with a budget — ring, "$N left" and pace; Trip without a budget — "$X spent · N days"; Group cost — ring and "$N left" with a total budget, "$N left in the fund" while the fund has money, else "$X spent" (REQ-PLN-4 S5, S11).
- Every card has the type tile (Event calendar, Trip plane, Group cost people) and a mono type pill (REQ-PLN-4 S11); without a limit the amount stands alone with its caption, no ring.
- The over-limit card uses the danger ring, an amber tile and an **OVER** pill (text + colour, never colour alone).
- Tap a card → that plan's detail. Last tile **New plan** → type chooser, then the type's create sheet (PC6).
- **Archived plans (N)** row appears at the end of **All** only when archived plans exist; it opens the archived list, where each plan has **Unarchive** (PC5, PC7).
- Empty: three type cards (Event, Trip, Group cost) with one line each, the note that plans are optional, and **New plan**.
- Loading shows placeholder cards; the empty state is never shown until the plan list has settled (state matrix, TD-PLN-1).

## Component composition · shared components

| Role | Component (`ui/design/`) | Note |
|---|---|---|
| Header, eyebrow + title | `ProFlatHeader` / tab header as Journal | same as other tab roots |
| Filter chips | `ProFilterChip` | same as Journal filters |
| Plan card | `EventRingCard` + `PlanTypeTile` + `PlanTypePill` | one card, summary by type (`planCardSummary`) |
| Ring | `ProPercentRing` | |
| Type / OVER pill | `PlanTypePill` | |
| New plan tile | dashed tile as `AddHintChip` family | existing "New event" tile |
| Bottom nav | `HomeBottomNav` (`HomeNavTab.Budget`, label "Plans") | label change only |
| Actions sheet | `ProBottomSheetHost` + `ProOptionRow` | |

## Tokens applied

Colors `ProExpenseTheme.colors` (primary, ptext, danger, gold, success, tint family); type: eyebrow mono 11sp upper, title display 30sp, card amount `cardAmount`; shape: card radius 16dp; spacing: 20dp margins, 12dp grid gap. No new tokens.

## Edge / error states

Long plan names wrap to two lines then ellipsize; more than ~12 plans scroll (lazy grid); the grid reflows to one column at 200% font scale (stage 4 stress variants).

---

## REQ-PLN-5 — Connected plans (approved)

> Option A, one page with the next action pinned. Approved. Images are in `design-system-spec/screenshots/screens/`, light and dark. Where this section conflicts with the states above, this section wins.

| State | Condition | Mockup | Implementation |
|---|---|---|---|
| Active | plans exist | [light](../screenshots/screens/plan-hub-active-light.png) · [dark](../screenshots/screens/plan-hub-active-dark.png) | `EventBudgetScreenshotTest.event_list` `EventBudgetScreenshotTest.event_list_dark` |
| First time | settled, no plan at all | [light](../screenshots/screens/plan-hub-none-light.png) · [dark](../screenshots/screens/plan-hub-none-dark.png) | `EventBudgetScreenshotTest.event_empty` `EventBudgetScreenshotTest.event_empty_dark` |
| Only archived | settled, archived plans only | [light](../screenshots/screens/plan-hub-onlyarchived-light.png) · [dark](../screenshots/screens/plan-hub-onlyarchived-dark.png) | `PlanPageScreenshotTest.hub_only_archived` `PlanPageScreenshotTest.hub_only_archived_dark` |
| Loading | plans not read yet | [light](../screenshots/screens/plan-hub-loading-light.png) · [dark](../screenshots/screens/plan-hub-loading-dark.png) | `EventBudgetScreenshotTest.event_loading` |

- **Archived plans (N)** shows under every filter and in the empty state whenever one exists.
- Trip card: per-day amount and pace; every amount in the plan's currency.
- A card opens the plan as its own route; back returns to the hub with the same filter and scroll position.

## Annotations

1. When a card's name is long → two lines, then an ellipsis; the amount and Over pill stay visible.
2. When a filter has no plan → the filter-empty text shows only after the list for that filter has settled.
3. When back is pressed on an opened plan → same filter and scroll position; after process death the open plan returns.
4. When an amount is too long for its place → it shrinks to fit on one line; it is never cut or wrapped (R10, max 999,999,999.99).
5. When font scale is 150 % or more, or the width is under 360 dp → the ring sits above its amount, and a row's second column moves under the name (stage 4 stress).
6. When the content is taller than the screen → everything between header and pinned button scrolls; the pinned button never scrolls away and grows with text (min 52 dp).
