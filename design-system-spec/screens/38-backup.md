# 38 · Backup

**Flow:** More → Backup · REQ-IE-2  
**Purpose:** Save a checked backup to Google Drive or a file, and bring one back without losing what is on the phone.
**Status:** implemented

---

## States

| State | Shows when | Light | Dark | Implementation |
|---|---|---|---|---|
| Backup · Back up: Opening | the amounts are not known yet, usually too short to see | ![Opening · light](../screenshots/screens/backup-opening-light.png) | ![Opening · dark](../screenshots/screens/backup-opening-dark.png) | `BackupScreenshotTest.opening` |
| Backup · Back up: Google Drive chosen | signed in, and Drive was used last | ![Google Drive chosen · light](../screenshots/screens/backup-ready-drive-light.png) | ![Google Drive chosen · dark](../screenshots/screens/backup-ready-drive-dark.png) | `BackupScreenshotTest.readyDrive` |
| Backup · Back up: First backup, a file | nothing saved from here before | ![First backup, a file · light](../screenshots/screens/backup-first-file-light.png) | ![First backup, a file · dark](../screenshots/screens/backup-first-file-dark.png) | `BackupScreenshotTest.firstFile` |
| Backup · Back up: Nothing changed | the data is the same as in the last backup | ![Nothing changed · light](../screenshots/screens/backup-unchanged-light.png) | ![Nothing changed · dark](../screenshots/screens/backup-unchanged-dark.png) | `BackupScreenshotTest.unchanged` |
| Backup · Back up: Nothing recorded | the count ended with nothing, and the user chose this tab | ![Nothing recorded · light](../screenshots/screens/backup-empty-light.png) | ![Nothing recorded · dark](../screenshots/screens/backup-empty-dark.png) | `BackupScreenshotTest.empty` |
| Backup · Back up: Not signed in | Drive chosen without an account | ![Not signed in · light](../screenshots/screens/backup-signed-out-light.png) | ![Not signed in · dark](../screenshots/screens/backup-signed-out-dark.png) | `BackupScreenshotTest.signedOut` |
| Backup · Back up: No connection | Drive chosen while offline | ![No connection · light](../screenshots/screens/backup-offline-light.png) | ![No connection · dark](../screenshots/screens/backup-offline-dark.png) | `BackupScreenshotTest.offline` |
| Backup · Back up: Online mode off | the user turned Online mode off | ![Online mode off · light](../screenshots/screens/backup-online-off-light.png) | ![Online mode off · dark](../screenshots/screens/backup-online-off-dark.png) | `BackupScreenshotTest.onlineOff` |
| Backup · Back up: Permission needed | Google asks again | ![Permission needed · light](../screenshots/screens/backup-access-light.png) | ![Permission needed · dark](../screenshots/screens/backup-access-dark.png) | `BackupScreenshotTest.access` |
| Backup · Back up: Saving | from the password, or the chosen place, until the check ended | ![Saving · light](../screenshots/screens/backup-saving-light.png) | ![Saving · dark](../screenshots/screens/backup-saving-dark.png) | `BackupScreenshotTest.saving` |
| Backup · Back up: Not saved in Drive | sending or checking failed | ![Not saved in Drive · light](../screenshots/screens/backup-failed-drive-light.png) | ![Not saved in Drive · dark](../screenshots/screens/backup-failed-drive-dark.png) | `BackupScreenshotTest.failedDrive` |
| Backup · Back up: Not saved as a file | writing or checking failed | ![Not saved as a file · light](../screenshots/screens/backup-failed-file-light.png) | ![Not saved as a file · dark](../screenshots/screens/backup-failed-file-dark.png) | `BackupScreenshotTest.failedFile` |
| Protect the backup: Just opened | main button; the password is off at first | ![Just opened · light](../screenshots/screens/protect-off-light.png) | ![Just opened · dark](../screenshots/screens/protect-off-dark.png) | `BackupScreenshotTest.protectOff` |
| Protect the backup: Password turned on | the switch was turned on | ![Password turned on · light](../screenshots/screens/protect-open-light.png) | ![Password turned on · dark](../screenshots/screens/protect-open-dark.png) | `BackupScreenshotTest.protectOpen` |
| Protect the backup: Not the same | both filled and different, after typing ended | ![Not the same · light](../screenshots/screens/protect-mismatch-light.png) | ![Not the same · dark](../screenshots/screens/protect-mismatch-dark.png) | `BackupScreenshotTest.protectMismatch` |
| Protect the backup: Ready | both are the same | ![Ready · light](../screenshots/screens/protect-ready-light.png) | ![Ready · dark](../screenshots/screens/protect-ready-dark.png) | `BackupScreenshotTest.protectReady` |
| Backup saved: In Google Drive | read back and the same | ![In Google Drive · light](../screenshots/screens/saved-drive-light.png) | ![In Google Drive · dark](../screenshots/screens/saved-drive-dark.png) | `BackupScreenshotTest.savedDrive` |
| Backup saved: As a file | read back and the same | ![As a file · light](../screenshots/screens/saved-file-light.png) | ![As a file · dark](../screenshots/screens/saved-file-dark.png) | `BackupScreenshotTest.savedFile` |
| Backup · Restore: Backups in Drive | Drive answered with backups | ![Backups in Drive · light](../screenshots/screens/restore-list-light.png) | ![Backups in Drive · dark](../screenshots/screens/restore-list-dark.png) | `RestoreScreenshotTest.list` |
| Backup · Restore: Looking | until Drive answers | ![Looking · light](../screenshots/screens/restore-looking-light.png) | ![Looking · dark](../screenshots/screens/restore-looking-dark.png) | `RestoreScreenshotTest.looking` |
| Backup · Restore: None | Drive answered: empty | ![None · light](../screenshots/screens/restore-none-light.png) | ![None · dark](../screenshots/screens/restore-none-dark.png) | `RestoreScreenshotTest.none` |
| Backup · Restore: Not signed in | no account | ![Not signed in · light](../screenshots/screens/restore-signed-out-light.png) | ![Not signed in · dark](../screenshots/screens/restore-signed-out-dark.png) | `RestoreScreenshotTest.signedOut` |
| Backup · Restore: No connection | offline; the same form with "Google Drive didn’t answer" for any other error | ![No connection · light](../screenshots/screens/restore-offline-light.png) | ![No connection · dark](../screenshots/screens/restore-offline-dark.png) | `RestoreScreenshotTest.offline` |
| Backup · Restore: Online mode off | the user turned it off | ![Online mode off · light](../screenshots/screens/restore-online-off-light.png) | ![Online mode off · dark](../screenshots/screens/restore-online-off-dark.png) | `RestoreScreenshotTest.onlineOff` |
| Backup · Restore: Permission needed | Google asks again | ![Permission needed · light](../screenshots/screens/restore-access-light.png) | ![Permission needed · dark](../screenshots/screens/restore-access-dark.png) | `RestoreScreenshotTest.access` |
| Backup · Restore: Getting a backup | after a tap | ![Getting a backup · light](../screenshots/screens/restore-getting-light.png) | ![Getting a backup · dark](../screenshots/screens/restore-getting-dark.png) | `RestoreScreenshotTest.getting` |
| Backup · Restore: Not received | fetching failed; the same form when deleting failed | ![Not received · light](../screenshots/screens/restore-not-received-light.png) | ![Not received · dark](../screenshots/screens/restore-not-received-dark.png) | `RestoreScreenshotTest.notReceived` |
| Backup · Restore: Delete a backup | trash icon | ![Delete a backup · light](../screenshots/screens/restore-delete-light.png) | ![Delete a backup · dark](../screenshots/screens/restore-delete-dark.png) | `RestoreScreenshotTest.delete` |
| Restore a backup: Password needed | the backup has one | ![Password needed · light](../screenshots/screens/review-password-light.png) | ![Password needed · dark](../screenshots/screens/review-password-dark.png) | `RestoreScreenshotTest.password` |
| Restore a backup: Wrong password | the password does not open it | ![Wrong password · light](../screenshots/screens/review-wrong-password-light.png) | ![Wrong password · dark](../screenshots/screens/review-wrong-password-dark.png) | `RestoreScreenshotTest.wrongPassword` |
| Restore a backup: Reading | while opening and comparing | ![Reading · light](../screenshots/screens/review-reading-light.png) | ![Reading · dark](../screenshots/screens/review-reading-dark.png) | `RestoreScreenshotTest.reading` |
| Restore a backup: Can’t be read | damaged, foreign, not a ZIP, or larger than 200 MB unpacked | ![Can’t be read · light](../screenshots/screens/review-unreadable-light.png) | ![Can’t be read · dark](../screenshots/screens/review-unreadable-dark.png) | `RestoreScreenshotTest.unreadable` |
| Restore a backup: Newer app | made by a newer version | ![Newer app · light](../screenshots/screens/review-newer-app-light.png) | ![Newer app · dark](../screenshots/screens/review-newer-app-dark.png) | `RestoreScreenshotTest.newerApp` |
| Restore a backup: What is new | some records are new | ![What is new · light](../screenshots/screens/review-new-light.png) | ![What is new · dark](../screenshots/screens/review-new-dark.png) | `RestoreScreenshotTest.new` |
| Restore a backup: Empty phone | nothing is recorded here | ![Empty phone · light](../screenshots/screens/review-empty-phone-light.png) | ![Empty phone · dark](../screenshots/screens/review-empty-phone-dark.png) | `RestoreScreenshotTest.emptyPhone` |
| Restore a backup: Some can’t be read | the file holds damaged records | ![Some can’t be read · light](../screenshots/screens/review-some-unreadable-light.png) | ![Some can’t be read · dark](../screenshots/screens/review-some-unreadable-dark.png) | `RestoreScreenshotTest.someUnreadable` |
| Restore a backup: Nothing new | every record is here | ![Nothing new · light](../screenshots/screens/review-nothing-new-light.png) | ![Nothing new · dark](../screenshots/screens/review-nothing-new-dark.png) | `RestoreScreenshotTest.nothingNew` |
| Restore a backup: Nothing new, settings on | the switch was turned on | ![Nothing new, settings on · light](../screenshots/screens/review-settings-only-light.png) | ![Nothing new, settings on · dark](../screenshots/screens/review-settings-only-dark.png) | `RestoreScreenshotTest.settingsOnly` |
| Restore a backup: Restoring | while writing | ![Restoring · light](../screenshots/screens/restoring-light.png) | ![Restoring · dark](../screenshots/screens/restoring-dark.png) | `RestoreScreenshotTest.restoring` |
| Restored · Not restored: Restored | all was written | ![Restored · light](../screenshots/screens/restored-light.png) | ![Restored · dark](../screenshots/screens/restored-dark.png) | `RestoreScreenshotTest.restored` |
| Restored · Not restored: Restored with settings | the switch was on | ![Restored with settings · light](../screenshots/screens/restored-settings-light.png) | ![Restored with settings · dark](../screenshots/screens/restored-settings-dark.png) | `RestoreScreenshotTest.restoredSettings` |
| Restored · Not restored: Failed | writing failed; all was taken back | ![Failed · light](../screenshots/screens/not-restored-failed-light.png) | ![Failed · dark](../screenshots/screens/not-restored-failed-dark.png) | `RestoreScreenshotTest.failed` |
| Restored · Not restored: Stopped | the user stopped | ![Stopped · light](../screenshots/screens/not-restored-stopped-light.png) | ![Stopped · dark](../screenshots/screens/not-restored-stopped-dark.png) | `RestoreScreenshotTest.stopped` |

