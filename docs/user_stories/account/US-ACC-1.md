# User Story

> **ID:** US-ACC-1 · **Service:** `core:data`, `core:storage`, `feature:sync`, `app` · **Screen:** 40 Your account
> **Priority:** 🔴 Must · **Status:** ✅ Implemented · **Persona:** Any user
> **Requirement:** [REQ-PRD-5](../../product_requirements/product/REQ-PRD-5.md)

## Title

> Have an account from the first start, without signing up

---

## User Story

**As** Any user
**I want to** open the app and simply use it
**So that** nothing stands between me and my first expense

---

## Background

Every phone has one account with a secret key. It says honestly where it is kept.

---

## Acceptance Criteria

### Scenario 1 — First start

**Given** a new phone, also offline, **When** the app starts, **Then** there is one anonymous account and no question was asked (C1, C2)

Tests: `SqlDelightAccountRepositoryTest.theFirstStartMakesOneAccountAndLaterOnesKeepIt`, `YourAccountScreenshotTest.anonymous`

### Scenario 2 — Where it is kept

**Given** I am signed in or not, **When** I open Your account, **Then** it says "Only on this phone", "Kept in your Google Drive", or what is in the way, and says nothing until that is certain (C37)

Tests: `AccountUiTest.signedIn_everyAnswerHasItsStatus`, `AccountUiTest.beforeTheAccountIsRead_nothingIsSaid`, `AccountUiTest.signingIn_neverSaysOnlyHereAgain`

### Scenario 3 — A new phone

**Given** a backup with a password, **When** I restore it on an empty phone, **Then** my account comes with it; on a phone that has one in use it does not (C19)

Tests: `RestoreSessionTest.aNewPhone_getsTheAccountOfTheBackup_onceItIsRestored`, `RestoreSessionTest.aPhoneThatHasAnAccountInUse_keepsIt`

### Scenario 4 — A backup without a password

**Given** no password was set, **When** I save a backup, **Then** the account is not in it, and the page said so (C20)

Tests: `ExportGroupedDataUseCaseTest.theAccountIsOnlyInABackupWithAPassword`

### Scenario 5 — The secret key stays secret

**Given** an account with friends and records, **When** everything that is shown, sent, exported or stored in the open is searched, **Then** the secret key is found nowhere (C38)

Tests: `SqlDelightConnectRepositoryTest.theSecretKeyIsFoundNowhere`, `DriveAccountTest.theFirstSignIn_asksNothing_andTheAccountStays`

---

## Functional Requirements

* [x] R1 one account, no question
* [x] R2 anonymous or signed in, kept or not
* [x] R3 the secret key is never shown or written in the open
* [x] R5 the account in a backup with a password
* [x] R32 no state shows before it is certain
