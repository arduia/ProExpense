# REQ-MORE-5 — Clear data

**Service:** `app` (More), `feature:importexport` · **Priority:** 🔴 Must · **Status:** ✅ Implemented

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
| R11 | The selection shall be cleared completely or not at all. An interrupted Start over is finished at the next start, before anything else is shown. |
| R12 | Start over shall remove all entries, friends, own categories, profile, settings, PIN, Google account and keys, notification choice, drafts, search history and temporary files from the phone, and open the app as on first launch. |
| R13 | The result shall always be shown: what was removed and where the backup is, or that nothing was removed. |
| R14 | Clearing the phone shall turn records sync off and leave the Drive copy unchanged. |
| R15 | Deleting the Drive copy shall be a separate action. It needs a saved file, the PIN and a last step, and leaves the entries on every phone. |
| R16 | After R15, other phones shall stop syncing at their next connection and tell the user. Phones with an earlier app version shall not write the copy again. |
| R17 | A ZIP shall also hold settings (budget, home currency, tax, default category, start of week and month) and the profile (name, picture). Import asks whether to bring these back. |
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
| C11 | The app is closed during Start over | Finished at the next start | R11 |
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