## Behavior & interactions

- **Backup · Back up.** Entered from: More; the Restore tab · On-screen back → More · System back → More
  - Opening: Never shows: a chosen tab that changes by itself; "Nothing to back up yet"; A tab can be tapped at once
  - Google Drive chosen: A place → only the choice and the button text change; nothing is sent; Back up to Google Drive → password sheet; Restore tab → the other tab, a running save goes on
  - First backup, a file: Back up to a file → password sheet; Works offline and without an account
  - Nothing changed: The button stays on: a second copy is allowed
  - Nothing recorded: The button is off; the text points to Restore; Never shows: this page before the count ended
  - Not signed in: Continue with Google → Google's window, then ready; A file can always be chosen
  - No connection: Try again → asks Drive again; the choice stays; Never shows: an active main button
  - Online mode off: Open Cloud sync → its page; back returns here
  - Permission needed: Allow access → Google's window
  - Saving: Button off and ringing; tabs and back work, saving goes on; Never shows: "saved" before the backup was read back
  - Not saved in Drive: Try again → same backup, no new password; The last backup stays as it was; nothing half-written stays in Drive
  - Not saved as a file: Try again → Android's save window
- **Protect the backup.** Entered from: Back up · On-screen back → Back up · System back → Back up, nothing saved
  - Just opened: Save to Google Drive → saving; the app locks the backup itself; Switch on → the two fields appear; Cancel, back, outside → nothing saved
  - Password turned on: First field focused, keyboard open; Switch off → the fields go away and saving is possible again
  - Not the same: Never shows: the error while the second password is still being typed
  - Ready: Save to Google Drive → saving; Choose where to save → Android's window; closing it returns here to the tab, without an error
