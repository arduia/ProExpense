# 23 · Plan · Event

**Flow:** Plans → Event  
**Purpose:** Keep an occasion's expenses against a limit and say what matters: must-have and nice-to-have items, each with an expected cost, a bought tick and the real expense.  
**Requirements:** [REQ-PLN-1](../../docs/product_requirements/plan/REQ-PLN-1.md) E1–E11, Plan core. Replaces `08-event-detail.md`.  
**Annotations:** added in pipeline stage 4.

---

## States

| State | Light | Dark |
|---|---|---|
| New event (template, name, limit, dates) | ![](../screenshots/screens/plan-event-create-light.png) | ![](../screenshots/screens/plan-event-create-dark.png) |
| New event · validation | ![](../screenshots/screens/plan-event-create-error-light.png) | ![](../screenshots/screens/plan-event-create-error-dark.png) |
| Detail · active | ![](../screenshots/screens/plan-event-detail-light.png) | ![](../screenshots/screens/plan-event-detail-dark.png) |
| Detail · over limit | ![](../screenshots/screens/plan-event-detail-over-light.png) | ![](../screenshots/screens/plan-event-detail-over-dark.png) |
| Detail · closed | ![](../screenshots/screens/plan-event-detail-closed-light.png) | ![](../screenshots/screens/plan-event-detail-closed-dark.png) |
| Add / edit item | ![](../screenshots/screens/plan-materials-editor-light.png) | ![](../screenshots/screens/plan-materials-editor-dark.png) |

## Behavior & interactions

- Create (E1, E2): template chips Wedding, Party, Birthday, Moving, Blank; the template adds a starting item list with priorities and no costs; Name is focused with the template name selected; Limit required; Dates optional with "N days · ≈ $X/day".
- Detail order (E7): status chip, name, dates + days left, summary card, **Must-have** section, **Nice-to-have** section, **Latest expenses** (3 + See all), pinned **+ Add Expense**.
- Items (E3): tap row → Add / edit item sheet; the **checkbox** is its own 48dp target (bought mark, creates no expense); the trailing **+** tile on a not-yet-recorded item opens the quick log prefilled with the item's title and expected cost (E5); a recorded item shows "recorded $X".
- Planned totals per priority with the two notes (E4); "All must-haves bought" (E6).
- Over limit (E8): ring and amount in danger tone, "Over by $N", note, **Raise limit**.
- Closed (E9): final result, average per day, biggest expense, read-only items, **Reopen plan**.
- Reorder by drag or Move up / Move down in the item's menu (PC14).

## Component composition · shared components

| Role | Component | Note |
|---|---|---|
| Summary card | `EventBudgetSummaryCard` | shared with Trip / Group summary |
| Item row | `ProIconTileRow` variant with checkbox lead + trailing record tile | **extract** `PlanItemRow` |
| Section header | `ProSectionHeader` | |
| Chips, switch, fields | `ProChoicePill`, `ProSwitch`, fields as Add Expense | |
| Sheets | `ProBottomSheetHost` | create, item, actions |
| Reorder | `rememberReorderState` | |

## Tokens applied

As the Plans hub; checkbox 22dp visual in a 48dp target; record tile 44dp, radius from `shapes`; no new tokens.

## Edge / error states

Validation per PC6 (duplicate, limit 0, end before start); 50-item cap message; item title ≤ 40; a deleted linked expense clears the item link and keeps the tick (E5).
