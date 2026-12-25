# User Story

## See what is owed in one tap

> **Priority:** 🔴 Must · **Status:** ✅ Implemented · **Persona:** 👫 Aiko (Cost Sharer) · **Requirement:** REQ-HOME-4

---

## User Story

**As a** person who lends money or shares costs
**I want to** open what is owed from Home in one tap
**So that** I know where I stand without others seeing it on my first screen

---

## Description

### Background

Home shows no names or balances. Loans opens its screen, Split starts a new split, and a dot on Loan says that a loan is late.

### Scope

**In Scope**

* Loans opening its screen, Split opening a new split, the dot on Loan, the badge on Friends

**Out of Scope**

* Settling up from Home
* Adding different currencies together

---

## Acceptance Criteria

### Scenario 1 — Loans opens as a screen (REQ-HOME-4 A3)

**Given** I have open loans
**When** I tap **Loans** on Home
**Then** the full Loans screen opens, with no sheet in between; back returns to Home

### Scenario 2 — Nothing open

**Given** no loan
**When** I tap **Loans**
**Then** the screen says nothing is owed and offers **New loan**

### Scenario 3 — No false "nothing" (C29)

**Given** the loans are still being read
**When** the Loans screen opens
**Then** nothing is claimed until they are read

### Scenario 4 — I only borrowed

**Given** my only open loans are ones I owe
**When** I tap **Loans**
**Then** the screen opens on **I Owe**, not on an empty **I Lent**

### Scenario 5 — A late loan (C27)

**Given** a loan reaches its due date or 30 days
**When** I view Home
**Then** Loan has an amber dot with no name or amount; opening the Loans screen clears it until another loan is late

### Scenario 6 — A badge by the name on Friends (REQ-HOME-4 A4)

**Given** friends whose loans are late
**When** I open Friends
**Then** each of them has a small badge beside the name: **Overdue**, **Due today**, or **Open 32 days** when no date was agreed. There is no reminder card above the list, and the badge leaves when the loan is settled

* Several late loans with one friend show one badge: overdue first, then due today, then how long the oldest loan is open
* No badge on a friend I owe more than they owe me

### Scenario 7 — Locked (C28)

**Given** the Loans screen is open
**When** the app locks
**Then** nothing of it shows above the PIN screen

### Scenario 8 — Split starts at once (REQ-HOME-4 A2)

**Given** Home
**When** I tap **Split**
**Then** a new split opens on its total, with no sheet in between; back returns to Home. Open shares are in Friends and in More, Shared Costs

---

## Functional Requirements

* [x] Home shows no loan name or amount; they are on the Loans screen only.

---

## UI / UX Notes

* **Design / Mockup:** [`27-home-for-each-person.md`](../../../design-system-spec/screens/27-home-for-each-person.md), [`09-loans.md`](../../../design-system-spec/screens/09-loans.md)
