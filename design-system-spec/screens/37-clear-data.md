# 37 · Clear data

**Flow:** More → Clear data; More → Cloud sync → Delete the Drive copy; More → Data Import · REQ-MORE-5  
**Purpose:** Clear all or some data on this phone, with Google Drive or without it, or only the copy in Drive, and only after a checked backup.
**Status:** implemented (REQ-MORE-5)

---

## States

| State | Shows when | Light | Dark | Implementation |
|---|---|---|---|---|
| Clear data: Loading | the amounts are being counted | ![Loading · light](../screenshots/screens/clear-data-loading-light.png) | ![Loading · dark](../screenshots/screens/clear-data-loading-dark.png) | `ClearDataScreenshotTest.choose_loading` `ClearDataScreenshotTest.choose_loading_dark` |
| Clear data: Nothing ticked | the screen opens. Nothing is ticked for the user | ![Nothing ticked · light](../screenshots/screens/clear-data-nothing-ticked-light.png) | ![Nothing ticked · dark](../screenshots/screens/clear-data-nothing-ticked-dark.png) | `ClearDataScreenshotTest.choose_nothingTicked` `ClearDataScreenshotTest.choose_nothingTicked_dark` |
| Clear data: Ticked | one or more rows are ticked | ![Ticked · light](../screenshots/screens/clear-data-ticked-light.png) | ![Ticked · dark](../screenshots/screens/clear-data-ticked-dark.png) | `ClearDataScreenshotTest.choose_ticked` `ClearDataScreenshotTest.choose_ticked_dark` |
| Clear data: Nothing recorded | the count ended and there are no entries | ![Nothing recorded · light](../screenshots/screens/clear-data-empty-light.png) | ![Nothing recorded · dark](../screenshots/screens/clear-data-empty-dark.png) | `ClearDataScreenshotTest.choose_empty` `ClearDataScreenshotTest.choose_empty_dark` |
| Check before clearing: Start over | the page opens signed in; the switch is always off at first | ![Start over · light](../screenshots/screens/clear-cloud-review-off-light.png) | ![Start over · dark](../screenshots/screens/clear-cloud-review-off-dark.png) | `ClearCloudScreenshotTest.review_off` `ClearCloudScreenshotTest.review_off_dark` |
| Check before clearing: Chosen data | rows were ticked, signed in | ![Chosen data · light](../screenshots/screens/clear-cloud-review-some-off-light.png) | ![Chosen data · dark](../screenshots/screens/clear-cloud-review-some-off-dark.png) | `ClearCloudScreenshotTest.review_someOff` `ClearCloudScreenshotTest.review_someOff_dark` |
| Check before clearing: Checking Drive | the switch was turned on; everything in Drive is brought here | ![Checking Drive · light](../screenshots/screens/clear-cloud-review-checking-light.png) | ![Checking Drive · dark](../screenshots/screens/clear-cloud-review-checking-dark.png) | `ClearCloudScreenshotTest.review_checking` `ClearCloudScreenshotTest.review_checking_dark` |
| Check before clearing: Start over, Drive too | the check ended well | ![Start over, Drive too · light](../screenshots/screens/clear-cloud-review-all-light.png) | ![Start over, Drive too · dark](../screenshots/screens/clear-cloud-review-all-dark.png) | `ClearCloudScreenshotTest.review_all` `ClearCloudScreenshotTest.review_all_dark` |
| Check before clearing: Chosen data, Drive too | the check ended well; another phone uses the copy | ![Chosen data, Drive too · light](../screenshots/screens/clear-cloud-review-some-light.png) | ![Chosen data, Drive too · dark](../screenshots/screens/clear-cloud-review-some-dark.png) | `ClearCloudScreenshotTest.review_some` `ClearCloudScreenshotTest.review_some_dark` |
| Check before clearing: No connection | the phone is offline | ![No connection · light](../screenshots/screens/clear-cloud-review-offline-light.png) | ![No connection · dark](../screenshots/screens/clear-cloud-review-offline-dark.png) | `ClearCloudScreenshotTest.review_offline` `ClearCloudScreenshotTest.review_offline_dark` |
| Check before clearing: Online mode off | the user turned it off | ![Online mode off · light](../screenshots/screens/clear-cloud-review-online-mode-light.png) | ![Online mode off · dark](../screenshots/screens/clear-cloud-review-online-mode-dark.png) | `ClearCloudScreenshotTest.review_onlineMode` `ClearCloudScreenshotTest.review_onlineMode_dark` |
| Check before clearing: Permission needed | Google asks again | ![Permission needed · light](../screenshots/screens/clear-cloud-review-access-light.png) | ![Permission needed · dark](../screenshots/screens/clear-cloud-review-access-dark.png) | `ClearCloudScreenshotTest.review_access` `ClearCloudScreenshotTest.review_access_dark` |
| Check before clearing: Drive PIN needed | the copy is locked and this phone has no key | ![Drive PIN needed · light](../screenshots/screens/clear-cloud-review-pin-light.png) | ![Drive PIN needed · dark](../screenshots/screens/clear-cloud-review-pin-dark.png) | `ClearCloudScreenshotTest.review_pin` `ClearCloudScreenshotTest.review_pin_dark` |
| Check before clearing: App update needed | a newer app wrote the copy | ![App update needed · light](../screenshots/screens/clear-cloud-review-update-light.png) | ![App update needed · dark](../screenshots/screens/clear-cloud-review-update-dark.png) | `ClearCloudScreenshotTest.review_update` `ClearCloudScreenshotTest.review_update_dark` |
| Check before clearing: Copy can’t be read | a file of the copy is damaged | ![Copy can’t be read · light](../screenshots/screens/clear-cloud-review-damaged-light.png) | ![Copy can’t be read · dark](../screenshots/screens/clear-cloud-review-damaged-dark.png) | `ClearCloudScreenshotTest.review_damaged` `ClearCloudScreenshotTest.review_damaged_dark` |
| Check before clearing: Drive didn’t answer | any other error | ![Drive didn’t answer · light](../screenshots/screens/clear-cloud-review-failed-light.png) | ![Drive didn’t answer · dark](../screenshots/screens/clear-cloud-review-failed-dark.png) | `ClearCloudScreenshotTest.review_failed` `ClearCloudScreenshotTest.review_failed_dark` |
| Check before clearing: Nothing in Drive | chosen data, and records are not synced | ![Nothing in Drive · light](../screenshots/screens/clear-cloud-review-records-off-light.png) | ![Nothing in Drive · dark](../screenshots/screens/clear-cloud-review-records-off-dark.png) | `ClearCloudScreenshotTest.review_recordsOff` `ClearCloudScreenshotTest.review_recordsOff_dark` |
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
| Save a backup first: Not saved | the switch is on and no backup was saved, also when sync is complete | ![Not saved · light](../screenshots/screens/clear-cloud-save-before-light.png) | ![Not saved · dark](../screenshots/screens/clear-cloud-save-before-dark.png) | `ClearCloudScreenshotTest.save_before` `ClearCloudScreenshotTest.save_before_dark` |
| Save a backup first: Password sheet | a button was tapped and there is no backup of this data yet | ![Password sheet · light](../screenshots/screens/clear-cloud-save-password-light.png) | ![Password sheet · dark](../screenshots/screens/clear-cloud-save-password-dark.png) | `ClearCloudScreenshotTest.save_password` `ClearCloudScreenshotTest.save_password_dark` |
| Save a backup first: Saving | the backup is sent and read back | ![Saving · light](../screenshots/screens/clear-cloud-save-saving-light.png) | ![Saving · dark](../screenshots/screens/clear-cloud-save-saving-dark.png) | `ClearCloudScreenshotTest.save_saving` `ClearCloudScreenshotTest.save_saving_dark` |
| Save a backup first: Saved in Drive | the file in Drive is the same as the one sent | ![Saved in Drive · light](../screenshots/screens/clear-cloud-save-drive-light.png) | ![Saved in Drive · dark](../screenshots/screens/clear-cloud-save-drive-dark.png) | `ClearCloudScreenshotTest.save_drive` `ClearCloudScreenshotTest.save_drive_dark` |
| Save a backup first: Saved in both | both files were checked | ![Saved in both · light](../screenshots/screens/clear-cloud-save-both-light.png) | ![Saved in both · dark](../screenshots/screens/clear-cloud-save-both-dark.png) | `ClearCloudScreenshotTest.save_both` `ClearCloudScreenshotTest.save_both_dark` |
| Save a backup first: Changed after saving | an entry or setting changed | ![Changed after saving · light](../screenshots/screens/clear-cloud-save-changed-light.png) | ![Changed after saving · dark](../screenshots/screens/clear-cloud-save-changed-dark.png) | `ClearCloudScreenshotTest.save_changed` `ClearCloudScreenshotTest.save_changed_dark` |
| Save a backup first: Drive failed | no space, an error, or the file differs | ![Drive failed · light](../screenshots/screens/clear-cloud-save-failed-light.png) | ![Drive failed · dark](../screenshots/screens/clear-cloud-save-failed-dark.png) | `ClearCloudScreenshotTest.save_failed` `ClearCloudScreenshotTest.save_failed_dark` |
| Save a backup first: No connection | the phone is offline | ![No connection · light](../screenshots/screens/clear-cloud-save-offline-light.png) | ![No connection · dark](../screenshots/screens/clear-cloud-save-offline-dark.png) | `ClearCloudScreenshotTest.save_offline` `ClearCloudScreenshotTest.save_offline_dark` |
| Protect the file: Password on | the sheet opens; the first field is active and the keyboard is up | ![Password on · light](../screenshots/screens/clear-password-main-light.png) | ![Password on · dark](../screenshots/screens/clear-password-main-dark.png) | `ClearSaveScreenshotTest.password_main` `ClearSaveScreenshotTest.password_main_dark` |
| Protect the file: Not the same | the two entries differ, after leaving the second field | ![Not the same · light](../screenshots/screens/clear-password-different-light.png) | ![Not the same · dark](../screenshots/screens/clear-password-different-dark.png) | `ClearSaveScreenshotTest.password_different` `ClearSaveScreenshotTest.password_different_dark` |
| Protect the file: Without password | the switch is turned off | ![Without password · light](../screenshots/screens/clear-password-none-light.png) | ![Without password · dark](../screenshots/screens/clear-password-none-dark.png) | `ClearSaveScreenshotTest.password_none` `ClearSaveScreenshotTest.password_none_dark` |
| Confirm your PIN: Entry | a PIN is set | ![Entry · light](../screenshots/screens/clear-pin-entry-light.png) | ![Entry · dark](../screenshots/screens/clear-pin-entry-dark.png) | `ClearDataScreenshotTest.pin_entry` `ClearDataScreenshotTest.pin_entry_dark` |
| Confirm your PIN: Wrong | the PIN is not correct | ![Wrong · light](../screenshots/screens/clear-pin-wrong-light.png) | ![Wrong · dark](../screenshots/screens/clear-pin-wrong-dark.png) | `ClearDataScreenshotTest.pin_wrong` `ClearDataScreenshotTest.pin_wrong_dark` |
| Clear now?: Some data | rows were ticked | ![Some data · light](../screenshots/screens/clear-confirm-some-light.png) | ![Some data · dark](../screenshots/screens/clear-confirm-some-dark.png) | `ClearDataScreenshotTest.confirm_some` `ClearDataScreenshotTest.confirm_some_dark` |
| Clear now?: Start over | everything, saved in both places | ![Start over · light](../screenshots/screens/clear-confirm-start-over-light.png) | ![Start over · dark](../screenshots/screens/clear-confirm-start-over-dark.png) | `ClearDataScreenshotTest.confirm_startOver` `ClearDataScreenshotTest.confirm_startOver_dark` |
| Clear now?: Start over, only in Drive | saved only in Drive, a Drive PIN is set, the profile copy is off | ![Start over, only in Drive · light](../screenshots/screens/clear-confirm-drive-only-light.png) | ![Start over, only in Drive · dark](../screenshots/screens/clear-confirm-drive-only-dark.png) | `ClearDataScreenshotTest.confirm_onlyInDrive` `ClearDataScreenshotTest.confirm_onlyInDrive_dark` |
| Clear now?: Clearing | clearing runs | ![Clearing · light](../screenshots/screens/clear-confirm-working-light.png) | ![Clearing · dark](../screenshots/screens/clear-confirm-working-dark.png) | `ClearDataScreenshotTest.confirm_working` `ClearDataScreenshotTest.confirm_working_dark` |
| Clear now?: Start over, Drive too | saved in both places | ![Start over, Drive too · light](../screenshots/screens/clear-cloud-confirm-all-light.png) | ![Start over, Drive too · dark](../screenshots/screens/clear-cloud-confirm-all-dark.png) | `ClearCloudScreenshotTest.confirm_all` `ClearCloudScreenshotTest.confirm_all_dark` |
| Clear now?: Chosen data, Drive too | saved in Drive | ![Chosen data, Drive too · light](../screenshots/screens/clear-cloud-confirm-some-light.png) | ![Chosen data, Drive too · dark](../screenshots/screens/clear-cloud-confirm-some-dark.png) | `ClearCloudScreenshotTest.confirm_some` `ClearCloudScreenshotTest.confirm_some_dark` |
| Clear now?: Clearing Drive | Start over: Drive goes first | ![Clearing Drive · light](../screenshots/screens/clear-cloud-working-drive-light.png) | ![Clearing Drive · dark](../screenshots/screens/clear-cloud-working-drive-dark.png) | `ClearCloudScreenshotTest.confirm_workingDrive` `ClearCloudScreenshotTest.confirm_workingDrive_dark` |
| Clear now?: Clearing this phone | Drive is cleared, or chosen data | ![Clearing this phone · light](../screenshots/screens/clear-cloud-working-phone-light.png) | ![Clearing this phone · dark](../screenshots/screens/clear-cloud-working-phone-dark.png) | `ClearCloudScreenshotTest.confirm_workingPhone` `ClearCloudScreenshotTest.confirm_workingPhone_dark` |
| Result: Cleared | clearing ended | ![Cleared · light](../screenshots/screens/clear-result-some-light.png) | ![Cleared · dark](../screenshots/screens/clear-result-some-dark.png) | `ClearDataScreenshotTest.result_some` `ClearDataScreenshotTest.result_some_dark` |
| Result: Started over | everything was removed | ![Started over · light](../screenshots/screens/clear-result-start-over-light.png) | ![Started over · dark](../screenshots/screens/clear-result-start-over-dark.png) | `ClearDataScreenshotTest.result_startOver` `ClearDataScreenshotTest.result_startOver_dark` |
| Result: Nothing removed | an error stopped the clearing; all entries are still there | ![Nothing removed · light](../screenshots/screens/clear-result-failed-light.png) | ![Nothing removed · dark](../screenshots/screens/clear-result-failed-dark.png) | `ClearDataScreenshotTest.result_failed` `ClearDataScreenshotTest.result_failed_dark` |
| Result: Finishing up | the app was closed during Start over and opens again | ![Finishing up · light](../screenshots/screens/clear-result-finishing-light.png) | ![Finishing up · dark](../screenshots/screens/clear-result-finishing-dark.png) | `ClearDataScreenshotTest.result_finishing` `ClearDataScreenshotTest.result_finishing_dark` |
| Result: Everything removed, Drive too | Start over ended in Drive and here | ![Everything removed, Drive too · light](../screenshots/screens/clear-cloud-result-all-light.png) | ![Everything removed, Drive too · dark](../screenshots/screens/clear-cloud-result-all-dark.png) | `ClearCloudScreenshotTest.result_all` `ClearCloudScreenshotTest.result_all_dark` |
| Result: Cleared, Drive too | chosen data, and the sync ended | ![Cleared, Drive too · light](../screenshots/screens/clear-cloud-result-some-light.png) | ![Cleared, Drive too · dark](../screenshots/screens/clear-cloud-result-some-dark.png) | `ClearCloudScreenshotTest.result_some` `ClearCloudScreenshotTest.result_some_dark` |
| Result: Drive follows | chosen data, and the sync could not run | ![Drive follows · light](../screenshots/screens/clear-cloud-result-some-later-light.png) | ![Drive follows · dark](../screenshots/screens/clear-cloud-result-some-later-dark.png) | `ClearCloudScreenshotTest.result_someLater` `ClearCloudScreenshotTest.result_someLater_dark` |
| Result: Drive not cleared | Start over, and Drive could not be changed; nothing was removed | ![Drive not cleared · light](../screenshots/screens/clear-cloud-result-drive-failed-light.png) | ![Drive not cleared · dark](../screenshots/screens/clear-cloud-result-drive-failed-dark.png) | `ClearCloudScreenshotTest.result_driveFailed` `ClearCloudScreenshotTest.result_driveFailed_dark` |
| Result: Drive not finished | Start over, and the connection was lost halfway in Drive | ![Drive not finished · light](../screenshots/screens/clear-cloud-result-drive-partly-light.png) | ![Drive not finished · dark](../screenshots/screens/clear-cloud-result-drive-partly-dark.png) | `ClearCloudScreenshotTest.result_drivePartly` `ClearCloudScreenshotTest.result_drivePartly_dark` |
| Cloud sync: New row | Records is on | ![New row · light](../screenshots/screens/cloud-sync-delete-row-light.png) | ![New row · dark](../screenshots/screens/cloud-sync-delete-row-dark.png) | `GoogleDriveScreenshotTest.on` `GoogleDriveScreenshotTest.on_dark` |
| Cloud sync: Deleted from another phone | this phone connects after the copy was deleted elsewhere | ![Deleted from another phone · light](../screenshots/screens/cloud-sync-copy-deleted-light.png) | ![Deleted from another phone · dark](../screenshots/screens/cloud-sync-copy-deleted-dark.png) | `GoogleDriveScreenshotTest.copyDeleted` `GoogleDriveScreenshotTest.copyDeleted_dark` |
| Delete the Drive copy: No file yet | no checked file exists | ![No file yet · light](../screenshots/screens/drive-delete-locked-light.png) | ![No file yet · dark](../screenshots/screens/drive-delete-locked-dark.png) | `DriveCopyScreenshotTest.locked` `DriveCopyScreenshotTest.locked_dark` |
| Delete the Drive copy: No connection | Drive cannot be reached | ![No connection · light](../screenshots/screens/drive-delete-offline-light.png) | ![No connection · dark](../screenshots/screens/drive-delete-offline-dark.png) | `DriveCopyScreenshotTest.offline` `DriveCopyScreenshotTest.offline_dark` |
| Delete the Drive copy: Ready | a file was saved and checked | ![Ready · light](../screenshots/screens/drive-delete-ready-light.png) | ![Ready · dark](../screenshots/screens/drive-delete-ready-dark.png) | `DriveCopyScreenshotTest.ready` `DriveCopyScreenshotTest.ready_dark` |
| Delete the Drive copy: Question | the PIN was correct | ![Question · light](../screenshots/screens/drive-delete-confirm-light.png) | ![Question · dark](../screenshots/screens/drive-delete-confirm-dark.png) | `DriveCopyScreenshotTest.question` `DriveCopyScreenshotTest.question_dark` |
| Delete the Drive copy: Deleting | deletion runs | ![Deleting · light](../screenshots/screens/drive-delete-working-light.png) | ![Deleting · dark](../screenshots/screens/drive-delete-working-dark.png) | `DriveCopyScreenshotTest.working` `DriveCopyScreenshotTest.working_dark` |
| Delete the Drive copy: Deleted | all record files are gone | ![Deleted · light](../screenshots/screens/drive-delete-done-light.png) | ![Deleted · dark](../screenshots/screens/drive-delete-done-dark.png) | `DriveCopyScreenshotTest.done` `DriveCopyScreenshotTest.done_dark` |
| Delete the Drive copy: Not finished | the connection was lost halfway | ![Not finished · light](../screenshots/screens/drive-delete-failed-light.png) | ![Not finished · dark](../screenshots/screens/drive-delete-failed-dark.png) | `DriveCopyScreenshotTest.notFinished` `DriveCopyScreenshotTest.notFinished_dark` |
| Data Import: Looking for backups | the page opens, signed in | ![Looking for backups · light](../screenshots/screens/clear-cloud-import-loading-light.png) | ![Looking for backups · dark](../screenshots/screens/clear-cloud-import-loading-dark.png) | `CloudImportScreenshotTest.loading` `CloudImportScreenshotTest.loading_dark` |
| Data Import: Backups | at least one, newest first | ![Backups · light](../screenshots/screens/clear-cloud-import-list-light.png) | ![Backups · dark](../screenshots/screens/clear-cloud-import-list-dark.png) | `CloudImportScreenshotTest.list` `CloudImportScreenshotTest.list_dark` |
| Data Import: No backup | Drive answered and there is none | ![No backup · light](../screenshots/screens/clear-cloud-import-none-light.png) | ![No backup · dark](../screenshots/screens/clear-cloud-import-none-dark.png) | `CloudImportScreenshotTest.none` `CloudImportScreenshotTest.none_dark` |
| Data Import: Signed out | no Google account; not shown on phones without Google services | ![Signed out · light](../screenshots/screens/clear-cloud-import-signed-out-light.png) | ![Signed out · dark](../screenshots/screens/clear-cloud-import-signed-out-dark.png) | `CloudImportScreenshotTest.signedOut` `CloudImportScreenshotTest.signedOut_dark` |
| Data Import: Not shown | offline; Online mode off and permission have their own line and button | ![Not shown · light](../screenshots/screens/clear-cloud-import-offline-light.png) | ![Not shown · dark](../screenshots/screens/clear-cloud-import-offline-dark.png) | `CloudImportScreenshotTest.offline` `CloudImportScreenshotTest.offline_dark` |
| Data Import: Opening | a backup was tapped | ![Opening · light](../screenshots/screens/clear-cloud-import-opening-light.png) | ![Opening · dark](../screenshots/screens/clear-cloud-import-opening-dark.png) | `CloudImportScreenshotTest.opening` `CloudImportScreenshotTest.opening_dark` |
| Data Import: Could not open | the download failed | ![Could not open · light](../screenshots/screens/clear-cloud-import-failed-light.png) | ![Could not open · dark](../screenshots/screens/clear-cloud-import-failed-dark.png) | `CloudImportScreenshotTest.failed` `CloudImportScreenshotTest.failed_dark` |
| Data Import: Delete question | the bin was tapped | ![Delete question · light](../screenshots/screens/clear-cloud-import-delete-light.png) | ![Delete question · dark](../screenshots/screens/clear-cloud-import-delete-dark.png) | `CloudImportScreenshotTest.delete` `CloudImportScreenshotTest.delete_dark` |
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
- **Data Import.** Entered from: More (9) · Back → More; from an opened file → where a backup is chosen, nothing imported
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
| Lists | `ProCard` lists with mono blue labels: Removed from this phone, Google Drive, Stays on this phone; amounts in mono on the right |
| Google Drive | the switch of [Clear Google Drive too](#clear-google-drive-too-req-more-5-a1). Shown only when signed in |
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

**One more result**, not drawn: Drive is cleared, but this phone could not be. It is "Not finished yet" with **Try again** (`ClearCloudScreenshotTest.result_phoneFailed`).

## Differences from the images

- The delete question has the red circle with the bin that every such question in the app has.
- Sign-in uses Google's own button, "Continue with Google".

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

## Clear Google Drive too (REQ-MORE-5 A1)

The images and tests are in the States table. While the switch is off, everything after Check before clearing is as described above.

### Check before clearing

Entered from: Clear data → Review. Back: Clear data (stops a running check).

| State | Shows when |
|---|---|
| Start over, switch off | the page opens; always off at first |
| Chosen data, switch off | rows were ticked |
| Checking | the switch was turned on; everything in Drive is brought here |
| Start over, switch on | the check ended well |
| Chosen data, switch on | the check ended well; another phone uses the copy |
| No connection | the phone is offline |
| Online mode off | the user turned it off |
| Permission needed | Google asks again |
| Drive PIN needed | the copy is locked and this phone has no key |
| App update needed | a newer app wrote the copy |
| Copy can’t be read | a file of the copy is damaged |
| Drive didn’t answer | any other error |
| Nothing in Drive | chosen data, and records are not synced |

| Element | Form |
|---|---|
| Switch row | `ProSwitchItem` in a `ProCard`, Drive mark on the left; two-line text that says what the present position means; switch grey when not possible |
| Reason | Amber line under a divider in the same card, with at most one outlined button |
| Checking | Small ring and blue text under the divider; Continue pale, Keep my data active |
| Other phone, Start over | A plain second row in the card: name, “keeps its entries and stops syncing” |
| Other phone, chosen data | Amber `ProNoteBox` directly below the card |
| Footer | Continue (filled), Keep my data (outlined), as today |

Turning the switch changes nothing in Drive or on the phone except bringing entries here. It can be turned off again at any time.

### Save a backup first

Entered from: Check before clearing → Continue, with the switch on. Back: Check before clearing.

| State | Shows when |
|---|---|
| Not saved | nothing was saved with the switch on, also when sync is complete |
| Password sheet | either button was tapped and no backup of this data exists yet |
| Saving | the backup is sent and read back |
| Saved in Drive | the file in Drive is the same as the one sent |
| Saved in both | both files were checked |
| Changed after saving | an entry or setting changed |
| Drive failed | no space, an error, or the file differs |
| No connection | the phone is offline |

| Element | Form |
|---|---|
| Note on top | Blue `ProNoteBox`; amber when the data changed |
| Place card | The present card of the save step: tile, title, one line, divider, button. Drive first, then file |
| Saved | Green “✓ Saved” pill at the end of the row; no button |
| Buttons | Drive filled and file outlined. When Drive cannot be used: Try again outlined and Save a file filled |
| Sheet | Today’s “Protect the file” sheet, titled “Protect the backup”; its button names the place |
| Line below | Small grey text: why the synced entries do not count |
| Continue | Pale until one place is saved |

The second place gets the same file, so the password is asked once. Leaving the page stops the waiting.

### Last step and clearing

Entered from: Save a backup first → Continue, after the app PIN if one is set. Back: Save a backup first; not possible while clearing.

| State | Shows when |
|---|---|
| Start over | saved in both places |
| Chosen data | saved in Drive |
| Clearing Drive | Start over: Drive goes first |
| Clearing the phone | Drive is cleared, or chosen data |

| Element | Form |
|---|---|
| Removed | Rows with phone and Drive tiles; with chosen data a “Where” card that also names the other phone |
| To get it back | Only the places where a backup is, each with its way in the app |
| Not in the backup | Amber `ProNoteBox`, as today |
| Buttons | One red button, then Keep my data |
| Clearing | Ring, title, line; back is grey; no buttons |

“Your backup there stays” is shown only when a backup is in Drive.

### Result

Entered from: Clearing. Back: More; after Start over the first launch.

| State | Shows when |
|---|---|
| Everything removed | Start over ended in Drive and here |
| Cleared | chosen data, and the sync ended |
| Drive follows | chosen data, and the sync could not run |
| Nothing removed | Start over, and Drive could not be changed |
| Not finished | Start over, and the connection was lost halfway in Drive |

| Element | Form |
|---|---|
| Message | `ProMessageState`: round tile with check or warning, title, text |
| Backup rows | Only existing backups |
| Buttons | Start or Done; after a problem Try again (filled) and Close or Later (outlined) |

After a problem all entries are still on the phone. Try again goes on where it stopped.

### Data Import

Entered from: More → Data Import. Back: More; from an opened backup: this page.

| State | Shows when |
|---|---|
| Looking for backups | the page opens, signed in |
| Backups | at least one, newest first |
| No backup | Drive answered and there is none |
| Signed out | no Google account; not shown on phones without Google services |
| Not shown | offline; Online mode off and permission have their own line and button |
| Opening | a backup was tapped |
| Could not open | the download failed |
| Delete question | the bin was tapped |

| Element | Form |
|---|---|
| Backup row | Drive tile, date and time, “450 records · with a password”; the whole row opens it; 48dp bin at the end |
| Opening | Ring in place of the bin; everything else inactive |
| File card | Tile, title, line and outlined Choose file… button, always there |
| Question | `ProAlertDialog`, destructive: Delete backup (red), Keep it |
| After opening | Today’s preview page, password step and import, unchanged |

Opening a backup changes nothing; importing is still a separate button. Deleting is asked first and cannot be undone.

### Annotations of the switch

![](../screenshots/screens/clear-cloud-review-all-annotated.png)
![](../screenshots/screens/clear-cloud-save-drive-annotated.png)
![](../screenshots/screens/clear-cloud-confirm-all-annotated.png)
![](../screenshots/screens/clear-cloud-result-some-annotated.png)
![](../screenshots/screens/clear-cloud-import-list-annotated.png)

#### ⑩ Clear Google Drive too

- **Concern:** state change · failure
- **Requirement:** R22, R26, C24, C27
- **What happens:**
  - The page opens → always off, also after leaving and coming back. The PIN lock in between keeps the choice.
  - Turned on → everything in Drive comes here first, and the amounts above change with it. Continue waits.
  - Turned off or back while checking → the check stops, and its answer is ignored.
  - The check cannot end well → the switch is off again with the reason and one button. The reason stays in view on a small screen.
  - The connection is lost afterwards → found out before clearing; nothing is removed.

#### ⑪ Your other phone

- **Concern:** behaviour
- **Requirement:** R23, R24, C23
- **What happens:**
  - No other phone uses the copy → the row or note is not there. More than one → all names, in one text.
  - A name is long → it wraps; it is never cut.

#### ⑫ A backup in Google Drive

- **Concern:** failure · privacy
- **Requirement:** R25, R27, C31
- **What happens:**
  - The ZIP is sent, read back and compared → only then "Saved". A file that differs is deleted again.
  - The second place is chosen → the same ZIP goes there; the password is not asked again.
  - The data changes → both places count as not saved, and the next save asks for a password again.

#### ⑬ Why syncing does not count

- **Concern:** rule
- **Requirement:** R25, C25, C26
- **What happens:**
  - Synced before, then the switch is turned on → Continue is off until a ZIP or a file is saved.

#### ⑭ Start over with Drive

- **Concern:** failure · cannot be undone
- **Requirement:** R23, R28, C22, C28
- **What happens:**
  - Drive goes first → only after its last file is gone does this phone follow.
  - Drive cannot be changed, or stops halfway → this phone keeps everything. Try again goes on with the rest.
  - Only a file was saved → "Your backup there stays" is left out.
  - Back, or the PIN lock while it runs → nothing stops; the lock waits until the result was seen.

#### ⑮ Cleared

- **Concern:** failure
- **Requirement:** R24, R28, C29
- **What happens:**
  - The connection is lost after this phone was cleared → "Google Drive follows the next time this phone syncs". Nothing else is needed.

#### ⑯ Backups in Google Drive

- **Concern:** state change
- **Requirement:** R29, C32
- **What happens:**
  - The answer has not arrived → "Looking for backups…", never "No backup yet".
  - The phone has no Google services → this part is not there; the file card is.
  - A backup is tapped → the other rows wait. Back during the download → it stops, and nothing was imported.

#### ⑰ Delete a backup

- **Concern:** cannot be undone
- **Requirement:** R30, C33
- **What happens:**
  - It fails → the row stays and says so. Entries on this phone never change.

### Stress behaviour of the switch

Checked as drawings for all 38 states at 360×640 with 100%, 130% and 200% text, 844×390 and 840×1280, with a 41-character phone name, a 47-character address and 99,999 entries. Content scrolls between header and buttons; nothing is cut or hidden. The switch can be below the edge on a small phone: it is off until the user reaches it, and the last step names Drive again.

### Wording

| English | Thai | Burmese | What it should mean |
|---|---|---|---|
| Clear Google Drive too | ล้าง Google Drive ด้วย | Google Drive ကိုပါ ရှင်းရန် | An extra choice, never expected |
| The synced entries and your profile in Drive are deleted for good. | รายการที่ซิงค์และโปรไฟล์ของคุณใน Drive จะถูกลบถาวร | Drive ရှိ ထပ်တူပြုထားသော မှတ်တမ်းများနှင့် သင့်ပရိုဖိုင်ကို အပြီးဖျက်ပါမည်။ | What goes, and that it cannot be undone |
| The same entries are also removed from Drive. | รายการเดียวกันจะถูกนำออกจาก Drive ด้วย | ထိုမှတ်တမ်းများကို Drive မှလည်း ဖယ်ရှားပါမည်။ | Only what was chosen |
| Everything in Drive is brought to this phone first. | ระบบจะนำทุกอย่างใน Drive มาไว้ในโทรศัพท์เครื่องนี้ก่อน | Drive ရှိ အရာအားလုံးကို ဤဖုန်းသို့ အရင်ယူပါမည်။ | Nothing gets lost |
| Checking Google Drive… | กำลังตรวจสอบ Google Drive… | Google Drive ကို စစ်ဆေးနေသည်… | A short wait |
| %s loses these entries too, the next time it syncs. What it sent to Drive itself goes then as well. | %s จะไม่มีรายการเหล่านี้แล้วเช่นกันเมื่อซิงค์ครั้งถัดไป รายการที่เครื่องนั้นส่งไปยัง Drive จะถูกนำออกตอนนั้นด้วย | %s တွင်လည်း နောက်တစ်ကြိမ် ထပ်တူပြုသည့်အခါ ဤမှတ်တမ်းများ မရှိတော့ပါ။ ၎င်းမှ Drive သို့ ပို့ထားသည်များလည်း ထိုအခါ ပါသွားပါမည်။ | The effect on the other phone, and when |
| %s keeps its entries and stops syncing | %s ยังเก็บรายการไว้และจะหยุดซิงค์ | %s တွင် မှတ်တမ်းများ ကျန်ရှိပြီး ထပ်တူပြုခြင်း ရပ်ပါမည်။ | The other phone is safe |
| Records aren’t kept in Google Drive, so there is nothing to clear there. | รายการบันทึกไม่ได้เก็บไว้ใน Google Drive จึงไม่มีอะไรให้ล้าง | မှတ်တမ်းများကို Google Drive တွင် မသိမ်းထားသဖြင့် ရှင်းစရာ မရှိပါ။ | A fact, not an error |
| A part of the copy in Google Drive can’t be read, so it can’t be saved first. Drive stays as it is. | อ่านสำเนาบางส่วนใน Google Drive ไม่ได้ จึงสำรองไว้ก่อนไม่ได้ Drive จะไม่เปลี่ยนแปลง | Google Drive ရှိ မိတ္တူ၏ အစိတ်အပိုင်းတစ်ခုကို ဖတ်၍မရသဖြင့် အရင်သိမ်း၍ မရပါ။ Drive ကို မထိပါ။ | Why not, and that all is safe |
| Save a backup first | บันทึกข้อมูลสำรองก่อน | ဘက်ခ်အပ် အရင်သိမ်းပါ | The safe step |
| Save a backup in Google Drive, in a file, or both. It holds everything on this phone. | บันทึกข้อมูลสำรองใน Google Drive ในไฟล์ หรือทั้งสองแห่ง ข้อมูลสำรองมีทุกอย่างในโทรศัพท์เครื่องนี้ | ဘက်ခ်အပ်ကို Google Drive၊ ဖိုင် သို့မဟုတ် နှစ်ခုလုံးတွင် သိမ်းပါ။ ဤဖုန်းရှိ အရာအားလုံး ပါဝင်ပါသည်။ | One place is enough |
| A backup in Google Drive | ข้อมูลสำรองใน Google Drive | Google Drive ရှိ ဘက်ခ်အပ် | A thing of its own, not the sync |
| %s · stays when Drive is cleared | %s · ยังอยู่เมื่อล้าง Drive | %s · Drive ရှင်းသော်လည်း ကျန်ပါမည် | It is safe there |
| Save to Google Drive | บันทึกไปยัง Google Drive | Google Drive သို့ သိမ်းရန် |  |
| The synced entries will be cleared, so they don’t count as a backup here. | รายการที่ซิงค์จะถูกล้าง จึงไม่นับเป็นข้อมูลสำรองในที่นี้ | ထပ်တူပြုထားသော မှတ်တမ်းများကို ရှင်းမည်ဖြစ်၍ ဤနေရာတွင် ဘက်ခ်အပ်အဖြစ် မရေတွက်ပါ။ | Why syncing is not enough now |
| Protect the backup | ปกป้องข้อมูลสำรอง | ဘက်ခ်အပ်ကို ကာကွယ်ပါ |  |
| Deleted for good. Your backup there stays. | ลบถาวร ข้อมูลสำรองของคุณที่นั่นยังอยู่ | အပြီးဖျက်ပါမည်။ ထိုနေရာရှိ သင့်ဘက်ခ်အပ် ကျန်ပါမည်။ | Second sentence only when a backup is there |
| Clearing Google Drive… | กำลังล้าง Google Drive… | Google Drive ကို ရှင်းနေသည်… |  |
| From this phone and from Google Drive. | จากโทรศัพท์เครื่องนี้และจาก Google Drive | ဤဖုန်းနှင့် Google Drive မှ ဖြစ်ပါသည်။ |  |
| Google Drive follows the next time this phone syncs. | Google Drive จะตามมาเมื่อโทรศัพท์เครื่องนี้ซิงค์ครั้งถัดไป | ဤဖုန်း နောက်တစ်ကြိမ် ထပ်တူပြုသည့်အခါ Google Drive တွင်လည်း ရှင်းပါမည်။ | Nothing to do for the user |
| Google Drive couldn’t be cleared. All your entries are still here, in Google Drive and in your backup. | ล้าง Google Drive ไม่ได้ รายการทั้งหมดของคุณยังอยู่ที่นี่ ใน Google Drive และในข้อมูลสำรอง | Google Drive ကို ရှင်း၍ မရပါ။ သင့်မှတ်တမ်းအားလုံး ဤနေရာ၊ Google Drive နှင့် ဘက်ခ်အပ်တွင် ရှိနေဆဲဖြစ်ပါသည်။ | Nothing is lost |
| Backups in Google Drive | ข้อมูลสำรองใน Google Drive | Google Drive ရှိ ဘက်ခ်အပ်များ |  |
| Looking for backups… | กำลังค้นหาข้อมูลสำรอง… | ဘက်ခ်အပ်များ ရှာနေသည်… |  |
| No backup yet · Clear data can save one here. | ยังไม่มีข้อมูลสำรอง · ล้างข้อมูลสามารถบันทึกไว้ที่นี่ได้ | ဘက်ခ်အပ် မရှိသေးပါ · အချက်အလက် ရှင်းလင်းရန် မှ ဤနေရာတွင် သိမ်းနိုင်ပါသည်။ |  |
| Sign in to see your backups | ลงชื่อเข้าใช้เพื่อดูข้อมูลสำรองของคุณ | သင့်ဘက်ခ်အပ်များ ကြည့်ရန် ဝင်ပါ |  |
| %d records · with a password | %d รายการ · มีรหัสผ่าน | မှတ်တမ်း %d ခု · စကားဝှက်ပါ |  |
| Delete this backup? · The backup of %s is deleted from Google Drive for good. Your entries on this phone stay. | ลบข้อมูลสำรองนี้ไหม? · ข้อมูลสำรองวันที่ %s จะถูกลบจาก Google Drive ถาวร รายการในโทรศัพท์เครื่องนี้ยังอยู่ | ဤဘက်ခ်အပ်ကို ဖျက်မလား။ · %s ၏ ဘက်ခ်အပ်ကို Google Drive မှ အပြီးဖျက်ပါမည်။ ဤဖုန်းရှိ မှတ်တမ်းများ ကျန်ပါမည်။ | What goes and what stays |
| Delete backup / Keep it | ลบข้อมูลสำรอง / เก็บไว้ | ဘက်ခ်အပ် ဖျက်ရန် / သိမ်းထားရန် |  |

Thai and Burmese need a native reader.
