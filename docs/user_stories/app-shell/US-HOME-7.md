# User Story

> **Updated by REQ-HOME-4 (2026-12):** the Due card is the **Bills** section with "N due"; its unpaid bills are set aside in safe to spend ([US-HOME-5](US-HOME-5.md)).

## Title

> See and handle bills that are due

---

## User Story

**As a** user with regular bills
**I want to** see on Home which repeating bills are due and log or skip each one
**So that** I never forget a monthly or yearly cost and nothing is logged without me

---

## Description

### Background

REQ-PRD-1 (R4, R5, R24; cases C7, C8, C9) adds a Due card to Home (spec 03). Items come from
repeat rules set on an expense (US-HIS-9). The card holds only items whose date has come.

### Scope

**In Scope**

* Due card: Log, Skip this time (with Undo), overdue label, Show all
* Log opens Add expense prefilled with the bill's amount, category, note and due date

**Out of Scope**

* Reminder notifications (phase C)
* Weekly or custom repeat intervals

---

## Acceptance Criteria

### Scenario 1 — Nothing due (C9)

**Given** no repeat rule has a due date on or before today
**When** Home shows
**Then** there is no Bills section and no gap in its place

### Scenario 2 — Oldest first, overdue marked (C8)

**Given** a monthly bill not handled for two months
**When** Home shows
**Then** Bills lists two rows, oldest first, both marked "Overdue · <date>" in the danger colour

### Scenario 3 — At most three rows (R5)

**Given** five items due
**When** Home shows
**Then** three rows show, then **Show all 5**, which expands the list in place

### Scenario 4 — Log (R4)

**Given** a due bill
**When** I tap **Log**
**Then** Add expense opens prefilled with the bill and its due date; the item leaves the card only after **Save**, and stays if I close without saving; a bill in another currency asks for the rate

### Scenario 5 — Skip with undo (R4)

**Given** a due bill
**When** I swipe it left and tap **Skip this time**
**Then** that date's item leaves the card and a toast offers **Undo** for 4 seconds; Undo puts it back

### Scenario 6 — Month end (C7)

**Given** a monthly bill started on the 31st
**When** February comes
**Then** it is due on the 28th (29th in a leap year)

### Scenario 7 — Locked (R24)

**Given** the PIN lock is showing
**When** a bill is due
**Then** neither Bills nor its skip toast is drawn over the lock

---

## Functional Requirements

* [ ] The Due card shows only after the due list has loaded and Home is not loading; it never flashes empty.
* [ ] Logging marks only that due date as handled; the next date is computed from the rule.
* [ ] Skip records the skipped date; Undo removes that record.

---

## Business Rules

* Nothing is ever added without the user tapping Save.
* Due rows wrap their title to two lines before truncating.

---

## UI / UX Notes

* Design / Mockup: spec 03 "Due card" states, `design-system-spec/screenshots/screens/prd/`

---

## Dependencies

* Story/Task: REQ-PRD-1, TD-PRD-1 phase A; US-HIS-9

---

## Definition of Done

* [ ] Acceptance criteria met
* [ ] Unit and Compose tests completed
* [ ] Screenshot baselines recorded (light, dark, 200% text)
