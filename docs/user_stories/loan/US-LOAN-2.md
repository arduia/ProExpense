# User Story

> **ID:** US-LOAN-2 · **Service:** `feature:loan` · **Screen:** 09 Loans
> **Priority:** 🔵 Phase 2 · **Status:** ✅ Implemented · **Persona:** 💼 Raj (Freelancer)

## Title

> Record money lent or owed

---

## User Story

**As** Raj 💼
**I want to** record a loan with a person and amount
**So that** I remember who owes what without relying on memory

---

## Description

### Background

Freelancers and anyone informally lending/borrowing money need a lightweight record: who, how
much, when, and optionally why and a due date — with due date being purely informational since the
MVP has no reminder system.

### Scope

**In Scope**

* Add Record fields: person, amount, date, optional due date, optional note, optional `@`-linked expense.
* Detail view of a saved record.

**Out of Scope**

* Settling/deleting — covered by [US-LOAN-3](US-LOAN-3.md).
* Conflict warnings — covered by [US-LOAN-4](US-LOAN-4.md).

---

## Acceptance Criteria

### Scenario 1 — Add Record fields

**Given**

* I open Add Record.

**When**

* I fill it in.

**Then**

* Fields are: person (required, ≤ 30 chars), amount (required, > $0), date (today default), optional due date (reference only — no reminders in MVP), optional note (≤ 200), optional `@`-linked expense.

### Scenario 2 — Viewing a saved record

**Given**

* A saved record.

**When**

* I open its detail.

**Then**

* It shows person, amount, dates, status, note, and any linked expense reference.

### Scenario 3 — The form is a screen (REQ-LOAN-1 R12)

**Given**

* I am on Loans or on a loan.

**When**

* I tap **New loan** or **Edit**.

**Then**

* A full-screen form opens with **Save record** always in view. Back, on screen or by gesture, returns to where I came from and saves nothing.

### Scenario 4 — Opened from Home's Record a loan

**Given**

* I tapped the **Record a loan** shortcut.

**When**

* I go back without saving.

**Then**

* I am on Home again; the list never shows in between.

### Scenario 5 — Saved once

**Given**

* A filled-in form.

**When**

* I tap **Save record** twice quickly.

**Then**

* One loan is saved and the list shows the side it is on.

### Scenario 6 — Editing keeps the side

**Given**

* I edit a loan.

**When**

* The form opens.

**Then**

* It names the side (I Lent or I Owe), offers no switch, and shows the day the loan was recorded.

---

## Functional Requirements

* [x] What is typed on the form survives turning the phone.

* [ ] Person name is required, ≤ 30 chars.
* [ ] Amount is required and must be > $0.
* [ ] Date defaults to today; due date is optional and purely informational (no reminder/notification).
* [ ] Note is optional, ≤ 200 chars.
* [ ] An optional `@` link references an existing expense.

---

## Non-Functional Requirements

* [ ] **Reliability** — record creation persists fully offline.

---

## Business Rules

* Due date never triggers reminders or notifications in the MVP — it's reference text only.

---

## UI / UX Notes

* **Design / Mockup:** [`09-loans.md`](../../../design-system-spec/screens/09-loans.md) → "Add Record".
* **Validation Rules:** person required ≤ 30 chars; amount > $0; note ≤ 200 chars.

---

## Dependencies

* **Story/Task:** [US-LOAN-1](US-LOAN-1.md), [US-LOG-5](../logging/US-LOG-5.md) (`@` linking from the expense side).

---

## Definition of Done

* [ ] Acceptance criteria met
* [ ] Code reviewed
* [ ] Unit tests completed
* [ ] Screenshot (Roborazzi) test for the Add Record form passes
* [ ] Documentation updated
* [ ] Product Owner accepted

---

## Notes

Phase 2 per the PRD roadmap, but the screen exists in this build, so it's documented here for
completeness.

* **Gap fix (2026-07):** `CreateLoanUseCase` accepted a zero amount (silently created a $0 record);
  it now rejects via `Amount.parseOrNull(rawAmount)?.takeIf { it.valueInCents > 0 }`, returning
  `false` without persisting. The optional due date is now actually settable — `LoanFlow`'s
  `onPickDue` opens the shared `DateTimePickerSheet` (previously a no-op), and `LoanAddFormState`
  carries `dueEpochMillis` through to `CreateLoanUseCase`/`UpdateLoanUseCase`. Covered by
  `LoanUseCasesTest.invoke_returnsFalseForZeroAmount`.
