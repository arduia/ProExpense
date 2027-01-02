# User Story

> **ID:** US-PPL-7 · **Service:** `feature:loan`, `core:data`, `core:storage`, `app` · **Screen:** 46 Friend
> **Priority:** 🟡 Should · **Status:** ✅ Implemented · **Persona:** 👴 Mr. Chen (Retiree)
> **Requirement:** [REQ-PRD-5](../../product_requirements/product/REQ-PRD-5.md)

## Title

> End a connection, and come back

---

## User Story

**As** 👴 Mr. Chen (Retiree)
**I want to** end a connection when I really mean it
**So that** I never lose a friend or a record by a wrong tap

---

## Background

Ending is possible and calm, but out of the way; coming back is one tap.

---

## Acceptance Criteria

### Scenario 1 — Out of the way

**Given** I am connected with Ken, **When** I look at his page, the list and the connection details, **Then** there is no way to end it; only Edit info → Connection has it (C45)

Tests: `ConnectInTheWholeAppTest.endingAConnection_isFoundOnlyInEditInfo_andCanBeTakenBack`

### Scenario 2 — End

**Given** I am on the Connection page, **When** I tap End connection and confirm, **Then** the first button was Stay connected; Ken and all records stay (C34)

Tests: `ConnectInTheWholeAppTest.endingAConnection_isFoundOnlyInEditInfo_andCanBeTakenBack`, `FriendConnectionScreenshotTest.end`

### Scenario 3 — Connect again

**Given** the connection ended, **When** I tap Connect again, **Then** we are connected, without a scan (C47)

Tests: `SqlDelightConnectRepositoryTest.anEndedConnectionComesBackWithoutAScan`

### Scenario 4 — Delete info

**Given** Ken is connected and has no record, **When** I open Edit info, **Then** Delete info is missing and the reason is shown; storage refuses it too (C46)

Tests: `FriendAccountStorageTest.aConnectedFriendIsNotDeletedUntilTheConnectionEnded`, `FriendConnectionScreenshotTest.edit_info`

---

## Functional Requirements

* [x] R29 ending takes four taps
* [x] R36 no Delete info while connected
* [x] R37 Connect again
