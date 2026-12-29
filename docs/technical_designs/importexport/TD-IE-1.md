# TD-IE-1 — Backup

> **Service:** `feature:importexport` · **Requirements:** [REQ-IE-2](../../product_requirements/importexport/REQ-IE-2.md) · **Screens:** 13, 37, 38
> **Status:** ✅ Implemented (approved by the requester)

## Scope

R1–R20 and C1–C23 of REQ-IE-2; screens 13, 37 (one path) and 38. Not covered: automatic backups, choosing kinds, iOS screens.

## External interactions

| Surface | Change | App writes or reads | Existing installs |
|---------|--------|---------------------|-------------------|
| Database schema | 4 columns added to `app_meta`; version 9 → 10 | both | migration, additive |
| Shared preferences & keys | none | — | safe |
| Files on the device | ZIP only, through Android's save window; private cache | both | CSV and JSON files saved earlier can no longer be opened |
| Export & import format | ZIP locked by the app (`lock.json` + AES); version 3 → 4; read more strictly (unreadable rows are counted) | both | old ZIPs still open; an older app asks for a password it cannot know |
| Network API | none new; the existing Drive backup files | both | safe |
| Push messages | none | — | safe |
| Android system & other apps | existing save, open and share windows | both | safe |

**New dependencies:** none; the existing zip4j, SQLDelight and Koin cover it.

## Solution per requirement

| Requirement | Solution | Where |
|-------------|----------|-------|
| R1, R2 | `MoreStep.Backup` replaces Export and Import; the tab is chosen once the amounts are known | `app`, `BackupFlow` |
| R3 | `ClearDataRepository.observeAmounts()`, read only | `BackupSession` |
| R4 | `LastBackupStore`; its version is compared with `observeVersion()` | `core:storage` |
| R5–R7 | Place state from `CloudBackup.place` | `BackupSession`, `BackupTab` |
| R9, R10 | `BackupFiles`, `CloudBackupFiles` | existing, reused |
| R11, R12 | `BackupLock` derives the key of the ZIP; `ImportZipReader` recognises it; the picker offers ZIP only | new, `feature:importexport` |
| R12 | `CloudImportController` keeps its logic | existing |
| R13–R16 | `compare` and `restore` | `BackupRestore` |
| R17 | `RestoreState` with a result per kind | `RestoreSession` |
| R18 | `ImportZipReader`, with a new limit of 200 MB unpacked | changed |
| R8 | `ProtectFileSheet(startsOn = false)`; Clear data keeps the default, on | one parameter |
| R19, R20 | String resources, three languages | `feature:importexport` |

## Technical challenges

| # | Challenge | Solution |
|---|-----------|----------|
| 1 | All or nothing, although each repository opens its own transaction and suspends | Read first, then write with the plain `write…` functions in one transaction |
| 2 | "Already here" while placeholder and deleted rows exist | Query the visible IDs per kind (`Restore.sq`); a deleted row counts as new |
| 3 | Android's windows cover the app and lock it | A session that outlives the screen, with the windows composed above the lock, as Clear data does |
| 4 | Sharing code with Clear data without changing it | The lower parts are shared; `BackupCheck` decides about removing data and stays untouched |
| 5 | Where the last backup is kept | `app_meta`: encrypted, and "Start over" resets it |
| 6 | A lock without a password | One app key in the source, mixed with a random part per file: opens on every phone and in every build |

## The app's own lock

- `lock.json` is the only readable entry: `{"lock":1,"salt":"<random per file>"}`. Every other entry is AES-256 encrypted. The names of the entries stay visible, their content does not.
- Key = HMAC-SHA256(app key, salt + password); the password is empty when it is off. So the right password alone does not open the file in another app.
- The reader finds `lock.json`, derives the key and goes on. A ZIP without it is read as today: Clear data's and older ones.
- **What it does not do:** the source of the app is public and an app can be taken apart, so a skilled person can find the app key. It stops other apps and curious people. Only a password protects against someone determined. The page never says "encrypted" or "safe" about a backup without a password.
- `"lock":1` names the kind of lock, so a later kind can be added and old files still open.
- Tried with zip4j 2.11.5: the app path opens both kinds; a plain reader fails on both, also with the right password.

## Chosen design

