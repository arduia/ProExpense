# 37 · Clear data

**Flow:** More → Clear data; More → Cloud sync → Delete the Drive copy; More → Data Import · REQ-MORE-5  
**Purpose:** Clear all or some data on this phone, or the copy in Google Drive, only after a checked backup.
**Status:** implemented (REQ-MORE-5)

---

## States

| State | Shows when | Light | Dark | Implementation |
|---|---|---|---|---|
| Clear data: Loading | the amounts are being counted | ![Loading · light](../screenshots/screens/clear-data-loading-light.png) | ![Loading · dark](../screenshots/screens/clear-data-loading-dark.png) | `ClearDataScreenshotTest.choose_loading` `ClearDataScreenshotTest.choose_loading_dark` |
| Clear data: Nothing ticked | the screen opens. Nothing is ticked for the user | ![Nothing ticked · light](../screenshots/screens/clear-data-nothing-ticked-light.png) | ![Nothing ticked · dark](../screenshots/screens/clear-data-nothing-ticked-dark.png) | `ClearDataScreenshotTest.choose_nothingTicked` `ClearDataScreenshotTest.choose_nothingTicked_dark` |
| Clear data: Ticked | one or more rows are ticked | ![Ticked · light](../screenshots/screens/clear-data-ticked-light.png) | ![Ticked · dark](../screenshots/screens/clear-data-ticked-dark.png) | `ClearDataScreenshotTest.choose_ticked` `ClearDataScreenshotTest.choose_ticked_dark` |
| Clear data: Nothing recorded | the count ended and there are no entries | ![Nothing recorded · light](../screenshots/screens/clear-data-empty-light.png) | ![Nothing recorded · dark](../screenshots/screens/clear-data-empty-dark.png) | `ClearDataScreenshotTest.choose_empty` `ClearDataScreenshotTest.choose_empty_dark` |
| Check before clearing: Some data | rows were ticked | ![Some data · light](../screenshots/screens/clear-review-some-light.png) | ![Some data · dark](../screenshots/screens/clear-review-some-dark.png) | `ClearDataScreenshotTest.review_some` `ClearDataScreenshotTest.review_some_dark` |
| Check before clearing: Start over | Start over was tapped | ![Start over · light](../screenshots/screens/clear-review-start-over-light.png) | ![Start over · dark](../screenshots/screens/clear-review-start-over-dark.png) | `ClearDataScreenshotTest.review_startOver` `ClearDataScreenshotTest.review_startOver_dark` |
| Save your data first: Not saved yet | signed in, changes are waiting | ![Not saved yet · light](../screenshots/screens/clear-save-locked-light.png) | ![Not saved yet · dark](../screenshots/screens/clear-save-locked-dark.png) | `ClearSaveScreenshotTest.save_locked` `ClearSaveScreenshotTest.save_locked_dark` |
| Save your data first: Not signed in | no Google account | ![Not signed in · light](../screenshots/screens/clear-save-signed-out-light.png) | ![Not signed in · dark](../screenshots/screens/clear-save-signed-out-dark.png) | `ClearSaveScreenshotTest.save_signedOut` `ClearSaveScreenshotTest.save_signedOut_dark` |
| Save your data first: Records not kept in Drive | signed in, but Records is off in Cloud sync | ![Records not kept in Drive · light](../screenshots/screens/clear-save-records-off-light.png) | ![Records not kept in Drive · dark](../screenshots/screens/clear-save-records-off-dark.png) | `ClearSaveScreenshotTest.save_recordsOff` `ClearSaveScreenshotTest.save_recordsOff_dark` |
| Save your data first: Permission needed | Google asks again | ![Permission needed · light](../screenshots/screens/clear-save-access-light.png) | ![Permission needed · dark](../screenshots/screens/clear-save-access-dark.png) | `ClearSaveScreenshotTest.save_access` `ClearSaveScreenshotTest.save_access_dark` |
| Save your data first: Online mode off | the user turned Online mode off | ![Online mode off · light](../screenshots/screens/clear-save-paused-light.png) | ![Online mode off · dark](../screenshots/screens/clear-save-paused-dark.png) | `ClearSaveScreenshotTest.save_paused` `ClearSaveScreenshotTest.save_paused_dark` |
| Save your data first: No connection | the phone is offline | ![No connection · light](../screenshots/screens/clear-save-offline-light.png) | ![No connection · dark](../screenshots/screens/clear-save-offline-dark.png) | `ClearSaveScreenshotTest.save_offline` `ClearSaveScreenshotTest.save_offline_dark` |
| Save your data first: Saving | a save is running | ![Saving · light](../screenshots/screens/clear-save-saving-light.png) | ![Saving · dark](../screenshots/screens/clear-save-saving-dark.png) | `ClearSaveScreenshotTest.save_saving` `ClearSaveScreenshotTest.save_saving_dark` |
| Save your data first: Saved in Drive | everything arrived and was checked | ![Saved in Drive · light](../screenshots/screens/clear-save-drive-saved-light.png) | ![Saved in Drive · dark](../screenshots/screens/clear-save-drive-saved-dark.png) | `ClearSaveScreenshotTest.save_inDrive` `ClearSaveScreenshotTest.save_inDrive_dark` |
| Save your data first: Saved in both | both checks passed | ![Saved in both · light](../screenshots/screens/clear-save-both-saved-light.png) | ![Saved in both · dark](../screenshots/screens/clear-save-both-saved-dark.png) | `ClearSaveScreenshotTest.save_both` `ClearSaveScreenshotTest.save_both_dark` |
| Save your data first: Changed after saving | an entry or setting changed after the save | ![Changed after saving · light](../screenshots/screens/clear-save-changed-light.png) | ![Changed after saving · dark](../screenshots/screens/clear-save-changed-dark.png) | `ClearSaveScreenshotTest.save_changed` `ClearSaveScreenshotTest.save_changed_dark` |
| Save your data first: Drive failed | the sync ended with an error, or a file is damaged | ![Drive failed · light](../screenshots/screens/clear-save-drive-failed-light.png) | ![Drive failed · dark](../screenshots/screens/clear-save-drive-failed-dark.png) | `ClearSaveScreenshotTest.save_driveFailed` `ClearSaveScreenshotTest.save_driveFailed_dark` |
| Save your data first: File failed | the file could not be written, or differs from the original | ![File failed · light](../screenshots/screens/clear-save-file-failed-light.png) | ![File failed · dark](../screenshots/screens/clear-save-file-failed-dark.png) | `ClearSaveScreenshotTest.save_fileFailed` `ClearSaveScreenshotTest.save_fileFailed_dark` |
| Protect the file: Password on | the sheet opens; the first field is active and the keyboard is up | ![Password on · light](../screenshots/screens/clear-password-main-light.png) | ![Password on · dark](../screenshots/screens/clear-password-main-dark.png) | `ClearSaveScreenshotTest.password_main` `ClearSaveScreenshotTest.password_main_dark` |
| Protect the file: Not the same | the two entries differ, after leaving the second field | ![Not the same · light](../screenshots/screens/clear-password-different-light.png) | ![Not the same · dark](../screenshots/screens/clear-password-different-dark.png) | `ClearSaveScreenshotTest.password_different` `ClearSaveScreenshotTest.password_different_dark` |
| Protect the file: Without password | the switch is turned off | ![Without password · light](../screenshots/screens/clear-password-none-light.png) | ![Without password · dark](../screenshots/screens/clear-password-none-dark.png) | `ClearSaveScreenshotTest.password_none` `ClearSaveScreenshotTest.password_none_dark` |
| Confirm your PIN: Entry | a PIN is set | ![Entry · light](../screenshots/screens/clear-pin-entry-light.png) | ![Entry · dark](../screenshots/screens/clear-pin-entry-dark.png) | `ClearDataScreenshotTest.pin_entry` `ClearDataScreenshotTest.pin_entry_dark` |
| Confirm your PIN: Wrong | the PIN is not correct | ![Wrong · light](../screenshots/screens/clear-pin-wrong-light.png) | ![Wrong · dark](../screenshots/screens/clear-pin-wrong-dark.png) | `ClearDataScreenshotTest.pin_wrong` `ClearDataScreenshotTest.pin_wrong_dark` |
| Clear now?: Some data | rows were ticked | ![Some data · light](../screenshots/screens/clear-confirm-some-light.png) | ![Some data · dark](../screenshots/screens/clear-confirm-some-dark.png) | `ClearDataScreenshotTest.confirm_some` `ClearDataScreenshotTest.confirm_some_dark` |
| Clear now?: Start over | everything, saved in both places | ![Start over · light](../screenshots/screens/clear-confirm-start-over-light.png) | ![Start over · dark](../screenshots/screens/clear-confirm-start-over-dark.png) | `ClearDataScreenshotTest.confirm_startOver` `ClearDataScreenshotTest.confirm_startOver_dark` |
| Clear now?: Start over, only in Drive | saved only in Drive, a Drive PIN is set, the profile copy is off | ![Start over, only in Drive · light](../screenshots/screens/clear-confirm-drive-only-light.png) | ![Start over, only in Drive · dark](../screenshots/screens/clear-confirm-drive-only-dark.png) | `ClearDataScreenshotTest.confirm_onlyInDrive` `ClearDataScreenshotTest.confirm_onlyInDrive_dark` |
| Clear now?: Clearing | clearing runs | ![Clearing · light](../screenshots/screens/clear-confirm-working-light.png) | ![Clearing · dark](../screenshots/screens/clear-confirm-working-dark.png) | `ClearDataScreenshotTest.confirm_working` `ClearDataScreenshotTest.confirm_working_dark` |
| Result: Cleared | clearing ended | ![Cleared · light](../screenshots/screens/clear-result-some-light.png) | ![Cleared · dark](../screenshots/screens/clear-result-some-dark.png) | `ClearDataScreenshotTest.result_some` `ClearDataScreenshotTest.result_some_dark` |
| Result: Started over | everything was removed | ![Started over · light](../screenshots/screens/clear-result-start-over-light.png) | ![Started over · dark](../screenshots/screens/clear-result-start-over-dark.png) | `ClearDataScreenshotTest.result_startOver` `ClearDataScreenshotTest.result_startOver_dark` |
| Result: Nothing removed | an error stopped the clearing; all entries are still there | ![Nothing removed · light](../screenshots/screens/clear-result-failed-light.png) | ![Nothing removed · dark](../screenshots/screens/clear-result-failed-dark.png) | `ClearDataScreenshotTest.result_failed` `ClearDataScreenshotTest.result_failed_dark` |
| Result: Finishing up | the app was closed during Start over and opens again | ![Finishing up · light](../screenshots/screens/clear-result-finishing-light.png) | ![Finishing up · dark](../screenshots/screens/clear-result-finishing-dark.png) | `ClearDataScreenshotTest.result_finishing` `ClearDataScreenshotTest.result_finishing_dark` |
| Cloud sync: New row | Records is on | ![New row · light](../screenshots/screens/cloud-sync-delete-row-light.png) | ![New row · dark](../screenshots/screens/cloud-sync-delete-row-dark.png) | `GoogleDriveScreenshotTest.on` `GoogleDriveScreenshotTest.on_dark` |
| Cloud sync: Deleted from another phone | this phone connects after the copy was deleted elsewhere | ![Deleted from another phone · light](../screenshots/screens/cloud-sync-copy-deleted-light.png) | ![Deleted from another phone · dark](../screenshots/screens/cloud-sync-copy-deleted-dark.png) | `GoogleDriveScreenshotTest.copyDeleted` `GoogleDriveScreenshotTest.copyDeleted_dark` |
| Delete the Drive copy: No file yet | no checked file exists | ![No file yet · light](../screenshots/screens/drive-delete-locked-light.png) | ![No file yet · dark](../screenshots/screens/drive-delete-locked-dark.png) | `DriveCopyScreenshotTest.locked` `DriveCopyScreenshotTest.locked_dark` |
| Delete the Drive copy: No connection | Drive cannot be reached | ![No connection · light](../screenshots/screens/drive-delete-offline-light.png) | ![No connection · dark](../screenshots/screens/drive-delete-offline-dark.png) | `DriveCopyScreenshotTest.offline` `DriveCopyScreenshotTest.offline_dark` |
| Delete the Drive copy: Ready | a file was saved and checked | ![Ready · light](../screenshots/screens/drive-delete-ready-light.png) | ![Ready · dark](../screenshots/screens/drive-delete-ready-dark.png) | `DriveCopyScreenshotTest.ready` `DriveCopyScreenshotTest.ready_dark` |
| Delete the Drive copy: Question | the PIN was correct | ![Question · light](../screenshots/screens/drive-delete-confirm-light.png) | ![Question · dark](../screenshots/screens/drive-delete-confirm-dark.png) | `DriveCopyScreenshotTest.question` `DriveCopyScreenshotTest.question_dark` |
| Delete the Drive copy: Deleting | deletion runs | ![Deleting · light](../screenshots/screens/drive-delete-working-light.png) | ![Deleting · dark](../screenshots/screens/drive-delete-working-dark.png) | `DriveCopyScreenshotTest.working` `DriveCopyScreenshotTest.working_dark` |
| Delete the Drive copy: Deleted | all record files are gone | ![Deleted · light](../screenshots/screens/drive-delete-done-light.png) | ![Deleted · dark](../screenshots/screens/drive-delete-done-dark.png) | `DriveCopyScreenshotTest.done` `DriveCopyScreenshotTest.done_dark` |
| Delete the Drive copy: Not finished | the connection was lost halfway | ![Not finished · light](../screenshots/screens/drive-delete-failed-light.png) | ![Not finished · dark](../screenshots/screens/drive-delete-failed-dark.png) | `DriveCopyScreenshotTest.notFinished` `DriveCopyScreenshotTest.notFinished_dark` |
| Data Import: Reading | a file was chosen | ![Reading · light](../screenshots/screens/data-import-reading-light.png) | ![Reading · dark](../screenshots/screens/data-import-reading-dark.png) | `MoreScreenshotTest.more_import_reading` `MoreScreenshotTest.more_import_reading_dark` |
| Data Import: With settings | the file holds settings and a profile | ![With settings · light](../screenshots/screens/data-import-full-light.png) | ![With settings · dark](../screenshots/screens/data-import-full-dark.png) | `MoreScreenshotTest.more_import_full` `MoreScreenshotTest.more_import_full_dark` |
| Data Import: Without settings | the switch is off | ![Without settings · light](../screenshots/screens/data-import-settings-off-light.png) | ![Without settings · dark](../screenshots/screens/data-import-settings-off-dark.png) | `MoreScreenshotTest.more_import_settings_off` `MoreScreenshotTest.more_import_settings_off_dark` |

