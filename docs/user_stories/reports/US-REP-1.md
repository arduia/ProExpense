# User Story

> **ID:** US-REP-1 · **Service:** `feature:reports` · **Screen:** [12 Reports](../../../design-system-spec/screens/12-reports.md) · [32 Entries behind a figure](../../../design-system-spec/screens/32-report-entries.md)
> **Priority:** 🟡 Should · **Status:** ✅ Implemented · **Persona:** 🎓 Maya (Student)
> **Requirement:** [REQ-REP-2](../../product_requirements/reports/REQ-REP-2.md) R4–R10

## Title

> See where my money went

---

## User Story

**As** Maya 🎓
**I want to** see what a period cost and on which days and categories
**So that** I understand where my money went

---

## Acceptance Criteria

### Scenario 1 — Total and comparison (C1)

**Given** May has $1,247 spent and April $1,102

**When** I open Reports on May

**Then** I read "$1,247", "$145 more than April" and "$40.23 a day"

### Scenario 2 — A month still running (C2)

**Given** today is May 10

**When** I look at this month

**Then** it is compared with April 1 – 10 and the average covers ten days

### Scenario 3 — Same totals everywhere (C3)

**Given** the same month

**When** I compare Home, Journal and Reports

**Then** the totals are equal

### Scenario 4 — A day (C8)

**Given** May 11 has three entries of $118

**When** I tap the day, then tap it again

**Then** I see the three entries, then the details again

### Scenario 5 — What is behind a figure (C9)

**Given** Food cost $478

**When** I tap Food

**Then** I see its 19 entries, which add up to $478; Back returns to the same place

### Scenario 6 — A change while the page is open (C10)

**Given** Reports is open

**When** an entry is added, edited or deleted

**Then** the figures follow, and no empty message shows in between
### Scenario 7 — Under the bars of the phone

**Given** a phone with a status bar and a navigation bar

**When** I open Reports, a list of entries, Choose dates or Download report

**Then** titles start below the status bar, buttons end above the navigation bar, and no room is kept twice

---

## Functional Requirements

* [x] Days are none, low, middle or high, by rank among the days with spending.
* [x] Percentages are whole numbers that add up to 100.
* [x] Money lent and saved as a transaction is named "Money lent".
* [x] Entries kept only inside a plan do not count here.
* [x] The comparison is left out when nothing was logged before the period.