- **Contracts (`core:data`):** `ImportExportRepository` gains `compare(files)` and `restore(files, withSettings)`; `importBackup` is removed with its one use case. New: `LastBackupStore`, `BackupComparison`, `RestoreSummary`.
- **Logic (`commonMain`):** `BackupSession` and `RestoreSession` in `feature:importexport`; `BackupRestore` in `core:storage`.
- **Order of writing:** categories → repeating bills → loans → shared costs → paybacks → plans with their content → friends → expenses → links between people → settings and profile. Expenses come after loans and shared costs, so a corrected expense is not overwritten by its source.
- **Refactoring needed:** friend, category, repeating bill, payback and plan-amount writes are split into plain functions that run inside a given transaction; the repositories call the same functions, so their behaviour stays.
- **With settings:** `AppMetaLocalStore.updateWith(alongside)` already commits settings and other writes together. Without settings, a plain transaction.
- **Stop:** the caller is cancelled; the writer notices between records and the transaction rolls back. A cancel after the commit still gets the result.
- **Sync:** restored records are ordinary changes and reach Drive and other phones at the next sync when records sync is on.
- **UI:** `BackupFlow` (route) → `BackupTabsScreen`, `RestoreReviewScreen`, `BackupSavedScreen`, `RestoreResultScreen` (stateless). The former export and import screens are removed.
- **iOS:** sessions and storage compile for both targets; file access stays behind `BackupFiles` and a new `BackupReader`.
- **Errors:** every failure is a state (`CloudSave`, `hasFileFailed`, `RestoreEnd.Failed`), never an exception on screen.

**Class relationships**

```mermaid
classDiagram
  class BackupSession {
    <<new>>
    +state StateFlow~BackupPageState~
    +choose(place)
    +backUp(password)
    +placeChosen(uri)
  }
  class RestoreSession {
    <<new>>
    +state StateFlow~RestoreState~
    +open(name, source)
    +unlock(password)
    +restore()
    +stop()
  }
  class ImportExportRepository {
    <<interface, changed>>
    +exportGrouped()
    +compare(files)
    +restore(files, withSettings)
  }
  class BackupRestore {
    <<new>>
    +read(files)
    +compare(backup)
    +write(backup)
  }
  class LastBackupStore {
    <<interface, new>>
    +observe()
    +save(last)
    +forget()
  }
  class BackupFiles {
    <<interface, one function added>>
  }
  class CloudBackupFiles {
    <<interface, existing>>
  }
  class ClearDataRepository {
    <<interface, existing, read only>>
  }
  class BackupCheck {
    <<existing, unchanged>>
  }
  BackupSession --> BackupFiles
  BackupSession --> CloudBackupFiles
  BackupSession --> ClearDataRepository
  BackupSession --> LastBackupStore
  BackupSession --> ImportExportRepository
  RestoreSession --> ImportExportRepository
  RestoreSession --> CloudBackupFiles
  ImportExportRepository --> BackupRestore
  BackupCheck --> BackupFiles
  BackupCheck --> CloudBackupFiles
```

**Database schema**

```mermaid
erDiagram
  APP_META {
    int id PK
    int last_backup_at "new"
    int last_backup_records "new"
    int last_backup_place "new"
    text last_backup_version "new"
  }
```

| Table | Column | Change | Type · null · default |
|-------|--------|--------|-----------------------|
| `app_meta` | `last_backup_at` | added | INTEGER · null · none |
| `app_meta` | `last_backup_records` | added | INTEGER · null · none |
| `app_meta` | `last_backup_place` | added | INTEGER (0 file, 1 Drive) · null · none |
| `app_meta` | `last_backup_version` | added | TEXT · null · none |

**Migration:** `9.sqm`, four `ALTER TABLE … ADD COLUMN`; no backfill, so an update shows "No backup yet". The columns are not synced, not in a backup and not part of the data version. Covered by a migration test.

**Main sequence: restore**

```mermaid
sequenceDiagram
  actor U as User
  participant S as RestoreSession
  participant R as ImportExportRepository
  participant D as Database
  U->>S: opens a backup, password
  S->>S: unpack and check the version
  S->>R: compare(files)
  R->>D: visible IDs per kind
  R-->>S: new, already here, unreadable
  U->>S: Restore 410 records
  S->>R: restore(files, withSettings)
  R->>D: begin, compare again, write all, commit
  alt failed or stopped
    D-->>R: rolled back
    R-->>S: nothing changed
  else committed
    R-->>S: added per kind
  end
```

## UX description

