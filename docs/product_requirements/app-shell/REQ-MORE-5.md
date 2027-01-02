# REQ-MORE-5 — Clear data

**Service:** `app` (More), `feature:importexport` · **Priority:** 🔴 Must · **Status:** ✅ Implemented · A1 ✅ Implemented (option A)

## Summary

The app shall let the user clear all or some data on the phone, and delete the copy in Google Drive, only after the data was saved and checked in another place. It replaces REQ-MORE-1 R13 and the separate confirmations of US-MORE-4.

## Scope

**In scope**
- Clear all or some of the data on this phone, after it was saved in Google Drive, in a file, or both
- Delete the copy in Google Drive as a separate action
- A complete backup file: every kind of entry, settings and profile, and an import that reads all of it
- Reset app (forgotten PIN) removes the same data

**Out of scope**
- Clearing by date, a trash with a waiting time, and automatic backups
- Deleting the Google account or the profile copy in Drive (it has its own switch)

## Current behaviour

- Clear Data asks one confirmation per kind and cannot be undone; nothing is saved first (REQ-MORE-1 R13, US-MORE-4).
- Expenses also removes repeating bills without saying so; Everything leaves categories, preferences, drafts and temporary files.
- Export writes every kind of entry, but import reads only six of the files, and refuses a file without expenses.
- Readable CSV files stay in the app's temporary folder next to the exported ZIP.
- The Drive copy cannot be deleted in the app.

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | Clear data shall offer Start over, and Expenses, Repeating bills, Plans, Loans and Shared costs, each with its amount. Nothing is ticked at the start. A kind without entries is not offered. |
| R2 | Each choice shall remove exactly what its text names. Expenses includes recent searches; Shared costs includes paybacks, also those in group plans. |
| R3 | The review shall list what is removed with amounts, what stays, and what happens in Google Drive. |
| R4 | Clearing shall be possible only after the data was saved in Google Drive, in a file, or both. The backup always holds everything. |
| R5 | Google Drive counts as saved when a sync finished, nothing is waiting to be sent and no file is damaged. |
| R6 | A file counts as saved when the ZIP can be read back completely and the file at the chosen place has the same content. |
| R7 | When data changes after saving, the save no longer counts. This is checked again immediately before clearing. |
| R8 | The file password is offered and on by default, entered twice, and may be turned off. |
| R9 | With nothing recorded, the save step is skipped and only Start over is offered. |
| R10 | The app PIN shall be asked when one is set, before the last step. |
| R11 | The selection shall be cleared completely or not at all. An interrupted Start over is finished at the next start, before anything else is shown; its result stays until the user goes on. |
| R12 | Start over shall remove all entries, friends, own categories, profile, settings, PIN, Google account and keys, notification choice, drafts, search history, temporary files and reminders still in the notification list from the phone, and open the app as on first launch. The monthly budget goes for every home currency that was used, not only the present one. The account key goes too, and a new anonymous account starts ([REQ-PRD-5](../product/REQ-PRD-5.md) R1). |
| R13 | The result shall always be shown: what was removed and where the backup is, or that nothing was removed. |
| R14 | Clearing the phone shall turn records sync off and leave the Drive copy unchanged. |
| R15 | Deleting the Drive copy shall be a separate action. It needs a saved file, the PIN and a last step, and leaves the entries on every phone. |
| R16 | After R15, other phones shall stop syncing at their next connection and tell the user. Phones with an earlier app version shall not write the copy again. |
| R17 | A ZIP shall also hold settings (budget, home currency, tax, default category, start of week and month) and the profile (name, picture). Import asks whether to bring these back. With a password it also holds the account ([REQ-PRD-5](../product/REQ-PRD-5.md) R5). |
| R18 | Import shall bring back every kind of data in a ZIP, also when it holds no expenses. |
| R19 | Reset app shall remove the same data as Start over, without offering a file, and say whether a Drive copy exists. |
| R21 | When saving to Drive is not possible yet (signed out, records off, permission or Drive PIN needed, app update needed, Online mode off, no connection), the card shall say why and offer the one action that solves it. Saving with records off turns them on and first adds an existing Drive copy to this phone; the amounts shown are updated. |
| R20 | All texts shall exist in English, Thai and Burmese, in calm words. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Expenses and loans ticked, saved to Drive, PIN correct, Clear | Only these are gone; sync off; Drive copy unchanged; result shown | R2, R4, R5, R13, R14 |
| C2 | Start over with a file saved | First launch; no table, preference or file holds personal data | R12 |
| C3 | Continue before saving | Not possible | R4 |
| C4 | Drive sync fails, is partly done, or a file is damaged | Not counted as saved; the reason is shown | R5 |
| C5 | Save window closed, no free space, or the written file differs | Not counted as saved; nothing is removed | R6 |
| C6 | An entry is added or received after saving | Save once more | R7 |
| C7 | Two different passwords | Cannot continue | R8 |
| C8 | Nothing recorded | Start over only, no save step | R9 |
| C9 | Wrong PIN several times | The existing waiting time; nothing is removed | R10 |
| C10 | An error in the middle of clearing | Everything is still there, and the result says so | R11, R13 |
| C11 | The app is closed during Start over | Finished at the next start, and the result is shown, however quickly it ends | R11 |
| C12 | No connection | The file way works fully | R4, R6 |
| C13 | Drive copy deleted, second phone on the new version | Sync goes off there, entries stay, notice shown | R15, R16 |
| C14 | Drive copy deleted, second phone on an earlier version | It stops and asks for an update; nothing is uploaded | R16 |
| C15 | Deleting the Drive copy is interrupted | "Not finished yet"; Try again completes it | R15 |
| C16 | A full ZIP, with and without password, imported on an empty phone | The same data in every kind | R17, R18 |
| C17 | A ZIP with loans only | Imported | R18 |
| C18 | A ZIP from an earlier app version | Imported; no settings switch | R17 |
| C19 | Import with the settings switch off | Budget, currency, tax and profile on the phone are unchanged | R17 |
| C21 | Signed in, records off, an older Drive copy exists | It is merged first, then everything is saved; the amounts are updated | R5, R21 |
| C20 | Reset app after a forgotten PIN | Same result as C2, no export offered | R19 |

