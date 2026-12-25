# User Story

> **ID:** US-HIS-7 · **Service:** `feature:history` · **Screen:** 06 Journal Detail
> **Priority:** 🔴 Must · **Status:** ✅ Implemented · **Persona:** any user

## Title

> Delete a past entry safely

---

## User Story

**As** any user
**I want to** confirm before deleting an entry
**So that** I don't lose data by accident

---

## Description

### Background

Deletion from the detail sits behind an explicit confirmation dialog; a swipe deletes at once and
offers Undo (REQ-HIS-2). If the deleted entry was linked to an Event or Loan, that linked balance must
recalculate immediately so nothing is left stale.

### Scope

**In Scope**

* Confirmation dialog before delete commits.
* Immediate recalculation of any linked Event/Loan balance.

**Out of Scope**

* Edit — covered by [US-HIS-6](US-HIS-6.md).

---

## Acceptance Criteria

### Scenario 1 — Confirmed delete

**Given**

* I choose `Delete`.

**When**

* I confirm in the dialog.

**Then**

* The entry is removed and I return to where I opened it from.

### Scenario 2 — Linked balance recalculates

**Given**

* The entry was tagged to an Event or Loan.

**When**

* It is edited or deleted.

**Then**

* The linked Event/Loan recalculates its balance immediately.

### Scenario 3 — Swipe to delete, with Undo (REQ-HIS-2 R9, R10)

**Given**

* A plain entry in the Journal or on Home.

**When**

* I swipe it and tap Delete.

**Then**

* It is removed at once and Undo shows for 5 seconds; Undo puts the same entry back with its note, date, amount and links, and a later sync keeps it.

### Scenario 4 — Asking first when Undo could not repair it (REQ-HIS-2 R10)

**Given**

* An entry that repeats or belongs to a plan.

**When**

* I swipe it and tap Delete.

**Then**

* It asks before deleting.

### Scenario 5 — The question says what else changes (REQ-HIS-3 R11)

**Given**

* I choose Delete on an entry's page.

**When**

* The question opens.

**Then**

* It names the entry and its amount, and says when a repeat stops too or that the plan stays. **Cancel** changes nothing.

### Scenario 6 — Back to where I was (REQ-HIS-3 R14)

**Given**

* I opened the entry from Journal, Home or a plan.

**When**

* I confirm the delete.

**Then**

* I return there, without a blank page in between.

### Scenario 7 — A delete that does not work (REQ-HIS-3 R12)

**Given**

* Storage refuses the delete.

**When**

* I confirm it.

**Then**

* The page stays and says the entry could not be deleted.

---

## Functional Requirements

* [ ] Delete from the entry's detail asks first. Delete by swipe removes at once and offers Undo, except for repeating and plan entries, which ask.
* [ ] Confirmed delete removes the record and returns to where it was opened from.
* [ ] Deleting (or editing) a linked record triggers immediate recalculation of the linked Event's/Loan's balance.
* [ ] The page closes only after the delete worked.

---

## Non-Functional Requirements

* [ ] **Reliability** — delete is atomic; a cancelled confirmation leaves the record fully intact.

---

## Business Rules

* Deletion is permanent once Undo has gone; there is no trash.
* A deleted record's link (if any) is removed along with it; the linked Event/Loan itself is never deleted as a side effect.

---

## UI / UX Notes

* **Design / Mockup:** [`06-journal-detail.md`](../../../design-system-spec/screens/06-journal-detail.md) → "Delete confirmation".
* **User Flow:** Journal Detail → action sheet → `Delete` → confirm dialog → Journal.

---

## Dependencies

* **Story/Task:** [US-HIS-6](US-HIS-6.md) (edit, same action sheet), [US-LOG-5](../logging/US-LOG-5.md) (event/loan linking), [US-PLN-1](../plan/US-PLN-1.md), [US-LOAN-2](../loan/US-LOAN-2.md).

---

## Definition of Done

* [ ] Acceptance criteria met
* [ ] Code reviewed
* [ ] Unit tests completed
* [ ] Screenshot (Roborazzi) test for the confirmation dialog passes
* [ ] Documentation updated
* [ ] Product Owner accepted

---

## Notes

None.
