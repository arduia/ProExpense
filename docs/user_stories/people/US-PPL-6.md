# User Story

> **ID:** US-PPL-6 · **Service:** `feature:loan`, `core:data`, `core:storage`, `app` · **Screen:** 44 Your code · 45 Connect · 46 Friend
> **Priority:** 🟡 Should · **Status:** ✅ Implemented · **Persona:** 👫 Aiko (Cost Sharer)
> **Requirement:** [REQ-PRD-5](../../product_requirements/product/REQ-PRD-5.md)

## Title

> Connect with a friend by code or file

---

## User Story

**As** 👫 Aiko (Cost Sharer)
**I want to** scan a friend’s code, or open the file they sent me
**So that** I know that this Ken is my Ken

---

## Background

A code is for two people next to each other, a file for a distance.

---

## Acceptance Criteria

### Scenario 1 — Scan

**Given** Ken shows his code, **When** I scan it, **Then** I see who he is, and nothing is saved before Connect (C25, C39)

Tests: `SqlDelightConnectRepositoryTest.bothScanEachOther`, `ConnectInTheWholeAppTest.aSavedFriendIsConnected_andWaits_untilTheyScannedBack`

### Scenario 2 — A saved friend

**Given** Ken is in Friends with splits, **When** I connect, **Then** he is suggested and keeps his splits, loans and what I typed (C28)

Tests: `SqlDelightConnectRepositoryTest.aSavedFriendIsSuggestedAndKeepsTheirRecords`, `SqlDelightConnectRepositoryTest.whatTheUserTypedAboutTheFriendStays`

### Scenario 3 — Waiting

**Given** Ken has not scanned me, **When** I open his page, **Then** it says Waiting, and Almost connected asked for the other direction (C30)

Tests: `FriendConnectionScreenshotTest.waiting`, `SqlDelightConnectRepositoryTest.theUserCanSayThatTheFriendScanned`

### Scenario 4 — Refused

**Given** a code or file is old, changed, foreign, my own or from a newer version, **When** I scan or open it, **Then** it is refused with its reason and nothing is saved (C26, C27, C31, C43)

Tests: `SqlDelightConnectRepositoryTest.anOldCodeOrFileIsRefused`, `SqlDelightConnectRepositoryTest.aChangedForeignOrOwnCodeIsRefused`, `ContactCardTest.aNewerVersionIsToldApart`

### Scenario 5 — A file

**Given** Ken sent me a file, **When** I open it, **Then** I am asked whether he sent it; "Connected from a file" stays until I scan his code (C40)

Tests: `SqlDelightConnectRepositoryTest.aFileIsLessCertainUntilTheCodeIsScanned`

### Scenario 6 — Locked

**Given** the app is locked, **When** a file is opened from another app, **Then** the PIN comes first (C36)

Tests: `ConnectInTheWholeAppTest.aFile_waitsForThePin`, `ConnectInTheWholeAppTest.scanningLocksTheApp_andTheResultWaitsForThePin`

### Scenario 7 — Signed in later

**Given** we connected while I was anonymous, **When** I join my saved account, **Then** the friend is marked and Send gives them my new profile (C33)

Tests: `FriendConnectionScreenshotTest.needs_send`, `SqlDelightConnectRepositoryTest.aFriendFollowsWhenTheAccountJoinedAnother`

### Scenario 8 — No name yet

**Given** my name is empty, **When** I open Your code, **Then** it asks for the name first (C44)

Tests: `ConnectInTheWholeAppTest.withoutAName_itIsAskedFor_beforeTheCode`

---

## Functional Requirements

* [x] R21–R28, R34, R35 code, file, refusals, matching, waiting
* [x] R31 nothing is visible while locked
