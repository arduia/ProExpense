# User Story

> **ID:** US-EVT-6 · **Service:** `feature:eventbudget` · **Screen:** 08 Event Detail
> **Priority:** 🟡 Should · **Status:** ✅ Implemented · **Persona:** 👫 Aiko (Cost Sharer)

## Title

> See who owes what for one event

---

## User Story

**As** Aiko 👫
**I want to** see each person's net for the splits logged to an event
**So that** I can settle a trip in one message

---

## Description

### Background

R20: Event detail shows a Balances section and Share balances.

---

## Acceptance Criteria

### Scenario 1 — Balances

**Given**

* An event has splits with three people

**When**

* I open the event

**Then**

* Each person's open net for that event's splits is listed (C26).

### Scenario 2 — No balances

**Given**

* No open event splits

**When**

* I open the event

**Then**

* The section is absent.

### Scenario 3 — Share balances

**Given**

* Balances are shown

**When**

* I tap Share balances

**Then**

* The share sheet opens with the event title and one line per person.

---

## Functional Requirements

* [x] `PersonLedger.eventBalances(eventId)` counts open items of that event only.
* [x] The app passes the lines to the event screen; `feature:eventbudget` never reads loans or splits.

---

## Business Rules

* A split is linked to an event through `SharedCost.eventId`; choosing the event inside the split form is not part of phase C (flagged).

---

## UI / UX Notes

* **Design / Mockup:** [`08-event-detail.md`](../../../design-system-spec/screens/08-event-detail.md)
