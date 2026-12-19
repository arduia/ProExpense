# 22 · Plans hub

**Flow:** Plans (tab `Budget` → label "Plans")  
**Purpose:** One place for every plan — Events, Trips and Group costs — with an at-a-glance limit status per plan.  
**Requirements:** [Plan core](../../docs/product_requirements/plan/index.md) PC1–PC14 (this screen: PC5, PC6, PC7, PC10). Replaces `07-event-budget.md`.  
**Annotations:** added in pipeline stage 4.

---

## States

| State | Light | Dark |
|---|---|---|
| Content (all three types, an over-limit event, a trip without a budget, New plan tile) | ![](../screenshots/screens/plan-hub-content-light.png) | ![](../screenshots/screens/plan-hub-content-dark.png) |
| Empty (three type cards, plans are optional) | ![](../screenshots/screens/plan-hub-empty-light.png) | ![](../screenshots/screens/plan-hub-empty-dark.png) |
| Loading | ![](../screenshots/screens/plan-hub-loading-light.png) | ![](../screenshots/screens/plan-hub-loading-dark.png) |
| All filter with archived plans row | ![](../screenshots/screens/plan-hub-all-archived-light.png) | ![](../screenshots/screens/plan-hub-all-archived-dark.png) |
| Archived plans list | ![](../screenshots/screens/plan-hub-archived-light.png) | ![](../screenshots/screens/plan-hub-archived-dark.png) |
| Plan actions sheet | ![](../screenshots/screens/plan-plan-actions-light.png) | ![](../screenshots/screens/plan-plan-actions-dark.png) |

## Behavior & interactions

- Filters **Active** (default), **Closed**, **All** (PC5). Active is sorted by end date soonest first, then plans without dates by latest expense; Closed by closed date, newest first.
- Card summary by type (PC5): Event — ring, percent, "$N left" or "$N over"; Trip with a budget — ring, "$N left" and pace; Trip without a budget — "$X spent · N days"; Group cost — "My share $X of $limit" with a limit, "$N left in the fund" with a fund, else "$N owed to you" / "$N you owe" / "All settled".
- The over-limit card uses the danger ring and an **OVER** pill (text + colour, never colour alone).
- Tap a card → that plan's detail. Last tile **New plan** → type chooser, then the type's create sheet (PC6).
- **Archived plans (N)** row appears at the end of **All** only when archived plans exist; it opens the archived list, where each plan has **Unarchive** (PC5, PC7).
- Empty: three type cards (Event, Trip, Group cost) with one line each, the note that plans are optional, and **New plan**.
- Loading shows placeholder cards; the empty state is never shown until the plan list has settled (state matrix, TD-PLN-1).

## Component composition · shared components

| Role | Component (`ui/design/`) | Note |
|---|---|---|
| Header, eyebrow + title | `ProFlatHeader` / tab header as Journal | same as other tab roots |
| Filter chips | `ProFilterChip` | same as Journal filters |
| Plan card | `EventBudgetCard` / `EventRingCard` → generalised to `PlanCard` | extract: one card, three summaries |
| Ring | `ProPercentRing` | |
| Type / status pill | `ProStatePill` | |
| New plan tile | dashed tile as `AddHintChip` family | existing "New event" tile |
| Bottom nav | `HomeBottomNav` (`HomeNavTab.Budget`, label "Plans") | label change only |
| Actions sheet | `ProBottomSheetHost` + `ProOptionRow` | |

## Tokens applied

Colors `ProExpenseTheme.colors` (primary, ptext, danger, gold, success, tint family); type: eyebrow mono 11sp upper, title display 30sp, card amount `cardAmount`; shape: card radius 16dp; spacing: 20dp margins, 12dp grid gap. No new tokens.

## Edge / error states

Long plan names wrap to two lines then ellipsize; more than ~12 plans scroll (lazy grid); the grid reflows to one column at 200% font scale (stage 4 stress variants).
