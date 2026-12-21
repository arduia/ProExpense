# US-PLN-4: Plan setup screen, plan currency, group budget and friends

> Requirement: [REQ-PLN-4](../../product_requirements/plan/REQ-PLN-4.md) · Service: `feature:plan` · Priority: 🔵 Phase 2

---

## User Story

**As a** person tracking personal money
**I want to** set a plan up on its own screen, pick a trip's currency, give a group a total budget and choose friends from a long list
**So that** preparing a plan takes the time it needs and group spending is recorded like any other expense

---

## Description

### Background

Follows REQ-PLN-1..3. Group costs no longer split or settle: a group expense is a normal Journal expense linked to the plan, optionally marked as paid from the fund. Everything stays on the device and in export and import.

### Scope

**In Scope**

* The behaviour listed under Functional Requirements below.

**Out of Scope**

* Splitting, owing and settling between friends (returns with cloud sync).

---

## Acceptance Criteria

### Scenario 1: C1 — Trip in another currency

**Given**

* the Plans tab is open

**When**

* the user opens New plan → Trip, types "Bali", picks THB in the currency screen (search "bah"), chooses 12–19 May and taps Create trip

**Then**

* a trip in THB with 8 days is created and its budget field used the ฿ symbol

### Scenario 2: C2 — Leaving with entries asks first

**Given**

* the setup screen has a typed name

**When**

* the user presses back (arrow or system back)

**Then**

* "Discard this plan?" is shown; Keep editing returns with the text intact; an empty form leaves silently

### Scenario 3: C3 — Search keeps the choices

**Given**

* a group being set up and 120 friends in People

**When**

* the user searches "mi", ticks two, then clears the search

**Then**

* the two stay ticked and the button reads "Done · 2 chosen"; a 10th pick is refused with the reason

### Scenario 4: C4 — Budget and fund are separate

**Given**

* a group with a total budget of 2,000 and a starting fund of 300

**When**

* a 120 expense is added from the group

**Then**

* Spent is 120 against 2,000, Fund left is 180 and the toast "Paid from the fund · Change" is shown; Change removes the mark

### Scenario 5: C5 — Group expense is the normal entry

**Given**

* a group detail

**When**

* the user taps + Add Expense and saves

**Then**

* one Journal expense linked to the group is recorded; there are no split, owe or settle controls anywhere

### Scenario 6: C6 — New friend

**Given**

* the FRIENDS section of the group setup screen

**When**

* the user taps New friend (or New friend “Aye” after typing in the search), types or keeps "Aye" in the New friend sheet and taps Add friend

**Then**

* the sheet opened with the name field focused and the search text in it; Aye is chosen and saved in People; a name that already exists reads "Min is already in People" and Choose Min picks that friend instead of a duplicate; back closes only the sheet

### Scenario 9: C9 — The keyboard never covers the next action

**Given**

* the setup screen (name focused, keyboard up), the currency screen or the New friend sheet is open

**When**

* the keyboard is open

**Then**

* Create / Use THB / Add friend stay visible above the keyboard; Done on the plan name hides the keyboard, and Done in the New friend sheet adds the friend

### Scenario 7: C7 — Every plan type has a currency

**Given**

* the setup screen of a new event or group cost is open

**When**

* the user taps the Currency row, picks EUR and creates the plan

**Then**

* the plan is kept in EUR; once an expense is linked, editing it shows the currency as "Stays as it is once an expense is linked" and the picker does not open

### Scenario 8: C8 — A group's expense links to the group

**Given**

* a group cost in THB is open

**When**

* the user taps Add expense (or Record on an item of any plan)

**Then**

* the expense entry opens in THB, dated now, with the group linked; saving it links the expense to the group, and the group is also offered in the entry's plan list

### Scenario 10: C10 — Every plan shows its type

**Given**

* the Plans hub with an event, a budgeted trip, a trip without a budget, a group with a fund and an event over its limit

**When**

* the user opens Plans (or opens it with no plans, or opens New plan)

**Then**

* each card shows its type tile and pill (EVENT, TRIP, GROUP; OVER when over the limit) with "left", "left · on pace", "spent · 4 days", "left in the fund" or "over"; with no plans the hub shows one card per type and tapping Trip opens New trip; the setup screen shows the type tile beside its title and an icon on each type chip

---

## Functional Requirements

- [x] S1 New plan and Edit plan are a full screen with a pinned primary button and a discard prompt
- [x] S2 Only the chosen type's fields are shown
- [x] S3 Currency picker for every plan type (search, recent first, Use button); stays as it is once an expense is linked
- [x] S4 Dates come from the date range picker (dates stay required — Clear not offered)
- [x] S5 Group total budget separate from the starting fund; no per-person limit
- [x] S6 "New friend" wording; New friend opens a name sheet (focused, search text prefilled, existing name picks that friend)
- [x] S7 Friends chosen on the setup screen itself: chips, search over all of People, at most 5 suggestions and a "N more" hint; 1–9 friends plus You
- [x] S8 Group expense = normal entry linked to the plan, paid-from-fund mark; every plan type is offered in the entry's plan list; an expense started from a plan opens in its currency, dated now
- [x] S9 Who owes whom and Settle removed; group detail uses the plan detail layout
- [x] S11 Every plan shows its type (hub tile and pill, empty-hub type cards, setup header and chips, detail eyebrow)
- [ ] S10 Not applicable: plan tables were never released, so there is no existing group to migrate
