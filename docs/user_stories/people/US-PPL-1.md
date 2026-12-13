# User Story

> **ID:** US-PPL-1 · **Service:** `feature:debt` · **Screen:** 18 People
> **Priority:** 🔴 Must · **Status:** ✅ Implemented · **Persona:** 👫 Aiko (Cost Sharer)

## Title

> See who owes me and whom I owe, in one place

---

## User Story

**As** Aiko 👫
**I want to** open People and see one balance per person across my splits and loans
**So that** I never add up two lists to know where I stand

---

## Description

### Background

Splits and loans each told only half of the story. REQ-PRD-1 R11/R13/R14 gather them into one net balance per person (per currency) and put the oldest open ones on Home.

---

## Acceptance Criteria

### Scenario 1 — One row per person

**Given**

* Aiko is in a split and has a loan

**When**

* I open People

**Then**

* One row shows the net of both; names that match ignoring capitals and spaces are one person (C11, C12).

### Scenario 2 — Home card

**Given**

* At least one balance is open

**When**

* I open Home

**Then**

* The People card lists up to 3 people by oldest open item with **See all**; with no open balance no card shows (C22).

### Scenario 3 — Empty state

**Given**

* Nothing is open

**When**

* I open People

**Then**

* "No one owes anything right now" with **Split a bill** and **Record a loan**; never shown while data is still loading.

### Scenario 4 — Tabs and search

**Given**

* Several people

**When**

* I switch Open / Settled or type a name

**Then**

* Totals owed to me and by me show; search appears above 10 people; a no-match search shows its own empty state.

---

## Functional Requirements

* [x] `PersonLedger.build` nets splits and loans per (person, currency); people keys ignore case and surrounding spaces.
* [x] The People screen shows its empty state only after splits, loans, settlements and answers have all loaded.
* [x] The Home People card shows at most 3 rows sorted by oldest open item and hides itself with no open balance.

---

## Business Rules

* Payer unset means the user paid; archived splits and settled loans count as closed.

---

## UI / UX Notes

* **Design / Mockup:** [`18-people.md`](../../../design-system-spec/screens/18-people.md)
