# User Story

> **ID:** US-LOG-5 · **Service:** `feature:logging` · **Screen:** 04 Add Expense (Details)
> **Priority:** 🔵 Phase 2 · **Status:** ✅ Implemented · **Persona:** ✈️ Carlos (Traveler)

## Title

> Link an expense to an event or loan

---

## User Story

**As** Carlos ✈️
**I want to** tag an expense to an active event or loan
**So that** balances update automatically without double entry

---

## Description

### Background

Expenses logged during an active event (a trip) or against a loan (money someone owes) often need
to count toward that event's/loan's balance too. The `@` tag on Details links the single expense
record to one of those without creating a duplicate entry, and the two link types are mutually
exclusive to avoid ambiguous accounting.

### Scope

**In Scope**

* `@` tag field on Details (only visible when an active event or loan exists).
* Mutually exclusive Event vs. Loan linking.
* `Clear` resets both groups.

**Out of Scope**

* Event Budget / Loans themselves — covered by `plan`/`loan` stories.

---

## Acceptance Criteria

### Scenario 1 — Tag field visibility

**Given**

* There are no active events or loans.

**When**

* I view Details.

**Then**

* The `@` tag field is hidden; otherwise it is shown and optional.

### Scenario 2 — Mutual exclusivity

**Given**

* I pick an Event tag.

**When**

* It is applied.

**Then**

* The Loans group is greyed out and disabled (and vice-versa) — only one link is allowed per expense.

### Scenario 3 — Clearing a tag

**Given**

* A tag is selected.

**When**

* I tap `Clear`.

**Then**

* Both the Event and Loan groups reset to unselected.

---

## Functional Requirements

* [ ] `@` tag field renders only when at least one active event or loan exists.
* [ ] Selecting an Event disables the Loan group; selecting a Loan disables the Event group.
* [ ] `Clear` resets the tag selection entirely.
* [ ] A saved link recalculates the linked event's/loan's balance immediately.

---

## Non-Functional Requirements

* [ ] **Reliability** — link recalculation happens synchronously with save; no stale balances.

---

## Business Rules

* An expense can be linked to at most one Event or one Loan, never both.
* Deleting or editing a linked expense recalculates the linked Event/Loan balance immediately (see [US-HIS-7](../history/US-HIS-7.md)).

---

## UI / UX Notes

* **Design / Mockup:** [`04-add-expense.md`](../../../design-system-spec/screens/04-add-expense.md) → "Details · `@` tag".
* **User Flow:** Details → `@` tag → pick Event or Loan → Save.

---

## Dependencies

* **Story/Task:** [US-LOG-3](US-LOG-3.md) (Details), [US-PLN-1](../plan/US-PLN-1.md) (event drill-in), [US-LOAN-2](../loan/US-LOAN-2.md) (loan record), [US-HIS-7](../history/US-HIS-7.md) (recalculation on delete/edit).

---

## Definition of Done

* [ ] Acceptance criteria met
* [ ] Code reviewed
* [ ] Unit tests completed
* [ ] Screenshot (Roborazzi) test for tag-selected/disabled states passes
* [ ] Documentation updated
* [ ] Product Owner accepted

---

## Notes

This is a Phase 2 story per the PRD roadmap, but the underlying linking screen already exists in
this build, so it's documented here for completeness.

* **Gap fix (2026-07):** Scenario 1 (hide the `@` tag field when there are no active events/loans)
  was unimplemented — `AddExpenseDetailsScreen`'s `DetailTagField` always rendered, even with empty
  `tagEvents`/`tagLoans`. `QuickLogFlow` now passes
  `showTagField = tagEvents.isNotEmpty() || tagLoans.isNotEmpty()` through to the screen, which only
  renders the field when `true`.
