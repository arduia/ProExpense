# User Story

## Title

> See how much I can safely spend today

---

## User Story

**As a** user with a monthly budget
**I want to** see a safe amount to spend per day and how each day compares with it
**So that** I can stay inside my budget without doing the arithmetic myself

---

## Description

### Background

The v2 Home (design review round 2, `docs/product_requirements/app-shell/REQ-HOME-2.md`) replaces the
month total card with a budget ring, a per-day safe amount, a week chart and a pace line for the
selected day. These rules make the numbers predictable and testable.

### Scope

**In Scope**

* Percent used, amount left, safe-to-spend per day, over-budget state
* Pace line for a selected day (over / on pace) and the "why" biggest-entry share

**Out of Scope**

* Setting the budget itself (US-MORE-2)
* Notifications about pace

---

## Acceptance Criteria

### Scenario 1 — Safe to spend per day

**Given** a monthly budget of $130.00, $80.90 spent this month and 6 days remaining after today
**When** Home shows the budget card
**Then** it shows 62% used, $49.10 left and a safe pace of $8 per day (amount left ÷ days remaining, rounded down to whole currency units)

### Scenario 2 — Last day of the month

**Given** 0 days remaining after today and $12.40 left
**When** the safe pace is computed
**Then** the safe pace is the whole amount left ($12.40)

### Scenario 3 — Budget exactly spent

**Given** spent equals the budget
**When** Home shows the budget card
**Then** the ring is 100%, the card is not in the over-budget state and the safe pace is $0

### Scenario 4 — Over budget

**Given** a budget of $75.00 and $80.90 spent
**When** Home shows the budget card
**Then** it is in the over-budget state with $5.90 over, the ring is full and no safe pace is shown

### Scenario 5 — Day over pace

**Given** a safe pace of $8 and a selected day totalling $62.90
**When** the pace line is shown
**Then** it reads $54.90 over the safe pace

### Scenario 6 — Day on pace

**Given** a safe pace of $8 and a selected day totalling $8.00 or less
**When** the pace line is shown
**Then** it reads right on the safe pace

### Scenario 7 — No budget

**Given** no monthly budget is set
**When** Home is shown
**Then** there is no ring, safe pace or pace line

### Scenario 8 — Why over

**Given** a day over pace whose biggest entry is $42.00 of a $62.90 day
**When** the user asks why
**Then** the biggest entry is named with its share of the day, 67% (rounded to a whole percent)

### Scenario 9 — This week's chart

**Given** today is Wednesday and the week starts on Monday
**When** Home shows the week chart
**Then** Monday to Sunday are shown, today is selected, Thursday to Sunday are shown empty and cannot be selected, and each bar is scaled to the week's largest day

### Scenario 10 — Selected day's entries

**Given** a selected day with expenses and an income entry
**When** Home lists that day
**Then** the entries are shown most recent first, and the day total counts expenses only

### Scenario 11 — No budget invitation

**Given** no monthly budget is set
**When** the user taps Set budget on Home
**Then** the Monthly budget screen opens, and saving a budget returns to Home showing the ring

### Scenario 12 — No invitation on first run

**Given** no monthly budget is set and nothing has been logged yet
**When** Home opens
**Then** it shows the month total ($0) without the Set budget invitation, so "Log your first expense" is the only primary action

---

## Functional Requirements

* [ ] FR1 Percent used = spent ÷ budget, rounded to a whole percent; the ring fill is capped at 100%.
* [ ] FR2 Safe pace = max(0, budget − spent) ÷ days remaining after today, rounded down to whole units; with 0 days remaining it is the whole amount left.
* [ ] FR3 Over budget only when spent > budget.
* [ ] FR4 A day is over pace when its total > safe pace; otherwise on pace.

## Priority

🟡 Should
