# User Story

## Title

> Make an expense repeat

---

## User Story

**As a** user with a rent, subscription or yearly renewal
**I want to** set an expense to repeat monthly or yearly from its detail
**So that** Home reminds me when it is due again

---

## Description

### Background

REQ-PRD-1 R4 (spec 06 ❽ ❾). Journal detail gains a **Repeats** row for expenses; choosing an
option saves at once. Due items appear on Home (US-HOME-7).

### Scope

**In Scope**

* Repeats: Off, Monthly, Yearly, with the next due date shown
* Stop repeating; deleting the entry stops its repeat
* Repeat rules in the grouped export (R23, phase A part)

**Out of Scope**

* Importing and Drive-syncing repeat rules (phase C, decision D10)
* Repeats on income

---

## Acceptance Criteria

### Scenario 1 — Set monthly

**Given** an expense's detail
**When** I open **Repeats** and choose **Monthly**
**Then** it saves at once and the row shows the next due date

### Scenario 2 — Stop

**Given** a repeating expense
**When** I choose **Off** or **Stop repeating**
**Then** the repeat stops and no further items are due

### Scenario 3 — Income has no Repeats

**Given** an income entry's detail
**When** it shows
**Then** there is no Repeats row

### Scenario 4 — Deleting stops the repeat

**Given** a repeating expense
**When** I delete it (from Journal or Home) and confirm
**Then** the confirmation says the repeat stops too, and after deleting no item for it is due

### Scenario 5 — Export carries repeat rules (R23)

**Given** repeat rules exist
**When** I export my data
**Then** the export includes `repeat_rules.csv`

---

## Functional Requirements

* [ ] Repeat rules are stored in `core:storage` and owned by the record they started from.
* [ ] A monthly rule on the 29th–31st falls back to the last day of shorter months.

---

## Dependencies

* Story/Task: REQ-PRD-1, TD-PRD-1 phase A; US-HIS-5, US-HIS-7, US-IE-1

---

## Definition of Done

* [ ] Acceptance criteria met
* [ ] Unit and Compose tests completed
* [ ] Screenshot baselines recorded
