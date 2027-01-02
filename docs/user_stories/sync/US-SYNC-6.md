# User Story

> **ID:** US-SYNC-6 · **Service:** `feature:sync` · **Screen:** 13 More → Google Drive
> **Priority:** 🔴 Must · **Status:** 🚧 In Progress (Phase 1) · **Persona:** ✈️ Carlos (Traveler)

## Title

> Turn sync off or remove my Google account

---

## User Story

**As** Carlos ✈️
**I want to** turn record sync off or remove my Google account at any time
**So that** I can turn sync off without worrying about losing data

---

## Description

**Since [REQ-SYNC-3](../../product_requirements/sync/REQ-SYNC-3.md) (replaces older wording on this page where it differs):** Clear Data turns records off first and leaves the Drive copy (R18). Reset app also removes the Google account from the phone (R19).

### Background

Data ownership is a non-negotiable product constraint (mirrors [US-IE-1](../importexport/US-IE-1.md)'s
export story): turning sync off and removing the account are **local** actions only. It must never delete the user's local
records, and must never delete or touch their remote Drive files — the user's data stays exactly
where it was on both sides; only this device's link between them is severed.

### Scope

**In Scope**

* Turning records off on their own, with the profile copy going on.
* Removing the Google account, which ends both (REQ-SYNC-2 R9).

**Out of Scope**

* Deleting local records or Drive files — never happens as part of either.
* Taking back the app's permission in the Google Account settings.

---

## Acceptance Criteria

### Scenario 1 — Removing the account

*Changed by REQ-PRD-5: the button is now **Sign out**, see [US-ACC-3](../account/US-ACC-3.md).*

**Given** I am signed in, **When** I sign out, **Then** both choices and automatic sync are off, a running sync stops, the account is forgotten everywhere in the app and the More row says "Not connected". Back and Cancel change nothing.

### Scenario 2 — Data is untouched

**Given** I removed the account or turned a choice off, **When** I check my records, my profile and my Drive app folder, **Then** everything is still there, unchanged.

### Scenario 3 — Signing in again later

**Given** I removed the account, **When** I sign in again with the same or another account, **Then** it is a fresh start ([US-SYNC-1](US-SYNC-1.md)); nothing of the earlier account is reused.

### Scenario 4 — Only the records off

**Given** both choices are on, **When** I turn records off, even while syncing, **Then** the sync stops, none starts by itself, no record is lost, and the profile copy goes on. **When** I turn them on again, **Then** automatic sync is as I had left it.

---

## Functional Requirements

* [ ] Removing asks first and names both the profile and the records.
* [ ] Removing or turning off never deletes local records or Drive files.
* [ ] Afterwards no automatic or manual record sync runs until records are turned on again.

---

## Business Rules

* Both are reversible by turning records on or signing in again; it is not a data-loss operation on either side.

---

## Dependencies

* **Story/Task:** [US-SYNC-1](US-SYNC-1.md).

---

## Definition of Done

* [ ] Acceptance criteria met
* [ ] Code reviewed
* [ ] Unit tests completed
* [ ] Documentation updated
* [ ] Product Owner accepted

---

## Notes

* Requirement: `docs/product_requirements/sync/REQ-SYNC-2.md`.
