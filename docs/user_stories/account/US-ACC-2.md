# User Story

> **ID:** US-ACC-2 · **Service:** `core:data`, `core:storage`, `feature:sync`, `app` · **Screen:** 42 Add to your profile
> **Priority:** 🔴 Must · **Status:** ✅ Implemented · **Persona:** 🧳 Sophie (Expat)
> **Requirement:** [REQ-PRD-5](../../product_requirements/product/REQ-PRD-5.md)

## Title

> Keep what I did before signing in

---

## User Story

**As** 🧳 Sophie (Expat)
**I want to** add it to my profile when I sign in
**So that** I do not lose or double anything

---

## Background

Signing in may meet a saved profile. Nothing is joined without a yes.

---

## Acceptance Criteria

### Scenario 1 — First sign-in

**Given** there is no saved profile, **When** I sign in, **Then** my anonymous account is now signed in, without a question (C3)

Tests: `DriveAccountTest.theFirstSignIn_asksNothing_andTheAccountStays`

### Scenario 2 — Nothing recorded

**Given** the phone is empty, **When** I sign in to a saved profile, **Then** the profile opens without a question (C5)

Tests: `DriveAccountTest.aNewPhoneWithoutRecords_takesTheProfile_withoutAQuestion`

### Scenario 3 — Add

**Given** I recorded expenses and a friend before, **When** I choose Add to my profile, **Then** everything is in the profile once, and Your account lists what was added (C4)

Tests: `DriveAccountTest.recordsFromBefore_areAddedOnlyAfterAYes`, `YourAccountScreenshotTest.after_adding`

### Scenario 4 — Stopped in between

**Given** adding is running, **When** the app is closed at any point, **Then** the next start ends it once, without loss or doubles (C6)

Tests: `DriveAccountTest.stoppedAnywhere_theNextStartEndsIt_onceAndOnlyOnce`, `AccountCopiesTest.stoppedBeforeTheKeyIsReplaced_itStaysTheSameAccount`

### Scenario 5 — This wasn’t me

**Given** the records are not mine, **When** I choose it, **Then** a backup is saved first, and only then I am signed in with the profile alone (C7)

Tests: `SignInQuestionFlowTest.notMe_savesFirst_andOnlyThenGoesOn`

### Scenario 6 — Another profile’s records

**Given** Ken’s records stayed here, **When** Maya signs in, **Then** they are not added and adding is not offered (C8)

Tests: `DriveAccountTest.somebodyElsesRecords_areNeverAdded`, `SignInQuestionFlowTest.anotherProfile_offersNoAdding`

### Scenario 7 — Two phones at once

**Given** both sign in for the first time, **When** both save, **Then** there is one account with both keys (C9)

Tests: `AccountCopiesTest.twoPhonesAtTheSameTimeBecomeOneAccount`, `DriveAccountTest.twoPhonesThatSignInFirst_becomeOneAccount`

---

## Functional Requirements

* [x] R6–R11 merging at sign-in
* [x] R4 saved locked in the user’s own cloud
