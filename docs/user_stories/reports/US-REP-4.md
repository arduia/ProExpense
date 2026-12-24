# User Story

> **ID:** US-REP-4 · **Service:** `feature:reports` · **Screen:** [12 Reports](../../../design-system-spec/screens/12-reports.md)
> **Priority:** 🟡 Should · **Status:** ✅ Implemented · **Persona:** 🎓 Maya (Student)
> **Requirement:** [REQ-REP-2](../../product_requirements/reports/REQ-REP-2.md) R4, R6

## Title

> See a week

---

## User Story

**As** Maya 🎓
**I want to** see one week day by day
**So that** I can check my spending more often than once a month

---

## Acceptance Criteria

### Scenario 1 — A week of spending

**Given** a week is chosen

**When** I look at Spending

**Then** I see seven bars with their amounts, in the region's order of days

### Scenario 2 — A bar

**Given** a week is shown

**When** I tap a bar, or slide over the bars

**Then** I see that day's entries, or read each day under my finger

### Scenario 3 — Another tab

**Given** a week is chosen

**When** I open Money, People or Plans

**Then** I see seven day tiles with that tab's marks

---

## Functional Requirements

* [x] Sliding on the bars reads days; swiping the rest of the card changes the week.
* [x] The bars are the same as on Home ([US-HOME-13](../app-shell/US-HOME-13.md)).
