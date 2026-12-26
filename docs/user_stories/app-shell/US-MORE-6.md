# User Story

> **ID:** US-MORE-6 · **Service:** `app` (More, Home, reminders), `feature:history`, `feature:reports` · **Screen:** 13 More
> **Priority:** 🟡 Should · **Status:** ✅ Implemented · **Persona:** 🏠 Siti (Homemaker)
> **Requirement:** [REQ-MORE-4](../../product_requirements/app-shell/REQ-MORE-4.md)

## Title

> Start my week and my month on my own days

---

## User Story

**As** Siti 🏠
**I want to** choose the day my week and my month start on
**So that** my budget runs from payday to payday and every screen counts the same way

---

## Acceptance Criteria

### Scenario 1 — The defaults change nothing (C1, C2, C16)

**Given** I never chose a day, or the choice cannot be read

**When** I open Home, the Journal and Reports

**Then** the week starts on the day of the phone's region and the month on the 1st, named as before

### Scenario 2 — My week (C3, C4)

**Given** today is Thu May 21, 2026

**When** I choose Sunday

**Then** Home, the Journal and Reports all show May 17 – 23 with one total

### Scenario 3 — My month (C5–C7, C9)

**Given** I am paid on the 15th and today is May 21

**When** I choose day 15 and save

**Then** the budget, the Journal's month and Reports count May 15 – Jun 14, 24 days to go; on the 15th itself nothing is spent yet

### Scenario 4 — Short months (C8)

**Given** I choose day 31

**When** February comes

**Then** the month starts on its last day, no day is missing or counted twice, and the sheet says so before I save

### Scenario 5 — Look before saving (C11)

**Given** I picked another day

**When** I close the sheet without Save

**Then** nothing changes

### Scenario 6 — It could not be saved (C17)

**Given** I picked a day

**When** saving fails

**Then** the sheet stays with my pick, says so, and the old day still applies

### Scenario 7 — Change while I look at something (C15)

**Given** a past week or a report is open

**When** I change either setting

**Then** the old page stays whole until the new one is ready; no empty message and no old total under new dates

### Scenario 8 — Reports by my month (C12, C13)

**Given** my month starts on day 15

**When** I swipe back from This month, or tap May in the year

**Then** I see Apr 15 – May 14; the year's May is the calendar month, equal to its tile

### Scenario 9 — Month ready (C14)

**Given** the reminder is on

**When** the 15th comes

**Then** one notification names Apr 15 – May 14 without amounts and opens those dates

---

## Functional Requirements

* [x] Week starts on offers Phone's region, Monday, Sunday and Saturday; Month starts on offers days 1 to 31.
* [x] Both are kept on this phone only, are not part of a backup or sync, and return to the defaults with Clear all data.
* [x] No entry, bill, loan or plan is changed by either setting.
* [x] A clock change moves no entry to another day, week or month.
* [x] Home, the Journal and Reports give the same total for the same week and month.

---

## UI / UX Notes

* **Design / Mockup:** [`13-more.md`](../../../design-system-spec/screens/13-more.md) → Start of the week and month.
