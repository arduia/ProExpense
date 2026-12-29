# User Story

> **ID:** US-MORE-4 · **Service:** `app` (More) · **Screen:** 13 More
> **Priority:** 🔴 Must · **Status:** ✅ Implemented · **Persona:** any user

## Title

> Clear my data deliberately

---

## User Story

**As** any user
**I want to** clear all or some of my data, only after it was saved in another place
**So that** I never lose data by accident

---

## Description

### Background

Requirement: [REQ-MORE-5](../../product_requirements/app-shell/REQ-MORE-5.md). A question alone does not protect against a
mistake; a copy does. Nothing is removed before the data was saved in Google Drive, in a file, or both, and checked there.

### Scope

**In Scope**

* Start over, or a choice of kinds, with Google Drive or without it; saving first; deleting the copy in Drive.
* The same clearing at the end of PIN recovery ([US-AUTH-8](../auth/US-AUTH-8.md)).

**Out of Scope**

* Clearing by date, a trash, automatic backups.

---

## Acceptance Criteria

### Scenario 1 — Selective wipe

**Given** I open Clear data, **When** I tick some kinds, **Then** only these are removed at the end, and the rest is untouched (R1, R2; C1).

### Scenario 2 — Saved first

**Given** my data was not saved, **When** I want to go on, **Then** I cannot, until Google Drive or a file holds everything and was checked (R4–R6; C3–C5).

### Scenario 3 — Changed after saving

**Given** my data was saved, **When** an entry or a setting changes, **Then** I save once more before anything is removed (R7; C6).

### Scenario 4 — Start over

**Given** my data was saved, **When** I start over, **Then** nothing personal is left on the phone and the app opens as on first launch, also when it was closed in the middle (R11, R12; C2, C11, C34, C35).

### Scenario 5 — Something goes wrong

**Given** I confirmed, **When** the clearing fails, **Then** all entries are still there and I am told so (R11, R13; C10).

### Scenario 6 — Delete the Drive copy

**Given** I saved a file, **When** I delete the copy in Drive, **Then** the entries stay on every phone, and the other phones stop syncing and say why (R15, R16; C13–C15).

### Scenario 7 — Bring it back

**Given** a file from before, **When** I import it, **Then** every kind of entry comes back, and settings and profile if I want them (R17, R18; C16–C19).

### Scenario 8 — Clear Google Drive too

**Given** I am signed in, **When** I turn on "Clear Google Drive too" and start over, **Then** a backup in Drive or in a file comes first, Drive is cleared before this phone, and my backups in Drive stay (R22, R23, R25–R28; C22, C25–C27, C30, C31).

### Scenario 9 — Clear some kinds everywhere

**Given** the switch is on, **When** I clear some kinds, **Then** they go from this phone, from Drive and from my other phones at their next sync, and everything else keeps syncing (R24; C23, C29).

### Scenario 10 — Drive cannot be cleared

**Given** the switch is on, **When** Drive cannot be reached, **Then** Start over removes nothing from this phone and I can try again; without a way to clear Drive the switch stays off and says why (R22, R28; C28).

---

## Functional Requirements

* [x] Each kind is chosen on its own, with its amount; nothing is ticked at the start.
* [x] A checked save, the app PIN when one is set, and a last step come before anything is removed.
* [x] The choice is removed completely or not at all.
* [x] The result says what was removed and where the backup is.
* [x] Drive is cleared only with the switch on, which is off at the start.
* [x] With the switch on, only a backup file counts as saved; a finished sync does not.

---

## Non-Functional Requirements

* [x] **Data integrity** — clearing one kind never touches the data of another.
* [x] **Offline** — with a file, everything works without a connection.

---

## Business Rules

* Nothing is removed before it was saved. Clearing the phone changes the copy in Drive only when the switch is on, and deleting that copy never changes a phone. Backups in Drive are only deleted one by one, after a question.

---

## UI / UX Notes

* **Design / Mockup:** [`37-clear-data.md`](../../../design-system-spec/screens/37-clear-data.md).

---

## Dependencies

* **Story/Task:** [US-MORE-1](US-MORE-1.md), [US-AUTH-8](../auth/US-AUTH-8.md) (ends in the same clearing).

---

## Definition of Done

* [ ] Acceptance criteria met
* [ ] Code reviewed
* [ ] Unit tests completed
* [ ] Screenshot (Roborazzi) test for every state passes
* [ ] Documentation updated
* [ ] Product Owner accepted

---

## Notes

None.
