# User Story

> **ID:** US-REP-3 · **Service:** `feature:reports` · **Screen:** [12 Reports](../../../design-system-spec/screens/12-reports.md)
> **Priority:** 🟡 Should · **Status:** ✅ Implemented · **Persona:** any new user
> **Requirement:** [REQ-REP-2](../../product_requirements/reports/REQ-REP-2.md) R3, R5, R23

## Title

> Understand a page without figures

---

## User Story

**As** a new user
**I want to** be told what is missing and what I can do
**So that** the page never feels broken

---

## Acceptance Criteria

### Scenario 1 — Nothing logged yet (C27)

**Given** the app holds no entry, loan, shared bill or plan

**When** I open Reports

**Then** I read "Your reports start here" with "Log your first expense", and there is no Download

### Scenario 2 — No entries in the dates (C28)

**Given** August 2025 has no entries

**When** I look at it

**Then** I read "Nothing in August 2025" with "Show May 2026", the latest month with entries

### Scenario 3 — A tab without data

**Given** I have never recorded a loan or a shared bill

**When** I open the People tab

**Then** the tab says what would show here and where to start

### Scenario 4 — Reading fails

**Given** the saved data cannot be read

**When** I open Reports

**Then** I read that it could not be opened, and Try again loads it again

### Scenario 5 — Opening takes a moment (C35)

**Given** the first calendar is not ready at once

**When** I open Reports

**Then** I see one loading message with the dates from the first moment, then the whole page at once; Back leaves Reports (REQ-UI-6 C17–C20)

---

## Functional Requirements

* [x] An empty message shows only after the data has loaded and is really empty.
* [x] The loading message shows from the first moment and stays at least 300 ms; no overlay, chip or tab shows before the page.
* [x] The report is read only after the screen has come to rest; coming back from an entry shows the page as it was (REQ-UI-6 R12, R13).
