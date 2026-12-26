# User Story

> **ID:** US-LOAN-1 · **Service:** `feature:loan` · **Screen:** 09 Loans
> **Priority:** 🔵 Phase 2 · **Status:** ✅ Implemented · **Persona:** 🎓 Maya (Student)

## Title

> Switch between lent and owed

---

## User Story

**As** Maya 🎓
**I want to** toggle between "I Lent" and "I Owe"
**So that** I can see each side of my loans separately

---

## Description

### Background

A loan list mixing money owed to me with money I owe is confusing at a glance. A simple toggle
splits the Loans screen into two clean views, each with its own `+` shortcut pre-set to the
correct side so the user never has to manually pick the type when adding.

### Scope

**In Scope**

* "I Lent" / "I Owe" toggle.
* `+` pre-sets Add Record to the current side.
* Active-on-top, Settled-below ordering within each side.

**Out of Scope**

* Adding a record's fields in depth — covered by [US-LOAN-2](US-LOAN-2.md).

---

## Acceptance Criteria

### Scenario 1 — Toggle switches the list and add-shortcut

**Given**

* I am on Loans.

**When**

* I switch the toggle.

**Then**

* The list view switches and `+` opens Add Record pre-set to the current side.

### Scenario 2 — Active vs. settled ordering

**Given**

* I have records.

**When**

* I view the list.

**Then**

* Active records are on top (colored by type) and Settled records are below (greyed).

### Scenario 3 — Nothing on this side

**Given**

* The loans are read and this side has none.

**When**

* I view it.

**Then**

* It says nothing is owed and offers **New loan**. Before the loans are read, nothing is said.

### Scenario 4 — Opens where the loans are

**Given**

* I have open loans I owe and none I lent.

**When**

* Loans opens.

**Then**

* **I Owe** is shown first; the side I pick afterwards stays.

### Scenario — Same person on the loan form (REQ-PRD-2 R5)

**Given**

* I type a name close to a known person

**When**

* The form shows "Same person as <name>?" and I answer

**Then**

* **Same person** counts the loan with that person; **Different people** keeps them separate and the question is not asked again for that pair.

---

---

## Functional Requirements

* [ ] Toggle has exactly two states: "I Lent" and "I Owe".
* [ ] `+` always pre-sets the new record's type to the currently selected toggle side.
* [ ] Within a side, Active records sort above Settled records.

---

## Non-Functional Requirements

* [ ] **Accessibility** — toggle and list items meet the 48dp minimum touch target.

---

## Business Rules

* Each loan record has exactly one type: Lent or Owed, fixed at creation by which side was active.

---

## UI / UX Notes

* **Design / Mockup:** [`09-loans.md`](../../../design-system-spec/screens/09-loans.md).

---

## Dependencies

* **Story/Task:** [US-LOAN-2](US-LOAN-2.md), [US-LOAN-3](US-LOAN-3.md).

---

## Definition of Done

* [ ] Acceptance criteria met
* [ ] Code reviewed
* [ ] Unit tests completed
* [ ] Screenshot (Roborazzi) test for both toggle states passes
* [ ] Documentation updated
* [ ] Product Owner accepted

---

## Notes

Phase 2 per the PRD roadmap, but the screen exists in this build, so it's documented here for
completeness.
