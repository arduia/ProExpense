# User Story

> **Updated by REQ-HOME-4 (2026-12):** the banner is part of the main card.

## Title

> Be warned before my budget runs out

---

## User Story

**As a** user with a monthly budget
**I want to** see a banner on Home when I am close to or past my budget
**So that** I can slow down before the month is over

---

## Description

### Background

REQ-PRD-1 R21 (case C18). Phase A builds the Home banner; the matching notifications come with
Reminders in phase C.

### Scope

**In Scope**

* Warning banner from 80% of the monthly budget; "used up" banner from 100%
* **View** opens the budget screen

**Out of Scope**

* Notifications (phase C)

---

## Acceptance Criteria

### Scenario 1 — Below 80%

**Given** 79% of the monthly budget is spent, or no budget is set
**When** Home shows my month
**Then** no warning shows

### Scenario 2 — Warning, then over

**Given** 85% is spent, later 103%
**When** Home shows my month
**Then** the card says "85% of your budget is used", then "Over budget" with the amount over

### Scenario 3 — No flash while loading

**Given** the budget is still being read
**When** the screen first draws
**Then** no warning shows until everything has loaded

### Scenario 4 — While a plan is showing (C16)

**Given** a trip card is showing and 85% of the month's budget is spent
**When** Home shows
**Then** the **My month** label has an amber dot that TalkBack reads out

### Scenario 5 — Open the budget

**Given** my month with a budget
**When** I tap the card
**Then** the Monthly budget screen opens

---

## Functional Requirements

* [ ] The threshold maths lives in `core:domain` (`BudgetAlert`), shared with iOS.
* [ ] The banner is the shared `ProAlertBanner` component and stacks its action under the message at large text sizes.

---

## Dependencies

* Story/Task: REQ-PRD-1, TD-PRD-1 phase A; US-MORE-2, US-HOME-5

---

## Definition of Done

* [ ] Acceptance criteria met
* [ ] Unit and Compose tests completed
* [ ] Screenshot baselines recorded
