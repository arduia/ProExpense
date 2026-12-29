# TD-MORE-5 — Clear data

**Requirements:** REQ-MORE-5 · **Status:** ✅ Implemented · A1 ✅ Implemented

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

---

# Amendment A1 — Clear Google Drive together with this phone

**Requirements:** REQ-MORE-5 R22–R30, C22–C33 · **Status:** ✅ Implemented

## A1 External interactions

| Surface | Before → after | Existing installs and data |
|---------|----------------|----------------------------|
| Network (Drive) | New: resumable upload of a ZIP (`uploadType=resumable`; multipart is limited to 5 MB). | Safe |
| Drive folder | New files `proexpense-<date>.zip` with the app properties `kind`, `records`, `locked`. Clearing keeps every ZIP | Earlier versions ignore the files when they sync, but their "Start new" for a lost Drive PIN deletes them |
| Files on the device | The temporary ZIP stays until the save step is left, so that the second place gets the same file | Removed at the end and at the next start |
| Database schema, preferences, export format, push, Android system | None | Checked, not touched |

## A1 Challenges and options

| Challenge | Options | Recommended |
|-----------|---------|-------------|
| Clearing chosen kinds in Drive and on other phones (R24) | A: record a deletion per row and let the sync send it · B: delete the month files in Drive · C: a new "cleared" note that every phone applies | **A** — the merge, other phones and earlier app versions already understand it. B is undone by the next phone that syncs; C is unknown to earlier versions |
| Entries of other phones (R26) | A: sync when the switch is turned on, and once more right before clearing · B: only before the ZIP is made | **A** — the review shows the real amounts, and problems appear before any work is done |
| Safe order for Start over (R28) | A: Drive, then phone · B: phone, then Drive | **A** — an interruption leaves everything on the phone. With B the account and keys are gone before Drive is cleared |
| Keeping ZIPs (R27) | A: every deletion passes over ZIPs, in one shared function · B: a second Drive folder | **A** — four places delete or list files today; one function and one test per place cover them. B adds a permission and more calls |
| ZIP over 5 MB | A: resumable upload for ZIPs · B: multipart for all | **A** — documented by Google for larger files; the sync files keep the present call |
| Two backup rules (R25) | A: one `BackupCheck` that knows whether Drive is cleared too · B: a second check | **A** — `isSaved` stays the only gate for removing |

## A1 Design

| Requirement | Solution | Where |
|-------------|----------|-------|
| R22, R26 | `CloudClearing.prepare()`: access, connection, format, then a sync if a copy exists; a damaged file ends it. If records are off but a copy exists, records are turned on first, as the save step does today | `core:data` contract, `feature:sync` `DriveClearing` |
| R23, R28 | `clearEverything()`: the existing `deleteCopy`, then `profile.enc`; only after `DONE` does `StartOver` run | `DriveClearing`, `ClearDataSession` |
| R24, R28 | `clear(kinds, inCloudToo = true)`: deletions for the same rows as today, in one transaction, without `leaveDrive()`; then a sync, whose failure only changes the result text | `core:storage`, `ClearDataSession` |
| R25 | `BackupState.isClearingCloud` and `cloudFile`; with it on, only a ZIP counts | `BackupCheck` |
| R27 | `CloudBackupFiles.save()`: upload, download again, compare every byte; a file that differs is deleted. `isBackup(file)` guards `deleteRecords` and `DrivePin.startNew`; `SyncRun.look()` passes over ZIPs in the list of changes | `feature:sync` |
| R29, R30 | `CloudBackupFiles.list(mayAsk)/open()/delete()`; `ImportController.choose()` gets the downloaded bytes, so the preview and the password step are the same as for a file | `feature:sync`, `feature:importexport` |

**Kept row rules:** plans, loans and splits that others point at stay as empty rows (as in `deletePlan`). Importing a ZIP afterwards brings deleted rows back, because every import statement sets `deleted_at = NULL` with a newer change time; this then syncs to the other phones.

**What stays in Drive for a while:** each phone writes only its own files. Entries another phone added leave Drive when that phone receives the deletion and rewrites its file (`SyncRowWriter`). The review and the result say so.

```mermaid
classDiagram
  class ClearDataSession { existing +setClearCloud(on) +clear() }
  class BackupCheck { changed +isSaved +cloudFile +setClearingCloud(on) +saveFile(place) }
  class CloudClearing { <<new contract>> +prepare() CloudCheck +clearEverything() CloudDeletion +sendDeletions() Boolean }
  class CloudBackupFiles { <<new contract>> +list(mayAsk) +save(backup) +open(id) +delete(id) }
  class ClearDataRepository { changed +clear(kinds, inCloudToo) }
  class DriveClearing { new }
  class DriveBackupFiles { new }
  class DriveRemoteDataSource { changed +uploadLarge() }
  class CloudImportController { new +state }
  class ImportController { existing +choose() }
  class StartOver { existing }
  ClearDataSession --> BackupCheck
  ClearDataSession --> CloudClearing
  ClearDataSession --> ClearDataRepository
  ClearDataSession --> StartOver
  BackupCheck --> CloudBackupFiles
  CloudClearing <|.. DriveClearing
  CloudBackupFiles <|.. DriveBackupFiles
  DriveClearing --> DriveRemoteDataSource
  DriveBackupFiles --> DriveRemoteDataSource
  CloudImportController --> CloudBackupFiles
  CloudImportController --> ImportController
```

**Database schema:** no change; only new statements. **New dependencies:** none. **iOS:** contracts and rules in `commonMain`; the upload is in the existing platform class.

## A1 State matrix

