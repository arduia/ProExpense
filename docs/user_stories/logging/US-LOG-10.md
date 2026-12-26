# User Story

> **Removed (2026-12):** voice entry, receipt scan, the On-device AI model and the home-screen widget were taken out of
> the app to cut its size. Nothing below is in the app; it is kept as the record of what was built.

## Title

> Scan a receipt into a draft

---

## User Story

**As a** user with a paper receipt
**I want to** take a photo and get the total and date filled in
**So that** I only check and save, and the photo is not kept unless I ask

---

## Description

### Background

REQ-PRD-1 (R2, R8; cases C5, C6) adds **Scan receipt** to Home and **Scan** to the widget. The photo is
taken with the phone's camera app, read on the phone by the On-device AI model (US-LOG-11) and
discarded after reading unless **Keep photo** is on. Spec 20 holds the states.

### Scope

**In Scope**

* Receipt draft (total, date, shop name as note, category guess), unreadable total, Keep photo

**Out of Scope**

* Line items, tax split, several receipts at once

---

## Acceptance Criteria

### Scenario 1 — Readable receipt (C5)

**Given** a receipt with "TOTAL 42.80" and a date
**When** I scan it
**Then** a draft shows $42.80 and that date; **Save** creates one expense; with **Keep photo** off the photo is deleted

### Scenario 2 — Unreadable total (C6)

**Given** the total cannot be read
**When** reading ends
**Then** "Couldn't read the total" shows the date found; **Type the amount** opens Add expense with the date filled, and the photo is not kept

### Scenario 3 — Keep photo

**Given** Android 10 or later
**When** I turn **Keep photo** on and save
**Then** the photo is saved to the phone's Pictures/Pro Expense; below Android 10 the switch is not shown

### Scenario 4 — Camera cancelled

**Given** the camera is open
**When** I go back without a photo
**Then** Home shows again and nothing is saved

---

## Functional Requirements

- [ ] Total: the amount on a TOTAL / AMOUNT DUE / GRAND TOTAL line, else none
- [ ] Date: day-month-year, year-month-day and "Dec 11 2026" forms; else today
