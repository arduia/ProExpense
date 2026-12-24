# User Story

> **ID:** US-REP-2 · **Service:** `feature:reports` · **Screen:** [12 Reports](../../../design-system-spec/screens/12-reports.md) · [30 Choose dates](../../../design-system-spec/screens/30-choose-dates.md)
> **Priority:** 🟡 Should · **Status:** ✅ Implemented · **Persona:** any user
> **Requirement:** [REQ-REP-2](../../product_requirements/reports/REQ-REP-2.md) R1–R4, R24

## Title

> Look at any dates

---

## User Story

**As** any user
**I want to** choose a week, a month, a year or my own dates
**So that** I can answer questions about any time since my first entry

---

## Acceptance Criteria

### Scenario 1 — A quick choice

**Given** I am on Reports

**When** I tap This week, This month, Last month or This year

**Then** the page shows those dates; the old figures stay until the new ones are ready

### Scenario 2 — Dates from the sheet (C5)

**Given** I open Choose dates

**When** I choose March 2024

**Then** "Mar 2024" becomes the first, selected chip; tapping another chip removes it

### Scenario 3 — My own dates (C6)

**Given** I choose April 20 to May 12

**When** the page shows them

**Then** I see 23 day tiles, compared with the 23 days before

### Scenario 4 — A long range (C7)

**Given** I choose 50 days

**When** the page shows them

**Then** I see months instead of days

### Scenario 5 — Swipe

**Given** the calendar card is shown

**When** I swipe it

**Then** the period before or after opens, never after today or before the first entry

### Scenario 6 — Closing without choosing

**Given** Choose dates is open

**When** I close it

**Then** nothing changes

### Scenario 7 — Dates that take a moment (C34)

**Given** the calendar for the dates I chose is not ready at once

**When** I wait

**Then** the loading overlay names the dates; the old figures stay behind it, and Cancel or Back keeps the old dates

---

## Functional Requirements

* [x] Every period can be reached without a swipe.
* [x] A To date before the From date swaps the two.
* [x] The week starts on the day set by the phone's region.
* [x] Days, months and amounts follow the app's language (C29).