- **Backup saved.** Entered from: a finished save · On-screen back → Back up · System back → Back up
  - In Google Drive: Done → Back up tab with the new last backup
  - As a file: Share the file → Android's share window; the page stays
- **Backup · Restore.** Entered from: the tab; first tab when nothing is recorded · On-screen back → More · System back → More
  - Backups in Drive: A backup → is fetched, then opened; Trash → question first; Choose a file → Android's window
  - Looking: Never shows: "No backup yet", or the list of another account
  - None: The text points to Back up
  - Not signed in: Continue with Google → list
  - No connection: Try again → looking
  - Online mode off: Open Cloud sync
  - Permission needed: Allow access
  - Getting a backup: Ring in its row; the others wait; Never shows: the review of the backup opened before
  - Not received: A tap tries again
  - Delete a backup: Delete backup → ring, then the list without it. Not reversible; Keep it, back, outside → list
- **Restore a backup.** Entered from: Restore · On-screen back → Restore · System back → Restore
  - Password needed: Field focused; Open → reading
  - Wrong password: The text stays and can be corrected
  - Reading: Back stops it; Never shows: "can’t be read" before the end
  - Can’t be read: Choose another backup → Restore
  - Newer app: Advice to update; nothing is read
  - What is new: Settings switch, off here; Restore 410 records → restoring
  - Empty phone: The switch is on; the user can turn it off
  - Some can’t be read: Named with their kind before anything is written
  - Nothing new: Done → Restore
  - Nothing new, settings on: Restore settings → restoring
  - Restoring: Stop → "Nothing was changed"; No back control; system back does nothing; Never shows: the review with old amounts
