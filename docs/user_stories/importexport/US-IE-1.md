# User Story

> **ID:** US-IE-1 · **Service:** `feature:importexport` · **Screen:** 38 Backup
> **Priority:** 🔴 Must · **Status:** ✅ Implemented · **Persona:** ✈️ Carlos (Frequent Traveler)

## Title

> Back up my data

---

## User Story

**As** Carlos ✈️
**I want to** save everything I recorded as one checked backup
**So that** I own my data and can bring it back on any phone

---

## Description

### Background

Data ownership is a non-negotiable product rule. Requirement:
[REQ-IE-2](../../product_requirements/importexport/REQ-IE-2.md).

### Scope

**In Scope**

* The Back up tab of More → Backup: what a backup holds, the place, an optional password, the check, the result.

**Out of Scope**

* Restoring — [US-IE-2](US-IE-2.md). The backup inside Clear data — REQ-MORE-5. The CSV of entries in Reports.

---

## Acceptance Criteria

### Scenario 1 — A checked backup in Google Drive (C1)

**Given** 450 records and Google Drive chosen, **When** I set a password and save, **Then** the backup is read back from Drive, the result names place, amount and password, and it becomes my last backup.

### Scenario 2 — A file, without account or connection (C2, C3)

**Given** a file is chosen, **When** I leave the password off and save, **Then** the backup is written to the place I pick and opens in the app without a question. **When** I close Android's window instead, **Then** I am back on the tab, without an error and with nothing saved.

### Scenario 3 — Only this app can open it (C9)

**Given** a backup saved with or without a password, **When** another ZIP app opens it, **Then** it cannot read any content, not even with the right password.

### Scenario 4 — It could not be saved (C4)

**Given** no free space, a lost connection or a written file that differs, **When** I save, **Then** I read that it was not saved, no half file is left and my last backup is unchanged.

### Scenario 5 — Google Drive cannot be used (C5)

**Given** Drive is chosen and I am signed out, offline, have Online mode off or miss the permission, **When** I look at the tab, **Then** I see the reason with one action, the button is off, and a file can be chosen.

### Scenario 6 — Two different passwords (C6)

**Given** the password is turned on, **When** the two entries differ, **Then** saving is not possible and I am told after typing ended.

### Scenario 7 — Has anything changed since? (C7, C20)

**Given** a last backup, **When** I add a record, **Then** I read "Changed since then". **When** I delete that backup in Drive, **Then** I read "No backup yet".

### Scenario 8 — Nothing recorded (C8)

**Given** an empty phone, **When** I open Backup, **Then** it opens on Restore, and the button on Back up is off.

---

## Functional Requirements

* [x] A backup is one ZIP with every kind of record, settings and profile; format version 4 (REQ-IE-2 R3, R11).
* [x] The app locks every backup itself; a password is optional, off at first, never stored or logged (R8, R11).
* [x] A backup counts as saved only after it was read back from its place and is the same (R9).
* [x] One place is always chosen; the app never changes it by itself (R5, R7).
* [x] The last backup is remembered on this phone only (R4).

---

## Non-Functional Requirements

* [x] **Privacy** — a file never needs the network; nothing is sent before the user pressed the button that names Google Drive.
* [x] **Reliability** — saving goes on when the screen or the app lock comes and goes.

---

## Business Rules

* Every kind of record the app stores is part of a backup; none is silently left out.
* Without a password, anyone with Pro Expense can open the backup; the page says so.

---

## UI / UX Notes

* **Design / Mockup:** [`38-backup.md`](../../../design-system-spec/screens/38-backup.md).

---

## Dependencies

* **Story/Task:** [US-IE-2](US-IE-2.md).

---

## Definition of Done

* [ ] Acceptance criteria met
* [ ] Code reviewed
* [ ] Unit tests completed
* [ ] Documentation updated
* [ ] Product Owner accepted

---

## Notes

* **Backup page (REQ-IE-2):** Data export became the Back up tab. CSV and JSON files are no longer offered; the
  notes below describe the former page.

* **Gap fix (2026-07, JSON format option):** export only ever produced the grouped-CSV zip —
  `ExportDataUseCase(ExportFormat.JSON)` existed and was unit-tested but had no UI caller, so JSON
  export (PRD Feature #15, "CSV or JSON") was unreachable. `MoreExportScreen` gained a
  ZIP(CSV)/JSON `SegmentedToggle`; picking JSON exports a single `expenses.json` (still
  optionally password-encrypted via the same `ExportFileWriter` zip path). Fixing this also
  surfaced that JSON *import* silently parsed zero records — see [US-IE-2](US-IE-2.md) Notes.

* **Gap fix (2026-07, encrypted export):** the PRD's Secure Import & Export use case (previously
  tracked here as "planned, not yet implemented") is now covered — the export screen gained an
  optional password field (`PasswordField`, new shared design primitive); a non-blank password
  makes `ExportFileWriter` produce an AES-encrypted zip via zip4j. Covered by
  `ExportImportZipRoundTripTest.encryptedZip_roundTripsWithCorrectPassword` and
  `encryptedZip_missingOrWrongPassword_reportsNeedsPassword`.

* **Gap fix (2026-07):** despite the "✅ Implemented" status, `MoreExportScreen` was wired to a
  hardcoded file list and `onExport` was a no-op — no CSV was ever generated, zipped, or shared.
  `ImportExportRepository.exportGrouped()` (new) now builds one CSV per record type (expenses,
  events, loans, shared_costs) from the real repositories; `ExportFileWriter` (androidMain) writes
  them to `cacheDir/exports/` and zips them via the already-declared but previously unused `zip4j`
  dependency. `ExportSettingsFlow` invokes the use case, then launches an `ACTION_SEND` share-sheet
  intent through a new `FileProvider` (`app/src/main/res/xml/file_paths.xml`) — matching the
  existing `more_export_subtitle` copy's promise of "one zip with a CSV per feature." Covered by
  `ExportGroupedDataUseCaseTest.invoke_delegatesToRepository` and
  `SqlDelightImportExportRepositoryTest.exportGrouped_returnsOneCsvPerRecordTypeWithRealData`.