## Non-functional constraints

- fully usable offline with a file · clearing 10,000 entries shows progress and does not block the screen · 48dp targets, large text, TalkBack.

## Required verification

- unit tests for R1–R19 · a ZIP round trip through the real writer and reader for every kind · a test that finds any personal data store Start over does not clear · screenshots of all 43 states in both themes · the state table below with its in-between states · iOS compile · on a device: Android's save window with the PIN lock, and two phones with one Drive account, one of them on an earlier version.

## Impact

- Screens: More, Clear data, Google Drive, Import, PIN recovery. Amended: REQ-MORE-1 (R13, C10, C11), US-MORE-4, REQ-SYNC-3 (R16 of this document, format version), REQ-IE-1 (R17, R18), REQ-AUTH-1 (R19).


## Assumptions & sources

| Assumption | Source |
|------------|--------|
| Saving is required for clearing one kind too, not only for Start over | Approved by the requester |
| The file password is recommended, not required | Approved by the requester |
| App PIN, Home layout, reminders, language and a draft are not in the backup, and the last step says so | Phone-specific; `docs/project_philosophy.md` (simplicity) |

## Open questions

None.

---

## Amendment A1 — Clear Google Drive together with this phone

**Status:** ✅ Implemented (option A: a switch on the check page)

### Summary

When clearing, the user may choose to clear Google Drive in the same run. The backup is then a ZIP, kept in Google Drive, in a file, or both, because the synced copy itself is cleared. A ZIP kept in Drive can be imported in the app.

### Scope

**In scope**
- A choice to clear Google Drive too, for Start over and for chosen kinds
- A backup ZIP in the app's own Drive folder; import it from there and delete it there

**Out of scope**
- Clearing only Drive: "Delete the Drive copy" (R15) stays as it is
- ZIPs in the visible part of the user's Drive (needs another Google permission), automatic backups, offering a Drive backup during first setup

### Current behaviour

- Clearing never touches Drive (R14); Drive counts as saved through sync (R5).
- Import reads only files chosen on the phone.
- Emptying the Drive folder removes every file but the profile and the note. It happens in `deleteCopy` and also when a phone makes a new copy where one was deleted (`SyncRun`), so a ZIP there would be lost without R27.

### Requirements