## Behavior & interactions

- **Clear data.** Entered from: More (1) · On-screen and system back → More
  - Loading: never shows “Nothing recorded yet” before the amounts are known
  - Nothing ticked: never shows a choice without entries
- **Check before clearing.** Entered from: Clear data (2) · Back → Clear data, choices kept
- **Save your data first.** Entered from: Check before clearing (3) · Back → Check before clearing. A valid save is kept
  - Not saved yet: never shows an active Continue without a checked backup
  - Saving: never shows “Saved” before the check ended
  - Changed after saving: never shows an active Continue
- **Protect the file.** Entered from: Save a file (4) · Back, tap outside, Cancel → Save your data first; nothing is saved
  - Not the same: never shows the error while the user is still typing the second password
- **Confirm your PIN.** Entered from: Continue (5), only when an app PIN is set · Back → Save your data first
- **Clear now?.** Entered from: PIN (6), or Save when no PIN is set · Back → Save your data first
  - Clearing: never shows an empty Home, or “Cleared” too early
- **Result.** Entered from: Clear (7) · Back → More, or the first launch after Start over
  - Finishing up: never shows Home or the PIN screen with half-cleared data
- **Cloud sync.** Entered from: More, or the cloud on Home ([36](36-cloud-sync-status.md)) · Back → where it was opened
  - Deleted from another phone: never shows removed entries on this phone