| Action | What happens | Feedback | Reversible |
|--------|--------------|----------|------------|
| Switch a tab | The other tab; a running save goes on | Pill moves | yes |
| Choose a place | Only the choice changes; nothing is sent | Radio, button text | yes |
| Main button | Password sheet | Sheet, keyboard open | yes, Cancel |
| Save to Google Drive / Choose where to save | Saves and checks | "Saving and checking…", then the result | the backup can be deleted |
| Tap a backup | Fetches and opens it | Ring in the row | yes, Back |
| Restore | Adds all new records | Restoring page, then the result | Stop while running |
| Trash icon | Question first | Dialog | no, after "Delete backup" |

**Inert areas:** the amounts, the last-backup card and the notes do not react to a tap. **Accidental taps:** nothing is saved, sent, added or deleted by one single tap.

## State matrix

| Screen | Before | Trigger | Allowed while settling | After | Forbidden in between |
|--------|--------|---------|------------------------|-------|----------------------|
| Backup | opening | amounts arrive | "Counting your records…", no tab chosen | Back up, or Restore when empty | "Nothing to back up yet" before the count ended; a tab that is chosen and then changes |
| Back up | ready | save | saving | saved / not saved | ready, or a result before the check |
| Back up | Drive chosen | connection lost | reason shown | button off | button on without a usable place |
| Restore | list | tab opened, account changed | looking | list / none / reason | "No backup yet" before Drive answered; the list of the former account |
| Restore | list | tap a backup | ring | password / review / not received | review of the former backup |
| Restore | list | delete | ring | without the row | the empty state before the answer |
| Review | password | Open | reading | review / wrong password | "can't be read" |
| Review | new records | Restore | restoring | restored / nothing changed | review with old amounts, "Everything is already here" |

"Empty" is a settled answer in the state model, separate from "not known yet", which rules these out. Each row gets a test that records every state.

## Navigation stack

| Screen | Entered from | Back leads to |
|--------|--------------|---------------|
| Backup (both tabs) | More | More |
| Restore a backup | Restore tab | Restore tab; off while restoring |
| Backup saved | Back up tab | Back up tab |
| Restored | Review | More |
| Not restored | Review | Review |

On-screen back and system back do the same. Everything lies below the PIN lock; only Android's file windows are composed above it. While restoring there is no back control and system back is ignored; "Stop" is the one way out. `BackupFlow` owns one `BackHandler`, composed after the one of `MoreFlow`, so it wins while the page has a step to go back to. `BackupSession.isOpen` keeps the page: `MoreFlow` holds its step only in memory, and the lock can rebuild it while Android's window is open; Clear data solves it the same way with `clearing.isOpen`. Root rule: page → More → Home → exit.

## Shared components

| Role | Component | |
|------|-----------|--|
| Tabs | `SegmentedToggle` | reuse |
| Page, cards, rows, button | `DataPage`, `PlaceCard`, `RowsCard`, `InfoRow`, `PageButton` | reuse |
| Password | `ProtectFileSheet`, `PasswordField` | reuse; `ProtectTexts` says whether it starts on (off here) |
| Place with a radio mark | `InfoRow` with `ProRadioMark`, one radio group | new |
| Amounts per kind | `KindAmounts` | extracted; used in back up, review and result |
| Result pages | `BackupSavedScreen`, `RestoreResultScreen`, built from `DataPage` and `ProMessageState` | new; `ClearResultScreen` is not touched |

## Engineering trade-offs

| Decision | Cost accepted | Why |
|----------|---------------|-----|
| Whole backup in memory while restoring | About three times the file size for a short time | Needed to compare first; backups are a few MB |
| Compare again inside the transaction | Double work | Records can arrive by sync between review and restore |
| Clear data's own backups are not shown as "Last backup" | The line can be older than the newest Drive backup | Keeps Clear data untouched; the Restore tab lists them all |

## Engineering report

| Area | The design | When this changes later |
|------|------------|-------------------------|
| Database schema | Four nullable columns in `app_meta` | A history of backups would become its own table; the columns stay valid |
| Code relationships | Screen → session → contract → storage | A new place or screen touches the session's edge only |
| Data storage | Last backup in the encrypted database; the file in the private cache until the result is left | The file format keeps its own version in `format.json` |
| APIs and contracts | `compare` and `restore` replace `importBackup` | A further option is a parameter with a default |
| Integration | One `BackupFlow` entry in `ImportExportFeatureEntry` | iOS adds screens, `BackupFiles` and `BackupReader` |

## Impact analysis

