# User Story

> **ID:** US-MORE-2 · **Service:** `app` (More) · **Screen:** 13 More
> **Priority:** 🟡 Should · **Status:** ✅ Implemented · **Persona:** 🏠 Siti (Homemaker)

## Title

> Set a monthly budget

---

## User Story

**As** Siti 🏠
**I want to** set a monthly budget
**So that** Home shows me how I'm tracking against it, not just raw spend

---

## Description

### Background

Raw "total spent" is useful, but a budget-conscious user wants to know how much room is left.
Setting a monthly figure in More switches Home into its Budget-Planner header
([US-HOME-1](../app-shell/US-HOME-1.md)) and the figure must reset cleanly at the start of each
month rather than accumulating across months.

### Scope

**In Scope**

* Monthly budget entry in More.
* Monthly reset on the day the month starts on ([US-MORE-6](US-MORE-6.md)), the 1st unless changed.

**Out of Scope**

* The Budget-Planner header rendering itself — covered by [US-HOME-1](US-HOME-1.md).

---

## Acceptance Criteria

### Scenario 1 — Budget drives the header

**Given**

* I set a monthly budget.

**When**

* The month progresses.

**Then**

* It drives the Budget-Planner Home header (spent vs. budget with progress) and resets at the
  start of each new month.

### Scenario 2 — The first budget (REQ-UI-6 C16, C22)

**Given** no budget is set
**When** I open Monthly budget, or turn its switch on
**Then** the keypad is there at once; Save shows the saved amount, and Back leaves the budget off

### Scenario 3 — Change a saved budget in two steps (REQ-UI-6 C12–C15)

**Given** a budget is set
**When** I open Monthly budget
**Then** I see the amount without a keypad; **Edit budget** opens the keypad, Save stores the new amount and shows it, Back changes nothing, and Save is off at zero

### Scenario 4 — It could not be saved (REQ-UI-6 C23)

**Given** I typed a new amount
**When** saving fails
**Then** a message says so, the typed amount stays and the old budget is kept

### Scenario 5 — Not read yet (REQ-UI-6 C24)

**Given** the saved budget is not known yet
**When** the screen opens
**Then** neither a keypad nor a switch shows until it is

---

## Functional Requirements

* [x] More exposes a monthly budget entry that accepts a positive amount.
* [x] A saved budget changes only after Edit budget and Save; turning the switch off removes it at once.
* [ ] Setting a budget switches the Home header into Budget-Planner mode.
* [ ] Spend-vs-budget progress recalculates from zero at the start of each month as chosen in [US-MORE-6](US-MORE-6.md), while
  the budget figure itself persists unchanged across months.

---

## Non-Functional Requirements

* [ ] **Reliability** — the monthly reset happens automatically without requiring the user to
  re-enter or re-confirm the budget each month.

---

## Business Rules

* Monthly budget persists across months; only the spend-tracking progress resets, on the day the month starts on.

---

## UI / UX Notes

* **Design / Mockup:** [`13-more.md`](../../../design-system-spec/screens/13-more.md) → Monthly budget.

---

## Dependencies

* **Story/Task:** [US-HOME-1](US-HOME-1.md), [US-MORE-1](US-MORE-1.md).

---

## Definition of Done

* [ ] Acceptance criteria met
* [ ] Code reviewed
* [ ] Unit tests completed
* [ ] Documentation updated
* [ ] Product Owner accepted

---

## Notes

Fixed: setting a budget in More persisted correctly, but `ExpenseApp.kt` never read it back —
`HomeScreen.budgetSummary` stayed `null` in the real app (only ever populated in a hardcoded
Compose preview), so the Budget-Planner header never actually appeared regardless of what budget
was set. `ExpenseApp` now injects `BudgetRepository`, loads it alongside onboarding status, updates
immediately via a new `MoreFlow.onBudgetChanged` callback (no stale wait for app restart), and
computes `HomeBudgetSummaryState` by filtering `records` to the current month (from the chosen first
day, US-MORE-6) — which is what gives the reset on that day for free, since a new month naturally has zero matching
records; the budget figure itself is untouched by this and persists as before.