- **Delete the Drive copy.** Entered from: Cloud sync (10), also above Home · Back → Cloud sync
  - Deleting: never shows “Deleted” before Drive confirmed the last file
- **Data Import.** Entered from: More (9) · Back → More, nothing imported
  - Reading: never shows an error before the reading ended
- **Scroll:** the content scrolls; the buttons stay in reach.

## Component composition

### Clear data

| Element | Component |
|---|---|
| Header | `ProFlatHeader`: 44dp back tile, small mono line above, 22sp title, thin line below |
| Start over | `ProCard` row: blue 40dp tile with the refresh icon, title, one line, chevron. Not red: it only opens the next screen |
| Choices | `ProCard` row: title, amount in 12sp grey, 22dp checkbox right; ticked = filled blue with a white check |
| Section label | uppercase mono blue: “Or choose what to clear” |
| Loading lines | grey bars in place of the amounts; checkbox at 42% |
| Bottom buttons | `ProButton` large, pinned below the scrolling content: blue **Review**, off until something is ticked |

### Check before clearing

| Element | Component |
|---|---|
| Header | `ProFlatHeader`: 44dp back tile, small mono line above, 22sp title, thin line below |
| Lists | three `ProCard` lists with mono blue labels: Removed from this phone, Stays, Google Drive; amounts in mono on the right |
| Google Drive row | white 40dp tile with the Drive logo. Shown only when signed in |
| Bottom buttons | `ProButton` large, pinned below the scrolling content: blue **Continue**, white outlined **Keep my data** |

