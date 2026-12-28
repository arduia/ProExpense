# User Story

> **ID:** US-SYNC-8 · **Service:** `feature:sync` · **Screens:** Home, More → Cloud sync ([36](../../../design-system-spec/screens/36-cloud-sync-status.md))
> **Priority:** 🟡 Should · **Status:** ✅ Implemented ([REQ-SYNC-4](../../product_requirements/sync/REQ-SYNC-4.md)) · **Persona:** 🛒 Amara (Vendor)

## Title

> See that my records are safe in my cloud

## User Story

**As** Amara 🛒
**I want to** see on Home whether my records are in my cloud
**So that** I do not worry about losing them with my phone

## Acceptance Criteria

### Scenario 1 — Everything is sent

**Given** records sync is on and the last sync worked  
**When** no change is waiting  
**Then** Home shows a cloud with a check, and More says "Synced" with the time

### Scenario 2 — A new change

**Given** everything is sent  
**When** I save, change or delete something  
**Then** the cloud shows an arrow, turning arrows while it syncs, then the check, with no other state in between

### Scenario 3 — A change during a sync

**Given** a sync is running  
**When** I save an expense  
**Then** the cloud never shows the check before that expense is sent

### Scenario 4 — Sync with a tap

**Given** the cloud shows a check or an arrow  
**When** I tap it  
**Then** one sync starts and the arrows turn for at least 1.2 seconds

### Scenario 5 — A tap that fails

**Given** there is no connection, or Drive refuses  
**When** I tap the cloud  
**Then** the arrow stays and one short message says why; an automatic sync says nothing

### Scenario 6 — Only I can help

**Given** the Drive PIN, Google's permission or an app update is missing, or the copy cannot be read  
**When** I look at Home and tap the cloud  
**Then** it shows an exclamation mark; a tap opens the PIN entry for the PIN, otherwise Cloud sync

### Scenario 7 — Off

**Given** records are not kept in Drive, or Online mode is off  
**When** I tap the cloud  
**Then** it shows a slash; Cloud sync opens and nothing is turned on

### Scenario 8 — Not known

**Given** the app is opening, or the phone has no Google services  
**When** Home is shown  
**Then** there is no cloud, and never a wrong one

### Scenario 9 — Hold for more

**Given** any state  
**When** I hold the cloud  
**Then** Cloud sync opens; back returns to Home

### Scenario 10 — Told in words

**Given** any state  
**When** I open Cloud sync  
**Then** a card at the top says in one sentence where my records are

## Functional Requirements

- [x] The sign is on every kind of main card, 48 dp to tap, and does not trigger the card (R1, R15, R19).
- [x] States differ by shape, not only by colour, and are read out (R19).
- [x] "Synced" with a time shows only when nothing is waiting (R17).
- [x] Every text exists in English, Thai and Burmese (R20).
- [x] The check for waiting changes stays under 100 ms with 50,000 records.

**Tests:** `CloudStatusTest`, `GoogleDriveCloudStatusTest`, `PendingChangesSpeedTest`, `HomeCloudSignTest`, `HomeCloudSignInTheWholeAppTest`, `HomeCloudSignScreenshotTest`, `GoogleDriveScreenshotTest`, `GoogleDriveWordingTest`.
