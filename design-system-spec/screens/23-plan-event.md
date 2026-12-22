# 23 · Plan · Event

**Flow:** Plans → Event  
**Purpose:** Keep an occasion's expenses against a limit and say what matters: must-have and nice-to-have items, each with an expected cost, a bought tick and the real expense.  
**Requirements:** [REQ-PLN-1](../../docs/product_requirements/plan/REQ-PLN-1.md) E1–E11, Plan core. Replaces `08-event-detail.md`.  
**Annotations:** added in pipeline stage 4.

---

## States

| State | Light | Dark | Implementation |
|---|---|---|---|
| New event (name, limit, dates; the mockup's Start from chips were removed, E1) | ![](../screenshots/screens/plan-event-create-light.png) | ![](../screenshots/screens/plan-event-create-dark.png) | `GroupScreenshotTest.plan_setup_event` `EventBudgetScreenshotTest.event_create` |
| New event · with items | — no mockup | — no mockup | `GroupScreenshotTest.plan_setup_event_items` |
| New event · validation | ![](../screenshots/screens/plan-event-create-error-light.png) | ![](../screenshots/screens/plan-event-create-error-dark.png) | `EventBudgetScreenshotTest.edge_event_errors` |
| Detail · active | ![](../screenshots/screens/plan-event-detail-light.png) | ![](../screenshots/screens/plan-event-detail-dark.png) | — superseded by the REQ-PLN-5 state table below |
| Detail · over limit | ![](../screenshots/screens/plan-event-detail-over-light.png) | ![](../screenshots/screens/plan-event-detail-over-dark.png) | — superseded by the REQ-PLN-5 state table below |
| Detail · closed | ![](../screenshots/screens/plan-event-detail-closed-light.png) | ![](../screenshots/screens/plan-event-detail-closed-dark.png) | — superseded by the REQ-PLN-5 state table below |
| Add / edit item | ![](../screenshots/screens/plan-materials-editor-light.png) | ![](../screenshots/screens/plan-materials-editor-dark.png) | `EventBudgetScreenshotTest.event_item_sheet_new` `EventBudgetScreenshotTest.event_item_sheet` |

## Behavior & interactions

- Create (E1, E2): Name (focused), Limit (required), optional Dates with "N days · ≈ $X/day". A new event starts with **no items**: there are no templates and no default must-have or nice-to-have lists; the create screen has **Must-have** and **Nice-to-have** sections (rows open the item sheet, **+ Add an item** adds) so items can be listed from the start. After an expense is added from the detail the app returns to the detail (E13).
- Detail order (E7): status chip, name, dates + days left, summary card, **Must-have** section, **Nice-to-have** section, **Latest expenses** (3 + See all), pinned **+ Add Expense**.
- Items (E3): tap row → Add / edit item sheet; the **checkbox** is a rounded square (`ProCheckbox`, success fill and a check when bought) and its own 48dp target: on an item not yet bought it opens the expense entry like **Record**, on a bought one it is fixed (E5); there is no bought switch in the sheet. The status line reads "bought · recorded $X", or "to buy · **Record** · expected $X"; **Record** opens the quick log prefilled with the item's title and expected cost (E5). The expected cost sits at the trailing edge. Each section ends with **+ Add an item**.
- Planned totals per priority in the section header ("planned $1,650 of $2,000", "planned $200") with the two notes (E4); "All must-haves bought" (E6).
- Add / edit item sheet: Item with a 0/40 counter, Expected cost, Priority, Save item, then a centred **Delete item** (no move buttons: rows sort by drag).
- Over limit (E8): ring and amount in danger tone, "Over by $N", note, **Raise limit**.
- Closed (E9): final result, average per day, biggest expense, read-only items, **Reopen plan**.
- Reorder: drag the handle at the end of a row (`ProDragHandle`, shared with Quick access), or long-press the row, and drag it within its section. The handle is added after mockup approval at the requester's ask, so the approved mockups do not draw it (design deviation by request); the lifted row rises above its neighbours. TalkBack gets **Move up** / **Move down** row actions (PC14). Not on a closed plan.

## Component composition · shared components

| Role | Component | Note |
|---|---|---|
| Summary card | `EventBudgetSummaryCard` | shared with Trip / Group summary |
| Item row | `ProCheckbox` lead, title and status line, trailing amount | `EventItemsSection` |
| Checkbox | `ProCheckbox` (rounded square, `shapes.checkbox`, `dimensions.checkbox`) | shared |
| Section header | `ProSectionHeader` | |
| Chips, switch, fields | `ProChoicePill`, `ProSwitch`, fields as Add Expense | |
| Sheets | `ProBottomSheetHost` | create, item, actions |
| Reorder | `rememberReorderState` | |

## Tokens applied

As the Plans hub; checkbox 22dp visual (`dimensions.checkbox`) with a 6dp radius (`shapes.checkbox`) in a 48dp target.

## Edge / error states

Validation per PC6 (duplicate, limit 0, end before start); 50-item cap message; item title ≤ 40; a deleted linked expense clears the item link and keeps the tick (E5).

---

## REQ-PLN-5 — Connected plans (approved)

> Option A, one page with the next action pinned. Approved. Images are in `design-system-spec/screenshots/screens/`, light and dark. Where this section conflicts with the states above, this section wins.

| State | Condition | Mockup | Implementation |
|---|---|---|---|
| Active | status active, left ≥ 0 | [light](../screenshots/screens/plan-event-active-light.png) · [dark](../screenshots/screens/plan-event-active-dark.png) | `PlanPageScreenshotTest.event_active` `PlanPageScreenshotTest.event_active_dark` |
| Over the limit | left < 0; amber to 110 %, red above | [light](../screenshots/screens/plan-event-over-light.png) · [dark](../screenshots/screens/plan-event-over-dark.png) | `PlanPageScreenshotTest.event_over` `PlanPageScreenshotTest.event_over_dark` |
| Nothing yet | settled, no items, no expenses | [light](../screenshots/screens/plan-event-empty-light.png) · [dark](../screenshots/screens/plan-event-empty-dark.png) | `PlanPageScreenshotTest.event_empty` `PlanPageScreenshotTest.event_empty_dark` |
| All expenses shown | See all tapped | [light](../screenshots/screens/plan-event-expanded-light.png) · [dark](../screenshots/screens/plan-event-expanded-dark.png) | — no capture can tap See all; PlanPageInteractionTest.seeAllShowsEveryExpenseAndStaysOpenAfterComingBack proves it |
| Closed | status closed | [light](../screenshots/screens/plan-event-closed-light.png) · [dark](../screenshots/screens/plan-event-closed-dark.png) | `PlanPageScreenshotTest.event_closed` `PlanPageScreenshotTest.event_closed_dark` |
| Loading (every type) | a source has not answered | [light](../screenshots/screens/plan-detail-loading-light.png) · [dark](../screenshots/screens/plan-detail-loading-dark.png) | `PlanPageScreenshotTest.detail_loading` `PlanPageScreenshotTest.detail_loading_dark` |
| Actions | ⋯ | [light](../screenshots/screens/plan-actions-active-light.png) · [dark](../screenshots/screens/plan-actions-active-dark.png) | `PlanPageScreenshotTest.actions_active` `PlanPageScreenshotTest.actions_active_dark` |
| Actions, closed | ⋯ on a closed plan | [light](../screenshots/screens/plan-actions-closed-light.png) · [dark](../screenshots/screens/plan-actions-closed-dark.png) | `PlanPageScreenshotTest.actions_closed` `PlanPageScreenshotTest.actions_closed_dark` |
| New, no dates | create | [light](../screenshots/screens/plan-setup-new-light.png) · [dark](../screenshots/screens/plan-setup-new-dark.png) | `PlanPageScreenshotTest.setup_new` `PlanPageScreenshotTest.setup_new_dark` |
| Edit | cents kept, dates with Clear | [light](../screenshots/screens/plan-setup-dates-light.png) · [dark](../screenshots/screens/plan-setup-dates-dark.png) | `PlanPageScreenshotTest.setup_edit_dates` `PlanPageScreenshotTest.setup_edit_dates_dark` |
| Name of an archived plan | duplicate is archived | [light](../screenshots/screens/plan-setup-archived-light.png) · [dark](../screenshots/screens/plan-setup-archived-dark.png) | `PlanPageScreenshotTest.setup_archived_name` `PlanPageScreenshotTest.setup_archived_name_dark` |
| Raise limit | from the over notice; limit focused | [light](../screenshots/screens/plan-setup-raise-light.png) · [dark](../screenshots/screens/plan-setup-raise-dark.png) | `PlanPageScreenshotTest.setup_raise_limit` `PlanPageScreenshotTest.setup_raise_limit_dark` |
| Could not save | write failed | [light](../screenshots/screens/plan-setup-failed-light.png) · [dark](../screenshots/screens/plan-setup-failed-dark.png) | `PlanPageScreenshotTest.setup_save_failed` `PlanPageScreenshotTest.setup_save_failed_dark` |

- Order: header, summary, items, expenses; **Add expense** (closed: **Reopen plan**) stays pinned.
- Item: "Paid $790 · expected $800"; the paid amount opens the expense; without a link, **Record**.
- Expense row opens the expense; back returns to the same scroll position.
- See all expands in place. ⋯ shows **Exchange rate** only when an expense uses another currency.

## Annotations

1. When the plan is opened by a link → the loading page shows until plan, expenses, items and rates have all arrived; never $0 or "Nothing yet" meanwhile (state matrix).
2. When the plan is deleted while open → the page closes to the screen before it.
3. When an item's expense is deleted or moved to another plan → the item reads "To buy" again and stays ticked as it was (R15).
4. When a paid amount's expense cannot be converted → the item shows the original amount with "Not counted" (R10, R12).
5. When Reopen or Add expense is tapped twice → one action.
6. When saving fails → the form keeps every entry and shows the message; nothing navigates (R7).
7. When Raise limit opens the form → the limit is selected and the keyboard is up; back closes the keyboard first (R4).
8. When an amount is too long for its place → it shrinks to fit on one line; it is never cut or wrapped (R10, max 999,999,999.99).
9. When font scale is 150 % or more, or the width is under 360 dp → the ring sits above its amount, and a row's second column moves under the name (stage 4 stress).
10. When the content is taller than the screen → everything between header and pinned button scrolls; the pinned button never scrolls away and grows with text (min 52 dp).
