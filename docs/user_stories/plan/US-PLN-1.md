# US-PLN-1: Events — priorities and materials for an occasion

> Requirement: [REQ-PLN-1](../../product_requirements/plan/REQ-PLN-1.md) · Service: `feature:plan` · Priority: 🔵 Phase 2

---

## User Story

**As a** person tracking personal money
**I want to** plan a wedding, party, birthday or move with must-haves and a materials list
**So that** I stay within my limit and know what I still need to buy

---

## Description

### Background

Part of the Plans service: one limit engine (Plan core PC1–PC14, see the [requirement index](../../product_requirements/plan/index.md)) with three flows. Everything stays on the device and in export and import.

### Scope

**In Scope**

* The behaviour listed under Functional Requirements below.

**Out of Scope**

* Anything the requirement lists as out of scope; reporting and recurring plans (later).

---

## Acceptance Criteria

### Scenario 1: C1 — Wedding, limit $2,000, expenses $1,640

**Given**

* the Plans tab is open and the data of the E rules (PC2, PC3) is in place

**When**

* Wedding, limit $2,000, expenses $1,640

**Then**

* 82 %; Left $360; Spent $1,640

### Scenario 2: C2 — Create "John's Wedding", limit $2,000

**Given**

* the Plans tab is open and the data of the E rules (E1, E2) is in place

**When**

* Create "John's Wedding" with a $2,000 limit

**Then**

* The event opens with no items; each section offers **+ Add an item**

### Scenario 3: C3 — Venue $800 (must, recorded), Catering $850 (must), Flowers $200 (nice)

**Given**

* the Plans tab is open and the data of the E rules (E4) is in place

**When**

* Venue $800 (must, recorded), Catering $850 (must), Flowers $200 (nice)

**Then**

* "Must-have planned $1,650 of $2,000"; "Nice-to-have planned $200"; no note

### Scenario 4: C4 — Must-have planned $2,300 against $2,000

**Given**

* the Plans tab is open and the data of the E rules (E4) is in place

**When**

* Must-have planned $2,300 against $2,000

**Then**

* "Your must-haves are planned $300 over the limit."; saving allowed

### Scenario 5: C5 — Must-have planned $1,900, nice-to-have $300, limit $2,000

**Given**

* the Plans tab is open and the data of the E rules (E4) is in place

**When**

* Must-have planned $1,900, nice-to-have $300, limit $2,000

**Then**

* "Nice-to-haves would take you $200 over."

### Scenario 6: C6 — Tick Catering as bought, without saving an expense

**Given**

* the Plans tab is open and the data of the E rules (E5) is in place

**When**

* The user taps the checkbox of Catering, turns **Save as an expense** off and taps **Confirm**

**Then**

* Item ticked; Spent unchanged

### Scenario 7: C7 — Record Catering at $850

**Given**

* the Plans tab is open and the data of the E rules (E5) is in place

**When**

* Record Catering at $850

**Then**

* Expense linked to the event and the item; item ticked and shows "recorded $850"; Spent +$850

### Scenario 8: C8 — Delete Catering's recorded expense in Journal

**Given**

* the Plans tab is open and the data of the E rules (E5, PC2) is in place

**When**

* Delete Catering's recorded expense in Journal

**Then**

* Item keeps the tick, loses "recorded $850"; Spent −$850

### Scenario 9: C9 — Every must-have bought

**Given**

* the Plans tab is open and the data of the E rules (E6) is in place

**When**

* Every must-have bought

**Then**

* Status "All must-haves bought"

### Scenario 10: C10 — Birthday, limit $400, Spent $445

**Given**

* the Plans tab is open and the data of the E rules (PC3, PC4, E8) is in place

**When**

* Birthday, limit $400, Spent $445

**Then**

* 112 %; "Over by $45"; note; Raise limit

### Scenario 11: C11 — Limit $2,000, Spent $2,004

**Given**

* the Plans tab is open and the data of the E rules (PC3) is in place

**When**

* Limit $2,000, Spent $2,004

**Then**

* Shows 101 % and "Over by $4" (never 100 %)

### Scenario 12: C12 — Create " wedding " when "Wedding" exists (archived)

**Given**

* the Plans tab is open and the data of the E rules (PC1, PC6) is in place

**When**

* Create " wedding " when "Wedding" exists (archived)

**Then**

* "A plan with this name already exists"

### Scenario 13: C13 — Limit 0

**Given**

* the Plans tab is open and the data of the E rules (PC6) is in place

**When**

* Limit 0

**Then**

* "Limit must be greater than $0"

### Scenario 14: C14 — Add a 51st item

**Given**

* the Plans tab is open and the data of the E rules (E3) is in place

**When**

* Add a 51st item

**Then**

* "You can add up to 50 items"

