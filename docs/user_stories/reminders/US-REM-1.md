# User Story

> **ID:** US-REM-1 · **Service:** `feature:notifications` · **Screen:** 13 More · 03 Home
> **Priority:** 🟡 Should · **Status:** ✅ Implemented · **Persona:** 👫 Aiko (Cost Sharer)

## Title

> Turn reminders on only when I choose

---

## User Story

**As** Aiko 👫
**I want to** switch Reminders on in More, separate from push notifications
**So that** nothing nudges me until I ask, and nothing uses the network

---

## Description

### Background

REQ-PRD-1 R22: Reminders are local checks once a day. The switch is off by default and independent of the Firebase Notifications switch.

---

## Acceptance Criteria

### Scenario 1 — Off by default

**Given**

* A new install

**When**

* I open More

**Then**

* Reminders is off and nothing is scheduled.

### Scenario 2 — Turn on

**Given**

* Notifications are allowed (or Android below 13)

**When**

* I turn Reminders on

**Then**

* The daily check is scheduled.

### Scenario 3 — Permission denied

**Given**

* Android 13+ and permission not granted

**When**

* I turn Reminders on and deny

**Then**

* The switch returns to off with a short explanation (C17).

### Scenario 3b — Blocked, then open settings (REQ-PRD-2 R4)

**Given**

* I denied the notification permission (or the system blocks the dialog)

**When**

* I look at More after the attempt

**Then**

* A "Notifications are blocked" row with **Open settings** appears under Reminders; it opens the app's system notification settings and disappears on return once the permission is granted.

### Scenario 4 — Turn off

**Given**

* Reminders are on

**When**

* I turn it off

**Then**

* The check is cancelled and what was sent is forgotten.

---

## Functional Requirements

* [x] `RemindersController.setEnabled` stores the choice, clears sent markers when off, and schedules or cancels the check.
* [x] `RemindersController.pending` is empty while off or without permission.

---

## Business Rules

* Reminders use no network and no Firebase product.
