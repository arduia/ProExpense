## REQ-PLN-1 — Events: priorities and materials for an occasion

> **Service:** `feature:plan` (Events flow) · **Screens:** Plans hub, New event, Event detail (active, over limit, closed), Add / edit item, Plan actions, Quick log (plan chip) · **Priority:** 🔵 Phase 2
> **Status:** ✅ Implemented · **Builds on:** [Plan core](index.md#plan-core) PC1–PC14 · **Replaces:** REQ-PLN-1…3, US-PLN-1…6

### Summary
An Event is a plan for an occasion: a wedding, a party, a birthday, a move. It keeps the occasion's
expenses against a limit and lets the user say what matters: purposes ranked **must-have** or
**nice-to-have**, and a **materials list** of what is needed, each with an expected cost, a bought tick and,
once paid, the real expense. It answers "Do I have what I need, and can I afford it?"

### Scope
**In scope**
- Create from a template (Wedding, Party, Birthday, Moving) or blank: name, limit, optional dates.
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
| E1 | Create offers the templates **Wedding**, **Party**, **Birthday**, **Moving** and **Blank**. A template sets the name to the template's name and adds a starting list of items with a priority and **no cost**: Wedding — must-have: Venue, Catering, Attire, Rings, Photography; nice-to-have: Flowers, Decorations, Favours, Music. Party — must-have: Venue, Food, Drinks; nice-to-have: Decorations, Music, Party favours. Birthday — must-have: Cake, Food, Gift; nice-to-have: Decorations, Venue. Moving — must-have: Movers or van, Deposit, Packing supplies; nice-to-have: Cleaning, New furniture. Blank adds none. The sheet says "A wedding checklist is added. You can edit or remove it." |
| E2 | The create sheet has Name (focused, template name selected so typing replaces it), Limit (required) and optional Dates (Weekend, 1 week or custom). With dates it shows "N days · ≈ $X/day" (limit ÷ days). Validation per PC6. |
| E3 | An **item** has a title (1–40), an optional expected cost (0–999,999,999.99, plan currency), a priority (**Must-have** by default, or **Nice-to-have**), a **bought** tick, at most one recorded expense, and a position. An event holds up to 50 items; adding a 51st shows "You can add up to 50 items". |
| E4 | **Planned** is shown per priority: "Must-have planned $X of $limit" and "Nice-to-have planned $Y". When must-have planned exceeds the limit: "Your must-haves are planned $N over the limit." When must-have planned fits but must-have + nice-to-have planned exceeds it: "Nice-to-haves would take you $N over." Notes only; nothing is blocked. |
| E5 | **Bought** is a mark: ticking it creates no expense and does not change Spent (PC2). **Record** on an item opens the quick log with the item's title and expected cost prefilled and the event chosen; saving links the expense to the event and to the item and ticks it. An item with a recorded expense shows "recorded $X" beside its expected cost. Deleting that expense clears the item's link and keeps the tick. |
| E6 | When an event has at least one must-have item and all of them are bought, the status line reads "All must-haves bought". |
| E7 | The detail shows, in order: status chip and type, name, dates with days left (or "No dates"), summary card (ring and percent, Left, Spent, Limit), **Must-have** section, **Nice-to-have** section, **Latest expenses** (3, with **See all**), and **+ Add Expense** (PC8). An empty section shows **Add an item**. Items keep the user's order; they reorder by drag and by **Move up** / **Move down** in the item's menu (PC14). |
| E8 | Over the limit, the detail follows PC3–PC4. |
| E9 | A **closed** event shows "Closed · ended {date}", the final result ("$N over" or "$N under"), the average per day (with dates only), the biggest expense, the number of expenses and the items read-only, with **Reopen plan** (PC7). |
| E10 | **Delete item** asks nothing when the item has no recorded expense; otherwise it confirms "Delete item? The recorded expense stays in this plan." The expense stays linked to the event and Spent does not change. |
| E11 | Items, their priority, tick, position and expense link are part of export, import and sync (PC11). |

### Cases
| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Wedding, limit $2,000, expenses $1,640 | 82 %; Left $360; Spent $1,640 | PC2, PC3 |
| C2 | Choose the Wedding template | Name "Wedding" selected; 9 items, 5 must-have and 4 nice-to-have, no costs | E1, E2 |
| C3 | Venue $800 (must, recorded), Catering $850 (must), Flowers $200 (nice) | "Must-have planned $1,650 of $2,000"; "Nice-to-have planned $200"; no note | E4 |
| C4 | Must-have planned $2,300 against $2,000 | "Your must-haves are planned $300 over the limit."; saving allowed | E4 |
| C5 | Must-have planned $1,900, nice-to-have $300, limit $2,000 | "Nice-to-haves would take you $200 over." | E4 |
| C6 | Tick Catering as bought | Item ticked; Spent unchanged | E5 |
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
- Unit tests in `commonMain` for E1, E3–E6, E10, PC1–PC4 and cases C1–C17.
- Roborazzi per designed state in light and dark; `compose-product-auditor` pass.
- State matrix: filter change, tick bought, record from item, add / delete / reorder item, close / reopen — every transition recorded with its intermediate states; no empty or "all bought" state before data settles.
- Export / import / sync round trip with items; iOS klib compile; wording test; `verifyAll`.

### Impact
- **Screens:** Plans hub, New event, Event detail, Add / edit item, Plan actions, Quick log plan chip · **Modules:** `feature:plan`, `core:domain`, `core:data`, `core:storage`, `app`; quick log in `feature:logging` reads plans through `core:data` · **Requirements:** PC1–PC14; replaces REQ-EVT-1.
- **Design:** section 2 of this package.

### Assumptions & sources
| Assumption | Source |
|------------|--------|
| Priority is a two-way tag ordered by the user, not a numeric rank | stage 1 default; requester "priority for the event purposes" |
| An item's cost is an expectation; only recorded expenses are spending | PC2; integrity |
| Templates carry names and priorities, never prices | prices vary by country and person |
| The limit is required for an Event | REQ-EVT-1 R7; an Event's question is "can I afford it" |

### Open questions
None.

---

Approval reference: brainstorm BRN-EVT-1, final approval ("approved"). Designs: the brainstorm's stage 4 mockups (named by the artifact title `Brainstorm — Pro Expense · feature/events-enhancement — BRN-EVT-1 Plans: Events, Trips and Group costs on one limit engine`); refined mockups are promoted into `design-system-spec/screenshots/screens/` at the end of the pipeline's stage 4.