### Scenario 15: C15 — Delete an item with a recorded expense

**Given**

* the Plans tab is open and the data of the E rules (E10) is in place

**When**

* Delete an item with a recorded expense

**Then**

* Confirmation; item gone; expense still in the plan; Spent unchanged

### Scenario 16: C16 — Close, then Reopen

**Given**

* the Plans tab is open and the data of the E rules (PC7, E9) is in place

**When**

* Close, then Reopen

**Then**

* No add, no edits while closed; Active again with data intact

### Scenario 17: C17 — No items, no dates

**Given**

* the Plans tab is open and the data of the E rules (E7) is in place

**When**

* No items, no dates

**Then**

* Ring and Latest expenses; both item sections show "Add an item"; "No dates"

### Scenario 18: C18 — Must-have Venue, Catering, Cake; drag Venue below Cake

**Given**

* the Plans tab is open and the data of the E rules (E7) is in place

**When**

* The user long-presses Venue and drags it below Cake

**Then**

* Order is Catering, Cake, Venue and stays so; Nice-to-have keeps its order; TalkBack offers Move up / Move down on the row; a closed plan cannot be sorted

---

### Scenario 19: C19 — Log $120 "Gift" tagged to Wedding with Include in expense list off

**Given**

* the Plans tab is open and the data of the E rules (E12) is in place

**When**

* The user logs $120 "Gift", tags it to Wedding and turns Include in expense list off

**Then**

* Wedding Spent rises by $120 and the expense is in its linked expenses; it is not in Journal, Home totals, Reports or the monthly budget; export and import keep it event-only; deleting Wedding makes it normal spending

---

### Scenario 20: C20 — New event "Wedding" with items from the start

**Given**

* the Plans tab is open and the data of the E rules (E1) is in place

**When**

* The user creates "Wedding" with limit $2,000 and adds Venue $800 under Must-have and Flowers $200 under Nice-to-have before saving

**Then**

* The event opens with both items under their priorities and planned $800 of $2,000 / planned $200

---

### Scenario 21: C21 — Tap the checkbox of Catering (not bought)

**Given**

* the Plans tab is open and the data of the E rules (E5) is in place

**When**

* The user taps the checkbox of Catering

**Then**

* The confirm popup opens (Scenario 24); the expense entry opens only from **Record**, and a bought item's checkbox cannot be unticked

---

### Scenario 22: C22 — Add an expense from the Wedding detail

**Given**

* the Plans tab is open and the data of the E rules (E13) is in place

**When**

* The user taps + Add Expense on the Wedding detail and saves

**Then**

* The Wedding detail opens with the new expense in Latest expenses, not the Plans list

---

## Functional Requirements

