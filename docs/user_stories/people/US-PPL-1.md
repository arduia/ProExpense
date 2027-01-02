# User Story

> **ID:** US-PPL-1 · **Service:** `feature:loan` · **Screen:** 18 People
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

* One row shows the net of both; names that match ignoring capitals and spaces are one person (C11, C12). Somebody of a split who is not a friend is on a row of their own per bill (US-SHC-7).

### Scenario 2 — Home card

**Given**

* At least one balance is open

**When**

* I open Home

**Then**

* The People card lists up to 3 people by oldest open item with **See all**; with no open balance no card shows (C22).

### Scenario 3 — No friends yet (REQ-PRD-4 R9)

**Given** I have no friends and nobody from a split owes anything
**When** I open Friends
**Then** it says "No friends yet" with **Split a bill** and **Record a loan**, without filter or totals; never shown while data is still loading.

### Scenario 4 — Everyone in one list (REQ-PRD-4 R1–R3, R6, R8)

**Given** friends who owe me, whom I owe, who are settled, and who have no splits or loans yet
**When** I open Friends
**Then** all of them show: open first by oldest item, then settled by name, then the rest by name; a friend open in two currencies has two rows; settled is in muted text; the totals show only while something is open.

### Scenario 5 — Filter (REQ-PRD-4 R4, R5, R10, R13)

**Given** the Friends list
**When** I tap **Owes you**, **You owe** or **Settled**
**Then** the list follows at once and the totals stay; a balance that cancels out is under both Owes you and You owe; a filter with no match says so and offers **Show all friends**.

### Scenario 6 — The last filter is kept (REQ-PRD-4 R11, R13)

**Given** I chose a filter
**When** I come back from a friend, open Friends again, or start the app again
**Then** that filter is chosen, without All showing first.

### Scenario 7 — Search inside the filter (REQ-PRD-4 R7)

**Given** more than 10 friends
**When** I type a name that only matches outside the chosen filter
**Then** the message names the filter, and **Search all friends** shows the match under All with the text kept.

### Scenario 8 — History in settled currencies (REQ-PRD-4 R14)

**Given** a friend open in one currency and settled in another
**When** I open the friend
**Then** the items of the settled currency are under Settled, each in its own currency.

---

## Functional Requirements

* [x] `PersonLedger.build` nets splits and loans per (person, currency); people keys ignore case and surrounding spaces.
* [x] The People screen shows its empty state only after splits, loans, settlements and answers have all loaded.
* [x] The Friends list shows every friend once, except one row per open currency (REQ-PRD-4 R3).
* [x] The last chosen filter is kept on the phone; an unknown value is All (REQ-PRD-4 R11).
* [x] The Home People card shows at most 3 rows sorted by oldest open item and hides itself with no open balance.

---

## Business Rules

* Payer unset means the user paid; archived splits and settled loans count as closed.

---

## UI / UX Notes

* **Design / Mockup:** [`18-people.md`](../../../design-system-spec/screens/18-people.md)