- **Restored · Not restored.** Entered from: Restore a backup · On-screen back → More; from "Not restored" → the review · System back → the same
  - Restored: Done → More; new records are in Journal, plans and people at once
  - Restored with settings: Currency, budget, name and picture change at once
  - Failed: Try again → restoring; Choose another backup → Restore
  - Stopped: Back to the backup → the review
- **Scroll:** the page scrolls, the buttons below it stay in reach.

## Component composition

### Backup · Back up

| Element | Component |
|---|---|
| Tabs | `SegmentedToggle`: white pill container, chosen tab filled with ink (light in dark theme), 44dp high |
| Last backup | card row · blue tile with a check (note icon when none) · date, time and place · "Changed since then" or "Nothing changed since then" |
| In this backup | mono blue label; one card with eight compact rows, amounts in mono at the right; no taps |
| Back up to | one card, two rows of at least 56dp: white tile with the Drive logo, blue tile with the note icon; 22dp radio mark at the right, filled blue when chosen; reason and one outlined button below the row they concern |
| Main button | 52dp blue, pinned below the scrolling page, names the place; pale when off; ring and "Saving and checking…" while saving |

### Protect the backup

| Element | Component |
|---|---|
| Sheet | `ProtectFileSheet` with its switch off at first here; title "Protect the backup"; one line that says who can open it |
| Fields | two 52dp fields with an eye button; blue border when focused, red with a line below when different |
| Note | blue note: keep the password safe; only with the switch on |
| Buttons | blue action, outlined Cancel |

### Backup saved

| Element | Component |
|---|---|
| Message | `ProMessageState`: 72dp blue disc with a check, title, one line; announced |
| Place | card row with the file name in mono, green "Saved" pill, and "Only Pro Expense can open it" or the line about the password |
| Buttons | blue Done pinned below; outlined Share only for a file |

### Backup · Restore

| Element | Component |
|---|---|
| Backup row | white tile with the Drive logo · date and time · amount and "with a password" · trash icon with a 48dp target |
| File row | blue tile with the note icon · chevron |
| Note | blue note "Your records stay"; no main button on this tab |

### Restore a backup

| Element | Component |
|---|---|
| Source | card row: Drive logo or note icon, date or file name, how it was opened |
| New from this backup | the same rows as on Back up, with a plus |
| Notes | blue: how many are already here; yellow: which can’t be read; red: the file can’t be read |
| Settings | card with title, what it contains, what it does now, and a switch |
| Main button | blue, pinned, with the amount; outlined Stop while restoring |

### Restored · Not restored

| Element | Component |
|---|---|
| Message | `ProMessageState` with a check, or a warning icon |
| Amounts | the same rows with a plus, then "Already on this phone" and "Settings and profile" |
| Buttons | blue, pinned |

## Tokens

Colours, type, spacing, shapes and motion from `ProExpenseTheme`; no new token.

