# User Story

> **ID:** US-MORE-5 · **Service:** `app` (More) · **Screen:** 13 More → Cloud sync
> **Requirement:** REQ-SYNC-3 R37–R40 (was REQ-MORE-2) · **Priority:** 🔴 Must · **Status:** ✅ Done · **Persona:** any user

## Title

> See whether my cloud copy is online and switch every cloud feature online or offline

---

## User Story

**As** any user
**I want to** see at a glance how the cloud stands and turn all cloud features off with one switch
**So that** I can trust that nothing leaves my phone unless I allow it

---

## Description

More has one row for the cloud, **Cloud sync**, with a short status and the **Online mode** switch. Its screen
shows Online or Offline and holds the same switch. Offline pauses; it never disconnects or deletes.

---

## Acceptance Criteria

### Scenario 1 — One place for the cloud

**Given** any state of the cloud, **When** I open More, **Then** there is one row, Cloud sync, directly below Monthly budget, and no Data security row or banner. Until the account has been read it shows no status.

### Scenario 2 — Online by default

**Given** I have never touched the switch, **When** I open Cloud sync, **Then** Online mode is on, and nothing is connected or sent until I continue with Google myself.

### Scenario 3 — Offline stops every cloud

**Given** Google Drive is connected, **When** I turn the switch off, in More or in Cloud sync, **Then** the row says "Paused" and the screen **Offline** at once, the account stays connected, and no sync starts or records a failure.

### Scenario 4 — The choice persists

**Given** I turned the switch off, **When** I restart or update the app, **Then** it is still off, and I can turn it on signed in or not.

### Scenario 5 — Back online

**Given** the switch is off and automatic sync is on, **When** I turn it on, **Then** the status returns and one automatic sync is queued.

### Scenario 6 — Something only I can do

**Given** the records wait for my Drive PIN or for Google's permission, **When** I open More, **Then** a quiet strip under the row says so; **Enter PIN** opens the PIN entry and comes back to More.

---

## Functional Requirements

* [x] The switch is stored on the device and readable by the background sync worker.
* [x] Sync (manual and automatic) is skipped, not failed, while Offline.
* [x] The row and the screen show the same position at any moment.
* [x] The status uses an icon and a word, never colour alone.
* [x] The switch on the row opens nothing; the rest of the row opens Cloud sync; back returns to More.

---

## Non-Functional Requirements

* [x] **Privacy** — Offline makes no network call from sync.
* [x] **Accessibility** — the switch and the row are separate targets, each at least 48dp, with their own names.

---

## Business Rules

* Online allows cloud features; it never connects one. Connecting still needs the explicit consent flow.
* Offline pauses; it never disconnects an account or deletes data.
