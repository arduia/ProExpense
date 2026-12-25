# User Story

> **ID:** US-LOAN-3 · **Service:** `feature:loan` · **Screen:** 09 Loans
> **Priority:** 🔵 Phase 2 · **Status:** ✅ Implemented · **Persona:** 🎓 Maya (Student)

## Title

> Settle and clean up loans

---

## User Story

**As** Maya 🎓
**I want to** mark a loan settled and later delete it
**So that** my list stays current without losing the linked expense

---

## Description

### Background

A loan's lifecycle is Active → Settled → (optionally) deleted. Deletion is only allowed after
settling, to avoid accidentally erasing a still-open loan. Deleting a settled record removes only
the loan link, never the underlying linked expense.

### Scope

**In Scope**

* Edit & Mark-as-settled actions on an Active record.
* Delete (with confirm) on a Settled record only.

**Out of Scope**

* Adding a new record — covered by [US-LOAN-2](US-LOAN-2.md).

---

## Acceptance Criteria

### Scenario 1 — Active record actions

**Given**

* An Active record.

**When**

* I open its actions.

**Then**

* Edit and Mark-as-settled are offered; it is not deletable (must settle first).

### Scenario 2 — Deleting a settled record

**Given**

* A Settled record.

**When**

* I tap Delete and confirm.

**Then**

* It is removed while any linked expense is kept — only the loan link is removed.

---

## Functional Requirements

* [ ] Active records expose Edit and Mark-as-settled, never Delete.
* [ ] Settled records expose Delete (behind a confirmation dialog).
* [ ] Deleting a loan record never deletes its linked expense — only the link.

---

## Non-Functional Requirements

* [ ] **Reliability** — delete is atomic; a cancelled confirmation leaves the record intact.

---

## Business Rules

* Deletion is gated behind Settled status — an Active loan cannot be deleted directly.

---

## UI / UX Notes

* **Design / Mockup:** [`09-loans.md`](../../../design-system-spec/screens/09-loans.md) → "Active" / "Settled" actions.

---

## Dependencies

* **Story/Task:** [US-LOAN-1](US-LOAN-1.md), [US-LOAN-2](US-LOAN-2.md).

---

## Definition of Done

* [ ] Acceptance criteria met
* [ ] Code reviewed
* [ ] Unit tests completed
* [ ] Screenshot (Roborazzi) test for Active/Settled action sheets passes
* [ ] Documentation updated
* [ ] Product Owner accepted

---

## Notes

Phase 2 per the PRD roadmap, but the screen exists in this build, so it's documented here for
completeness.

* **Gap fix (2026-07):** Scenario 1's "Edit" action was wired to a no-op (`onEdit = {}`). Added
  `UpdateLoanUseCase` (same `amount > 0` guard as create) and wired `LoanDetailScreen`'s Edit tap to
  prefill the Add-Record sheet from the tapped record — including converting the persisted
  `amountCents` back to the whole-dollar string the amount field expects
  (`(record.amountCents / 100).toString()`, matching `Amount.parseOrNull`'s cents conversion) — and
  route Save through `UpdateLoanUseCase` instead of creating a duplicate record. Covered by
  `UpdateLoanUseCaseTest`.
