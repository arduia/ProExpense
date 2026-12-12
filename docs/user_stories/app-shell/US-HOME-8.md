# User Story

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

**Given** a monthly budget with 79% used, or no budget set
**When** Home shows
**Then** no banner shows

### Scenario 2 — Warning, then used up (C18)

**Given** a monthly budget at 85%, later 101%
**When** Home shows
**Then** a warning banner shows, then a "used up" banner in the danger tone

### Scenario 3 — No flash while loading

**Given** Home is still loading the budget
**When** the screen first draws
**Then** no banner shows until the budget has loaded

### Scenario 4 — View

**Given** a banner
**When** I tap **View**
**Then** the monthly budget screen opens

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
