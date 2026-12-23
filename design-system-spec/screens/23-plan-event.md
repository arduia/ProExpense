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

## REQ-PLN-6 — Plan description (approved)

> Option B of the canvas "Pro Expense — Connected plans (REQ-PLN-5)", page "Plan description", approved with [TD-PLN-5](../../docs/technical_designs/plan/TD-PLN-5.md): the description is the last field of the form, and the page shows it in an **About** section.

| State | Condition | Mockup | Implementation |
|---|---|---|---|
| New event, description empty | `form.description` empty | [light](../screenshots/screens/plan-setup-desc-empty-light.png) · [dark](../screenshots/screens/plan-setup-desc-empty-dark.png) | `PlanDescriptionScreenshotTest.setup_desc_empty` `PlanDescriptionScreenshotTest.setup_desc_empty_dark` |
| New event, description filled | 1–499 characters | [light](../screenshots/screens/plan-setup-desc-light.png) · [dark](../screenshots/screens/plan-setup-desc-dark.png) | `PlanDescriptionScreenshotTest.setup_desc` `PlanDescriptionScreenshotTest.setup_desc_dark` |
| Edit event, at the limit | 500 characters | [light](../screenshots/screens/plan-setup-desc-limit-light.png) · [dark](../screenshots/screens/plan-setup-desc-limit-dark.png) | `PlanDescriptionScreenshotTest.setup_desc_limit` `PlanDescriptionScreenshotTest.setup_desc_limit_dark` |
| About, short | text fits four lines | [light](../screenshots/screens/plan-event-about-light.png) · [dark](../screenshots/screens/plan-event-about-dark.png) | `PlanDescriptionScreenshotTest.event_about` `PlanDescriptionScreenshotTest.event_about_dark` |
| About, shortened | text exceeds four lines, collapsed | [light](../screenshots/screens/plan-event-about-long-light.png) · [dark](../screenshots/screens/plan-event-about-long-dark.png) | `PlanDescriptionScreenshotTest.event_about_long` `PlanDescriptionScreenshotTest.event_about_long_dark` |
| About, all shown | after Show more | [light](../screenshots/screens/plan-event-about-expanded-light.png) · [dark](../screenshots/screens/plan-event-about-expanded-dark.png) | `PlanDescriptionScreenshotTest.event_about_expanded` `PlanDescriptionScreenshotTest.event_about_expanded_dark` |
| About, closed plan | status closed: no Edit plan link | [light](../screenshots/screens/plan-event-about-closed-light.png) · [dark](../screenshots/screens/plan-event-about-closed-dark.png) | `PlanDescriptionScreenshotTest.event_about_closed` `PlanDescriptionScreenshotTest.event_about_closed_dark` |

- **Field:** "Description (optional)", placeholder "Place, times, booking number…", count such as "138/500", three lines high when empty, grows with the text; the form scrolls, the button stays pinned.
- **About:** below the money summary and notices, before every other section. Heading, **Edit plan** link, card. Hidden completely without a description.
- **Long text:** four lines, then **Show more** / **Show less** inside the card. Long words wrap.

No About (no description) and the loading page look as in REQ-PLN-5: the section takes no space.

Stress images — form: [small phone](../screenshots/screens/plan-setup-desc-compact.png), [landscape](../screenshots/screens/plan-setup-desc-landscape.png), [130 %](../screenshots/screens/plan-setup-desc-font130.png), [200 %](../screenshots/screens/plan-setup-desc-font200.png), [tablet](../screenshots/screens/plan-setup-desc-expanded.png); page: [small phone](../screenshots/screens/plan-event-about-compact.png), [landscape](../screenshots/screens/plan-event-about-landscape.png), [130 %](../screenshots/screens/plan-event-about-font130.png), [200 %](../screenshots/screens/plan-event-about-font200.png), [tablet](../screenshots/screens/plan-event-about-expanded-width.png), [long word, Thai and Burmese](../screenshots/screens/plan-event-about-longword.png).

