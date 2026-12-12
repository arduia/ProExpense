# User Story

## Title

> Act on a recent entry with a swipe

---

## User Story

**As a** user who logs the same things often
**I want to** swipe a Recent row to log it again, edit it or delete it
**So that** repeat purchases and quick fixes take one gesture instead of a form

---

## Description

### Background

REQ-PRD-1 (R3, R3a; cases C10, C10a, C10b) replaces the long-press menu idea with swipe actions on
Home's Recent rows (spec 03). Swipe right reveals **Log again**; swipe left reveals **Edit** and
**Delete**. A swipe only reveals; it never runs an action by itself.

### Scope

**In Scope**

* Swipe actions on plain expense and income rows in Home's Recent list
* Log again: a draft copy dated now, saved only on **Save**
* Delete with confirmation; Edit opens the existing edit screen
* TalkBack row actions for the same three actions

**Out of Scope**

* Linked rows (split, debt, event entries) — they keep tap-to-open only (decision D11)
* Swipe actions on the Journal list

---

## Acceptance Criteria

### Scenario 1 — Log again copies, never changes the original (C10)

**Given** yesterday's coffee in Recent
**When** I swipe it right and tap **Log again**
**Then** Add expense opens with the same amount, currency, category and note dated now, and nothing is saved until **Save**; the original is unchanged

### Scenario 2 — Delete asks first (C10a)

**Given** a Recent row
**When** I swipe it left and tap **Delete**
**Then** a confirmation is shown and nothing is deleted until I confirm; a repeating entry's confirmation says the repeat stops too

### Scenario 3 — A short swipe does nothing (C10a)

**Given** a Recent row
**When** I drag it less than half of its action width and let go
**Then** it snaps back closed and no action runs

### Scenario 4 — One open row, easy to close

**Given** a row with its actions revealed
**When** I open another row, scroll the list or press back
**Then** the first row closes; only one row is open at a time and back closes the row before leaving Home

### Scenario 5 — TalkBack (C10b)

**Given** TalkBack is on
**When** focus is on a plain Recent row
**Then** Log again, Edit and Delete are offered as row actions without swiping; linked rows offer none

---

## Functional Requirements

* [ ] Swipe right reveals one action (Log again); swipe left reveals two (Edit, Delete); action widths come from theme tokens.
* [ ] Tapping an action closes the row, then runs the action.
* [ ] Deleting a record also stops any repeat that started from it.
* [ ] The delete dialog and the result toast never draw over the PIN lock (R24).

---

## Business Rules

* Log again drops the event tag: the copy is a new everyday entry (decision D13).
* Swipe is offered only on records with no linked id.

---

## UI / UX Notes

* Design / Mockup: spec 03 "Recent swipe" states, `design-system-spec/screenshots/screens/prd/`
* Component: `ProSwipeActionsRow` (shared `ui/design`)

---

## Dependencies

* Story/Task: REQ-PRD-1, TD-PRD-1 phase A; US-HIS-6 (edit), US-HIS-7 (delete)

---

## Definition of Done

* [ ] Acceptance criteria met
* [ ] Unit and Compose tests completed
* [ ] Screenshot baselines recorded (light, dark, 200% text)
