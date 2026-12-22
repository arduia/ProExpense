## REQ-PLN-1 — Events: priorities and materials for an occasion

> **Service:** `feature:plan` (Events flow) · **Screens:** Plans hub, New event, Event detail (active, over limit, closed), Add / edit item, Plan actions, Quick log (plan chip) · **Priority:** 🔵 Phase 2
> **Status:** ✅ Implemented · amendment E14–E18 ✅ Approved (option A, 2026-12; not built yet), E19 📝 Proposed · **Builds on:** [Plan core](index.md#plan-core) PC1–PC14 · **Replaces:** REQ-PLN-1…3, US-PLN-1…6

### Summary
An Event is a plan for an occasion: a wedding, a party, a birthday, a move. It keeps the occasion's
expenses against a limit and lets the user say what matters: purposes ranked **must-have** or
**nice-to-have**, and a **materials list** of what is needed, each with an expected cost, a bought tick and,
once paid, the real expense. It answers "Do I have what I need, and can I afford it?"

### Scope
**In scope**
- Create: name, limit, optional dates; a new event starts with no items.
- Items: title, expected cost, priority, bought tick, the recorded expense, order.
- Planned totals against the limit; the "all must-haves bought" status.
- Detail, over-limit and closed states; Raise limit; Reopen.

**Out of scope**
- Sharing the cost with people (REQ-PLN-3) · per-person budgets · recurring events · reminders · reporting (later).

### Current behaviour
One event type with name, dates and budget (`feature:eventbudget`); templates pre-fill only name and length; there are no priorities and no items. The old service is dropped and replaced (never released, nothing migrated).

### Requirements
| ID | Requirement |
|----|-------------|
| E1 | A new event starts with **no items**. There are no templates and no default must-have or nice-to-have lists: the user adds each item under its priority with **+ Add an item** (requester, 2026-12: "remove defaults - must-have and nice to have items"). The create screen of an event (not a trip or group) has the same **Must-have** and **Nice-to-have** sections, so items can be listed from the start: each opens the item sheet, a listed item can be edited or deleted before saving, and the items are created with the event (requester, 2026-12). |
| E2 | The create sheet has Name (focused, empty), Limit (required) and optional Dates (Weekend, 1 week or custom). With dates it shows "N days · ≈ $X/day" (limit ÷ days). Validation per PC6. |
| E3 | An **item** has a title (1–40), an optional expected cost (0–999,999,999.99, plan currency), a priority (**Must-have** by default, or **Nice-to-have**), a **bought** tick (a square checkbox on the row), at most one recorded expense, and a position. An event holds up to 50 items; adding a 51st shows "You can add up to 50 items". |
| E4 | **Planned** is shown per priority: "Must-have planned $X of $limit" and "Nice-to-have planned $Y". When must-have planned exceeds the limit: "Your must-haves are planned $N over the limit." When must-have planned fits but must-have + nice-to-have planned exceeds it: "Nice-to-haves would take you $N over." Notes only; nothing is blocked. |
| E5 | **Bought** is one-way: the item sheet has no bought switch, and the checkbox of an item that is not bought asks first (E14). A bought item's checkbox cannot be unticked. **Record** on an item opens the quick log with the item's title and expected cost prefilled and the event chosen; saving links the expense to the event and to the item and ticks it. Each row's status line reads "bought · recorded $X" for an item with a recorded expense, or "to buy · **Record** · expected $X" (or "bought · **Record**") for one without; **Record** is a link on the row, and the row's trailing amount is its expected cost. Deleting that expense clears the item's link and keeps the tick. The tick is set by the confirm popup (E14–E16) or by saving that expense. Once saved, the expense's amount, currency and note cannot be changed when it is opened for editing (they show dimmed and read-only); its category, date and event can. |
| E6 | When an event has at least one must-have item and all of them are bought, the status line reads "All must-haves bought". |
| E7 | The detail shows, in order: status chip and type, name, dates with days left (or "No dates"), summary card (ring and percent, Left, Spent, Limit), **Must-have** section, **Nice-to-have** section, **Latest expenses** (3, with **See all**), and **+ Add Expense** (PC8). An empty section shows **Add an item**. Items keep the user's order; a drag handle at the end of each row (or a long press anywhere on the row) lifts it and dragging sorts it within its own section (Must-have or Nice-to-have); the handle shows only on an open plan with two or more items in that section. The item sheet has no move buttons; TalkBack and Switch Access offer **Move up** / **Move down** as actions on the row (PC14). A closed plan cannot be sorted. |
| E8 | Over the limit, the detail follows PC3–PC4. |
| E9 | A **closed** event shows "Closed · ended {date}", the final result ("$N over" or "$N under"), the average per day (with dates only), the biggest expense, the number of expenses and the items read-only, with **Reopen plan** (PC7). |
| E10 | **Delete item** asks nothing when the item has no recorded expense; otherwise it confirms "Delete item? The recorded expense stays in this plan." The expense stays linked to the event and Spent does not change. |
| E11 | Items, their priority, tick, position and expense link are part of export, import and sync (PC11). |
| E12 | **Include in expense list.** An expense tagged to an event has an **Include in expense list** switch under the tag, on by default (requester, 2026-12). Turned off, the expense is **event-only**: it still counts toward that event's Spent and shows in its linked expenses, but it is left out of Journal, Home, Reports and the monthly budget. The switch shows only for an expense tagged to an event (not a debt, not untagged); changing or clearing the tag turns it back on. Export and import keep the expense event-only. Deleting the event unlinks the expense, which then counts as normal spending. |
| E13 | **Back to the plan.** After an expense is added from a plan's detail (**+ Add Expense**, **Record** on an item or the item's checkbox), the app returns to that plan's detail with the new expense in its list, not to the Plans list (requester, 2026-12). |
| E14 | **Confirm before ticking** (approved 2026-12; replaces the checkbox behaviour E5 had before). Tapping the checkbox of an item that is not bought, in either section, opens a popup instead of the expense entry. It names the item ("Bought {item}?"), says "Once confirmed, the tick stays.", and has a **Save as an expense** switch (on each time it opens), **Cancel** and **Confirm**. Nothing is ticked or saved until **Confirm**; Cancel, a tap outside or system back closes the popup and changes nothing. |
| E15 | **Switch on.** The popup shows the amount in the plan currency. When the item has an expected cost, the amount **is** that cost and cannot be changed in the popup ("To change it, edit the item"): tapping the item's row, instead of its checkbox, opens Edit item, where the cost can be changed (requester, 2026-12). When the item has no expected cost, or it is 0, the popup shows an empty **Amount paid** field, focused with the keyboard up; Confirm is then available only for an amount above 0 and up to 999,999,999.99. Confirm saves one expense (title = the item's title, that amount, now, the item's category (E19), linked to the event), links it to the item and ticks the item. If the expense cannot be saved, the item is not ticked and the popup stays open with a message. When the plan currency is not the home currency and the app has no rate for it, Confirm opens the expense entry prefilled instead, and the item is ticked when that is saved. |
| E16 | **Switch off.** The amount is hidden. Confirm ticks the item only: no expense is created and Spent does not change. |
| E17 | **The tick is final.** After Confirm the checkbox of the item cannot be changed again, whether or not an expense was saved, also after its expense is deleted. |
| E18 | **Record stays available.** An item that is bought without a recorded expense reads "Bought · **Record**" on an open plan; Record opens the expense entry as in E5 and links the expense. Record on an item to buy also keeps opening the expense entry directly. |
| E19 | **An item has a category** (📝 proposed; requester, 2026-12: "the expense category should be defined since at the entry of the item"). The item form, for Must-have and Nice-to-have alike, when creating the event and on its page, has a **Category** choice with the same category chips as the expense entry, expense categories only. A new item starts on the user's default category; exactly one is always chosen. The popup (E14) shows the category beside the amount; it cannot be changed there, only in Edit item. The expense saved by Confirm, and the entry opened by **Record**, use it. Changing the category of a bought item does not change an expense already recorded. An item without a category (added before this, imported from an older file, or whose category was deleted) uses the default category. The category is in export, import and sync (E11). |

