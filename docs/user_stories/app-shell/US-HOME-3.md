# User Story

> **Updated by REQ-HOME-4 (2026-12):** the first day also shows Quick access; the scenario below still holds. The Customize Home link is hidden until there is an entry (C17).

> **ID:** US-HOME-3 · **Service:** `app` (Home) · **Screen:** 03 Home
> **Priority:** 🔴 Must · **Status:** ✅ Implemented · **Persona:** any fresh user

## Title

> Get started when empty

---

## User Story

**As** a fresh user
**I want to** see a clear first action on an empty Home
**So that** I know exactly what to do next instead of facing a blank screen

---

## Description

### Background

A brand-new install has no expenses, no budget, no events — every Home variant from
[US-HOME-1](US-HOME-1.md) would otherwise render as zeros or blanks. A dedicated empty state with
one obvious CTA turns that into a clear invitation to log the first expense.

### Scope

**In Scope**

* Empty-state illustration + message + single CTA when there are zero expenses.
* The one-time popup over the first Home after a setup without Google Drive (REQ-HOME-6).

**Out of Scope**

* The populated Home states — covered by [US-HOME-1](US-HOME-1.md), [US-HOME-2](US-HOME-2.md).

---

## Acceptance Criteria

### Scenario 1 — Empty state on Home

**Given**

* I have no expenses.

**When**

* I view Home.

**Then**

* An illustration, "No expenses yet…", and a single CTA "Log your first expense" are shown.

### Scenario 2 — Invited to a first expense (REQ-HOME-6 R1, R4, R11, C1, C9, C21–C25)

**Given**

* I finished setting up my profile without Google Drive and have no entry and no loan.

**When**

* Home has not been touched for 3 seconds.

**Then**

* A popup says "Your notebook is ready" and "Your last expense today, a clear picture by the end of the month."; **Try last expense** opens the keypad with the default category.
* While I scroll, tap or look at other screens it does not come; it waits until Home is quiet again.
* A tap that lands beside the popup just as it appears does not close it.

### Scenario 3 — Leaving the popup (R3, R5, C5–C7, C11)

**Given**

* The popup is open.

**When**

* I tap its close icon or beside it, press back, or open the keypad and close it.

**Then**

* I am on the empty Home of Scenario 1, still in the app, nothing is saved, and the popup does not come back.

### Scenario 4 — No popup (R1, R2, R9, C2–C4, C8)

**Given**

* I signed in to Google Drive during setup, or I already have entries or a loan, or I did not just finish setup.

**When**

* Home opens.

**Then**

* There is no popup, not even for a moment; it also never shows over the PIN lock, another screen or another dialog.

### Scenario 5 — My first entry is confirmed (R6–R8, C9, C12–C16)

**Given**

* I have no entry and no loan.

**When**

* I save an expense or income, from the popup or anywhere else.

**Then**

* The usual toast says "First expense saved" or "First income saved" with the amount and category and a small green mark. Later saves, and entries that come from a backup or Google Drive, do not. After everything is deleted the next save counts as the first again.

---

## Functional Requirements

* [ ] Home renders the empty state only when zero expenses exist.
* [ ] The empty state's single CTA navigates directly into the add-expense flow.
* [x] The popup shows once per finished setup; nothing about it, or about the first save, is stored.

---

## Non-Functional Requirements

* [ ] **Usability** — the empty state offers exactly one action, avoiding decision paralysis for a
  first-time user.

---

## Business Rules

* Empty state is shown purely based on expense count being zero, independent of other data
  (events, loans, etc.).

---

## UI / UX Notes

* **Design / Mockup:** [`03-home.md`](../../../design-system-spec/screens/03-home.md) → empty state.
* **Popup:** [`27-home-for-each-person.md`](../../../design-system-spec/screens/27-home-for-each-person.md) → first expense popup.
* **Success Messages:** "No expenses yet…", CTA "Log your first expense".

---

## Dependencies

* **Story/Task:** [US-HOME-1](US-HOME-1.md), [US-LOG-1](../logging/US-LOG-1.md) (the CTA's destination).

---

## Definition of Done

* [ ] Acceptance criteria met
* [ ] Code reviewed
* [ ] Unit tests completed
* [ ] Screenshot (Roborazzi) test for the empty state passes
* [ ] Documentation updated
* [ ] Product Owner accepted

---

## Notes

None.
