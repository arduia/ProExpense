# User Story

> **ID:** US-ACC-3 · **Service:** `core:data`, `core:storage`, `feature:sync`, `app` · **Screen:** 41 Sign out
> **Priority:** 🔴 Must · **Status:** ✅ Implemented · **Persona:** 👫 Aiko (Cost Sharer)
> **Requirement:** [REQ-PRD-5](../../product_requirements/product/REQ-PRD-5.md)

## Title

> Sign out without losing a record

---

## User Story

**As** 👫 Aiko (Cost Sharer)
**I want to** sign out knowing what is saved
**So that** my records are never gone by surprise

---

## Background

The app checks first, warns when something is missing, and asks twice before anything that cannot come back.

---

## Acceptance Criteria

### Scenario 1 — Everything saved

**Given** everything is in my Drive, **When** I sign out, **Then** removing is on; the phone is empty, the cloud unchanged, and a new anonymous account starts (C10, C18)

Tests: `DriveAccountTest.signingOutWithEverythingSaved_emptiesThePhone_andSigningInBringsItBack`, `SignOutInTheWholeAppTest.everythingSaved_removesTheRecords_andStartsANewAccount`

### Scenario 2 — Something is not saved

**Given** there are changes only here, **When** I open Sign out, **Then** it names them, offers Save now, and removing stays off (C11, C12)

Tests: `DriveAccountTest.unsavedChangesAreNamed_andSavedOnlyWhenAsked`, `SignOutFlowTest.unsaved_staysOff_alsoAfterSaving`, `SignOutInTheWholeAppTest.somethingIsOnlyHere_isSaid_andKept`

### Scenario 3 — Remove anyway

**Given** something is not saved, **When** I turn removing on and sign out, **Then** I am asked once more with the numbers (C13)

Tests: `SignOutFlowTest.removingAnyway_asksOnceMore`, `DriveAccountTest.offline_theRecordsStay_unlessTheUserSaysTwiceThatTheyGo`

### Scenario 4 — Only copy

**Given** records are not kept in the cloud, **When** I open Sign out, **Then** it says this phone has the only copy and offers a backup (C14)

Tests: `DriveAccountTest.withoutRecordsInTheCloud_thisIsTheOnlyCopy`

### Scenario 5 — The account is not saved

**Given** the account is only here, **When** I open Sign out, **Then** it asks to save it first (C15)

Tests: `SignOutFlowTest.theAccountNotSaved_offersSavingFirst`, `DriveAccountTest.anAccountThatIsNotSaved_isSavedFirst`

### Scenario 6 — A late entry

**Given** an entry was added after the check, **When** I sign out with removing on, **Then** nothing is removed (C16)

Tests: `DriveAccountTest.anEntryAddedAfterTheCheck_stopsTheRemoval`, `ClearRecordsTest.aLaterChangeKeepsEverything`

### Scenario 7 — Closed while removing

**Given** the app is closed in between, **When** it starts again, **Then** removing is finished before anything is shown (C17)

Tests: `DriveAccountTest.closedWhileRemoving_theNextStartEndsIt`

---

## Functional Requirements

* [x] R12–R16 check, warning, removal, new account
* [x] PIN, language, theme, currency, budget, name and picture stay on the phone