### Cases
| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Wedding, limit $2,000, expenses $1,640 | 82 %; Left $360; Spent $1,640 | PC2, PC3 |
| C2 | Create "John's Wedding", limit $2,000 | The event opens with no items; each section offers **+ Add an item** | E1, E2 |
| C3 | Venue $800 (must, recorded), Catering $850 (must), Flowers $200 (nice) | "Must-have planned $1,650 of $2,000"; "Nice-to-have planned $200"; no note | E4 |
| C4 | Must-have planned $2,300 against $2,000 | "Your must-haves are planned $300 over the limit."; saving allowed | E4 |
| C5 | Must-have planned $1,900, nice-to-have $300, limit $2,000 | "Nice-to-haves would take you $200 over." | E4 |
| C6 | Tick Catering as bought with **Save as an expense** off | Item ticked; Spent unchanged | E16 |
| C7 | Record Catering at $850 | Expense linked to the event and the item; item ticked and shows "recorded $850"; Spent +$850 | E5 |
| C8 | Delete Catering's recorded expense in Journal | Item keeps the tick, loses "recorded $850"; Spent −$850 | E5, PC2 |
| C9 | Every must-have bought | Status "All must-haves bought" | E6 |
| C10 | Birthday, limit $400, Spent $445 | 112 %; "Over by $45"; note; Raise limit | PC3, PC4, E8 |
| C11 | Limit $2,000, Spent $2,004 | Shows 101 % and "Over by $4" (never 100 %) | PC3 |
| C12 | Create " wedding " when "Wedding" exists (archived) | "A plan with this name already exists" | PC1, PC6 |
| C13 | Limit 0 | "Limit must be greater than $0" | PC6 |
| C14 | Add a 51st item | "You can add up to 50 items" | E3 |
| C15 | Delete an item with a recorded expense | Confirmation; item gone; expense still in the plan; Spent unchanged | E10 |
| C16 | Close, then Reopen | No add, no edits while closed; Active again with data intact | PC7, E9 |
| C17 | No items, no dates | Ring and Latest expenses; both item sections show "Add an item"; "No dates" | E7 |
| C18 | Must-have Venue, Catering, Cake; long-press Venue and drag it below Cake | Order is Catering, Cake, Venue and stays so; Nice-to-have keeps its order; TalkBack offers Move up / Move down on the row; a closed plan cannot be sorted | E7, PC14 |
| C19 | Log $120 "Gift" tagged to Wedding with Include in expense list off | Wedding Spent rises by $120 and the expense is in its linked expenses; it is not in Journal, Home totals, Reports or the monthly budget; export and import keep it event-only; deleting Wedding makes it normal spending | E12 |
| C20 | New event "Wedding", limit $2,000: add Venue $800 under Must-have and Flowers $200 under Nice-to-have, then save | The event opens with both items under their priorities and planned $800 of $2,000 / planned $200 | E1 |
| C21 | *(superseded by C24)* Tap the checkbox of Catering (not bought) | The expense entry opens with "Catering", $850 and the Wedding event chosen; after saving, Catering reads bought · recorded $850 and its checkbox cannot be unticked | E5 |
| C22 | From the Wedding detail tap + Add Expense and save | The Wedding detail opens with the new expense in Latest expenses, not the Plans list | E13 |
| C23 | Edit the recorded $850 Catering expense in Journal | Amount keys, currency and note are read-only; category and date still change; an ordinary expense stays fully editable | E5 |
| C24 | Tap the checkbox of Cake ($150, not bought), leave the switch on, Confirm | One $150 "Cake" expense linked to the event and the item; Cake reads "Paid $150"; Spent +$150; checkbox locked | E14, E15, E17 |
| C25 | Tap the checkbox of Flowers ($200), turn the switch off, Confirm | Flowers ticked and reads "Bought · Record"; no expense; Spent unchanged; checkbox locked | E16, E17, E18 |
| C26 | Open the popup, then Cancel, tap outside or go back | Item not ticked, no expense | E14 |
| C27 | Item without an expected cost | Amount empty and focused; Confirm unavailable until the amount is above 0; with the switch off Confirm is available | E15, E16 |
| C28 | Cake costs $150. Tap its checkbox; then Cancel, tap the row, change the cost to $165, save, tap the checkbox and Confirm | The popup's $150 cannot be edited; after the edit it shows $165; the expense is $165 and the row reads "Paid $165" | E15 |
| C29 | Tap Confirm twice quickly | One expense only | E15 |
| C30 | Saving the expense fails | Item not ticked; popup stays with a message | E15 |
| C31 | Record on Flowers after C25 | The expense entry opens prefilled; saving links it and the tick stays | E17, E18 |
| C32 | Closed plan | Checkboxes do nothing; no popup and no Record | E14, E18 |
| C33 | THB plan, USD home currency, no THB rate, switch on, Confirm | The expense entry opens prefilled; the item is ticked only after saving there | E15 |
| C34 | Default category Food. Add "Flowers", choose Shopping, save; then Confirm it with the switch on | The form starts on Food; the popup shows Shopping; the expense is in Shopping | E19 |
| C35 | Record on an item in Shopping | The expense entry opens with Shopping chosen | E18, E19 |
| C36 | Delete the custom category an item uses, then Confirm the item | The popup shows the default category and the expense is saved in it | E19 |
| C37 | Export, import and sync an item in Shopping; import an older file without item categories | The category survives; items from the older file use the default category | E11, E19 |
| C38 | Item bought and recorded in Shopping; change the item to Food | The recorded expense stays in Shopping | E19 |

