# TD-MORE-5 — Clear data

**Requirements:** REQ-MORE-5 · **Status:** ✅ Implemented

## External interactions

| Surface | Before → after | Existing installs and data |
|---------|----------------|----------------------------|
| Database schema | None | Safe |
| Preferences | New: a "clearing in progress" mark. Start over removes all others | Safe |
| Files on the device | Readable CSV files in the temporary folder → none; the ZIP only until it is saved | Leftover files are deleted at the first start |
| Export and import | ZIP gains settings and profile; import reads every entry | Safe both ways: earlier files import, and earlier apps ignore the new entries. Format version stays 3 |
| Network | Existing Drive calls only. `format.json` can hold version 5 with `"deleted":true` | Earlier versions stop safely |
| Push messages | Start over turns notifications off and removes the token | Safe |
| Android system | Save window (as in Reports); reminders cancelled on Start over | No new permission |

## Solution per requirement

| Requirement | Solution | Where |
|-------------|----------|-------|
| R1–R3 | `DataAmounts` read as one flow | `core:storage`, `ClearDataRepository` |
| R4–R7 | `BackupCheck` keeps a data version of the save (sync clock `last` and `seen`, plus a digest of settings and profile, which do not always move the clock) and compares it again | `feature:importexport` common |
| R5 | `saveNow()` runs a sync, then asks `hasSomethingToSend()` and `damaged` | `feature:sync`, `DriveBackup` behind the contract `CloudBackup` |
| R6 | The ZIP is read back with its password before saving; afterwards the SHA-256 of the saved file is compared, so the password is no longer needed | `feature:importexport` Android |
| R8 | Password fields; value only in memory | `ProtectFileSheet` |
| R11, R12 | One transaction for the database; mark in preferences; every `PersonalDataStore` cleared; `finish()` at start | `StartOver` in `core:data`, app start |
| R14 | `CloudRecords.turnOff()` as today | existing |
| R15, R16 | Write the note, delete the files, keys last; `SyncRun` reads the note before anything else | `feature:sync` |
| R17, R18 | Reader takes a fixed list of all export entries; the preview counts every kind; export writes settings and profile | `ImportZipReader`, `SqlDelightImportExportRepository` |
| R19 | The last way out of a forgotten PIN calls the same `StartOver` | `feature:auth`, wired in `app` |

**New dependencies:** none; zip4j, SQLDelight and the Drive client cover it.

## Technical challenges and options

| Challenge | Options | Recommended |
|-----------|---------|-------------|
| Removing everything (R12) | A: `ActivityManager.clearApplicationUserData()`: complete, but closes the app, shows no result and exists only on Android · B: delete the database file and folders: complete, but not in one step with open connections · C: one transaction plus registered stores, with a test that finds unregistered ones | **C** — keeps the result screen and works for iOS; the test covers its weak point |
| Proof that a file was saved (R6) | A: trust the save window · B: read the file and import it for comparison · C: check the ZIP first, then compare SHA-256 | **C** — exact, and needs no password after the save window |
| Telling other phones (R16) | A: a new file · B: a note in `format.json` with a higher version | **B** — earlier versions already stop on it |
| Interrupted Start over (R11) | A: a database column · B: a mark in preferences | **B** — no schema change |

**Module impact, in order:** `core:data` (contracts) → `core:storage` (amounts, clearing, export, import) → `feature:sync` (save, delete, note) → `feature:importexport` (check, use case, screens) → `feature:auth` (reset) → `app` (navigation, start, save window above the lock).

**Database schema:** no change.

## State matrix

| Screen | Before | Trigger | While settling | After | Never shown in between |
|--------|--------|---------|----------------|-------|------------------------|
| Clear data | — | Open | Loading, no amounts | Choices, or nothing recorded | "Nothing recorded yet" before the amounts are known |
| Save | Locked | Save to Drive | Saving and checking | Saved, or failed with the reason | "Saved" or an active Continue before the check ended |
| Save | Locked | Save a file | Saving and checking | Saved, or failed | Same |
| Save | Saved | Data changes | — | Changed since | An active Continue |
| Save | Any | Back, then return | — | The same state, checked again | Locked while a valid save exists |
| Clear now? | Last step | Clear | Clearing, buttons gone | Result | "Cleared" before the transaction ended; an empty Home |
| Start over | Clearing | App closed | Finishing up | First launch | Home or the PIN screen with partly cleared data |
| Delete the Drive copy | File saved | Delete | Deleting | Deleted, or not finished | "Deleted" before Drive confirmed the last file |
| Import | — | Choose a file | Reading | Preview | An error before the reading ended |

## Navigation stack

| Screen | Back leads to |
|--------|---------------|
| Clear data | More |
| Review, save, PIN, last step | One step back; nothing is changed |
| Clearing, deleting | Back does nothing until the result |
| Result | More; after Start over, first launch with nothing behind it |
| Delete the Drive copy | Google Drive |

The PIN lock always covers these screens.

## Shared components

Existing `ProNoteBox`, `ProStatePill`, `ProMarkCard`, `ProMessageState`, `ProLoadingMessage`, `ProBottomSheetHost`, `ProAlertDialog`, `ProButton`, `ProSwitchItem` and `PinVerifyFlow`. The save window code of Reports is moved to a shared place and used by both. New: one "saved place" card, used by Clear data and Delete the Drive copy.

**Accidental actions:** only named buttons act; cards and empty areas do nothing. The worst a stray tap can do is open a screen, tick a choice, or make a backup.

## Impact analysis

