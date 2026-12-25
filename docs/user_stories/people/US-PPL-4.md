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

### Scenario — Late loan nudge on Home (REQ-PRD-2 R3)

**Given**

* Someone owes me and the loan is 30+ days old (or past its due date)

**When**

* I open Home

**Then**

* The People card shows one banner for the oldest late loan with a **Remind** action (opens the share summary) and a "+N more" line; nothing shows when no loan is late.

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