### Wording
| Key meaning | English | Notes for th / my |
|-------------|---------|-------------------|
| Item priority, essential | Must-have | "needed", not "required by rule" |
| Item priority, optional | Nice-to-have | warm, not "unimportant" |
| Planned over limit | Your must-haves are planned $N over the limit. | a fact, no blame |
| Nice-to-haves over | Nice-to-haves would take you $N over. | conditional tone |
| All must-haves done | All must-haves bought | quiet success |
| Item paid | recorded $X | the real amount |
| Delete with expense | Delete item? The recorded expense stays in this plan. | says what stays |
| Cap | You can add up to 50 items | no "error" |

### Non-functional constraints
- Offline, on device, no network call. Amounts in integer cents; maximum 999,999,999.99.
- PC14 accessibility; item lists up to 50 stay smooth while scrolling (lazy list).

### Required verification
- Unit tests in `commonMain` for E1, E3–E6, E10, E12, E13, PC1–PC4 and cases C1–C17, C19–C23.
- Roborazzi per designed state in light and dark; `compose-product-auditor` pass.
- State matrix: filter change, tick bought, record from item, add / delete / reorder item, close / reopen — every transition recorded with its intermediate states; no empty or "all bought" state before data settles.
- E14–E19: unit tests for C24–C38; a storage test for the category in export, import, sync and category deletion; screenshots of the item form with the category, light and dark; a screenshot test per popup state (on with a fixed amount, off, no expected cost, save failed) in light and dark; state matrix for open → cancel / confirm (never a ticked box before the save succeeds); iOS compile; wording test for the new strings in English, Thai and Burmese.
- Export / import / sync round trip with items; iOS klib compile; wording test; `verifyAll`.

### Impact
- **Screens:** Plans hub, New event, Event detail, Add / edit item, Plan actions, Quick log plan chip · **Modules:** `feature:plan`, `core:domain`, `core:data`, `core:storage`, `app`; quick log in `feature:logging` reads plans through `core:data` · **Requirements:** PC1–PC14; replaces REQ-EVT-1.
- **Design:** section 2 of this package.

### Assumptions & sources
| Assumption | Source |
|------------|--------|
| Priority is a two-way tag ordered by the user, not a numeric rank | stage 1 default; requester "priority for the event purposes" |
| An item's cost is an expectation; only recorded expenses are spending | PC2; integrity |
| No templates or default item lists; the user adds their own items | requester 2026-12 |
| The limit is required for an Event | REQ-EVT-1 R7; an Event's question is "can I afford it" |

### Open questions
None.

---

Approval reference: brainstorm BRN-EVT-1, final approval ("approved"). Designs: the brainstorm's stage 4 mockups (named by the artifact title `Brainstorm — Pro Expense · feature/events-enhancement — BRN-EVT-1 Plans: Events, Trips and Group costs on one limit engine`); refined mockups are promoted into `design-system-spec/screenshots/screens/` at the end of the pipeline's stage 4.