* [x] **E1** — A new event starts with **no items**. There are no templates and no default must-have or nice-to-have lists: the user adds each item under its priority with **+ Add an item** (requester, 2026-12: "remove defaults - must-have and nice to have items"). The create screen of an event (not a trip or group) has the same **Must-have** and **Nice-to-have** sections, so items can be listed from the start: each opens the item sheet, a listed item can be edited or deleted before saving, and the items are created with the event (requester, 2026-12).
* [x] **E2** — The create sheet has Name (focused, empty), Limit (required) and optional Dates (Weekend, 1 week or custom). With dates it shows "N days · ≈ $X/day" (limit ÷ days). Validation per PC6.
* [x] **E3** — An **item** has a title (1–40), an optional expected cost (0–999,999,999.99, plan currency), a priority (**Must-have** by default, or **Nice-to-have**), a **bought** tick (a square checkbox on the row), at most one recorded expense, and a position. An event holds up to 50 items; adding a 51st shows "You can add up to 50 items".
* [x] **E4** — **Planned** is shown per priority: "Must-have planned $X of $limit" and "Nice-to-have planned $Y". When must-have planned exceeds the limit: "Your must-haves are planned $N over the limit." When must-have planned fits but must-have + nice-to-have planned exceeds it: "Nice-to-haves would take you $N over." Notes only; nothing is blocked.
* [x] **E5** — **Bought** is one-way: the item sheet has no bought switch, and the checkbox of an item that is not bought asks first (E14). A bought item's checkbox cannot be unticked. **Record** on an item opens the quick log with the item's title and expected cost prefilled and the event chosen; saving links the expense to the event and to the item and ticks it. Each row's status line reads "bought · recorded $X" for an item with a recorded expense, or "to buy · **Record** · expected $X" (or "bought · **Record**") for one without; **Record** is a link on the row, and the row's trailing amount is its expected cost. Deleting that expense clears the item's link and keeps the tick. The tick is set by the confirm popup (E14–E16) or by saving that expense. Once saved, the expense's amount, currency and note cannot be changed when it is opened for editing (they show dimmed and read-only); its category, date and event can.
* [x] **E6** — When an event has at least one must-have item and all of them are bought, the status line reads "All must-haves bought".
* [x] **E7** — The detail shows, in order: status chip and type, name, dates with days left (or "No dates"), summary card (ring and percent, Left, Spent, Limit), **Must-have** section, **Nice-to-have** section, **Latest expenses** (3, with **See all**), and **+ Add Expense** (PC8). An empty section shows **Add an item**. Items keep the user's order; a drag handle at the end of each row (or a long press anywhere on the row) lifts it and dragging sorts it within its own section (Must-have or Nice-to-have); the handle shows only on an open plan with two or more items in that section. The item sheet has no move buttons; TalkBack and Switch Access offer **Move up** / **Move down** as actions on the row (PC14). A closed plan cannot be sorted.
* [x] **E8** — Over the limit, the detail follows PC3–PC4.
* [x] **E9** — A **closed** event shows "Closed · ended {date}", the final result ("$N over" or "$N under"), the average per day (with dates only), the biggest expense, the number of expenses and the items read-only, with **Reopen plan** (PC7).
* [x] **E10** — **Delete item** asks nothing when the item has no recorded expense; otherwise it confirms "Delete item? The recorded expense stays in this plan." The expense stays linked to the event and Spent does not change.
* [x] **E11** — Items, their priority, tick, position and expense link are part of export, import and sync (PC11).
* [x] **E12** — **Include in expense list.** An expense tagged to an event has an **Include in expense list** switch under the tag, on by default (requester, 2026-12). Turned off, the expense is **event-only**: it still counts toward that event's Spent and shows in its linked expenses, but it is left out of Journal, Home, Reports and the monthly budget. The switch shows only for an expense tagged to an event (not a loan, not untagged); changing or clearing the tag turns it back on. Export and import keep the expense event-only. Deleting the event unlinks the expense, which then counts as normal spending.
* [x] **E13** — **Back to the plan.** After an expense is added from a plan's detail (**+ Add Expense**, **Record** on an item or the item's checkbox), the app returns to that plan's detail with the new expense in its list, not to the Plans list (requester, 2026-12).
* [x] **E14** — **Confirm before ticking** (approved 2026-12; replaces the checkbox behaviour E5 had before). Tapping the checkbox of an item that is not bought, in either section, opens a popup instead of the expense entry. It names the item ("Bought {item}?"), says "Once confirmed, the tick stays.", and has a **Save as an expense** switch (on each time it opens), **Cancel** and **Confirm**. Nothing is ticked or saved until **Confirm**; Cancel, a tap outside or system back closes the popup and changes nothing.
* [x] **E15** — **Switch on.** The popup shows the amount in the plan currency. When the item has an expected cost, the amount **is** that cost and cannot be changed in the popup ("To change it, edit the item"): tapping the item's row, instead of its checkbox, opens Edit item, where the cost can be changed (requester, 2026-12). When the item has no expected cost, or it is 0, the popup shows an empty **Amount paid** field, focused with the keyboard up; Confirm is then available only for an amount above 0 and up to 999,999,999.99. Confirm saves one expense (title = the item's title, that amount, now, the item's category (E19), linked to the event), links it to the item and ticks the item. If the expense cannot be saved, the item is not ticked and the popup stays open with a message. When the plan currency is not the home currency and the app has no rate for it, Confirm opens the expense entry prefilled instead, and the item is ticked when that is saved.
* [x] **E16** — **Switch off.** The amount is hidden. Confirm ticks the item only: no expense is created and Spent does not change.
* [x] **E17** — **The tick is final.** After Confirm the checkbox of the item cannot be changed again, whether or not an expense was saved, also after its expense is deleted.
* [x] **E18** — **Record stays available.** An item that is bought without a recorded expense reads "Bought · **Record**" on an open plan; Record opens the expense entry as in E5 and links the expense. Record on an item to buy also keeps opening the expense entry directly.
* [x] **E19** — **An item has a category** (approved 2026-12; requester: "the expense category should be defined since at the entry of the item"). The item form, for Must-have and Nice-to-have alike, when creating the event and on its page, has a **Category** choice with the same category chips as the expense entry, expense categories only. A new item starts on the user's default category; exactly one is always chosen. The popup (E14) shows the category beside the amount; it cannot be changed there, only in Edit item. The expense saved by Confirm, and the entry opened by **Record**, use it. Changing the category of a bought item does not change an expense already recorded. An item without a category (added before this, imported from an older file, or whose category was deleted) uses the default category. The category is in export, import and sync (E11).

---

## Business Rules

* The shared Plan core rules PC1–PC14 apply ([index](../../product_requirements/plan/index.md)).
* Maximum amount 999,999,999.99; no network call; data on the device only.

---

## Notes

Scenario names keep the requirement's case IDs (C1…) so test names and the PR review report trace back to them.

