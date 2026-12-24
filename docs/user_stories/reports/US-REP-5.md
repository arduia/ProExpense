# User Story

> **ID:** US-REP-5 · **Service:** `feature:reports` · **Screen:** [12 Reports](../../../design-system-spec/screens/12-reports.md)
> **Priority:** 🟡 Should · **Status:** ✅ Implemented · **Persona:** 🎓 Maya (Student)
> **Requirement:** [REQ-REP-2](../../product_requirements/reports/REQ-REP-2.md) R11

## Title

> See what is left

---

## User Story

**As** Maya 🎓
**I want to** see what came in, what went out and which bills are due
**So that** I know what I can still spend

---

## Acceptance Criteria

### Scenario 1 — More out than in (C11)

**Given** $935 came in and $1,247 went out

**When** I open Money

**Then** I read "More out than in" and −$312

### Scenario 2 — Budget (C12)

**Given** a monthly budget is set

**When** I look at this month, then at April

**Then** this month shows what is used; April has no budget row

### Scenario 3 — Bills

**Given** a repeating bill is due in the dates

**When** I open Money

**Then** its day is marked and the bill is listed

### Scenario 4 — Other currencies

**Given** I paid in baht

**When** I open Money

**Then** I see the amount in baht and in my home currency
### Scenario 5 — No bills

**Given** no repeating bill is due in the dates

**When** I open Reports

**Then** the page opens and Money has no bills row

---

## Functional Requirements

* [x] Only the current budget is known, so only the month that holds today shows it.
