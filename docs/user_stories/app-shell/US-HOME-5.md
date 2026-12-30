# User Story

> **Updated by REQ-HOME-4 (2026-12):** safe to spend sets aside the bills still to be paid, a bar replaces the ring, and the pace line with "Why?" is gone.

> **Updated by REQ-HOME-5:** scenario 10 also shows the daily average, the comparison and the categories (US-HOME-13).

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

### Scenario 1 — Bills set aside (C1)

**Given** a budget of $1,400.00, $598.01 spent, $659.99 of bills to pay and 6 days after today
**When** Home shows my month
**Then** it shows $23 a day with Spent $598.01, Bills to pay $659.99 and Left for you $142.00

### Scenario 2 — Logging a bill changes nothing I can spend (C2)

**Given** scenario 1
**When** the $650.00 rent is logged
**Then** it is still $23 a day; the amount moves from Bills to pay to Spent, and never shows in both or in neither

### Scenario 3 — Skipping a bill frees it (C3)

**Given** scenario 1
**When** the rent is skipped
**Then** $792.00 is left, $132 a day

### Scenario 4 — Bills are more than what is left (C4)

**Given** $980.00 spent and $659.99 of bills
**When** Home shows my month
**Then** $0 a day and "Bills to pay are $239.99 more than what is left"

### Scenario 5 — Over budget (C5)

**Given** $1,442.50 spent of $1,400.00
**When** Home shows my month
**Then** "Over budget" and $42.50, with no safe to spend

### Scenario 6 — Last day of the month (C6)

**Given** no days after today and $142.00 left
**When** Home shows my month
**Then** $142.00 today

### Scenario 7 — Month end and overdue bills (C7, C8)

**Given** a bill due on the 31st in a 30-day month, or one overdue since last month and due again
**When** bills to pay are added up
**Then** the first counts on the 30th; the second counts twice until logged or skipped

### Scenario 8 — Another currency (C9)

**Given** a bill of €2.99 and a home currency of USD
**When** Home shows my month
**Then** the bill is listed but not counted, and the card says so

### Scenario 9 — A usual day (C10)

**Given** no budget and at least 7 days with spending in the last 28
**When** Home shows my month
**Then** it shows today's spending beside "about X", the middle value of those days; with 6 such days it does not

### Scenario 10 — This week's chart

**Given** today is Wednesday and the week starts on Monday
**When** Home shows the week
**Then** Monday to Sunday show, today is selected, later days are empty and cannot be selected, and bars are scaled to the week's largest day

### Scenario 11 — Set a budget

**Given** no monthly budget is set
**When** I tap **Set a budget**
**Then** the keypad opens at once; saving shows the saved budget, and Back returns to Home with safe to spend

### Scenario 12 — No invitation on the first day (C17)

**Given** nothing has been logged yet
**When** Home opens
**Then** it shows $0 without the invitation, so "Log your first expense" is the only primary action on the page (the one-time popup of [US-HOME-3](US-HOME-3.md) closes before it is reached)

---

## Functional Requirements

* [x] Safe to spend = max(0, budget − spent − bills to pay) ÷ days after today, rounded down to whole units; on the last day the whole amount left.
* [x] Bills to pay = every unpaid due date of active repeating bills in the home currency up to the last day of the month, overdue included.
* [x] Hiding the Bills section does not change safe to spend (C21).

## Priority

🟡 Should