### Annotations — Plan description

Numbers match the markers on the annotated images: [form](../screenshots/screens/plan-setup-desc-limit-annotated.png) · [page](../screenshots/screens/plan-event-about-long-annotated.png). They apply to all three plan types.

### ① Count — the limit

- **Concern:** rule
- **Requirement:** R2, C5
- **What happens:**
  - When 500 characters are reached → nothing more is taken; the count stays "500/500". No error is shown.
  - When a longer text is pasted → the part that fits is kept, and text already there after the cursor is never pushed out.
  - When the cut would fall inside an emoji → the whole emoji is left out.
- **Not shown in the design because:** happens while typing.

### ② Text box — typing in the last field

- **Concern:** behaviour
- **Requirement:** R1, R4
- **What happens:**
  - When the form opens → the name has the focus, never the description.
  - When any part of the box is tapped → typing starts there; the box scrolls above the keyboard and the pinned button.
  - When Enter is pressed → a line is added; the form is not saved.
- **Not shown in the design because:** the keyboard is not drawn.

### ③ Description — what keeps the text

- **Concern:** state · failure
- **Requirement:** R5, C6, C7
- **What happens:**
  - When the plan type changes, the screen is recreated or a save fails → the text stays.
  - When back is used after a change → "Discard this plan?"; Keep editing returns with the text.
- **Not shown in the design because:** happens across other actions.

### ④ Text box — blank text

- **Concern:** edge case · rule
- **Requirement:** R3, C4, C8
- **What happens:**
  - When only spaces or blank lines are saved → the plan has no description.
  - When the text is cleared and saved → the About section goes away as a whole.
- **Not shown in the design because:** it shows only after saving.

### ⑤ About — while the plan loads

- **Concern:** state
- **Requirement:** R7, C3
- **What happens:**
  - When the plan arrives → its About section is there in the same frame; the page never shows first without it.
  - When there is no description → no heading, link or gap; it is added through Edit plan in the menu.
- **Not shown in the design because:** happens between two states.

### ⑥ Edit plan — where it goes

- **Concern:** behaviour · rule
- **Requirement:** R8, C10
- **What happens:**
  - When tapped → the whole Edit form opens, as from the menu and the Friends section; back returns to the page.
  - When the plan is closed → the link is not there; after Reopen it is back.
- **Not shown in the design because:** happens after the tap.

### ⑦ Show more — how long it stays open

- **Concern:** state
- **Requirement:** R6, C9
- **What happens:**
  - When the text fits four lines at the current width and text size → no link at all.
  - When the screen is recreated → it stays open; when the text changes → it starts shortened again.
- **Not shown in the design because:** depends on the content and on time.

### ⑧ Text — personal content

- **Concern:** privacy · rule
- **Requirement:** R9, C11–C13
- **What happens:**
  - When the text holds an address, link or number → it is plain text; nothing opens.
  - When the user exports or syncs plans → the description goes along, unchanged. It is never logged and never shown above the PIN lock.
  - When a file from an app version without descriptions arrives → the text here stays.
- **Not shown in the design because:** happens outside the screen.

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

---

## REQ-PLN-1 E14–E19 — Confirm a bought item

> Option A of the canvas "Pro Expense — Confirm a bought item (REQ-PLN-1)", approved with [TD-PLN-4](../../docs/technical_designs/plan/TD-PLN-4.md). Images are in `design-system-spec/screenshots/screens/`, light and dark. Where this section conflicts with the sections above, this section wins.

