# REQ-IE-2 — Backup

> **Service:** `feature:importexport` · **Screens:** 13 More, 38 Backup (new) · **Priority:** 🔴 Must
> **Status:** ✅ Implemented (approved by the requester) · **Technical design:** [TD-IE-1](../../technical_designs/importexport/TD-IE-1.md)

## Summary

Saving and restoring data shall happen on one Backup page with two tabs. The user sees what a backup holds, chooses a place and presses one button; a restore shows what is new and adds everything or nothing. Every action ends with a clear result.

## Scope

**In scope**
- One Backup row in More, one page with the tabs Back up and Restore, and its result pages
- Saving a checked backup to Google Drive or a file; the last backup and whether anything changed since
- Restoring all or nothing; records on the phone stay
- ZIP as the only file type for backups, locked by the app itself; a password on top is optional
- The path in five Clear data texts

**Out of scope**
- Automatic or scheduled backups and reminders; choosing kinds; replacing or merging single records
- CSV, JSON and PDF as backup files, saved or restored; files of other apps. The CSV of entries in Reports stays
- Everything else in Clear data (its password stays on at first, its backup file stays as it is) and in "Delete the Drive copy" — owned by REQ-MORE-5
- Backups made by Clear data do not change the last-backup line

## Replaces

- "Data export" (sample file names, no amounts, no confirmation) and "Data import" (record by record, so an interruption could leave a part behind).
- Clear data's checked backup to a file or Google Drive (REQ-MORE-5) is the pattern both tabs follow.

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | More shall have one row "Backup" in place of "Data export" and "Data import". It opens one page with the tabs "Back up" and "Restore". |
| R2 | The page shall open on "Back up", and on "Restore" when nothing is recorded on the phone. Until the amounts are known, no tab is chosen and "Counting your records…" is shown; the tab never changes by itself afterwards. |
| R3 | "Back up" shall show the amounts of expenses, repeating bills, plans, loans, shared costs and paybacks, friends and own categories, and that settings and profile are included. The amounts are those the backup will hold. |
| R4 | "Back up" shall show the last backup saved from this page: date, time, place, and whether anything changed since. |
| R5 | One place shall always be chosen, Google Drive or a file: the place used last, otherwise a file. |
| R6 | A main button shall stay at the bottom of "Back up" and name the chosen place. It is off while counting, with nothing recorded, while saving, and while the chosen place cannot be used. |
| R7 | When Google Drive cannot be used, the reason and the one action that solves it shall be shown there. A file shall work without a connection and without an account. |
| R8 | A password shall be offered before saving, off at first. When turned on it is entered twice. It is never stored or logged. |
| R9 | A backup shall count as saved only after it was read back from its place and is the same. Otherwise the reason is shown, nothing half-written is left there, and the last backup stays as it was. |
| R10 | A saved backup shall end on a result with amount, place, file name and whether it has a password. A file can be shared from there. |
| R11 | A backup shall be a ZIP that the app locks itself, with or without a password, so that other apps cannot unzip it. Every installation of the app can open one without a password. The page shall say so and that a password keeps it to the user. |
| R12 | "Restore" shall list the backups in Google Drive, newest first, with date, amount and whether a password is needed, and offer a file: ZIP only. A Drive backup can be deleted after a question. |
| R13 | Before restoring, the page shall show the new records per kind, how many are already on the phone and how many cannot be read. |
| R14 | A record already on the phone shall stay as it is, with everything inside it. A deleted record counts as new. |
| R15 | A restore shall add every new readable record or nothing. The user can stop it; then nothing is changed. |
| R16 | Settings and profile shall be restored only with their switch on. It is on when nothing is recorded on the phone, otherwise off. |
| R17 | A restore shall end on a result with the records added per kind, those already here, and what happened to settings; or on "Nothing was changed" with the reason. |
| R18 | Backups of every earlier version shall be restored. A backup of a newer version is refused with the advice to update the app. |
| R19 | Clear data shall look and behave as before. Its five texts that name "More → Data import" shall name "More → Backup". |
| R20 | All texts shall exist in English, Thai and Burmese and use "record" for one item throughout the page. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | 450 records, Drive chosen, password set | Saved, read back, result shown; the last backup is updated | R3–R6, R8–R10 |
| C2 | No account, no connection, a file chosen, password left off | Saved at the chosen place; opens in the app without a question | R5, R7–R9, R11 |
| C3 | Android's save window closed without a place | Back on the tab; no error, nothing saved | R9 |
| C4 | No free space, or the written file differs | "Couldn't save"; no half file; last backup unchanged | R9 |
| C5 | Drive chosen, signed out, offline, Online mode off or permission missing | Reason and one action; button off; a file can be chosen | R6, R7 |
| C6 | Two different passwords | Saving is not possible | R8 |
| C7 | A record is added after a backup | "Changed since then" | R4 |
| C8 | Nothing recorded | Opens on Restore; the button on Back up is off | R2, R6 |
| C9 | Another ZIP app opens a backup, saved without and with a password | It cannot read any content, not even with the right password | R11 |
| C10 | Backup with 450 records, 40 already here | 410 added, 40 unchanged, result shows both | R13–R15, R17 |
| C11 | The same record was changed on the phone | The phone's version stays | R14 |
| C12 | A plan is here with other items than in the backup | The plan and its items stay; expenses of it that are missing are added | R14 |
| C13 | A record was deleted on the phone | It is new and comes back | R14 |
| C14 | The app is closed, fails or is stopped while restoring | Nothing changed | R15, R17 |
| C15 | 2 of 450 records cannot be read | Named before; the other 448 are handled as in C10 | R13, R15 |
| C16 | Wrong password, damaged or foreign file, a CSV or JSON file, more than 200 MB unpacked | Reason shown; nothing changed; another backup can be chosen | R12, R17 |
| C17 | Every record is already here | "Everything is already here" | R13 |
| C18 | Empty phone / phone with records | Settings switch on / off | R16 |
| C19 | ZIP files of each earlier version, not locked by the app; one of a newer version | Restored; refused with advice | R18 |
| C20 | A Drive backup is deleted; it was the last backup | Gone from the list; the last-backup line goes too | R4, R12 |
| C21 | Clear data, before and after | Same screens and tests, only the path differs | R19 |
| C22 | More | One Backup row; Clear data below it | R1 |
| C23 | Thai, Burmese, 200% text | Complete texts; the button stays in view | R6, R20 |

