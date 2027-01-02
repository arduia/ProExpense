# User Story

> **ID:** US-PPL-8 · **Service:** `feature:loan`, `core:data`, `core:storage`, `app`, `feature:sharedcost`, `feature:plan` · **Screen:** 47 Friends and choosing a friend
> **Priority:** 🟡 Should · **Status:** ✅ Implemented · **Persona:** 🎓 Maya (Student)
> **Requirement:** [REQ-PRD-5](../../product_requirements/product/REQ-PRD-5.md)

## Title

> Have two friends called Ken

---

## User Story

**As** 🎓 Maya (Student)
**I want to** choose which Ken I mean
**So that** money never lands on the wrong one

---

## Background

Two connected friends may have one name. Picture and the day of connecting tell them apart.

---

## Acceptance Criteria

### Scenario 1 — Another Ken

**Given** I am connected with Ken, **When** I scan another account called Ken, **Then** it says "This is another Ken", and the connected one is never suggested (C29, C32)

Tests: `SqlDelightConnectRepositoryTest.anotherKenIsNeverTheConnectedOne`, `FriendAccountStorageTest.twoAccountsOfOneNameStayTwoFriends`

### Scenario 2 — A loan

**Given** two Kens are connected, **When** I type Ken in a new loan, **Then** both are offered, and it cannot be saved until I choose (C41)

Tests: `SameNameTest.aNameOfTwoFriendsIsNeverDecided`, `ConnectInTheWholeAppTest.aLoanForOneOfTwoKens_waitsForTheChoice`, `LoanOfSameNameTest.aNewLoanKeepsTheChosenFriendAndShowsOnlyTheName`, `SameNameFriendsTest.aLoanStaysWithItsFriendAlsoAfterAnEdit`

### Scenario 3 — A split or group

**Given** two Kens are connected, **When** I add Ken, **Then** I am asked which one, and both can be in it

Tests: `SplitTwoStepFlowTest.aNameOfTwoFriends_isAskedAbout_beforeSaving`, `SharedCostFriendSlotsTest.apply_twoFriendsOfOneName_bothJoin`, `FriendSelectionTest.twoFriendsOfOneNameAreBothListedAndNoneIsPicked`

### Scenario 4 — Backup and sync

**Given** two Kens have records, **When** I restore a backup or sync a second phone, **Then** they are still two, each with their own records (C42)

Tests: `FriendAccountStorageTest.aBackupBringsConnectionsAndBothKensBack`, `SameNameFriendsTest.joiningSameNamesLeavesThemTwoFriends`

---

## Functional Requirements

* [x] R25 never joined
* [x] R27 warning about another friend of the name
* [x] R33 the user chooses
