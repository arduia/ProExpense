# User Story

> **ID:** US-MORE-5 · **Service:** `app` (More) · **Screen:** 13 More → Data security
> **Requirement:** REQ-MORE-2 · **Priority:** 🔴 Must · **Status:** 🚧 In progress · **Persona:** any user

## Title

> See where my data lives and switch every cloud feature online or offline

---

## User Story

**As** any user
**I want to** see at a glance how my data is stored and turn all cloud features off with one switch
**So that** I can trust that nothing leaves my phone unless I allow it

---

## Description

### Background

The notebook is local first. Google Drive sync is opt-in, and a store build may add a third-party
cloud later. The user needs one place that says where data lives (the mode) and one master
Online / Offline switch above every cloud feature. Offline pauses clouds; it never disconnects an
account or deletes data.

### Scope

**In Scope**

* A status banner at the top of the More hub (mode label, one-line description, Online / Offline pill) and a "Data security" row in More → Settings whose value is the mode label; either opens the screen (REQ-MORE-2).
* A Data security screen: the master Online mode switch first, then the status card (mode + Online / Offline), then one line on where Google Drive stands.
* The switch stops Google Drive sync (manual and automatic) while Offline.

**Out of Scope**

* Choosing a mode directly: the mode follows what is connected.
* Connecting a third-party cloud: no provider exists in the public app yet; the label is ready for it.
* Push notifications (FCM) are not paused by the switch yet — see Notes.

---

## Acceptance Criteria

### Scenario 1 — Mode label on the row

**Given**

* I open More.

**When**

* The Drive account has been read.

**Then**

* The Data security row shows **Local** when no cloud is connected, **Drive Cloud** when records are kept in Google Drive (a profile copy alone is still **Local**, REQ-SYNC-2 R13), **Hybrid** when two clouds are connected and **Third-party Cloud** when only a third-party cloud is connected.
* Until the account has been read the row shows no mode (never "Local" first).

### Scenario 2 — Online by default

**Given**

* I have never touched the switch.

**When**

* I open Data security.

**Then**

* The switch is on, the status says **Online**, and nothing is connected or sent until I connect a cloud myself.

### Scenario 3 — Offline stops every cloud

**Given**

* Google Drive is connected.

**When**

* I turn the switch off.

**Then**

* The status says **Offline** at once, the mode reads **Local**, the row reads "Offline · Local", Google Drive shows "Paused while offline" and stays connected, and neither "Sync now" nor automatic sync starts a sync or records a failure.

### Scenario 4 — The choice persists

**Given**

* I turned the switch off.

**When**

* I restart the app.

**Then**

* It is still Offline.

### Scenario 5 — Back online

**Given**

* The switch is off and Drive is connected with automatic sync on.

**When**

* I turn the switch on.

**Then**

* The status says **Online**, the mode returns to Drive Cloud, "Sync now" works and one automatic sync is queued.

---

## Functional Requirements

* [ ] The mode is derived (offline wins; drive and third party → Hybrid), never stored.
* [ ] The master switch is stored on the device and readable by the background sync worker.
* [ ] Sync (manual and automatic) is skipped, not failed, while Offline.
* [ ] Status uses an icon and a word, never colour alone, and is announced to screen readers.
* [ ] Back returns to the More hub.

---

## Non-Functional Requirements

* [ ] **Privacy** — Offline makes no network call from sync.
* [ ] **Accessibility** — the whole switch row is the touch target (role Switch).

---

## Business Rules

* Online allows cloud features; it never connects one. Connecting still needs the explicit consent flow.
* Offline pauses; it never disconnects an account or deletes data.

---

## UI / UX Notes

* **Design / Mockup:** [`13-more.md`](../../../design-system-spec/screens/13-more.md) → Data security.

---

## Dependencies

* **Story/Task:** [US-MORE-1](US-MORE-1.md), [US-SYNC-1](../sync/US-SYNC-1.md), [US-SYNC-3](../sync/US-SYNC-3.md).

---

## Definition of Done

* [ ] Acceptance criteria met
* [ ] Code reviewed
* [ ] Unit tests completed
* [ ] Screenshot (Roborazzi) tests pass
* [ ] Documentation updated
* [ ] Product Owner accepted

---

## Notes

Push notifications through Firebase Messaging also use the network; whether the master switch should
also stop them is an open product decision.