### Save your data first

| Element | Component |
|---|---|
| Header | `ProFlatHeader`: 44dp back tile, small mono line above, 22sp title, thin line below |
| Message on top | `ProNoteBox`: calm blue; yellow only for “changed after it was saved” |
| Place card (new, shared) | `ProCard` with a row (40dp tile, name, one line) and, below a thin line, the reason and **one** button of 48dp. Drive tile: white with logo; file tile: blue with the note icon |
| Saved | green `ProStatePill` with a check, right in the row; the button goes away |
| Main button | blue on the way that works now; the other one is outlined |
| Saving | small ring and “Saving and checking…” in blue instead of the button |
| Bottom buttons | `ProButton` large, pinned below the scrolling content: blue **Continue**, off until one place is saved |

### Protect the file

| Element | Component |
|---|---|
| Sheet | `ProBottomSheetHost` with a 22sp title and one line |
| Switch | `ProSwitchItem` “Use a password · Recommended”, on by default |
| Fields | two 52dp fields with dots and an eye button; error text below in red |
| Warning | yellow `ProNoteBox` |
| Buttons | blue **Choose where to save**, white **Cancel** |

### Confirm your PIN

| Element | Component |
|---|---|
| Screen | the existing `PinVerifyFlow`, unchanged; only the line “Enter your app PIN to clear data” is new |