| ID | Requirement |
|----|-------------|
| R22 | The review shall offer "Clear Google Drive too" when an account is signed in. It is off at the start, and off means R14 unchanged. When it cannot be used (no connection, Online mode off, permission, Drive PIN or app update needed), it stays off and the reason is shown. |
| R23 | Start over with R22 on shall delete the synced copy and the profile copy in Drive for good. Other phones keep their entries and stop syncing (R16). |
| R24 | Chosen kinds with R22 on shall be removed from the synced copy too, and so from the other phones at their next sync. Records sync stays on. The review names those phones. This needs records sync to be on. |
| R25 | With R22 on, a finished sync shall not count as saved. Saved means a checked ZIP in Drive, in a file, or both; at least one is needed. R7, R8 and the PIN apply as before. |
| R26 | With R22 on, everything in Drive shall first be brought to this phone, so that the ZIP also holds what other phones sent. If a file of the copy cannot be read, clearing Drive is not possible and the reason is shown. |
| R27 | A ZIP in Drive counts as saved when it was read back from Drive and is the same. No clearing, "Delete the Drive copy", new copy or changed Drive PIN shall remove a ZIP. |
| R28 | Start over shall clear Drive first and this phone after it. If Drive cannot be cleared, or only partly, nothing is removed from this phone and "Try again" is offered. For chosen kinds the phone is cleared first and Drive follows with the sync; without a connection the result says that Drive follows at the next one. |
| R29 | Data import shall list the ZIPs in Drive, newest first, with date, number of records and whether a password is needed, and import them like a file. Signed out, it offers to sign in. A file stays possible without an account. *Now on the Restore tab of Backup ([REQ-IE-2](../importexport/REQ-IE-2.md) R12).* |
| R30 | A ZIP in Drive can be deleted from that list after a question. *Now REQ-IE-2 R12.* |

### Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C22 | Start over, Drive too, ZIP in Drive only | Copy and profile gone, ZIP still there; first launch; after signing in the ZIP imports completely | R23, R25, R27, R29 |
| C23 | Expenses, Drive too, second phone | Expenses gone here, in Drive and on the second phone after its sync; other kinds unchanged | R24 |
| C24 | Switch off | Exactly as before this amendment | R22 |
| C25 | Synced, but no ZIP, switch on | Continue is not possible | R25 |
| C26 | Saved by sync, then back and the switch turned on | No longer saved | R25 |
| C27 | Another phone sent entries this phone has not received | They are in the ZIP | R26 |
| C28 | Connection lost before or while Drive is cleared (Start over) | Nothing removed from this phone; Try again completes it | R28 |
| C29 | Connection lost after the phone was cleared (chosen kinds) | Drive follows at the next sync; the result says so | R28 |
| C30 | After Start over, signing in makes a new copy | The ZIPs are still there | R27 |
| C31 | Upload incomplete, Drive full or content differs | Not counted as saved; the half file is removed | R27 |
| C32 | Import with no ZIP in Drive, signed out, or offline | A calm line each; the file way works | R29 |
| C33 | Deleting a ZIP | Asked first; then gone from the list | R30 |
| C34 | Start over after the home currency was changed, with a budget from before | No budget in any currency | R12 |
| C35 | Start over with a reminder still in the notification list | The reminder is gone | R12 |

### Required verification

- unit tests for R22–R30, with a fake Drive that keeps, loses and changes files · a ZIP round trip through Drive for every kind · every existing test of this requirement unchanged with the switch off · screenshots of each new state in both themes · state matrix with its in-between states · iOS compile · by hand: two phones and one real Drive account.

### Impact

- Screens: Check before clearing, Save, last step, result, Data import. Amended: REQ-SYNC-3 (files in the folder), REQ-IE-1 (source of an import).
- Modules: `core:data` contracts, `feature:sync`, `feature:importexport`, `core:storage` (clearing that is sent to Drive), `app`.
- Stage 3: needed (contracts, data removal, Drive folder).

### Assumptions & sources

| Assumption | Source |
|------------|--------|
| One backup is enough, in Drive or in a file; both are offered | R4, approved earlier |
| The ZIP is kept in the app's hidden Drive folder; the app has no other access | `docs/google_sign_in.md`, AGENTS.md (narrow permission) |
| Start over also deletes the profile copy, because the ZIP holds the profile | R12, R17 |

### Open questions

| Question | Proposed default |
|----------|------------------|
| With chosen kinds, should other phones lose those entries too? | Yes: Drive and all phones stay the same, and the review says so |