| Screen | Before | Trigger | While settling | After | Never shown in between |
|--------|--------|---------|----------------|-------|------------------------|
| Review | Off | Switch on | On, "Checking Google Drive…", Continue off | On with what happens, or off with the reason | An active Continue; "deleted for good" before the check ended |
| Review | Checking | Switch off, back | — | Off | A late answer that turns it on again |
| Review | On | Connection lost | — | Off with the reason | An active switch |
| Save | Not saved | Save to Google Drive | Saving and checking | Saved, or failed with the reason | "Saved" before the file was read back |
| Save | Saved by sync, switch off | Back, switch on | — | Not saved | An active Continue |
| Save | Saved | Data changes | — | Changed since | An active Continue |
| Last step | — | Start over | Clearing Google Drive, then Clearing | Result | The first launch before Drive has ended |
| Last step | — | Clear | Clearing | Cleared, or Drive follows later | "From Google Drive" before the sync ended |
| Data Import | — | Open | Looking for backups | List, none, or the reason | "No backup yet" before the answer |
| Data Import | List | Tap a backup | That row waits, the others are inactive | Preview or password | Another backup's preview; an error before the end |
| Data Import | List | Delete, confirm | Row waits | Row gone | "No backup yet" while other backups exist |

## A1 Navigation stack

| Screen | Entered from | On-screen back = system back |
|--------|--------------|------------------------------|
| Review, Save, PIN, last step, result | As today; no new step | As today. Back cancels a running check. Off while clearing |
| Protect the backup (sheet) | Save to Google Drive, Save a file | Closes the sheet |
| Data Import | More; also after sign-in | More |
| Backup preview | A backup in the list, or a file | The page where it was chosen; after a finished import, More |
| Delete question (dialog) | Bin | Closes the dialog |

The PIN lock lies above everything except clearing and its result, as today. "Nothing was removed" and "Not finished yet" name no entries.

## A1 Shared components

`ProSwitchItem`, `ProCard`, `RowsCard`, `InfoRow`, `PageLabel`, `PageButton`, `ProNoteBox`, `ProMessageState`, `ProLoadingMessage`, `ProtectFileSheet`, `ProAlertDialog`: reused. `PlaceCard` (private in the save step) is used by the review and Data Import too, so it becomes shared in the module. No new token.

## A1 Trade-offs

| Decision | Cost | Why |
|----------|------|-----|
| The same ZIP goes to both places | The file stays in the app's own temporary folder a little longer | One password, asked once |
| Number of records and "with a password" are readable by Google | Two small facts, next to the date and size it knows anyway | The list appears without downloading every ZIP |
| Old ZIPs are not deleted automatically | They use the user's Drive space | A backup is never removed without a question |

## A1 Impact

`ClearDataRepository.clear` (one caller, fakes in tests), `CloudBackup` (unchanged), `deleteRecords` (`deleteCopy`, `SyncRun.emptied`), `DrivePin.startNew`, `SyncRun.look`. With the switch off no call of this amendment is made, and the present tests stay unchanged.

## A1 Build plan

1. `core:data` contracts and `core:storage` deletions, with tests
2. `feature:sync`: ZIPs kept everywhere; large upload; `DriveBackupFiles`; `DriveClearing`
3. `BackupCheck` and `ClearDataSession`, with the state tests
4. Import list controller
5. Screens, texts in three languages, previews, screenshots
6. Wiring in `app`, whole-app test, REQ-SYNC-3 and REQ-IE-1 amended

## A1 Test plan

| Covers | Test |
|--------|------|
| R22, R26, C27 | `DriveClearingTest`: each reason, a copy from another phone, a damaged file |
| R23, R28, C22, C28 | `DriveClearingTest`, `ClearDataSessionTest`: failure at every call; nothing removed from the phone |
| R24, C23, C29 | `SqlDelightClearDataRepositoryTest` per kind; two phones with one fake Drive |
| R25, C25, C26 | `BackupCheckTest` |
| R27, C30, C31 | `DriveBackupFilesTest`; ZIPs after delete, new copy, PIN reset and join |
| R29, R30, C32, C33 | `CloudImportControllerTest`; round trip ZIP → Drive → import for every kind |
| State matrix | One test per row that records every state |
| Screens | Screenshots of every state, light and dark; touch targets; wording test |
| By hand | Two phones with one real Drive account, a ZIP over 5 MB, Thai and Burmese by native readers |

## A1 Risks

| Risk | Handling |
|------|----------|
| A phone with an earlier version uses "Start new" and deletes the ZIPs | Cannot be prevented there; the save step recommends the file as a second place |
| An entry sent by another phone in the seconds between the last check and clearing | Start over: it stays on that phone. Chosen kinds: it is not deleted and syncs normally |
| The password is lost | Same warning as for the file |

## A1 As built

- **Records are turned on by the check** when a copy exists, as the save step already did.
- **After a half-deleted copy,** Try again goes on with deleting and does not check Drive again: the entries are on this phone and in the backup.
- **The profile copy is turned off** when Drive was cleared, or the next sync would write it again.
- **Chosen kinds** are cleared on this phone even when the last look at Drive fails; Drive follows at the next sync.
- **Drive cleared, but the database refused:** the result says that this phone is not cleared yet, and Try again does only that.

## A1 Sources

Code read: `SyncRun`, `CopyDeletion`, `DrivePin`, `SyncKeyStore`, `ProfileCopyExchange`, `KtorDriveRemoteDataSource`, `DriveBackup`, `SyncRowWriter`, `SqlDelightSyncRowRepository`, `SqlDelightClearDataRepository`, `BackupCheck`, `ClearDataSession`, `PhoneBackupFiles`, `ImportController`, all `.sq` files. Google's upload guide (`developers.google.com/workspace/drive/api/guides/manage-uploads`): simple and multipart up to 5 MB, resumable above. Not confirmed here: behaviour of a real Drive account with an upload that ends halfway.
