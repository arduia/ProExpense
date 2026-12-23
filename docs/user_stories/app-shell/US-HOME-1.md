# User Story

> **Updated by REQ-HOME-4 (2026-12):** one main card with labels replaces the separate headers and the plan card.

> **ID:** US-HOME-1 · **Service:** `app` (Home) · **Screen:** 03 Home
> **Priority:** 🔴 Must · **Status:** ✅ Implemented · **Persona:** any persona

## Title

> See a home that fits how I use the app

---

## User Story

**As** any persona
**I want to** see a Home header that reflects how I actually use the app
**So that** the single most relevant number is front and center the moment I open it

---

## Description

### Background

Different personas care about different numbers: a casual logger wants "how much did I spend,"
a budget planner wants "how much do I have left," and an event organizer wants "how's this trip
going." A one-size header would bury the number that matters most to each of them.

### Scope

**In Scope**

* Persona-driven Home header variants (Casual / Budget Planner / Event Organizer).
* Active Event card, shown only while an event is running.

**Out of Scope**

* Recent activity list — covered by [US-HOME-2](US-HOME-2.md).
* Setting the monthly budget that drives the Budget-Planner header — covered by [US-MORE-2](US-MORE-2.md).

---

## Acceptance Criteria

### Scenario 1 — My month (C1, C17)

**Given** no plan is running
**When** Home opens
**Then** the main card shows my month: safe to spend with a budget, today's spending without one

### Scenario 2 — A running plan opens first (C11, C15)

**Given** a trip, event or group cost is active and today is within its dates, or it has no dates and an expense in the last 7 days
**When** Home opens
**Then** the card opens on it with or without a limit; the day after it ends the card shows my month again

### Scenario 3 — Labels (C14)

**Given** three plans are running
**When** Home opens
**Then** labels show the two ending soonest and **My month**; tapping one changes only the card, until the app is closed

### Scenario 4 — Each plan answers its own question (C12, C13)

**Given** a running trip, event or group cost
**When** its card shows
**Then** a trip shows today, the total and the average or what I can spend a day; an event what is left or spent; a group cost what is left of the group's budget; no friend's name is shown

### Scenario 5 — Add to the plan (C11)

**Given** a plan card
**When** I tap its button
**Then** Add opens with that plan chosen, in the currency of its latest expense for a trip, else the plan's currency

### Scenario 6 — I choose what opens (C32)

**Given** Main card opens on is set to My month while a trip runs
**When** the app is reopened
**Then** the card opens on my month and the trip's label is still there; **Current plan** with none running opens my month

### Scenario 7 — Loading and errors (C29, C30)

**Given** the data is still being read, or reading it fails
**When** Home shows
**Then** a placeholder or the previous content shows, never a false $0; on failure the card says "Couldn't read your month" with **Try again**, and the other sections keep working

---

## Functional Requirements

* [x] At most two plan labels, soonest end first, plans without dates last.
* [x] Every figure on the card is computed from one set of loaded data, so the card never shows half of a change.

---

## Non-Functional Requirements

* [ ] **Usability** — the header variant change is deterministic and doesn't flicker between
  variants on the same session.

---

## Business Rules

* Header variant selection follows the persona/usage classification, not a manual user toggle.

---

## UI / UX Notes

* **Design / Mockup:** [`03-home.md`](../../../design-system-spec/screens/03-home.md).

---

## Dependencies

* **Story/Task:** [US-HOME-2](US-HOME-2.md), [US-MORE-2](US-MORE-2.md), [US-PLN-1](../plan/US-PLN-1.md) (Active Event source).

---

## Definition of Done

* [ ] Acceptance criteria met
* [ ] Code reviewed
* [ ] Unit tests completed
* [ ] Screenshot (Roborazzi) test for each header variant passes
* [ ] Documentation updated
* [ ] Product Owner accepted

---

## Notes

* **Gap fix (2026-07):** Scenario 2's Active Event card had a real `HomeUiState.activeEvent` field
  and rendering, but `ExpenseApp.kt` never populated it from real `EventRepository` data — it was
  always `null` outside of preview fixtures, so the card never appeared in production regardless of
  active events. `ExpenseApp` now picks the most-recently-started `EventStatus.ACTIVE` event, fetches
  its spend via `EventRepository.getSpent`, and reuses `ComputeEventProgressUseCase` (already used by
  `feature:plan`) to build the card. Tapping the card now also navigates to Budget and opens
  that event's detail (`EventsFlow`/`EventBudgetFeatureEntry.EventsTab` gained
  `initialSelectedEventId`), and Event Detail's "Add expense" action now pre-tags the newly logged
  expense to that event instead of opening a blank Quick Log (`onAddTaggedExpense` threaded through
  to `QuickLogFlow`'s new `initialLinkedEventId` param).
