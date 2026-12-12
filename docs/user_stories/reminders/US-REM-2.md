# User Story

> **ID:** US-REM-2 · **Service:** `feature:notifications` · **Screen:** 13 More · 03 Home
> **Priority:** 🟡 Should · **Status:** ✅ Implemented · **Persona:** 👫 Aiko (Cost Sharer)

## Title

> Be nudged about loans that need attention

---

## User Story

**As** Aiko 👫
**I want to** a reminder when a loan is 30 days old or due today
**So that** I do not forget money I lent or owe

---

## Description

### Background

R18: a loan with no due date unsettled for 30 days, or reaching its due date, gets one notification per loan per trigger with no names or amounts.

---

## Acceptance Criteria

### Scenario 1 — 30 days

**Given**

* A loan without a due date, unsettled

**When**

* It reaches 30 days

**Then**

* One notification: "A loan is 30 days old — tap to see" (C16).

### Scenario 2 — Due today

**Given**

* A loan with a due date

**When**

* The due date is today

**Then**

* One notification: "A loan is due today — tap to see".

### Scenario 3 — Settled

**Given**

* A loan was settled

**When**

* The daily check runs

**Then**

* Nothing is sent.

### Scenario 4 — Once

**Given**

* A reminder was sent

**When**

* The check runs again

**Then**

* The same trigger is not sent again.

---

## Functional Requirements

* [x] `ReminderPolicy.due` implements the loan triggers; settled means closed in `PersonLedger`.
* [x] Texts are fixed; notification tap opens Home and the PIN lock applies first.

---

## Business Rules

* The People card already shows loan age; the due-today nudge on the card itself is not built (flagged).
