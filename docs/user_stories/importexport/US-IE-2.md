# User Story

> **ID:** US-IE-2 · **Service:** `feature:importexport` · **Screen:** 13 More → Data export
> **Priority:** 🔴 Must · **Status:** ✅ Implemented · **Persona:** ✈️ Carlos (Frequent Traveler)

## Title

> Import from a backup

---

## User Story

**As** Carlos ✈️
**I want to** import records from a CSV/JSON backup file
**So that** I can move to a new device with no cloud account required

---

## Description

### Background

Since there's no account or cloud sync, switching devices (or recovering from a reinstall) depends
entirely on the user's own exported backup. Import needs to read directly from the local file
system and land the records exactly where they'd appear had they been logged natively.

### Scope

**In Scope**

* Reading a CSV/JSON backup from the local file system.
* Surfacing imported records in Journal/History.

**Out of Scope**

* Producing the export file itself — covered by [US-IE-1](US-IE-1.md).

---

## Acceptance Criteria

### Scenario 1 — Reading the backup

**Given**

* A CSV/JSON backup file.

**When**

* I import it.

**Then**

* Records are read directly from the local file system — no network access is involved.

### Scenario 2 — Imported records appear

**Given**

* The import succeeds.

**When**

* I open Journal/History.

**Then**

* The imported records appear there, indistinguishable from natively logged records.

### Scenario 3 — Backup from a newer app version (REQ-PRD-2 R1)

**Given**

* The zip's `format.json` names a version newer than this app reads (a zip without it is version 1)

**When**

* I choose it for import

**Then**

* Nothing is imported; a dialog says the backup needs a newer app, with **Choose another file** and **Close**.

---

### Scenario 4 — A complete backup

**Given** a ZIP of this app, also one without expenses, **When** I import it, **Then** every kind of entry comes back, and I choose whether settings and profile come back too ([REQ-MORE-5](../../product_requirements/app-shell/REQ-MORE-5.md) R17, R18).

### Scenario 5 — A backup in Google Drive

**Given** I am signed in and saved backups in Drive, **When** I open Data Import, **Then** I see them, newest first, open one like a file, and can delete one after a question. Signed out or without a connection, a file still works ([REQ-MORE-5](../../product_requirements/app-shell/REQ-MORE-5.md) R29, R30; C32, C33).

---

## Functional Requirements

* [x] Export writes `format.json` (version 2); import refuses a higher version (`ZipRead.NewerVersion`).
* [ ] Import reads a CSV/JSON file selected from local device storage.
* [ ] Imported records are persisted through the same repository path as natively logged records.
* [ ] Successfully imported records are visible in Journal/History immediately after import completes.

---

## Non-Functional Requirements

* [ ] **Reliability** — a malformed or partial backup file does not corrupt or partially overwrite
  existing local data.

---

## Business Rules

* A file is read on this phone only. The one other source is the user's own Google Drive, and only when an account is signed in.

---

## UI / UX Notes

* **Design / Mockup:** [`13-more.md`](../../../design-system-spec/screens/13-more.md) → Data import.

---

## Dependencies

* **Story/Task:** [US-IE-1](US-IE-1.md), [US-HIS-1](../history/US-HIS-1.md) (imported records appear in Journal).

---

## Definition of Done

* [ ] Acceptance criteria met
* [ ] Code reviewed
* [ ] Unit tests completed
* [ ] Documentation updated
* [ ] Product Owner accepted

---

## Notes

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