| State | Condition | Mockup | Implementation |
|---|---|---|---|
| Popup · item with a cost | checkbox of a not-bought item with an expected cost above 0 | [light](../screenshots/screens/plan-item-confirm-on-light.png) · [dark](../screenshots/screens/plan-item-confirm-on-dark.png) | `ItemConfirmScreenshotTest.confirm_on` `ItemConfirmScreenshotTest.confirm_on_dark` |
| Popup · tick only | switch off | [light](../screenshots/screens/plan-item-confirm-off-light.png) · [dark](../screenshots/screens/plan-item-confirm-off-dark.png) | `ItemConfirmScreenshotTest.confirm_off` `ItemConfirmScreenshotTest.confirm_off_dark` |
| Popup · no cost yet | expected cost empty or 0, switch on, field empty | [light](../screenshots/screens/plan-item-confirm-amount-light.png) · [dark](../screenshots/screens/plan-item-confirm-amount-dark.png) | `ItemConfirmScreenshotTest.confirm_amount` `ItemConfirmScreenshotTest.confirm_amount_dark` |
| Popup · amount typed | the same, amount above 0 | [light](../screenshots/screens/plan-item-confirm-amount-entered-light.png) · [dark](../screenshots/screens/plan-item-confirm-amount-entered-dark.png) | `ItemConfirmScreenshotTest.confirm_amount_entered` `ItemConfirmScreenshotTest.confirm_amount_entered_dark` |
| Popup · saving | Confirm tapped, result not back | [light](../screenshots/screens/plan-item-confirm-saving-light.png) · [dark](../screenshots/screens/plan-item-confirm-saving-dark.png) | `ItemConfirmScreenshotTest.confirm_saving` `ItemConfirmScreenshotTest.confirm_saving_dark` |
| Popup · could not save | the write failed | [light](../screenshots/screens/plan-item-confirm-failed-light.png) · [dark](../screenshots/screens/plan-item-confirm-failed-dark.png) | `ItemConfirmScreenshotTest.confirm_failed` `ItemConfirmScreenshotTest.confirm_failed_dark` |
| Popup · plan in another currency | plan currency is not the home currency and the plan has no rate between them, switch on | [light](../screenshots/screens/plan-item-confirm-rate-light.png) · [dark](../screenshots/screens/plan-item-confirm-rate-dark.png) | `ItemConfirmScreenshotTest.confirm_rate` `ItemConfirmScreenshotTest.confirm_rate_dark` |
| New item · with category | + Add an item; default category chosen | [light](../screenshots/screens/plan-item-sheet-new-light.png) · [dark](../screenshots/screens/plan-item-sheet-new-dark.png) | `ItemConfirmScreenshotTest.item_sheet_new` `ItemConfirmScreenshotTest.item_sheet_new_dark` |
| Edit item · with category | row tapped | [light](../screenshots/screens/plan-item-sheet-edit-light.png) · [dark](../screenshots/screens/plan-item-sheet-edit-dark.png) | `ItemConfirmScreenshotTest.item_sheet_edit` `ItemConfirmScreenshotTest.item_sheet_edit_dark` |
| Page after confirming | one item saved as an expense, one ticked only | [light](../screenshots/screens/plan-event-items-confirmed-light.png) · [dark](../screenshots/screens/plan-event-items-confirmed-dark.png) | `ItemConfirmScreenshotTest.items_confirmed` `ItemConfirmScreenshotTest.items_confirmed_dark` |

- Checkbox of an item to buy → the popup. Row → Edit item. **Record** → the expense entry, as before (E14, E15, E18).
- The switch is on each time the popup opens. The whole switch row toggles it; the amount block shows only while it is on (E15, E16).
- Item form: **Category** after Priority, chips as in the expense entry, expense categories only, always one chosen (E19).
- An item's cost and category are shown, not editable: "To change these, edit the item". Without a cost, **Amount paid** is focused with the keyboard up, and Confirm waits for an amount above 0 (E15).
- Cancel, a tap outside and system back close the popup and change nothing; all three do nothing while saving (E14).
- The popup closes only when the row behind it is ticked. A failed save keeps the popup, the switch and the typed amount (E15).
- Another currency without a rate: Confirm opens the expense entry with the title and amount filled; the item is ticked when that is saved (E15).
- A bought item without an expense reads "Bought · **Record**" on an open plan; its checkbox never changes again (E17, E18).
- When the content is taller than the space, the popup's content scrolls with a fading edge and its buttons stay in view. The item form does the same with **Save item**; when less than 360 dp is left (landscape, or a small phone with the keyboard up) the whole form scrolls.
- With large text the category moves under its label and the priority buttons wrap.

