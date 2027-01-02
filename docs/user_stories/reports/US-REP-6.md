# User Story

> **ID:** US-REP-6 · **Service:** `feature:reports` · **Screen:** [12 Reports](../../../design-system-spec/screens/12-reports.md)
> **Priority:** 🟡 Should · **Status:** ✅ Implemented · **Persona:** 👫 Aiko (Cost Sharer)
> **Requirement:** [REQ-REP-2](../../product_requirements/reports/REQ-REP-2.md) R12

## Title

> See who owes whom

---

## User Story

**As** Aiko 👫
**I want to** see what is open with each person beside what we shared in the dates
**So that** I can settle up without searching

---

## Acceptance Criteria

### Scenario 1 — Open today (C13)

**Given** a loan has been open since May 4

**When** I look at April

**Then** the loan is still listed as open today

### Scenario 2 — My part (C14)

**Given** a $180 bill was shared by three

**When** I open People

**Then** "Your part of shared bills" counts $60

### Scenario 3 — A person

**Given** someone owes me

**When** I tap them

**Then** their page opens; Back returns to the People tab

### Scenario 4 — People from splits (REQ-SHC-3 R19, C24)

**Given** people of splits who are not my friends owe me, and I owe one of them

**When** I open the People tab

**Then** they are two lines, "People from splits owe you" and "You owe people from splits", "Open today" counts them all, and both lines open From splits; Back returns to the People tab

---

## Functional Requirements

* [x] Balances in different currencies are never added together.
