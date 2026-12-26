# User Story

> **ID:** US-PPL-4 · **Service:** `feature:loan` · **Screen:** 18 People
> **Priority:** 🟡 Should · **Status:** ✅ Implemented · **Persona:** 👫 Aiko (Cost Sharer)

## Title

> Send a friend the summary, only when I choose

---

## User Story

**As** Aiko 👫
**I want to** preview, edit and share a person's balance text
**So that** I can remind a friend without the app ever sending anything itself

---

## Description

### Background

R19: Share shows the exact text, editable, then hands it to the phone's share sheet.

---

## Acceptance Criteria

### Scenario 1 — Share

**Given**

* A person has an open balance

**When**

* I tap Share

**Then**

* The summary text shows, editable, and **Share** opens the system share sheet.

### Scenario 2 — Cancel

**Given**

* The share preview is open (edited or not)

**When**

* I cancel

**Then**

* Nothing is sent (C23).

> **Changed (REQ-PRD-3 R20, REQ-HOME-4 A4):** a person's summary is not opened from any screen now. Its code stays, so these scenarios hold again when it returns. A late loan is a badge on Friends: [US-HOME-11](../app-shell/US-HOME-11.md) Scenario 6.

---

---

## Functional Requirements

* [x] `PersonSummary.of` builds the text; the share intent starts only from the Share button.
* [x] No automatic sharing anywhere.

---

## Business Rules

* Nothing leaves the device unless the user picks a target in the system share sheet.

---

## UI / UX Notes

* **Design / Mockup:** [`18-people.md`](../../../design-system-spec/screens/18-people.md)
