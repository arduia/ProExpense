# User Story

> **ID:** US-REP-7 · **Service:** `feature:reports` · **Screen:** [12 Reports](../../../design-system-spec/screens/12-reports.md)
> **Priority:** 🟡 Should · **Status:** ✅ Implemented · **Persona:** ✈️ Carlos (Traveler)
> **Requirement:** [REQ-REP-2](../../product_requirements/reports/REQ-REP-2.md) R13

## Title

> See what trips and events cost

---

## User Story

**As** Carlos ✈️
**I want to** see each trip and event against its limit, and the year so far
**So that** I know what a plan really cost

---

## Acceptance Criteria

### Scenario 1 — Part of a trip in the dates (C15)

**Given** a trip runs from April 29 to May 2

**When** I look at May

**Then** only the costs dated in May count

### Scenario 2 — Kept only inside a plan (C4)

**Given** an entry is kept only inside a plan

**When** I open Spending, then Plans

**Then** it is missing from Spending and counted in Plans

### Scenario 3 — The year

**Given** plans exist this year

**When** I tap the year so far

**Then** the year opens on the Plans tab

---

## Functional Requirements

* [x] Group plans are not part of the trips and events total.
