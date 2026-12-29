# User Story

> **ID:** US-IE-2 · **Service:** `feature:importexport` · **Screen:** 38 Backup
> **Priority:** 🔴 Must · **Status:** ✅ Implemented · **Persona:** ✈️ Carlos (Frequent Traveler)

## Title

> Restore a backup

---

## User Story

**As** Carlos ✈️
**I want to** bring a backup back without losing what is on my phone
**So that** I can move to a new device or recover my records

---

## Description

### Background

A restore must be safe to try. It shows what it will do, adds everything or nothing, and never changes a record that is
already here. Requirement: [REQ-IE-2](../../product_requirements/importexport/REQ-IE-2.md).

### Scope

**In Scope**

* The Restore tab of More → Backup: backups in Google Drive, a file, the review, restoring, the result.

**Out of Scope**

* Saving a backup — [US-IE-1](US-IE-1.md). Choosing kinds, or replacing single records.

---

## Acceptance Criteria

### Scenario 1 — What is new (C10, C17)

**Given** a backup with 450 records of which 40 are on my phone, **When** I open it, **Then** I read 410 new per kind and 40 already here; restoring adds the 410 and the result shows both. **When** all are here, **Then** I read "Everything is already here".

### Scenario 2 — My records stay (C11, C12, C13)

**Given** a record, or a plan with its items, that differs on my phone, **When** I restore, **Then** the phone's version stays with everything inside it. A record I deleted counts as new and comes back.

### Scenario 3 — A backup from a newer app version (C19)

**Given** the backup names a newer format version, **When** I open it, **Then** nothing is changed and I am told to update the app. Backups of every earlier version are restored.

### Scenario 4 — All or nothing (C14)

**Given** a restore is running, **When** it fails, I stop it or the app is closed, **Then** nothing was changed, and I am told so when the app is open.

### Scenario 5 — A backup in Google Drive (C16, C20)

**Given** I am signed in, **When** I open the Restore tab, **Then** I see my backups, newest first, open one like a file, and can delete one after a question. Signed out or without a connection, a file still works.

### Scenario 6 — Records that cannot be read (C15)

**Given** 2 of 450 records are damaged, **When** I open the backup, **Then** they are named with their kind before anything is written, and the others can be restored.

### Scenario 7 — A file that cannot be opened (C16)

**Given** a wrong password, a CSV or JSON file, a damaged or foreign file, or one above 200 MB unpacked, **When** I open it, **Then** I read the reason, nothing was changed and I can choose another backup.

### Scenario 8 — Settings and profile (C18)

**Given** a backup with settings, **When** nothing is recorded on my phone, **Then** their switch is on; otherwise it is off. They change only with the switch on.

---

## Functional Requirements

* [x] A backup is compared before anything is written, and again inside the transaction (REQ-IE-2 R13–R15).
* [x] All records of a restore are written in one transaction (R15).
* [x] ZIP is the only file type; `format.json` versions 1 to 4 are read, a higher one is refused (R12, R18).
* [x] The backups in Drive are listed with date, amount and whether a password is needed (R12).

---

## Non-Functional Requirements

* [x] **Reliability** — a damaged, partial or interrupted backup never leaves a part behind.
* [ ] **Speed** — 10,000 records reviewed within 3 seconds and restored within 10 on a mid-range phone (measured by hand).

---

## Business Rules

* A file is read on this phone only. The one other source is the user's own Google Drive, and only when an account is signed in.
* The PIN is never part of a backup.

---

## UI / UX Notes

* **Design / Mockup:** [`38-backup.md`](../../../design-system-spec/screens/38-backup.md).

---

## Dependencies

* **Story/Task:** [US-IE-1](US-IE-1.md), [US-HIS-1](../history/US-HIS-1.md) (restored records appear in Journal).

---

## Definition of Done

* [ ] Acceptance criteria met
* [ ] Code reviewed
* [ ] Unit tests completed
* [ ] Documentation updated
* [ ] Product Owner accepted

---

## Notes

* **Backup page (REQ-IE-2):** Data import became the Restore tab. The notes below describe the former page.

* **Gap fix (2026-07, JSON/CSV parser correctness):** JSON import silently imported **zero
  records** — `parseJsonRecord`'s nested-field regex (`"money.*cents"` etc.) could never match a
  real `"money":{"cents":…}` object, since `[^:]*` can't cross the colon that follows the outer
  key, so every required field read `null` and the record was dropped. Separately, the CSV
  parser's quote-escape check couldn't distinguish an *empty* quoted field (`""`) from an escaped
  literal quote inside content, corrupting every row with a blank note or no tag — the common
  case — and desyncing every column after it. Both silently passed before because no test ever
  exercised a full `exportAll` → `previewImport` round trip. Rewrote the JSON extractor to isolate
  each nested object before searching it, and the CSV state machine to only treat a doubled quote
  as an escape while already inside a field. Covered by
  `SqlDelightImportExportRepositoryTest`'s CSV/JSON round-trip and no-note/no-tag regression tests.

* **Gap fix (2026-07, zip round-trip):** import initially accepted only a bare CSV/JSON file, so
  the zip produced by [US-IE-1](US-IE-1.md)'s export couldn't be re-imported without manual
  extraction. `ImportZipReader` (zip4j streaming) now extracts `expenses.csv` from a picked `.zip`
  — including AES-encrypted exports, with an in-screen password prompt (`needsPassword` state on
  `MoreImportScreen`) and a wrong-password retry message. Only `expenses.csv` round-trips; the
  other per-type CSVs are reference exports without an import path. Covered by
  `ExportImportZipRoundTripTest` (plain + encrypted round-trip, missing/wrong password, zip
  without `expenses.csv`).

* **Gap fix (2026-07):** despite the "✅ Implemented" status, there was no screen or flow behind
  "Data import" at all — the More hub had no entry point and `PreviewImportUseCase`/
  `ImportDataUseCase` (already implemented at the use-case layer) were never invoked from any UI.
  Added `ImportDataFlow` (androidMain), which opens the system file picker via
  `ActivityResultContracts.OpenDocument()`, reads the picked file through `ContentResolver`,
  detects CSV vs. JSON by filename extension, previews the record count before committing, then
  imports on confirmation and reports imported/skipped counts. Wired a new "Data import" row into
  the More hub (`MorePreviewData.kt`, `MoreFlow.kt`) and a new `ImportFlow` entry point on
  `ImportExportFeatureEntry`. Covered by `MoreImportScreen`'s three `@Preview`/Roborazzi states
  (empty, file picked, error) in `MoreScreenshotTest`; the underlying preview/import use cases
  were already covered by `ImportExportUseCasesTest`.

* **REQ-PRD-1 R23 (phase C):** the backup zip also carries `debts.csv` (with note and recorded-at),
  `shared_costs.csv` (payer, settled ids, event), `settlements.csv` and `person_aliases.csv`, and
  import restores them (`ImportZipReader.peopleFiles` → `ImportPeopleDataUseCase`). Older backups
  without those files still import; a split row with no participants is skipped. Covered by
  `PeopleDataRoundTripTest` and `ExportImportZipRoundTripTest` (people files). Drive sync does not
  carry them yet (sync moves finance records only) — flagged as a gap at the manual audit.
