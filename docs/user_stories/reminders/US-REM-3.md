# User Story

> **ID:** US-REM-3 · **Service:** `feature:notifications` · **Screen:** 13 More · 03 Home
> **Priority:** 🟡 Should · **Status:** ✅ Implemented · **Persona:** 👫 Aiko (Cost Sharer)

## Title

> Be told when my monthly budget is close or used up

---

## User Story

**As** Aiko 👫
**I want to** one notification at 80% and one at 100% of this month's budget
**So that** I can slow down before it runs out

---

## Description

### Background

R21: with Reminders on, one notification per threshold per month.

---

## Acceptance Criteria

### Scenario 1 — Below 80%

**Given**

* Budget set, spending under 80%

**When**

* The daily check runs

**Then**

* Nothing is sent (C18).

### Scenario 2 — 80%

**Given**

* Spending reaches 80%

**When**

* The check runs

**Then**

* "You're close to this month's budget — tap to see" once for that month.

### Scenario 3 — 100%

**Given**

* Spending reaches 100%

**When**

* The check runs

**Then**

* "This month's budget is used up — tap to see" once; the close warning is not sent afterwards.

### Scenario 4 — New month

**Given**

* A new month starts

**When**

* Spending reaches a threshold

**Then**

* It is sent again for the new month.

---

## Functional Requirements

* [x] `ReminderPolicy.due` budget thresholds use integer percent math.
* [x] Markers are keyed `budget80:<yyyy-MM>` and `budget100:<yyyy-MM>`.

---

## Business Rules

* No budget or a zero budget sends nothing.
