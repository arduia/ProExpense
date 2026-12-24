# User Story

> **ID:** US-REP-9 · **Service:** `feature:reports` · **Screen:** [12 Reports](../../../design-system-spec/screens/12-reports.md) · 31 (Month ready)
> **Priority:** 🟡 Should · **Status:** ✅ Implemented · **Persona:** any user
> **Requirement:** [REQ-REP-2](../../product_requirements/reports/REQ-REP-2.md) R14

## Title

> Be told when a month is ready

---

## User Story

**As** any user
**I want to** get one quiet message when a month has ended
**So that** I remember to look at it

---

## Acceptance Criteria

### Scenario 1 — A month with entries (C16)

**Given** the switch is on and May has entries

**When** the first daily check of June runs

**Then** one notification names May, without amounts, and never repeats

### Scenario 2 — An empty month (C17)

**Given** May is empty

**When** the check runs

**Then** nothing is sent, not even when an entry is added to May later

### Scenario 3 — Opening it

**Given** a PIN is set

**When** I tap the notification

**Then** the lock comes first, then Reports on May; Back leads to Home

### Scenario 4 — Permission refused

**Given** Android does not let the app notify

**When** I turn the switch on and refuse

**Then** it goes back off and a message says where to allow it

---

## Functional Requirements

* [x] Off at first; separate from Reminders and from push messages, each works without the other.
* [x] A month that was already over when the switch is turned on is not announced.
