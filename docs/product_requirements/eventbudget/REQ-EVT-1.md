# REQ-EVT-1 — Events: ring grid, detail (ring or daily bars), create, empty, over budget, closed

> **Service:** `feature:eventbudget` · **Screens:** 07 Event Budget (list, create, empty) · 08 Event Detail (active, over budget, closed) · **Priority:** 🔵 Phase 2 (ships with the v2 redesign)
> **Status:** 📝 Draft — derived from the stable canvas design (2026-12-05); awaiting review
> **Builds on:** US-EVT-1…5, US-LOG-5

## Summary

Events are optional budgets for a trip or an occasion. The list is a **2-column ring grid**; an event's
detail shows a **hero ring** or **daily bars** (two layouts to choose between, see Q1), a "left per day"
figure, the latest expenses and category split; creation is a quick sheet or a full form; over-budget and
closed events have their own treatments; an empty list starts from templates.

## Scope

**In scope**
- List with Active / Past / All filter, ring cards (percent, name, dates, left or over), "New event" tile.
- Detail: header (status, name, dates, days left), spend visualisation, Left / Spent / Budget, pace, By category, latest 3 of N with See all.
- Create (sheet and form), validation errors, empty (templates and ghost ring), over budget, closed recap, reopen, raise budget.

**Out of scope**
- Event sharing, per-person budgets, recurring events.

## Current behaviour

US-EVT-1…5: sheet with name/budget/dates, zero and duplicate blocks, cards with tiered progress, over-budget
card state, header summary and linked list, editing and lifecycle (end date does not auto-close; 24h grace noted but not built). The ring grid, daily bars, templates, recap and reopen are new.

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | The list shows each event as a ring card: percent spent (ring fills to 100%, then shows an over state), name, date range, and "$N left" or "$N over" with "Closed" for closed events; the last tile is **New event**. |
| R2 | The segmented filter has Active, **Closed**, All; Closed = closed events (the filter was labelled "Past"); the default is Active; archived events leave Active (US-EVT-2 S4). |
| R3 | Detail shows status chip, event name, "May 20 – Jun 3", "N days left", and a hero ring with percent (layout D1) **or** a daily-bars chart with "$X/day budget" (layout D2). |
| R4 | Left = budget − spent; Spent = sum of tagged expenses in the home currency; Budget = event budget; "$X/day for N days" = Left ÷ days remaining (Q2); "Your pace $Y/day" = Spent ÷ days elapsed. |
| R5 | Daily bars show one bar per day from start to end; days over the daily budget are in the over colour, the summary says "N days over ${budget/day}", and today is marked. |
| R6 | "By category" splits the event's spend by category; "Latest" shows the 3 most recent expenses with **See all** opening the full tagged list. |
| R7 | New event (sheet): Name (1–40, counter), Budget (> 0), Length chips (Weekend, 1 week, 2 weeks) or custom dates, a live "≈ $X/day" line, **Create event**. The full form adds budget presets ($200 / $500 / $1,000) and a date row with "N days". |
| R8 | Validation: empty name, a name already used by another event (case-insensitive), budget 0, end before start each block creation with an inline message ("An event with this name already exists", "Budget must be greater than $0"). |
| R9 | The empty list offers templates (Trip, Wedding, Party, Custom) that pre-fill the name and length, or a ghost ring at 0% with "New event"; both state that events are optional. |
| R10 | Over budget: the ring/bars show the over state, the header reads "Over by $N" with "$spent of $budget", the note "New expenses add to the overspend." and **Raise budget** (opens edit with the budget focused). |
| R11 | Closed: the header reads "Closed … ended", final result ("$N over" or "$N under"), per-day average, biggest expense, expense count, and **Reopen event**; closed events are read-only except Reopen. |
| R12 | An event ends only when the user closes it or its end date passes and the user confirms; passing the end date never deletes or locks data (US-EVT-5 S2). |
| R13 | Home's Goals tile and the active-event header tie-break (US-EVT-2 S3) keep working with the ring data. |
| R14 | Spend recalculates live when a tagged expense is added, edited or deleted. |
| R15 | The detail screen's action that adds an expense to an event reads **+ Add Expense** (was "Add tagged"); the "+" is the leading plus icon, not part of the text. |
| R16 | A closed event offers no way to add an expense: no **+ Add Expense** action in the Linked expenses header and no disabled "Add expense" button at the bottom — in the first 24 hours after closing and after. Only **Reopen event** brings it back. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Bali Trip $760 of $2,000 | 38%; Left $1,240; Spent $760 | R1, R4 |
| C2 | Birthday party $445 of $400 | 111%; over by $45; closed variant shows "$45 over" | R1, R10, R11 |
| C3 | Create "Weekend in Penang" $600, Weekend | "≈ $86/day"; event created | R7 |
| C4 | Name "Bali Trip" again | "An event with this name already exists" | R8 |
| C5 | Budget 0 | "Budget must be greater than $0" | R8 |
| C6 | No events | Templates or ghost ring | R9 |
| C7 | Tap Raise budget | Edit opens with the budget focused; saving updates rings | R10 |
| C8 | Close then Reopen | State returns to active; data intact | R11 |
| C9 | Delete a tagged expense | Spent, bars and rings update | R14 |
| C10 | End date passes | Event stays active until closed | R12 |
| C11 | Open the list | Filter chips read Active, Closed, All; Closed lists only closed events | R2 |
| C12 | Open an active event with linked expenses | Header action reads "+ Add Expense" and starts an expense tagged to the event | R15 |
| C13 | Open a closed event, within 24h of closing or later | No add action in the header, no bottom "Add expense" button; the linked list is still shown | R16 |
| C14 | Reopen a closed event | "+ Add Expense" is back | R11, R16 |

## Required verification

- Unit tests: add-action visibility is a function of status only (active: yes; closed inside or outside the 24h window: no).
- Roborazzi: updated baselines for the list (Closed chip), the active detail ("+ Add Expense") and the closed detail without the add button; `compose-product-auditor` pass.
- Strings updated in every locale (en, th, my). `:feature:eventbudget` tests and `verifyAll`.

## Open questions

- **Q1 Detail layout.** D1 hero ring vs D2 daily bars. Proposed: D1 is default; D2 a toggle on the same screen so both are available.
- **Q2 "Left per day".** Proposed: Left ÷ days remaining including today; hidden after the end date.
- **Q3 Create.** Proposed: quick sheet from the list's New tile; the full form from the empty states and templates.
- **Q4 Daily bars data.** Proposed: derived from tagged expenses' dates; no extra storage.
- **Q5 Phase.** US-EVT is 🔵 Phase 2; confirm it ships with this redesign.