## Non-functional constraints

- Offline first: every file action works without a connection. 10,000 records: reviewed within 3 seconds and restored within 10 on a mid-range phone, without blocking the screen.
- Privacy: nothing is shown while the app is locked; no password is stored; no file name, account or content is logged; no new permission; no network use for a file.
- Accessibility: rows of at least 56dp, icons 48dp; places are one radio group; tabs are read as tabs; progress and results are announced; at 200% text the page scrolls and the main button stays in view.

## Required verification

- Unit tests for R2–R18 · round trip through the real writer and reader for every kind · a restore broken after each kind leaves the database byte-equal in content · fixtures of earlier versions · Clear data tests unchanged, its screenshots differing only in the path · screenshots of every state in both themes · state matrix with in-between states · iOS compile · on a device: file windows with the PIN lock, one real Drive account.

## Impact

- **Screens:** 13, 37 (one path), 38 new · **Modules:** `app`, `feature:importexport`, `core:data`, `core:storage`
- **REQ-IE-1 (amended):** R1 (file list), R3 (share window), R6, R7, A1–A3 are replaced by this document; R2, R4, R5, R8–R10 stay. Its open questions on partial imports and duplicates are answered: all or nothing, and the record on the phone stays. A damaged row no longer blocks the whole file.
- **REQ-MORE-5:** R29 and R30 move from "Data import" to the Restore tab. **US-IE-1, US-IE-2:** scenarios rewritten for the two tabs.

- **Product documents:** the CSV/JSON export and import in `docs/finance_tracker_product.md`, `docs/project_philosophy.md` and `AGENTS.md` become "ZIP backup; CSV of entries in Reports".

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| The button names the place, so that nothing leaves the phone unnoticed | Philosophy: personal and private |
| One damaged row must not lock the user out of the only backup | Data ownership, `docs/project_philosophy.md` |
| Settings are off by default on a phone in use | What is on the phone stays unless the user chooses otherwise |

## Decided with the approval

- Unreadable records do not block a restore; they are named first and left out.
- The settings switch is off on a phone with records and on when nothing is recorded.