## Edge states

| Case | Behaviour |
|---|---|
| Small, short or split window | The page scrolls between the header and the pinned button; every row stays reachable |
| Large text (130%, 200%) | Rows and buttons grow, titles wrap, the button stays in view; the password sheet scrolls |
| Tablet, landscape | Cards and the button keep the reading width of every page of More, centred |
| Long account name | One line, shortened at the end; the radio mark never moves |
| 10,000 records and more | Amounts with digit grouping, right-aligned |
| One record | "1 record" in every text with an amount |
| A kind without new records | Shown as 0, so the list always has the same order |
| Several damaged kinds | One line per kind in the yellow note |
| The backup fetched from Drive disappeared meanwhile | "Couldn't get this backup" in its row |
| Rotation, dark mode change, app lock, Android's file window in front | The page, its tab and a running save or restore stay |
| App closed while saving | Nothing half-written counts as a backup; the last backup is unchanged |
| App closed while restoring | Nothing was changed; the next start shows Home |

## Annotations

Markers: `backup-ready-drive-annotated.png`, `protect-off-annotated.png`, `restore-list-annotated.png`, `review-new-annotated.png`, `restoring-annotated.png`.

### ① Last backup: what counts
- **Concern:** rule · state · **Requirement:** R4, R9, C7, C20
- **What happens:** When a backup of this page was read back from its place → date, amount and place are remembered on this phone. When any record, setting or the profile changes afterwards → "Changed since then". When its Drive copy is deleted on the Restore tab → "No backup yet". A backup made in Clear data never changes this line.

### ② Amounts: what they are
- **Concern:** state · **Requirement:** R3
- **What happens:** When a record is added, also by sync → the amount follows. When a save starts → the backup holds what is recorded at that moment.

### ③ Place: no surprise upload
- **Concern:** privacy · **Requirement:** R5–R7, C2, C5
- **What happens:** When a place is tapped → only the choice changes. When the chosen place cannot be used → the choice stays and the button is off; the app never switches the place by itself.

### ④ Main button: double taps and leaving
- **Concern:** behaviour · **Requirement:** R6, R9
- **What happens:** When tapped twice → one sheet. When the user leaves while saving → saving goes on and the result waits on this page. When everything is unchanged → a second copy can be saved.

### ⑤ Password switch: off at first, every time
- **Concern:** rule · privacy · **Requirement:** R8, R11
- **What happens:** When the sheet opens → the switch is off. When it is turned on → two fields, the first focused. The password is never stored, so nobody can recover it.

### ⑥ Save: the app's own lock
- **Concern:** privacy · **Requirement:** R11, C9
- **What happens:** When a backup is saved → the app locks the ZIP itself, with or without a password. When another app tries to unzip it → it cannot read any content. When someone opens it in Pro Expense → it opens unless it has a password.

### ⑦ A backup in Drive
- **Concern:** failure · **Requirement:** R12, C16
- **What happens:** When tapped → it is fetched and opened on this phone; other taps wait. When the account changes → the former list disappears at once.

### ⑧ Trash
- **Concern:** behaviour · **Requirement:** R12, C20
- **What happens:** When confirmed → it is deleted in Drive for good and cannot be brought back. When deleting fails → the row stays with the reason.

### ⑨ Choose a file: what can be opened
- **Concern:** edge case · **Requirement:** R12, R18, C16, C19
- **What happens:** When the file is a ZIP of this or an earlier version → it opens. When it is a CSV, a JSON, something else, or unpacks to more than 200 MB → "This file can't be read", nothing is changed.

### ⑩ New from this backup: what counts as new
- **Concern:** rule · **Requirement:** R13, R14, C10–C13, C15
- **What happens:** When a record is on this phone → it is not counted and stays as it is, even if it differs. When it was deleted here → it counts as new and comes back.

### ⑪ Settings switch
- **Concern:** rule · **Requirement:** R16, C18
- **What happens:** When nothing is recorded on the phone → on, otherwise off. When on → currency, budget, tax, name and picture are replaced. The PIN is never part of a backup.

### ⑫ Restore: all or nothing
- **Concern:** failure · **Requirement:** R15, R17, C14
- **What happens:** When anything fails → no record of this backup is added. When records arrived by sync since the review → they are compared again and stay.

### ⑬ Stop
- **Concern:** behaviour · **Requirement:** R15, C14
- **What happens:** When tapped → nothing is changed. When everything was already written → "Restored" is shown. Back does nothing while restoring.