| Changed | Consumers | Must not regress | Protected by |
|---------|-----------|------------------|--------------|
| `ExportFormat`, `exportAll`, `importFrom`, `previewImport`, the JSON code and `ExportDataUseCase` removed | the old export page and tests only | Reading the tables inside a ZIP | `FullBackupTest`, `RecordTaxStorageTest` and `SqlDelightImportExportRepositoryTest` move to the ZIP path |
| `ImportZipReader` recognises a locked ZIP | Restore, `PhoneBackupFiles` check | Old and Clear data ZIPs | Fixtures of each version |
| `importBackup` → `restore` | `ImportBackupUseCase`, `ImportController`, `FullBackupTest`, `StartOverStorageTest`, two test fakes | Every kind comes back | Round-trip tests, old-version fixtures |
| Split write functions | Friend, category, bill, payback and plan repositories | Saving in the app | Their existing tests, unchanged |
| `BackupFiles.make` + `lock` (default: off) | `BackupCheck`, `DriveCopySession` | Clear data | Its tests and screenshots |
| `app_meta` columns | `AppMetaLocalStore`, migrations | Settings, PIN | Migration test |
| Data export and Data import screens removed | `MoreFlow`, the UI catalog, screen specs 13 and 37 | Every state is still covered | The states moved to spec 38 with new baselines |
| Row "Data import" in More | `ClearDataInTheWholeAppTest` opens it by name | The Clear data flow it proves | Only the path in that test changes |
| Five path texts | Clear data result and review | Its layout | Only these baselines change |

## Build plan

| # | Step | Verified by |
|---|------|-------------|
| 1 | Schema 10 and `LastBackupStore` | Migration and storage tests |
| 2 | Plain write functions | Existing repository tests |
| 3 | `BackupRestore`: read, compare, write in one transaction | Round trip, broken restore, C10–C15, C19 |
| 4 | `BackupSession`, `RestoreSession` | State-sequence tests, C1–C9, C16–C18, C20 |
| 5 | Page, sheets, results, More row; old export removed | Previews, 44 states in both themes, touch targets |
| 6 | Texts in three languages, Clear data path | Wording test, C21–C23 |
| 7 | Documents: REQ-IE-2, REQ-IE-1, TD-IE-1, user stories, screen 38 | Design check |

**Cannot be tested in a session:** a real Google account, Android's windows with the PIN lock on a device, and the timing on a mid-range phone. These are checked by hand.

## Risks

- The transaction touches every kind of data — built first, with broken-restore tests for each kind.
- A long transaction can hold up other writes — measured with 10,000 records; the screen keeps reading.
- Thai and Burmese texts are drafts — native-speaker review before release.
- The app is closed by the system while restoring — the database rolls back; the next start shows Home, without a message.
- "Stop" can arrive after the last write — then the restore is complete and the result says "Restored".

## Test plan

| Requirement / case | Test type | Location |
|--------------------|-----------|----------|
| R4, C7, C20, migration 9 → 10 | storage unit | `core/storage/src/androidUnitTest/.../migration`, `.../repository` |
| R13–R18, C10–C15, C19 | round trip with the real writer and reader, broken after each kind | `core/storage/src/androidUnitTest/.../repository`, `ExportImportZipRoundTripTest` |
| Lock, C2, C9: opened with a plain ZIP reader too | unit with real files | `feature/importexport/src/androidUnitTest` |
| R2–R12, C1–C9, C16–C18 | session tests recording every state | `feature/importexport/src/commonTest` |
| 200 MB limit | unit with a prepared ZIP | `feature/importexport/src/androidUnitTest` |
| State matrix, navigation stack, shared roles measured equal | Compose UI tests | `app/src/test/java/.../ui/backup` |
| 44 states, light and dark | Roborazzi | `app/src/test/java/.../ui/backup` |
| R19, C21 | existing Clear data tests | `app/src/test/java/.../ui/cleardata` |
| R20, C23 | wording test, three languages | `app/src/test` |

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| `observeVersion()` changes on every edit, received record, setting and profile change, and not with the new columns | `SqlDelightClearDataRepository.kt`: it digests the sync clock, `toBackup()` and the profile |
| Start over also forgets the last backup | `clearAll()` calls `settings.reset`, which writes the default row |
| "Data export" and "Data import" have no caller outside `MoreFlow` | search over all Kotlin sources |
| Page content scrolls with the button below it | `DataPage.kt` |

## Decided with the approval

- The app key of the lock comes from the source.
- Clear data stays as it is: its password is on at first and its files do not get the new lock.
- Unreadable records are named first and left out; the settings switch is off on a phone with records.