### Clear now?

| Element | Component |
|---|---|
| Header | `ProFlatHeader`: 44dp back tile, small mono line above, 22sp title, thin line below |
| Removed | `ProCard` rows with the amount in the title |
| To get it back | only the places that were really saved, each with its way in the app |
| Not in the backup | yellow `ProNoteBox`; only what is really missing |
| Bottom buttons | `ProButton` large, pinned below the scrolling content: red **Clear** or **Start over**, white **Keep my data** |
| Clearing | `ProLoadingMessage`; the buttons are gone |

### Result

| Element | Component |
|---|---|
| Message | `ProMessageState`: 72dp blue circle with icon, bold title, one or two lines |
| Backup card | where the backup is, only the places that were saved |
| Bottom buttons | `ProButton` large, pinned below the scrolling content: blue main button; white **Close** when it failed |

### Cloud sync

| Element | Component |
|---|---|
| New row | last row of the Records card: title, one line, chevron; no red, because it only opens a screen |
| Notice | yellow `ProNoteBox` at the top until Records is turned on or the screen was left |
| Everything else | unchanged |

### Delete the Drive copy

| Element | Component |
|---|---|
| Header | `ProFlatHeader`: 44dp back tile, small mono line above, 22sp title, thin line below |
| File card | the same place card as in Save your data first |
| What happens | `ProCard` rows: entries stay, phones that stop syncing with number and names, profile stays |
| Question | `ProAlertDialog`: red circle with trash icon, red **Delete the copy**, white **Keep the copy** |
| Bottom buttons | `ProButton` large, pinned below the scrolling content: red **Delete the copy**, white **Keep the copy** |

### Data Import

| Element | Component |
|---|---|
| In this file | one `ProCard` with a row for **every** kind and its amount |
| Settings and profile | `ProSwitchItem`; hidden for files from earlier app versions |
| Buttons | white **Choose file…**, blue **Import n records** |

**Two more states of the Google Drive card**, not drawn because only the line and the button differ: *Enter Drive PIN* (`ClearSaveScreenshotTest.save_copyPin`) and *Update the app* (`ClearSaveScreenshotTest.save_updateApp`).

## Differences from the images

- Dates in Review use the app's date form. A row with nothing in it is left out.
- The Google button has Google's own look. Disabled and outlined buttons and boxes without a tick have the app's existing look. The Drive tile stays white in dark.
- Start over always says "Sign in with Google when you set up the app" for a backup in Drive, because that is where it is found on a new start.
- "To get it back" is left out when nothing was recorded.
- The two Cloud sync images were drawn before the status card of [36](36-cloud-sync-status.md). The card is at the top of the page; the notice of a deleted copy takes its place.

## Scrolling and stress behaviour

The header and the buttons are fixed; everything between them scrolls and fades at the edge where there is more. In the password sheet the buttons scroll with the content, so that the keyboard never covers a field.

