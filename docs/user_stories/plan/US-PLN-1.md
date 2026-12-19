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

### Scenario 2: C2 — Choose the Wedding template

**Given**

* the Plans tab is open and the data of the E rules (E1, E2) is in place

**When**

* Choose the Wedding template

**Then**

* Name "Wedding" selected; 9 items, 5 must-have and 4 nice-to-have, no costs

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

### Scenario 6: C6 — Tick Catering as bought

**Given**

* the Plans tab is open and the data of the E rules (E5) is in place

**When**

* Tick Catering as bought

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

---

## Functional Requirements

* [x] **E1** — Create offers the templates **Wedding**, **Party**, **Birthday**, **Moving** and **Blank**. A template sets the name to the template's name and adds a starting list of items with a priority and **no cost**: Wedding — must-have: Venue, Catering, Attire, Rings, Photography; nice-to-have: Flowers, Decorations, Favours, Music. Party — must-have: Venue, Food, Drinks; nice-to-have: Decorations, Music, Party favours. Birthday — must-have: Cake, Food, Gift; nice-to-have: Decorations, Venue. Moving — must-have: Movers or van, Deposit, Packing supplies; nice-to-have: Cleaning, New furniture. Blank adds none. The sheet says "A wedding checklist is added. You can edit or remove it."
* [x] **E2** — The create sheet has Name (focused, template name selected so typing replaces it), Limit (required) and optional Dates (Weekend, 1 week or custom). With dates it shows "N days · ≈ $X/day" (limit ÷ days). Validation per PC6.
* [x] **E3** — An **item** has a title (1–40), an optional expected cost (0–999,999,999.99, plan currency), a priority (**Must-have** by default, or **Nice-to-have**), a **bought** tick, at most one recorded expense, and a position. An event holds up to 50 items; adding a 51st shows "You can add up to 50 items".
* [x] **E4** — **Planned** is shown per priority: "Must-have planned $X of $limit" and "Nice-to-have planned $Y". When must-have planned exceeds the limit: "Your must-haves are planned $N over the limit." When must-have planned fits but must-have + nice-to-have planned exceeds it: "Nice-to-haves would take you $N over." Notes only; nothing is blocked.
* [x] **E5** — **Bought** is a mark: ticking it creates no expense and does not change Spent (PC2). **Record** on an item opens the quick log with the item's title and expected cost prefilled and the event chosen; saving links the expense to the event and to the item and ticks it. An item with a recorded expense shows "recorded $X" beside its expected cost. Deleting that expense clears the item's link and keeps the tick.
* [x] **E6** — When an event has at least one must-have item and all of them are bought, the status line reads "All must-haves bought".
* [x] **E7** — The detail shows, in order: status chip and type, name, dates with days left (or "No dates"), summary card (ring and percent, Left, Spent, Limit), **Must-have** section, **Nice-to-have** section, **Latest expenses** (3, with **See all**), and **+ Add Expense** (PC8). An empty section shows **Add an item**. Items keep the user's order; they reorder by drag and by **Move up** / **Move down** in the item's menu (PC14).
* [x] **E8** — Over the limit, the detail follows PC3–PC4.
* [x] **E9** — A **closed** event shows "Closed · ended {date}", the final result ("$N over" or "$N under"), the average per day (with dates only), the biggest expense, the number of expenses and the items read-only, with **Reopen plan** (PC7).
* [x] **E10** — **Delete item** asks nothing when the item has no recorded expense; otherwise it confirms "Delete item? The recorded expense stays in this plan." The expense stays linked to the event and Spent does not change.
* [x] **E11** — Items, their priority, tick, position and expense link are part of export, import and sync (PC11).

---

## Business Rules

* The shared Plan core rules PC1–PC14 apply ([index](../../product_requirements/plan/index.md)).
* Maximum amount 999,999,999.99; no network call; data on the device only.

---

## Notes

Scenario names keep the requirement's case IDs (C1…) so test names and the PR review report trace back to them.
