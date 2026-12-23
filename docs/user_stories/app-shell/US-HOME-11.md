# User Story

## See what is owed in one tap

> **Priority:** 🔴 Must · **Status:** ✅ Implemented · **Persona:** 👫 Aiko (Cost Sharer) · **Requirement:** REQ-HOME-4

---

## User Story

**As a** person who lends money or shares costs
**I want to** open a short list of what is owed from Home
**So that** I know where I stand without others seeing it on my first screen

---

## Description

### Background

Home shows no names or balances. Debt and Split open a sheet over it, and a dot on Debt says that a loan is late.

### Scope

**In Scope**

* Debt and Split sheets, the dot on Debt, the reminder on Friends

**Out of Scope**

* Settling up inside a sheet
* Adding different currencies together

---

## Acceptance Criteria

### Scenario 1 — Totals and people (C26)

**Given** I am owed €120.00 and $40.00 and I owe €35.00, with four people
**When** I tap **Debt**
**Then** a sheet shows each currency's total on its own, three people with the oldest loan first, and "1 more in See all"

### Scenario 2 — Nothing open

**Given** no open loan
**When** I tap **Debt**
**Then** the sheet says so and offers **Record a loan**; Split offers **Split a bill**

### Scenario 3 — No false "None" (C29)

**Given** the loans are still being read
**When** the sheet opens
**Then** a placeholder shows until they are read

### Scenario 4 — Go on from there

**Given** the sheet is open
**When** I tap a person, **See all** or the button
**Then** that friend's page, the full screen or the form opens; back returns to Home

### Scenario 5 — A late loan (C27)

**Given** a loan reaches its due date or 30 days
**When** I view Home
**Then** Debt has an amber dot with no name or amount; opening the sheet clears it until another loan is late

### Scenario 6 — Reminder on Friends

**Given** a loan is late
**When** I open Friends
**Then** its line with **Remind** is at the top; it leaves when the loan is settled

### Scenario 7 — Locked (C28)

**Given** a sheet is open
**When** the app locks
**Then** the sheet closes and nothing shows above the PIN screen

---

## Functional Requirements

* [x] A person who owes me and whom I owe has one row for each direction, so the rows add up to the totals.
* [x] Debt counts open loans, Split counts open shares.

---

## UI / UX Notes

* **Design / Mockup:** [`27-home-for-each-person.md`](../../../design-system-spec/screens/27-home-for-each-person.md)