| Variant | Result | Baseline |
|---|---|---|
| Compact 360×640, 200% text | One column, amounts below the title; the button stays in reach | `ClearDataScreenshotTest.stress_choose_compact_font200` |
| Compact 360×640, 130% text | Long lists scroll below two buttons | `ClearDataScreenshotTest.stress_review_compact_font130` |
| Landscape 844×390 | The content scrolls in what is left above the buttons | `ClearDataScreenshotTest.stress_confirm_landscape` |
| Expanded 840×1280 | Content and buttons at most 560dp wide, in the middle | `ClearDataScreenshotTest.stress_choose_expanded` |
| Large text, 150% and more | "Saved" goes below the name of the place | `ClearSaveScreenshotTest.stress_save_compact_font200` |
| Burmese | Longer lines wrap; nothing is cut | `ClearDataScreenshotTest.stress_result_burmese` |

## Annotations

Numbers match the markers on the images. Only what the design cannot show is listed.

![](../screenshots/screens/clear-data-ticked-annotated.png)
![](../screenshots/screens/clear-save-both-saved-annotated.png)
![](../screenshots/screens/clear-confirm-start-over-annotated.png)
![](../screenshots/screens/drive-delete-ready-annotated.png)
![](../screenshots/screens/data-import-full-annotated.png)

### ① Start over — when it needs a backup

- **Concern:** rule · edge case
- **Requirement:** R1, R9, C8
- **What happens:**
  - When nothing was ever recorded → it leads straight to the last step; there is nothing to save. A friend or a category of the user's own counts as recorded.
  - When something is ticked below → the ticks play no part; everything goes.

### ② Choices — what each one takes along

- **Concern:** behaviour
- **Requirement:** R1, R2
- **What happens:**
  - Expenses → also recent searches. Repeating bills stay; they are their own choice.
  - Shared costs → also paybacks, those in group plans included. Plans → their entries stay as normal expenses.
  - A kind without entries is not shown. When an amount becomes 0 while the screen is open, its tick goes too.

### ③ Google Drive — when it counts as saved

- **Concern:** state change · failure
- **Requirement:** R5, R21, C4, C21
- **What happens:**
  - A sync ran after the tap, nothing waits to be sent and no file is damaged → "Saved". Entries that arrive meanwhile are sent as well.
  - Records were off → they are turned on; an existing copy is added to this phone first and the amounts change with it.
  - The user goes to Cloud sync while saving → back leads here, and the save went on.

### ④ A file — when it counts as saved

- **Concern:** failure · privacy
- **Requirement:** R6, R8, C5
- **What happens:**
  - The file is read back before it is offered to the save window, and compared byte for byte at its place afterwards. A difference → not saved, and the incomplete file is removed.
  - The save window is closed → nothing is saved and nothing is said.
  - The password is only in memory; after a restart it is asked again. The unsent file is deleted after a day at the latest.

### ⑤ Continue — a save that no longer holds

- **Concern:** state change
- **Requirement:** R7, C6
- **What happens:**
  - An entry, a setting or the profile changes after saving, also through a sync → the yellow note, and Continue is off.
  - It is checked once more at the last tap; a change since then leads back to this screen and nothing is removed.
  - The PIN lock comes up in between → step and save are still there after unlocking.

### ⑥ Start over — interrupted or failed

- **Concern:** failure · cannot be undone
- **Requirement:** R11–R13, C10, C11
- **What happens:**
  - The app is closed meanwhile → the next start shows "Finishing up" before anything else, then the first launch.
  - The database refuses → every entry is still there and the result says so. The Google account may already be signed out on this phone; signing in again brings it back.
  - Back does nothing while it runs.

### ⑦ Phones that used this copy

- **Concern:** behaviour
- **Requirement:** R16, C13, C14
- **What happens:**
  - Another phone connects → its Records go off, its entries stay, and Cloud sync says why until it was seen.
  - A phone with an earlier version → stops and asks for an update. It does not write the copy again.

### ⑧ Delete the copy — interrupted

- **Concern:** failure
- **Requirement:** R15, C15
- **What happens:**
  - The connection is lost halfway → "Not finished yet" with **Try again**. The row in Cloud sync stays until the rest is gone, also after a restart.
  - The profile in Drive is never deleted here.

### ⑨ Settings and profile

- **Concern:** rule
- **Requirement:** R17, C18, C19
- **What happens:**
  - A file of an earlier version has none → the switch is not there.
  - Off → budget, currency, tax, name and picture on this phone stay as they are.