Stress images — popup: [small phone](../screenshots/screens/plan-item-confirm-on-compact.png) · [landscape](../screenshots/screens/plan-item-confirm-on-landscape.png) · [tablet](../screenshots/screens/plan-item-confirm-on-expanded.png) · [130 %](../screenshots/screens/plan-item-confirm-on-font130.png) · [200 %](../screenshots/screens/plan-item-confirm-on-font200.png) · [longest content](../screenshots/screens/plan-item-confirm-on-long.png) · [small phone, keyboard](../screenshots/screens/plan-item-confirm-amount-compact.png) · [200 %, keyboard](../screenshots/screens/plan-item-confirm-amount-font200.png); item form: [small phone](../screenshots/screens/plan-item-sheet-new-compact.png) · [tablet](../screenshots/screens/plan-item-sheet-new-expanded.png) · [200 %](../screenshots/screens/plan-item-sheet-new-font200.png).

### Annotations — Confirm a bought item

Numbers match the markers on the annotated images: [popup](../screenshots/screens/plan-item-confirm-on-annotated.png) · [popup, no cost](../screenshots/screens/plan-item-confirm-amount-annotated.png) · [item form](../screenshots/screens/plan-item-sheet-new-annotated.png) · [page after](../screenshots/screens/plan-event-items-confirmed-annotated.png).

1. When Confirm succeeds → the tick is final, also after its expense is deleted (E17, C25).
2. When the popup opens → the switch is on, every time; turning it off and on keeps a typed amount (E15, E16).
3. When the item has a cost above 0 → that cost is saved; it is read again at Confirm, so a change made elsewhere is respected (E15, C28).
4. When Confirm is tapped → expense and tick are written together, once, however often it is tapped; the popup closes only over the ticked row. When the write fails → nothing is ticked or saved, and the message shows. When the plan has no rate to the home currency → the expense entry opens filled in, and the item is ticked when that is saved (E15, C24, C29, C30, C33).
5. When Cancel, outside or system back is used → the popup closes and nothing changes; while saving, all three do nothing. An open keyboard takes the first back (E14, C26).
6. When the item has no cost → the field is focused with the keyboard up; Confirm waits for an amount above 0, up to 999,999,999.99. After rotation the popup, switch and amount are still there (E15, C27).
7. When the item's category was deleted, or the item has none → the default expense category shows and is saved; the first expense category if the default is not one (E19, C36).
8. When a new item is saved → it keeps the category shown, so changing the default later does not move it. Income categories are not listed. A recorded expense keeps its own category when the item changes (E19, C34, C38).
9. When a ticked checkbox is tapped → nothing happens, and the row's form does not open either (E17).
10. When a ticked item has no expense → **Record** opens the expense entry in the item's category; hidden on a closed plan (E18, C31, C32, C35).

| Role | Component |
|---|---|
| Popup | `ProAlertDialog`, extended with a content slot, a Confirm that can be unavailable or loading, system back, and scrolling above the keyboard |
| Switch row | `Modifier.proSwitchRow` + `ProSwitch` |
| Fixed amount and category | new block inside the popup: `paper` fill, `searchField` shape, `bodySemiBold` labels, `detailsAmount` value, category icon and name, `caption` hint |
| Category in the item form | `CategoryPicker` inside `EventFieldGroup`; two swipeable rows of default and one of custom categories |
| Amount paid | `EventFieldGroup` + `EventBudgetField` in the plan's symbol and code |
| Failure text | `ProAlertDialog` `errorMessage`: one red caption above the buttons |