| Changed | Used by | Protected by |
|---------|---------|--------------|
| `CloudRecords` | Reset app, Clear data, sync | Existing tests and fakes |
| `ImportZipReader` | Import | Round-trip tests, earlier-format tests |
| `SyncRun`, format version | Every syncing phone | `SyncEngineTest`, `DrivePinTest`, new tests for C13–C15 |
| `ClearDataRepository` | Reset app, Clear data | Storage tests |
| Report save window | Reports | Its existing tests, unchanged behaviour |

## Build plan

| # | Step | Proven by |
|---|------|-----------|
| 1 | Repair import: every entry, no expenses needed, no readable files left | C16–C18 |
| 2 | Settings and profile in the ZIP, import switch | C16, C19 |
| 3 | Amounts, exact choices, one transaction, registered stores test | C1, C2, C10, C11 |
| 4 | Backup check for Drive and file | C3–C7, C12 |
| 5 | Screens and texts in three languages | Screenshots, state table |
| 6 | Reset app uses the same clearing | C20 |
| 7 | Delete the Drive copy, note for other phones | C13–C15 |

**Test plan:** rules in `commonTest`; storage and ZIP in `androidUnitTest`; screens and transitions in `app/src/test`. **Cannot be tested here:** Android's real save window, real Google Drive with two phones, Thai and Burmese by native speakers.

## Risks

- Import order can break links between expenses, plans and categories once more files are read — covered by C16 before anything else is built.
- A phone may upload while the Drive copy is being deleted — the deletion lists again until nothing is left; a late file has no key and is removed when a new copy is made.
- After a new copy is made, a phone on an earlier version may join it again with its own entries — it adds entries and deletes none; the notice asks for an update.

**Future changes:** new data needs one registration; a new place to save needs one source; the ZIP and Drive formats carry a version for later changes.


## Additions from the code study

- **Session above the lock.** Android's save window and Google's sign-in put the app in the background, which locks it, and `MoreStep` does not survive the lock. A `ClearDataSession` is therefore held above the PIN gate in `ExpenseApp` (as `ReportHandover` already is). Step, selection and proof are saveable; the password is never stored.
- **Waiting for a running sync.** `SyncEngine.sync()` returns `Skipped` when another sync runs, so `DriveBackup.saveNow()` waits for it and runs again. Saved = `Done`, nothing to send, nothing damaged.
- **Deleting the Drive copy.** `format.json` with version 5 is written first, then all files except the profile copy, `format.json` and the lock, then the lock. The profile copy has its own key and stays readable. Older apps read version 5 as "newer version" and stop.
- **Module boundary.** The delete screens live in `feature:importexport` and use `CloudBackup.deleteCopy()`; Cloud sync gets one row with an `onDeleteCopy` callback, connected by `app`. No feature depends on another.
- **Interrupted Start over.** The app gate gets one state before all others: finish clearing, then show the first launch.
- **Reports' save code** (`ReportHandover`) becomes a shared save-window piece; Reports behaves as before.

## Class relationships

```mermaid
classDiagram
  class ClearDataSession { step, selection }
  class DriveCopySession { step }
  class BackupCheck { state ; isStillSaved() ; saveInCloud() ; makeFile() }
  class BackupFiles { <<interface>> make() ; save() }
  class CloudBackup { <<interface>> saveNow() ; otherPhones() ; deleteCopy() }
  class CloudRecords { <<interface>> turnOff() ; removeAccount() }
  class ClearDataRepository { <<interface>> observeAmounts() ; observeVersion() ; clear() ; clearAll() }
  class StartOver { invoke() ; finish() }
  class PersonalDataStore { <<interface>> clear() }
  ClearDataSession --> BackupCheck
  ClearDataSession --> StartOver
  ClearDataSession --> ClearDataRepository
  ClearDataSession --> CloudRecords
  DriveCopySession --> BackupCheck
  DriveCopySession --> CloudBackup
  BackupCheck --> CloudBackup
  BackupCheck --> BackupFiles
  BackupCheck --> ClearDataRepository
  StartOver --> ClearDataRepository
  StartOver --> CloudRecords
  StartOver --> PersonalDataStore
```

| Class | Module |
|---|---|
| `StartOver`, `PersonalDataStore`, `CloudBackup`, `ClearDataRepository` | `core:data` |
| `ClearDataSession`, `DriveCopySession`, `BackupCheck` | `feature:importexport` common |
| `PhoneBackupFiles`, `ImportController`, screens | `feature:importexport` Android |
| `DriveBackup`, `CopyDeletion` | `feature:sync` |
| `personalDataModule`: every place outside the database, in the order it is cleared | `app` |

## Security and privacy

- Nothing new leaves the phone except what the user saves to their own Drive or file.
- Password only in memory, never in saved state or logs. Temporary readable files are no longer written.
- Clearing and deleting are behind the app PIN; the PIN lock covers every step.

## Decisions made while building

- **What counts as recorded.** Friends and own categories count too, so that they are not lost without a save.
- **Records sync goes off before a partial clear**, as before; a Start over removes the account first, otherwise emptying the phone would be sent as a change. If the database then refuses, all entries are kept but the account is signed out.
- **The mark of an interrupted Start over** is always removed after a run; a mark left behind would remove what the user enters next.
- **Order.** Notifications and reminders are turned off before their preferences are removed, or the push address would stay registered.
- **A name that is taken** gets a number on import, so that no plan is lost.
- **Built-in categories** are written again by Start over, as on a new phone. Older copies of the database file are deleted too.
- **A deletion in Drive that did not finish** is remembered on the phone, and the row stays until it is done.

## Open questions

None.
