# User Story

> **ID:** US-SYNC-1 · **Service:** `feature:sync` · **Screen:** 13 More → Google Drive
> **Priority:** 🔴 Must · **Status:** 🚧 In Progress (REQ-SYNC-2: one connection) · **Persona:** ✈️ Carlos (Traveler)

## Title

> Connect my Google Drive account

---

## User Story

**As** Carlos ✈️
**I want to** connect my Google Drive account from Settings
**So that** my records can sync across my devices without me managing files manually

---

## Description

**Since [REQ-SYNC-3](../../product_requirements/sync/REQ-SYNC-3.md) (replaces older wording on this page where it differs):** The records in the copy are encrypted before they leave the phone; without a Drive PIN Google could still open them, and the sign-in screen says so (R9, R10). An optional 6-digit Drive PIN protects the login of a new phone (R23–R29).

### Background

Cloud sync is opt-in and off by default (project philosophy belief #4) — nothing about the app's
core offline experience changes unless the user deliberately connects. The OAuth consent requested
is scoped to `drive.appdata` only: a private, per-app folder that never appears in the user's normal
Drive UI and that no other app can read. This is a Drive-access grant, not an app-level account or
identity system — the app still has no server-side auth of its own.

### Scope

**In Scope**

* One Google account for the whole app: signing in at first launch, in Your profile or on the Google Drive screen is the same sign-in (REQ-SYNC-2).
* An own choice for the profile and for the records, made before signing in and changeable any time.
* The Drive permission (`drive.appdata` only), asked for when something is turned on, renewed silently at each sync, and asked for again only after a tap.
* What the More row, Your profile and Data security say about it.

**Out of Scope**

* What is pushed or pulled: [US-SYNC-2](US-SYNC-2.md), [US-SYNC-3](US-SYNC-3.md), [US-SYNC-4](US-SYNC-4.md).
* Removing the account: [US-SYNC-6](US-SYNC-6.md).

---

## Acceptance Criteria

### Scenario 1 — Signing in on the Google Drive screen

**Given** I am signed out and both choices are on, **When** I tap "Continue with Google" and allow Drive, **Then** I am signed in once, the profile copy and the first record sync both start, and the More row shows how it goes.

### Scenario 2 — Closing Google or saying no

**Given** I tapped "Continue with Google", **When** I close Google's window, **Then** I stay signed out and a calm note says that sign-in was not finished. **When** I sign in but decline Drive access, **Then** I am signed in with both choices off and a note says that everything stays on this phone.

### Scenario 3 — I know what is sent before I continue

**Given** I am signed out, **When** the screen opens, **Then** it says that Drive is optional, what each choice contains, that only Pro Expense uses the folder and that Google could still open it. Nothing is sent before I continue, and with nothing chosen the button waits.

### Scenario 4 — Signing in does not work

**Given** I tapped "Continue with Google", **When** Google cannot be reached, no Google account is on the phone, Google Play services cannot do it, or Google refuses, **Then** a message names that reason and what to do, and I stay signed out.

### Scenario 5 — Already signed in for the profile

**Given** I signed in at first launch or in Your profile with records turned off, **When** I open Google Drive, **Then** the same account is shown with records off. **When** I turn records on, **Then** no sign-in window opens and the first sync starts. If I decline Drive access, records stay off and the profile copy is unchanged.

### Scenario 6 — Permission lasts, and is asked for only after a tap

**Given** records are on, **When** a sync runs hours after signing in or Drive rejects a permission once, **Then** it is renewed without a window. **When** Google will not renew it, **Then** "Drive access is needed" with "Allow access" is shown, and no automatic sync opens a window.

### Scenario 7 — No Google on this phone

**Given** Google services or the client ID are missing, **When** I open More, Your profile or Data security, **Then** Google Drive is not mentioned.

### Scenario 8 — After updating the app

**Given** an earlier version was connected for record sync, **When** the profile uses the same address, **Then** both choices are kept without a sign-in. **When** the addresses differ or only record sync was connected, **Then** records are off, nothing is changed, and one sign-in restores them. My settings for automatic sync and Wi-Fi stay as they were.

### Scenario 9 — A new phone brings everything back

**Given** my profile and records are in Drive, **When** I sign in at first launch and leave both switches on, **Then** my profile is filled in and my records come back by themselves while I can already start. **When** the records cannot be fetched, **Then** the card says so and offers Try again, and my profile stays.

### Scenario 10 — Syncing by itself from the start

**Given** I never synced records before, **When** I turn them on, **Then** automatic sync is on and Wi-Fi only is off, and I can change both.

---

## Functional Requirements

* [ ] Only the `https://www.googleapis.com/auth/drive.appdata` scope is requested.
* [ ] No Drive token is written to storage; one stored by an earlier version is deleted.
* [ ] Closing or failing the sign-in leaves nothing behind.
* [ ] The state is shown only after it was read: "signed out" or "off" never flashes first.
* [ ] Turning one choice on or off never changes the other.

---

## Non-Functional Requirements

* [ ] **Privacy** — no app-level encryption on the remote per-month DB files in v1; this is
  disclosed to the user in the Connect screen copy, not silently omitted. Revisit only if a
  user-managed recovery-key flow is explicitly requested (rejected for v1: no server exists to
  broker a shared key across the user's devices).
* [ ] **Security** — the account is Keystore-encrypted at rest on-device; Drive tokens live in memory only.

---

## Business Rules

* Sync is off until the user signs in with Google; the switches show what will be kept before that.
* Google Sign-In here grants Drive file access only — it is not used as an app login/identity
  mechanism (PIN remains the only local auth).

---

## UI / UX Notes

* **Design / Mockup:** [`13-more.md`](../../../design-system-spec/screens/13-more.md) → Google Drive (REQ-SYNC-2).

---

## Dependencies

* **Story/Task:** [US-SYNC-2](US-SYNC-2.md), [US-SYNC-6](US-SYNC-6.md).

---

## Definition of Done

* [ ] Acceptance criteria met
* [ ] Code reviewed
* [ ] Unit tests completed
* [ ] Documentation updated
* [ ] Product Owner accepted

---

## Notes

* Requirement: `docs/product_requirements/sync/REQ-SYNC-2.md`; design: `docs/technical_designs/sync/TD-SYNC-3.md`.