---

### Scenario 23: C23 — Edit the recorded Catering expense

**Given**

* the Plans tab is open and the data of the E rules (E5) is in place; Catering is bought with a recorded $850 expense

**When**

* The user opens that expense for editing

**Then**

* The amount keys, the currency and the note are read-only; the category and date can still be changed; an expense not recorded for an item stays fully editable

---

### Scenario 24: C24 — Tap the checkbox of Cake ($150, not bought), leave the switch on, Confirm

**Given**

* an open event whose items are in the state the case names (E14, E15, E17)

**When**

* Tap the checkbox of Cake ($150, not bought), leave the switch on, Confirm

**Then**

* One $150 "Cake" expense linked to the event and the item; Cake reads "Paid $150"; Spent +$150; checkbox locked

---

### Scenario 25: C25 — Tap the checkbox of Flowers ($200), turn the switch off, Confirm

**Given**

* an open event whose items are in the state the case names (E16, E17, E18)

**When**

* Tap the checkbox of Flowers ($200), turn the switch off, Confirm

**Then**

* Flowers ticked and reads "Bought · Record"; no expense; Spent unchanged; checkbox locked

---

### Scenario 26: C26 — Open the popup, then Cancel, tap outside or go back

**Given**

* an open event whose items are in the state the case names (E14)

**When**

* Open the popup, then Cancel, tap outside or go back

**Then**

* Item not ticked, no expense

---

### Scenario 27: C27 — Item without an expected cost

**Given**

* an open event whose items are in the state the case names (E15, E16)

**When**

* Item without an expected cost

**Then**

* Amount empty and focused; Confirm unavailable until the amount is above 0; with the switch off Confirm is available

---

### Scenario 28: C28 — Cake costs $150. Tap its checkbox; then Cancel, tap the row, change the cost to $165, save, tap the checkbox and Confirm

**Given**

* an open event whose items are in the state the case names (E15)

**When**

* Cake costs $150. Tap its checkbox; then Cancel, tap the row, change the cost to $165, save, tap the checkbox and Confirm

**Then**

* The popup's $150 cannot be edited; after the edit it shows $165; the expense is $165 and the row reads "Paid $165"

---

### Scenario 29: C29 — Tap Confirm twice quickly

**Given**

* an open event whose items are in the state the case names (E15)

**When**

* Tap Confirm twice quickly

**Then**

* One expense only

---

### Scenario 30: C30 — Saving the expense fails

**Given**

* an open event whose items are in the state the case names (E15)

**When**

* Saving the expense fails

**Then**

* Item not ticked; popup stays with a message

---

### Scenario 31: C31 — Record on Flowers after C25

**Given**

* an open event whose items are in the state the case names (E17, E18)

**When**

* Record on Flowers after C25

**Then**

* The expense entry opens prefilled; saving links it and the tick stays

---

### Scenario 32: C32 — Closed plan

**Given**

* an open event whose items are in the state the case names (E14, E18)

**When**

* Closed plan

**Then**

* Checkboxes do nothing; no popup and no Record

---

### Scenario 33: C33 — THB plan, USD home currency, no THB rate, switch on, Confirm

**Given**

* an open event whose items are in the state the case names (E15)

**When**

* THB plan, USD home currency, no THB rate, switch on, Confirm

**Then**

* The expense entry opens prefilled; the item is ticked only after saving there

---

### Scenario 34: C34 — Default category Food. Add "Flowers", choose Shopping, save; then Confirm it with the switch on

**Given**

* an open event whose items are in the state the case names (E19)

**When**

* Default category Food. Add "Flowers", choose Shopping, save; then Confirm it with the switch on

**Then**

* The form starts on Food; the popup shows Shopping; the expense is in Shopping

---

### Scenario 35: C35 — Record on an item in Shopping

**Given**

* an open event whose items are in the state the case names (E18, E19)

**When**

* Record on an item in Shopping

**Then**

* The expense entry opens with Shopping chosen

---

### Scenario 36: C36 — Delete the custom category an item uses, then Confirm the item

**Given**

* an open event whose items are in the state the case names (E19)

**When**

* Delete the custom category an item uses, then Confirm the item

**Then**

* The popup shows the default category and the expense is saved in it

---

### Scenario 37: C37 — Export, import and sync an item in Shopping; import an older file without item categories

**Given**

* an open event whose items are in the state the case names (E11, E19)

**When**

* Export, import and sync an item in Shopping; import an older file without item categories

**Then**

* The category survives; items from the older file use the default category

---

### Scenario 38: C38 — Item bought and recorded in Shopping; change the item to Food

**Given**

* an open event whose items are in the state the case names (E19)

**When**

* Item bought and recorded in Shopping; change the item to Food

**Then**

* The recorded expense stays in Shopping
