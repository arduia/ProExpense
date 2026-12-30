# 13 · More / Settings

> **Amendment (REQ-UI-7):** tools and settings have two-shade icons; settings icons have no background. See [39 · Service icons](39-service-icons.md); images below that differ were drawn before it.

**Flow:** Hub  
**Purpose:** Combined hub for secondary features + app configuration. All data is local, no account.

---

## Settings in six groups (REQ-MORE-1 G1)

This order replaces the switches card and the flat Settings list in older images on this page.

| State | Shows when | Light | Dark | Implementation |
|---|---|---|---|---|
| PIN on | a PIN is set; Security has four rows | ![](../screenshots/screens/more-groups-pin-on-light.png) | ![](../screenshots/screens/more-groups-pin-on-dark.png) | `MoreScreenshotTest.more_groups_pin_on` `MoreScreenshotTest.more_groups_pin_on_dark` |
| PIN off, reminders blocked | no PIN; the phone blocks reminders | ![](../screenshots/screens/more-groups-pin-off-light.png) | ![](../screenshots/screens/more-groups-pin-off-dark.png) | `MoreScreenshotTest.more_groups_pin_off` `MoreScreenshotTest.more_groups_pin_off_dark` |
| Stress · 360 wide | — | ![](../screenshots/screens/more-groups-pin-on-compact.png) | — | `MoreScreenshotTest.more_groups_compact` |
| Stress · 200% text | — | ![](../screenshots/screens/more-groups-pin-on-font200.png) | — | `MoreScreenshotTest.more_groups_font200` |

| Group | Rows, in this order |
|---|---|
| Money | Currency · Monthly budget · Default category · Tax on expenses |
| General | Language · Theme · Week starts on · Month starts on |
| Alerts | Notifications · Reminders · the blocked row when it applies |
| Security | PIN authentication · with a PIN: Biometric unlock, Stay unlocked, Lock now |
| Your data | Cloud sync when available · Backup · Clear data |
| About | App version |

Above them, unchanged: the privacy line and Tools. Headings, cards and rows are the ones More uses today.

![](../screenshots/screens/more-groups-pin-off-annotated.png)

1. **Headings** — *accessibility, R18.* Read as headings, so a screen reader can jump from group to group. When the text is large → they wrap, never cut. When a group has no rows → its heading is not shown.
2. **Alerts and Security** — *state, R17.* When a PIN is set or removed → rows appear or disappear only under PIN authentication, and the page keeps its scroll position. When the phone blocks reminders → the blocked row is directly under Reminders.

## States

### Your profile and the corner of More (REQ-MORE-3)

| State | Shows when | Requirement | Light | Dark | Implementation |
|---|---|---|---|---|---|
| Corner · initial | More hub: a name, no picture; also while a photo is read | R1, R8 | ![Corner · initial · light](../screenshots/screens/more-profile-corner-initial-light.png) | ![Corner · initial · dark](../screenshots/screens/more-profile-corner-initial-dark.png) | `MoreProfileScreenshotTest.corner_initial` |
| Corner · person icon | More hub: no name, no picture | R1, R8 | ![Corner · person icon · light](../screenshots/screens/more-profile-corner-noname-light.png) | ![Corner · person icon · dark](../screenshots/screens/more-profile-corner-noname-dark.png) | `MoreProfileScreenshotTest.corner_noname` |
| Corner · avatar | More hub: an avatar is saved | R8 | ![Corner · avatar · light](../screenshots/screens/more-profile-corner-avatar-light.png) | ![Corner · avatar · dark](../screenshots/screens/more-profile-corner-avatar-dark.png) | `MoreProfileScreenshotTest.corner_avatar` |
| Corner · photo | More hub: a photo is saved | R8 | ![Corner · photo · light](../screenshots/screens/more-profile-corner-photo-light.png) | ![Corner · photo · dark](../screenshots/screens/more-profile-corner-photo-dark.png) | `MoreProfileScreenshotTest.corner_photo` |
| Saved | More hub, after a successful Save: toast "Profile saved" above the bottom bar | R4 | ![Saved · light](../screenshots/screens/more-profile-corner-saved-light.png) | ![Saved · dark](../screenshots/screens/more-profile-corner-saved-dark.png) | `MoreProfileScreenshotTest.corner_saved` |
| Opened | nothing differs from what is saved; Save disabled | R2, R4 | ![Opened · light](../screenshots/screens/more-profile-default-light.png) | ![Opened · dark](../screenshots/screens/more-profile-default-dark.png) | `MoreProfileScreenshotTest.profile_default` |
| Editing | name or picture differs; Save enabled, pinned above the keyboard | R4 | ![Editing · light](../screenshots/screens/more-profile-editing-light.png) | ![Editing · dark](../screenshots/screens/more-profile-editing-dark.png) | `MoreProfileScreenshotTest.profile_editing` |
| No name | empty name: "Hi there", person icon, hint "Your name" | R3 | ![No name · light](../screenshots/screens/more-profile-empty-light.png) | ![No name · dark](../screenshots/screens/more-profile-empty-dark.png) | `MoreProfileScreenshotTest.profile_empty` |
| Longest name | 30 characters: the greeting wraps | R3 | ![Longest name · light](../screenshots/screens/more-profile-long-light.png) | ![Longest name · dark](../screenshots/screens/more-profile-long-dark.png) | `MoreProfileScreenshotTest.profile_long` |
| Preparing photo | a chosen photo is being processed: ring on the picture, Save disabled | R7 | ![Preparing photo · light](../screenshots/screens/more-profile-processing-light.png) | ![Preparing photo · dark](../screenshots/screens/more-profile-processing-dark.png) | `MoreProfileScreenshotTest.profile_processing` |
| Saving | spinner in Save, inputs locked | R4 | ![Saving · light](../screenshots/screens/more-profile-saving-light.png) | ![Saving · dark](../screenshots/screens/more-profile-saving-dark.png) | `MoreProfileScreenshotTest.profile_saving` |
| Save failed | message above Save, edits kept | R5 | ![Save failed · light](../screenshots/screens/more-profile-failed-light.png) | ![Save failed · dark](../screenshots/screens/more-profile-failed-dark.png) | `MoreProfileScreenshotTest.profile_failed` |
| Picture sheet · avatar | the current avatar is ringed; "Remove picture" shown | R7 | ![Picture sheet · avatar · light](../screenshots/screens/more-profile-picture-avatar-light.png) | ![Picture sheet · avatar · dark](../screenshots/screens/more-profile-picture-avatar-dark.png) | `MoreProfileScreenshotTest.picture_avatar` |
| Picture sheet · none | no picture: no "Remove picture" | R7 | ![Picture sheet · none · light](../screenshots/screens/more-profile-picture-none-light.png) | ![Picture sheet · none · dark](../screenshots/screens/more-profile-picture-none-dark.png) | `MoreProfileScreenshotTest.picture_none` |
| Picture sheet · photo | the photo row is ringed and shows the photo | R7 | ![Picture sheet · photo · light](../screenshots/screens/more-profile-picture-photo-light.png) | ![Picture sheet · photo · dark](../screenshots/screens/more-profile-picture-photo-dark.png) | `MoreProfileScreenshotTest.picture_photo` |
| Picture sheet · refused | the photo could not be read: message under "Choose a photo", picture unchanged | R7 | ![Picture sheet · refused · light](../screenshots/screens/more-profile-picture-refused-light.png) | ![Picture sheet · refused · dark](../screenshots/screens/more-profile-picture-refused-dark.png) | `MoreProfileScreenshotTest.picture_refused` |
| Name open | signed in with Google and the pencil was tapped | R2 | ![Name open · light](../screenshots/screens/more-profile-name-open-light.png) | ![Name open · dark](../screenshots/screens/more-profile-name-open-dark.png) | `MoreProfileScreenshotTest.name_open` `MoreProfileScreenshotTest.name_open_dark` |
| Crop · opened | a photo was chosen: the largest square, centred | R7 | ![Crop · opened · light](../screenshots/screens/picture-crop-open-light.png) | ![Crop · opened · dark](../screenshots/screens/picture-crop-open-dark.png) | `MoreProfileScreenshotTest.crop_open` `MoreProfileScreenshotTest.crop_open_dark` |
| Crop · moved | the square was dragged and resized | R7 | ![Crop · moved · light](../screenshots/screens/picture-crop-moved-light.png) | ![Crop · moved · dark](../screenshots/screens/picture-crop-moved-dark.png) | `MoreProfileScreenshotTest.crop_moved` `MoreProfileScreenshotTest.crop_moved_dark` |
| Crop · preparing | Use this picture was tapped | R7 | ![Crop · preparing · light](../screenshots/screens/picture-crop-busy-light.png) | ![Crop · preparing · dark](../screenshots/screens/picture-crop-busy-dark.png) | `MoreProfileScreenshotTest.crop_busy` `MoreProfileScreenshotTest.crop_busy_dark` |
| Google · offer | no Google account on the phone | REQ-ONB-2 R14 | ![Google · offer · light](../screenshots/screens/more-profile-google-offer-light.png) | ![Google · offer · dark](../screenshots/screens/more-profile-google-offer-dark.png) | `MoreProfileScreenshotTest.google_offer` `MoreProfileScreenshotTest.google_offer_dark` |
| Google · copy on | the profile copy is on; the name is locked; the whole card opens Google Drive | R2, REQ-SYNC-2 R1, R8 | ![Google · copy on · light](../screenshots/screens/more-profile-google-on-light.png) | ![Google · copy on · dark](../screenshots/screens/more-profile-google-on-dark.png) | `MoreProfileScreenshotTest.google_on` `MoreProfileScreenshotTest.google_on_dark` |
| Google · updating | the copy is being checked or sent | REQ-SYNC-2 R8 | ![Google · updating · light](../screenshots/screens/more-profile-google-checking-light.png) | ![Google · updating · dark](../screenshots/screens/more-profile-google-checking-dark.png) | `MoreProfileScreenshotTest.google_checking` `MoreProfileScreenshotTest.google_checking_dark` |
| Google · copy off | signed in, profile switch off | REQ-SYNC-2 R3 | ![Google · copy off · light](../screenshots/screens/more-profile-google-off-light.png) | ![Google · copy off · dark](../screenshots/screens/more-profile-google-off-dark.png) | `MoreProfileScreenshotTest.google_off` `MoreProfileScreenshotTest.google_off_dark` |
| Google · no Drive access | Google asks for permission again | REQ-SYNC-2 R7 | ![Google · no Drive access · light](../screenshots/screens/more-profile-google-noaccess-light.png) | ![Google · no Drive access · dark](../screenshots/screens/more-profile-google-noaccess-dark.png) | `MoreProfileScreenshotTest.google_no_access` `MoreProfileScreenshotTest.google_no_access_dark` |
| Google · Drive not reached | the last save could not be sent | REQ-SYNC-2 R8 | ![Google · Drive not reached · light](../screenshots/screens/more-profile-google-failed-light.png) | ![Google · Drive not reached · dark](../screenshots/screens/more-profile-google-failed-dark.png) | `MoreProfileScreenshotTest.google_failed` `MoreProfileScreenshotTest.google_failed_dark` |
| Google · Drive refused | Drive is full or busy | REQ-SYNC-2 R8 | ![Google · Drive refused · light](../screenshots/screens/more-profile-google-refused-light.png) | ![Google · Drive refused · dark](../screenshots/screens/more-profile-google-refused-dark.png) | `MoreProfileScreenshotTest.google_refused` `MoreProfileScreenshotTest.google_refused_dark` |
| Google · copy from a newer app | this version cannot read the copy | REQ-ONB-2 R23 | ![Google · copy from a newer app · light](../screenshots/screens/more-profile-google-newer-light.png) | ![Google · copy from a newer app · dark](../screenshots/screens/more-profile-google-newer-dark.png) | `MoreProfileScreenshotTest.google_newer` `MoreProfileScreenshotTest.google_newer_dark` |

### Start of the week and month (REQ-MORE-4)

Two rows in Settings after Monthly budget; each opens a sheet.

| State | Shows when | Light | Dark | Implementation |
|---|---|---|---|---|
| Rows · nothing chosen | first use, or after Clear all data | ![](../screenshots/screens/calendar-start-more-default-light.png) | ![](../screenshots/screens/calendar-start-more-default-dark.png) | `CalendarStartScreenshotTest.more_default` `CalendarStartScreenshotTest.more_default_dark` |
| Rows · chosen | a choice was saved | ![](../screenshots/screens/calendar-start-more-chosen-light.png) | ![](../screenshots/screens/calendar-start-more-chosen-dark.png) | `CalendarStartScreenshotTest.more_chosen` `CalendarStartScreenshotTest.more_chosen_dark` |
| Week starts on | opened; follows the phone | ![](../screenshots/screens/calendar-start-week-default-light.png) | ![](../screenshots/screens/calendar-start-week-default-dark.png) | `CalendarStartScreenshotTest.week_default` `CalendarStartScreenshotTest.week_default_dark` |
| Week starts on · Sunday | Sunday is the saved choice | ![](../screenshots/screens/calendar-start-week-chosen-light.png) | ![](../screenshots/screens/calendar-start-week-chosen-dark.png) | `CalendarStartScreenshotTest.week_chosen` `CalendarStartScreenshotTest.week_chosen_dark` |
| Month starts on · unchanged | the picked day is the saved one; Save disabled | ![](../screenshots/screens/calendar-start-month-default-light.png) | ![](../screenshots/screens/calendar-start-month-default-dark.png) | `CalendarStartScreenshotTest.month_default` `CalendarStartScreenshotTest.month_default_dark` |
| Month starts on · another day | a day was picked, its dates are shown; Save enabled | ![](../screenshots/screens/calendar-start-month-day15-light.png) | ![](../screenshots/screens/calendar-start-month-day15-dark.png) | `CalendarStartScreenshotTest.month_day15` `CalendarStartScreenshotTest.month_day15_dark` |
| Month starts on · after 28 | the picked day is missing in shorter months | ![](../screenshots/screens/calendar-start-month-day31-light.png) | ![](../screenshots/screens/calendar-start-month-day31-dark.png) | `CalendarStartScreenshotTest.month_day31` `CalendarStartScreenshotTest.month_day31_dark` |
| Month starts on · saving | Save was tapped: spinner in Save, days locked | — standard button spinner, no mockup | — same | `CalendarStartScreenshotTest.month_saving` `CalendarStartScreenshotTest.month_saving_dark` |
| Month starts on · not saved | saving failed: the pick stays, a message says so | ![](../screenshots/screens/calendar-start-month-not-saved-light.png) | ![](../screenshots/screens/calendar-start-month-not-saved-dark.png) | `CalendarStartScreenshotTest.month_not_saved` `CalendarStartScreenshotTest.month_not_saved_dark` |

| Stress | Image | Implementation |
|---|---|---|
| Month sheet · 360×640 | ![](../screenshots/screens/calendar-start-month-day15-compact.png) | `CalendarStartScreenshotTest.month_day15_compact` |
| Month sheet · 200% text | ![](../screenshots/screens/calendar-start-month-day15-font200.png) | `CalendarStartScreenshotTest.month_day31_font200` |
| Month sheet · short window | ![](../screenshots/screens/calendar-start-month-day15-landscape.png) | `CalendarStartScreenshotTest.month_day15_landscape` |
| Month sheet · 130% text | — no mockup, rendered from the build | `CalendarStartScreenshotTest.month_day15_font130` |
| Week sheet · 360×640 | ![](../screenshots/screens/calendar-start-week-chosen-compact.png) | `CalendarStartScreenshotTest.week_chosen_compact` |
| Week sheet · 200% text | ![](../screenshots/screens/calendar-start-week-chosen-font200.png) | `CalendarStartScreenshotTest.week_chosen_font200` |
| Week sheet · short window | — no mockup, rendered from the build | `CalendarStartScreenshotTest.week_chosen_landscape` |

- **Composition:** settings rows with the calendar icon and the value in the mono style; `ProBottomSheet`; four `ProOptionRow`s (the first with a second line, "Now Monday"); `ProDayOfMonthGrid` (seven columns, 44dp high, no weekday names); a tinted box with this month's dates; `ProButton` Primary Lg.
- **Overflow:** caption, days and dates box scroll with a faded edge; the title and Save stay. The week sheet scrolls as a whole.

### Monthly budget (REQ-UI-6 R8–R10)

| State | Shows when | Light | Dark | Implementation |
|---|---|---|---|---|
| Saved amount | a budget is saved; the first step | ![](../screenshots/screens/13-budget-view-light.png) | ![](../screenshots/screens/13-budget-view-dark.png) | `BudgetScreenshotTest.budget_view` |
| Edit budget | Edit budget was tapped | ![](../screenshots/screens/13-budget-edit-light.png) | ![](../screenshots/screens/13-budget-edit-dark.png) | `BudgetScreenshotTest.budget_edit` |
| Edit budget · zero | the typed amount is zero; Save disabled | ![](../screenshots/screens/13-budget-zero-light.png) | ![](../screenshots/screens/13-budget-zero-dark.png) | `BudgetScreenshotTest.budget_edit_zero` |
| Set a budget | no budget is saved, or the switch was turned on | ![](../screenshots/screens/13-budget-first-light.png) | ![](../screenshots/screens/13-budget-first-dark.png) | `BudgetScreenshotTest.budget_first` |
| Switched off | the switch was turned off on this visit | ![](../screenshots/screens/13-budget-off-light.png) | ![](../screenshots/screens/13-budget-off-dark.png) | `BudgetScreenshotTest.budget_off` |
| Month row · day 1 | the month starts on day 1 | ![](../screenshots/screens/calendar-start-budget-day1-light.png) | ![](../screenshots/screens/calendar-start-budget-day1-dark.png) | `BudgetScreenshotTest.budget_view` |
| Month row · another day | the month starts on another day: its dates in the row, the day in the reset line | ![](../screenshots/screens/calendar-start-budget-day15-light.png) | ![](../screenshots/screens/calendar-start-budget-day15-dark.png) | `BudgetScreenshotTest.month_day15` `BudgetScreenshotTest.month_day15_dark` |
| Not read yet | the saved budget is still being read: title only | — | — | `BudgetScreenshotTest.budget_reading` |
| Stress · 360×640, 200% text: the step scrolls | large text, small phone | ![](../screenshots/screens/13-budget-edit-font200.png) |  | `BudgetScreenshotTest.budget_edit_compact_font200` |
| Stress · longest amount, 200% text: digits shrink, never cut | $999,999,999.99 | ![](../screenshots/screens/13-budget-view-long-font200.png) |  | `BudgetScreenshotTest.budget_view_longest_font200` |
| Stress · short window 844×390: the step scrolls | landscape or split screen | ![](../screenshots/screens/13-budget-edit-landscape.png) |  | `BudgetScreenshotTest.budget_edit_landscape` |

### Tax on expenses row (REQ-LOG-2 R2)

| State | Shows when | Light | Dark | Implementation |
|---|---|---|---|---|
| Off | the default | ![](../screenshots/screens/13-tax-off-light.png) | ![](../screenshots/screens/13-tax-off-dark.png) | `MoreScreenshotTest.more_tax_off` `MoreScreenshotTest.more_tax_off_dark` |
| On | the usual percent | ![](../screenshots/screens/13-tax-on-light.png) | ![](../screenshots/screens/13-tax-on-dark.png) | `MoreScreenshotTest.more_tax_on` `MoreScreenshotTest.more_tax_on_dark` |
| Category missing | tax is on and no chosen category exists any more | ![](../screenshots/screens/13-tax-choose-category-light.png) | ![](../screenshots/screens/13-tax-choose-category-dark.png) | `MoreScreenshotTest.more_tax_choose_category` `MoreScreenshotTest.more_tax_choose_category_dark` |

The row is the last setting above App version and opens [33 · Tax on expenses](33-tax-on-expenses.md). Until the setting is read its value is empty, never **Off**.

### More hub

![More hub](../screenshots/screens/more-hub.png)

### More hub — one Backup row (REQ-IE-2)

One row, **Backup**, stands above Clear data in place of Data export and Data import. It opens [38 Backup](38-backup.md).

| State | Shows when | Light | Dark | Implementation |
|---|---|---|---|---|
| Backup row | always | ![Backup row · light](../screenshots/screens/more-hub-backup-light.png) | ![Backup row · dark](../screenshots/screens/more-hub-backup-dark.png) | `MoreNotificationsRowScreenshotTest.more_hub_notifications_on` `MoreNotificationsRowScreenshotTest.more_hub_notifications_on_dark` |

### More hub — Notifications row (refined, REQ-NOTIF-1)

Rendered from the implementation (`MoreNotificationsRowScreenshotTest`, tall artboard so the row is
visible); the older `more-hub.png` above predates the row.

| Light (on) | Dark (on) | Annotated |
|---|---|---|
| ![Notifications row · light](../screenshots/screens/more-hub-notifications-light.png) | ![Notifications row · dark](../screenshots/screens/more-hub-notifications-dark.png) | ![Notifications row · annotated](../screenshots/screens/more-hub-notifications-annotated.png) |

### Currency

![Currency](../screenshots/screens/more-currency.png)

### Data export, Data import

Replaced by [38 Backup](38-backup.md) (REQ-IE-2). The sections about them below describe the former pages.

### Clear data

Replaced by [37 Clear data](37-clear-data.md) (REQ-MORE-5).

### Google Drive (REQ-SYNC-2)

One screen for the account, the profile copy and record sync. Opened from the More row and from the card in Your profile.

| State | Shows when | Requirement | Light | Dark | Implementation |
|---|---|---|---|---|---|
| Signed out | no Google account on the phone | R2, R12 | ![Signed out · light](../screenshots/screens/more-drive-start-light.png) | ![Signed out · dark](../screenshots/screens/more-drive-start-dark.png) | `GoogleDriveScreenshotTest.start` `GoogleDriveScreenshotTest.start_dark` |
| Signed out, nothing chosen | both switches are off; the button waits | R3 | ![Signed out, nothing chosen · light](../screenshots/screens/more-drive-start-none-light.png) | ![Signed out, nothing chosen · dark](../screenshots/screens/more-drive-start-none-dark.png) | `GoogleDriveScreenshotTest.startNone` `GoogleDriveScreenshotTest.startNone_dark` |
| Google is opening | after Continue with Google | R2 | ![Google is opening · light](../screenshots/screens/more-drive-opening-light.png) | ![Google is opening · dark](../screenshots/screens/more-drive-opening-dark.png) | `GoogleDriveScreenshotTest.opening` `GoogleDriveScreenshotTest.opening_dark` |
| Sign-in failed | no connection, no Google account on the phone, or Google refused | R8 | ![Sign-in failed · light](../screenshots/screens/more-drive-start-problem-light.png) | ![Sign-in failed · dark](../screenshots/screens/more-drive-start-problem-dark.png) | `GoogleDriveScreenshotTest.problem` `GoogleDriveScreenshotTest.problem_dark` |
| Sign-in closed | the user closed Google's window | R8 | ![Sign-in closed · light](../screenshots/screens/more-drive-start-closed-light.png) | ![Sign-in closed · dark](../screenshots/screens/more-drive-start-closed-dark.png) | `GoogleDriveScreenshotTest.closed` `GoogleDriveScreenshotTest.closed_dark` |
| Not read yet | a moment after opening; only the header | R15 | ![Not read yet · light](../screenshots/screens/more-drive-loading-light.png) | ![Not read yet · dark](../screenshots/screens/more-drive-loading-dark.png) | `GoogleDriveScreenshotTest.loading` `GoogleDriveScreenshotTest.loading_dark` |
| Both on | signed in, last sync worked | R1, R3 | ![Both on · light](../screenshots/screens/more-drive-on-light.png) | ![Both on · dark](../screenshots/screens/more-drive-on-dark.png) | `GoogleDriveScreenshotTest.on` `GoogleDriveScreenshotTest.on_dark` |
| Working | after signing in, turning something on, or Sync now | R11 | ![Working · light](../screenshots/screens/more-drive-first-light.png) | ![Working · dark](../screenshots/screens/more-drive-first-dark.png) | `GoogleDriveScreenshotTest.working` `GoogleDriveScreenshotTest.working_dark` |
| First sync done | records were on the phone and in Drive | R11 | ![First sync done · light](../screenshots/screens/more-drive-merged-light.png) | ![First sync done · dark](../screenshots/screens/more-drive-merged-dark.png) | `GoogleDriveScreenshotTest.merged` `GoogleDriveScreenshotTest.merged_dark` |
| Only the profile | records are off | R3, R10 | ![Only the profile · light](../screenshots/screens/more-drive-profile-only-light.png) | ![Only the profile · dark](../screenshots/screens/more-drive-profile-only-dark.png) | `GoogleDriveScreenshotTest.profileOnly` `GoogleDriveScreenshotTest.profileOnly_dark` |
| Only the records | profile is off | R3 | ![Only the records · light](../screenshots/screens/more-drive-records-only-light.png) | ![Only the records · dark](../screenshots/screens/more-drive-records-only-dark.png) | `GoogleDriveScreenshotTest.recordsOnly` `GoogleDriveScreenshotTest.recordsOnly_dark` |
| Turning records on | Google is asked for permission | R5 | ![Turning records on · light](../screenshots/screens/more-drive-asking-light.png) | ![Turning records on · dark](../screenshots/screens/more-drive-asking-dark.png) | `GoogleDriveScreenshotTest.asking` `GoogleDriveScreenshotTest.asking_dark` |
| Drive access declined | the user said no in Google's window | R5 | ![Drive access declined · light](../screenshots/screens/more-drive-declined-light.png) | ![Drive access declined · dark](../screenshots/screens/more-drive-declined-dark.png) | `GoogleDriveScreenshotTest.declined` `GoogleDriveScreenshotTest.declined_dark` |
| Signed in, nothing kept | both switches are off | R3 | ![Signed in, nothing kept · light](../screenshots/screens/more-drive-none-light.png) | ![Signed in, nothing kept · dark](../screenshots/screens/more-drive-none-dark.png) | `GoogleDriveScreenshotTest.none` `GoogleDriveScreenshotTest.none_dark` |
| Drive access needed | Google no longer gives permission silently | R7 | ![Drive access needed · light](../screenshots/screens/more-drive-access-light.png) | ![Drive access needed · dark](../screenshots/screens/more-drive-access-dark.png) | `GoogleDriveScreenshotTest.access` `GoogleDriveScreenshotTest.access_dark` |
| No connection | the last record sync found no connection | R8 | ![No connection · light](../screenshots/screens/more-drive-offline-light.png) | ![No connection · dark](../screenshots/screens/more-drive-offline-dark.png) | `GoogleDriveScreenshotTest.offline` `GoogleDriveScreenshotTest.offline_dark` |
| Drive refused | Drive is full, busy or said no twice | R6, R8 | ![Drive refused · light](../screenshots/screens/more-drive-refused-light.png) | ![Drive refused · dark](../screenshots/screens/more-drive-refused-dark.png) | `GoogleDriveScreenshotTest.refused` `GoogleDriveScreenshotTest.refused_dark` |
| Written by a newer app | another phone has a newer version | R8 | ![Written by a newer app · light](../screenshots/screens/more-drive-newer-light.png) | ![Written by a newer app · dark](../screenshots/screens/more-drive-newer-dark.png) | `GoogleDriveScreenshotTest.newer` `GoogleDriveScreenshotTest.newer_dark` |
| Copy unreadable | the copy in Drive is damaged | R8 | ![Copy unreadable · light](../screenshots/screens/more-drive-unreadable-light.png) | ![Copy unreadable · dark](../screenshots/screens/more-drive-unreadable-dark.png) | `GoogleDriveScreenshotTest.unreadable` `GoogleDriveScreenshotTest.unreadable_dark` |
| Offline mode | the app's offline switch is on | R16 | ![Offline mode · light](../screenshots/screens/more-drive-paused-light.png) | ![Offline mode · dark](../screenshots/screens/more-drive-paused-dark.png) | `GoogleDriveScreenshotTest.paused` `GoogleDriveScreenshotTest.paused_dark` |
| Remove asks first | Remove Google account was tapped | R9 | ![Remove asks first · light](../screenshots/screens/more-drive-remove-light.png) | ![Remove asks first · dark](../screenshots/screens/more-drive-remove-dark.png) | `GoogleDriveScreenshotTest.remove` `GoogleDriveScreenshotTest.remove_dark` |
| More row | every value the row can have; empty until read, no row without Google | R8, R12, R15 | ![More row · light](../screenshots/screens/more-drive-row-light.png) | ![More row · dark](../screenshots/screens/more-drive-row-dark.png) | `GoogleDriveScreenshotTest.row` `GoogleDriveScreenshotTest.row_dark` |

Stress: [200% text, failed sign-in](../screenshots/screens/more-drive-start-problem-font200.png) · [landscape, failed sign-in](../screenshots/screens/more-drive-start-problem-landscape.png) · [200% text, access needed](../screenshots/screens/more-drive-access-font200.png) · [200% text, newer app](../screenshots/screens/more-drive-newer-font200.png) · [small phone](../screenshots/screens/more-drive-access-compact.png) · [tablet](../screenshots/screens/more-drive-access-expanded.png)

- **Composition:** `ProFlatHeader`; account card; item card with two switch rows and a state line each; records card ("Sync automatically", "Wi-Fi only"); red text action; `ProButton` Primary Lg pinned at the bottom. Signed out: title, text, item card, note, Google button.
- **Overflow:** everything between the header and the bottom button scrolls. The bottom button and its note stay. A sign-in message sits at the end of the scrolling part, just above the button when there is room, and is scrolled into view when there is not.
- **Edge cases:** a long address wraps, never cut; button texts wrap and the button grows; records on but never synced says "Not synced yet"; the switch and tile stay centred beside tall text.
- **Navigation:** back → the screen it was opened from (More, or Your profile with its edits kept). The dialog closes first.

### Google Drive — protected copy, new phone and checks (REQ-SYNC-3)

These states add to the table above and win where an older image differs: every signed-in state now has the **Protected** row.

| State | Shows when | Requirement | Light | Dark | Implementation |
|---|---|---|---|---|---|
| Signed out, how the copy is locked | no Google account in the app | R10 | ![Signed out, how the copy is locked · light](../screenshots/screens/more-drive-start-protected-light.png) | ![Signed out, how the copy is locked · dark](../screenshots/screens/more-drive-start-protected-dark.png) | `GoogleDriveScreenshotTest.start` `GoogleDriveScreenshotTest.start_dark` |
| Synced, no Drive PIN | the last sync worked | R23 | ![Synced, no Drive PIN · light](../screenshots/screens/more-drive-synced-light.png) | ![Synced, no Drive PIN · dark](../screenshots/screens/more-drive-synced-dark.png) | `GoogleDriveScreenshotTest.on` `GoogleDriveScreenshotTest.on_dark` |
| Synced, Drive PIN on | the PIN is on, set on this or another phone | R24 | ![Synced, Drive PIN on · light](../screenshots/screens/more-drive-pin-on-light.png) | ![Synced, Drive PIN on · dark](../screenshots/screens/more-drive-pin-on-dark.png) | `GoogleDriveScreenshotTest.pinOn` `GoogleDriveScreenshotTest.pinOn_dark` |
| PIN just turned on | Drive has stored the PIN | R23 | ![PIN just turned on · light](../screenshots/screens/more-drive-pin-changed-light.png) | ![PIN just turned on · dark](../screenshots/screens/more-drive-pin-changed-dark.png) | `GoogleDriveScreenshotTest.pinJustOn` `GoogleDriveScreenshotTest.pinJustOn_dark` |
| New phone, PIN needed | the copy has a Drive PIN and this phone has not entered it | R24, R25 | ![New phone, PIN needed · light](../screenshots/screens/more-drive-needs-pin-light.png) | ![New phone, PIN needed · dark](../screenshots/screens/more-drive-needs-pin-dark.png) | `GoogleDriveScreenshotTest.pinNeeded` `GoogleDriveScreenshotTest.pinNeeded_dark` |
| Newest months first | the first sync on this phone is running | R8 | ![Newest months first · light](../screenshots/screens/more-drive-restoring-light.png) | ![Newest months first · dark](../screenshots/screens/more-drive-restoring-dark.png) | `GoogleDriveScreenshotTest.restoring` `GoogleDriveScreenshotTest.restoring_dark` `GoogleDriveScreenshotTest.restoreStart` `GoogleDriveScreenshotTest.restoreStart_dark` |
| One-time update of the copy | the copy still has the old form | R20 | ![One-time update of the copy · light](../screenshots/screens/more-drive-updating-light.png) | ![One-time update of the copy · dark](../screenshots/screens/more-drive-updating-dark.png) | `GoogleDriveScreenshotTest.updating` `GoogleDriveScreenshotTest.updating_dark` |
| One part not readable | a file in Drive was damaged | R14 | ![One part not readable · light](../screenshots/screens/more-drive-damaged-light.png) | ![One part not readable · dark](../screenshots/screens/more-drive-damaged-dark.png) | `GoogleDriveScreenshotTest.damaged` `GoogleDriveScreenshotTest.damaged_dark` |
| Something to check | at least one pair has no answer | R17 | ![Something to check · light](../screenshots/screens/more-drive-to-check-light.png) | ![Something to check · dark](../screenshots/screens/more-drive-to-check-dark.png) | `GoogleDriveScreenshotTest.toCheck` `GoogleDriveScreenshotTest.toCheck_dark` |
| Two things at once | a damaged part and pairs to check | R14, R17 | ![Two things at once · light](../screenshots/screens/more-drive-both-light.png) | ![Two things at once · dark](../screenshots/screens/more-drive-both-dark.png) | `GoogleDriveScreenshotTest.twoThings` `GoogleDriveScreenshotTest.twoThings_dark` |
| Row · something to check | pairs wait for an answer | R17 | ![Row · something to check · light](../screenshots/screens/more-drive-row-check-light.png) | ![Row · something to check · dark](../screenshots/screens/more-drive-row-check-dark.png) | `GoogleDriveScreenshotTest.row` `GoogleDriveScreenshotTest.row_dark` |
| Row · PIN needed | this phone still needs the Drive PIN | R24 | ![Row · PIN needed · light](../screenshots/screens/more-drive-row-pin-light.png) | ![Row · PIN needed · dark](../screenshots/screens/more-drive-row-pin-dark.png) | `GoogleDriveScreenshotTest.row` `GoogleDriveScreenshotTest.row_dark` |

- **Protected row:** hidden until the lock of the copy is known. **Add PIN** or **Change** opens [Drive PIN](34-drive-pin.md).
- **Something to check:** **Check** opens [Same expense?](35-same-expense.md). It never hides a damaged part.
- **More row:** a grey line when there is something to check, an amber one when the Drive PIN is needed.
- **Delete the Drive copy** is the last row of the Records card while records are kept in Drive, and after a deletion that did not finish. It and the notice "The Drive copy was deleted from another phone" are in [37 Clear data](37-clear-data.md).

### Cloud sync — one row, one screen (REQ-SYNC-3 R37–R40)

Replaces the Data security row, banner and screen. The Google Drive screen above is now called **Cloud sync**; where its older images differ, these win. The status card at its top, the plain cloud on the row and "Waiting to sync" are in [36](36-cloud-sync-status.md), which wins over the images here.

| State | Shows when | Requirement | Light | Dark | Implementation |
|---|---|---|---|---|---|
| Row · PIN needed | the records wait for the Drive PIN | R37, R40 | ![Row · PIN needed · light](../screenshots/screens/more-cloud-row-pin-light.png) | ![Row · PIN needed · dark](../screenshots/screens/more-cloud-row-pin-dark.png) | `MoreScreenshotTest.more_hub_cloud_pin` `MoreScreenshotTest.more_hub_cloud_pin_dark` |
| Row · synced | the last sync worked | R37, R40 | ![Row · synced · light](../screenshots/screens/more-cloud-row-synced-light.png) | as the light one | `MoreScreenshotTest.more_hub_cloud_synced` `MoreScreenshotTest.more_hub_cloud_synced_dark` |
| Row · switched off | Online mode is off | R40 | ![Row · switched off · light](../screenshots/screens/more-cloud-row-paused-light.png) | as the light one | `GoogleDriveScreenshotTest.row` `GoogleDriveScreenshotTest.row_dark` |
| Cloud sync · synced | signed in, last sync worked | R38 | ![Cloud sync · synced · light](../screenshots/screens/more-cloud-on-light.png) | ![Cloud sync · synced · dark](../screenshots/screens/more-cloud-on-dark.png) | `GoogleDriveScreenshotTest.on` `GoogleDriveScreenshotTest.on_dark` |
| Cloud sync · Online mode off | the switch is off, here or on the row | R38 | ![Cloud sync · Online mode off · light](../screenshots/screens/more-cloud-offline-light.png) | ![Cloud sync · Online mode off · dark](../screenshots/screens/more-cloud-offline-dark.png) | `GoogleDriveScreenshotTest.paused` `GoogleDriveScreenshotTest.paused_dark` |
| Cloud sync · PIN needed | the records wait for the Drive PIN | R39 | ![Cloud sync · PIN needed · light](../screenshots/screens/more-cloud-pin-light.png) | ![Cloud sync · PIN needed · dark](../screenshots/screens/more-cloud-pin-dark.png) | `GoogleDriveScreenshotTest.pinNeeded` `GoogleDriveScreenshotTest.pinNeeded_dark` |
| Cloud sync · PIN needed, no connection | as above, and the last sync found no connection | R38, R39 | ![Cloud sync · PIN needed, no connection · light](../screenshots/screens/more-cloud-pin-noconn-light.png) | ![Cloud sync · PIN needed, no connection · dark](../screenshots/screens/more-cloud-pin-noconn-dark.png) | `GoogleDriveScreenshotTest.pinNeeded_noConnection` `GoogleDriveScreenshotTest.pinNeeded_noConnection_dark` |
| Cloud sync · signed out | no Google account in the app | R38 | ![Cloud sync · signed out · light](../screenshots/screens/more-cloud-start-light.png) | ![Cloud sync · signed out · dark](../screenshots/screens/more-cloud-start-dark.png) | `GoogleDriveScreenshotTest.start` `GoogleDriveScreenshotTest.start_dark` `GoogleDriveScreenshotTest.startOffline` `GoogleDriveScreenshotTest.startOffline_dark` |

- **Row:** directly below Monthly budget. Gray cloud in the settings tile, name, one status line, `ProSwitch`. Not connected, off or not read yet: a value and a chevron, no switch.
- **Reminder strip:** `ProReminderStrip` inside the same list item, 16dp from its sides, `surfaceInset`, `tileSmall`; amber icon, `caption` message, `captionBold` action. All of it is one target. For permission an arrow stands in place of the action.
- **Account card:** Google Drive mark, address, what is kept, and the Online / Offline pill (icon and word); below a line the Online mode switch. Signed out, the switch has its own card under the choice of what to keep.
- **Large text:** from 130% the action goes under the message and starts where the message starts. Nothing is cut at 200% or on 360dp.
- **Stress baselines:** `GoogleDriveScreenshotTest.stress_row_compact_font130`, `stress_row_font200`, `stress_row_burmese`, `stress_row_thai`, `stress_pinNeeded_font200`.
- **Navigation:** a tap on the row or on the permission strip → Cloud sync; **Enter PIN** → the Drive PIN entry, and back → More. The switch opens nothing.

## Behavior & interactions

- Feature links: Loans, Shared Costs, Reports, Category List.
- Settings: PIN auth, Biometric (greyed until PIN on), Currency, Monthly budget (drives Budget-Planner header; resets on the day the month starts on, REQ-MORE-4), Default category, Language, Theme (Light/Dark/System), Data export, Clear data, Cloud sync (below Monthly budget; opt-in, off by default), App version.
- Notifications (REQ-NOTIF-1): a Toggle row (`ProIconGlyph.Bell`, "Notifications") directly after
  Theme, **off by default**. Reuses the existing Toggle row (same as Biometric unlock); no new
  component or token. The whole row is the switch's touch target (`toggleable`, role Switch), so a
  tap on the label flips it and the row keeps its neighbours' 60dp height. The bell is used by this
  row only (App version uses the neutral note glyph). Behaviour: see Annotations ①–④.
- Settings rows at large text: the label may wrap to 2 lines; at ≥150% font scale the value (e.g.
  "Not connected") moves under the label instead of squeezing it to an ellipsis.
- Bottom nav: tab labels stop growing at 130% font scale (the bar and Add disc are fixed-size) and
  stay on one line; TalkBack still reads each tab's full label.
- Cloud sync: the row opens one screen for the account, the profile copy and record sync. Nothing is sent before Continue with Google, and never by a switch alone while signed out.
- Currency: single default applied to all entries; selector for common currencies. Tapping a currency only **stages** the pick (Save button disabled until it differs from the current selection); tapping Save opens a confirm dialog — title “Change home currency?”, body “New entries will use {currency name} ({code}) going forward. Existing records keep their original currency.”, actions Save / Cancel. The change only applies on confirm.
- Data export: separate CSVs (expenses / events / loans / shared_costs) zipped into one file — nothing uploaded.
- Clear data: see [37 Clear data](37-clear-data.md); a checked backup comes before anything is removed.
- Biometric tap while PIN off → “Please enable PIN first to use biometric authentication.”

- Start of the week and month: a tap on a week choice saves it and closes the sheet; a month day is picked first, then saved, because it moves the budget. Back, close and a tap outside leave the saved day. Monthly budget opens the same month sheet. Behaviour: see "Annotations — Start of the week and month".
- Monthly budget: the saved amount first, then **Edit budget** opens the keypad with that amount; Save stays on the
  screen and shows the new amount. The first budget is typed directly. The switch removes the budget at once.
  Parts: `AmountDisplay` in a `ProCard`, `ProButton` (SecondaryAccent, pencil), `NumericKeypad`.

## Component composition · M3 mapping

| Component | Role | Compose / M3 |
|---|---|---|
| Profile header row | Name + “all data local” | `custom Row` |
| Settings list rows | Links + value/toggle/chevron | `ListItem / custom Row` |
| Switch | PIN / biometric / notifications toggles | `Switch` |
| Selectable list (Currency) | Single-select w/ check, staged pick + Save | `custom Surface` |
| Export / Clear actions | ZIP export, destructive clear | `Button (filled / error)` |
| Confirm dialog | Clear-data guard · currency-change guard | `AlertDialog` |

## Tokens applied

**Type**

- Screen title — Inter 30sp
- section eyebrow — Geist Mono 11sp upper
- row label — Manrope 14sp, value — mono/ink3

**Color**

- Clear-selected = danger #EF5350
- Export = primary clay
- toggle on = clay

**Shape · spacing**

- row pad 12dp
- field/list radius 14dp
- icon 18–20dp

---

## Foundations (shared reference)

Applies to every screen. Full source: [`../tokens.md`](../tokens.md) · component specs in [`../components/`](../components/).

### Type — three families, one job each

| Role | Family | Size / Line | Tracking | Weight |
|---|---|---|---|---|
| Display amount | Inter | 64 / 64 | -0.025em | Regular |
| Card amount | Inter | 40 / 40 | -0.02em | Regular |
| Hero greeting | Inter | 30 / 32 | -0.015em | Regular |
| Sheet title | Inter | 22 / 24 | -0.01em | Regular |
| Section / day head | Inter | 18 / 20 | -0.01em | Regular |
| Screen header / app-bar | Inter | 17 / 20 | 0 | Regular |
| Body / emphasis / button | Manrope | 14 / 1.4 | 0 / -0.005em | 400–600 |
| Caption | Manrope | 11.5 / 1.4 | 0 | 400–500 |
| Eyebrow / label | Geist Mono | 11 / 1.3 | 0.10–0.12em (upper) | 500–600 |
| Timestamp / figures | Geist Mono | 11.5–12 | 0.04em | 400–500 |

> Amounts are **always Inter**. Compose: `PlatformTextStyle(includeFontPadding = false)` + `LineHeightStyle(Center, Both)` on every title/amount; Inter amount styles use **Regular only** via bundled variable font. The `$` glyph is ≈0.47× the figure in `clay`; decimals (`.00`) sit in `ink3`.

### Color

**Primary — Material blue**

| Token | Hex | Role |
|---|---|---|
| `blue100` / clayTint | `#B3E5FC` | Tint behind icons, active wash |
| `blue300` / claySoft | `#4FC3F7` | Soft accent |
| `blue500` / **clay** | `#039BE5` | **Primary** — actions, active nav, FAB, links, amount accents |
| `blue700` / clayDeep | `#0288D1` | Pressed / deep primary |

**Signal hues**

| Token | Hex | Role |
|---|---|---|
| `green500` / sage | `#4CAF50` | Success, on-track, **I Lent** |
| `sageTint` | `#C8E6C9` | Success badge tint |
| `red400` / danger | `#EF5350` | Destructive, over-budget, **I Owe** |
| `dangerTint` | `#FFCDD2` | Danger badge tint |
| `tag` | `#FB8C00` | **Event @-tags** — the one warm signal |
| `tagTint` | `#FFE0B2` | Tag tile tint |

**Budget progress system**

| Range | State | Color |
|---|---|---|
| 0–100% | On track | soft blue `#B3D4E8` |
| 101–110% | Over budget | warm yellow `#F5E6A3` |
| 110%+ | Significantly over | soft red `#E07070` |

**Neutrals & semantic**

| Token | Hex | Role |
|---|---|---|
| `paper` | `#F5F5F5` | App background |
| `card` / white | `#FFFFFF` | Cards, sheets, nav, fields |
| `ink` | `#212121` | Primary text |
| `ink2` | `#424242` | Secondary text |
| `ink3` | `#757575` | Captions, labels |
| `muted` | `#9E9E9E` | Placeholders |
| `muted2` | `#BDBDBD` | Disabled glyph / empty amount |
| `lineStrong` | `#E0E0E0` | Outlined borders |
| `line` | `rgba(33,33,33,.10)` | Card & row borders |
| `line2` | `rgba(33,33,33,.06)` | Inner dividers |

### M3 ColorScheme & Typography mapping

- `primary` = blue500 `#039BE5` · **`onPrimary` = warm white `#FFFDF6`** (not pure white) · `surface` = white · `background` = paper · `onSurface` = ink · `onSurfaceVariant` = ink3 · `outline` = lineStrong · `outlineVariant` = line · `error` = danger · `tertiary` = tag.
- Success / highlight / budget-progress colors have **no M3 slot** — expose via a custom `ProColors` object.
- `displayLarge` → display amount · `headlineMedium` → screen title · `titleMedium` → section head · `bodyMedium` → body · `labelMedium` → eyebrow · `bodySmall` → caption.

### Shape · spacing · elevation · motion

- **Radius:** chip / pill / FAB = full · button sm/md/lg = 10 / 12 / 14 · numeric key = 12 · field / tile = 14 · card = 16–18 · sheet top = 22 · bottom-nav top = 8.
- **Spacing:** 8dp base rhythm (6 / 8 / 10 / 12 / 16 / 26) · card inner pad 18dp · row 12dp v / 8dp h · touch targets ≥ 44dp (FAB 64).
- **Elevation = drop-shadow only (no M3 tonal tint):** card `0 1 0 / 0 6 16 rgba(33,33,33,.03–.04)` · FAB `0 8 20 rgba(3,155,229,.28)` · nav `0 -6 24 rgba(0,0,0,.10)` · sheet `0 -8 24 rgba(0,0,0,.15)`.
- **Motion** (curve `cubic-bezier(.22,.61,.36,1)`): screen forward/back 280ms · sheet-up 340ms · toast 2400ms · new-row pulse 1800ms · validation shake ±4dp 280ms · tap scale 0.97 / 80ms.

### Conventions

- Single **light** theme. Surfaces pure white on warm-grey paper; **1 px = 1 dp**; tracking values in `em`.
- Wire as a custom `ProExpenseTheme` wrapping `MaterialTheme` with overridden `ColorScheme`, `Typography`, and custom `Dimens` / `Shapes`.
- `--sans` = **Manrope** · `--mono` = **Geist Mono** · `--display` = **Inter** (titles + amounts — never body or controls).

---

_Pro Expense · Android screen spec · light theme · 1 px = 1 dp · captured at 414 × 868 dp from the shipped Hi-Fi build._

## Annotations

### Monthly budget (REQ-UI-6)

![](../screenshots/screens/13-budget-view-annotated.png) ![](../screenshots/screens/13-budget-edit-annotated.png)

Saved amount:

- **① Switch** (behaviour, failure · R10, C22, C23): When turned off → the budget is removed at once; if that fails the switch goes back on with a message. When turned on → the keypad opens empty; Back leaves it off.
- **② Amount** (state · C24): When the budget is still being read → only the title shows, never a zero or a keypad.
- **③ Edit budget** (behaviour · R8, C12): When tapped → the keypad opens with the saved amount.

Edit budget:

- **① Typed amount** (state · C13, C14): When Android closes the app in between → the typed amount is still there. When Back is tapped → it is dropped and the saved amount shows.
- **② Save** (rule, failure · R9, C13, C15, C23): When the amount is zero → disabled. When tapped twice → saved once. When it fails → the keypad stays with the amount and a message.
- **③ Back** (behaviour · C14, C16): When a budget is saved → the saved amount. When this is the first budget → the screen it was opened from.

Notifications row (REQ-NOTIF-1). Markers on `more-hub-notifications-annotated.png`.

### ① Notifications toggle — turning it on

- **Concern:** behaviour · failure
- **Requirement:** R4, R5
- **What happens:** When off and the user taps the row on Android 13+ without the permission → the
  system permission dialog opens; granted → the setting turns on and FCM registers; denied → the
  toggle stays off and the toast "Allow notifications in system settings to turn this on." shows.
  When the permission is already granted → the setting turns on at once.
- **Not shown in the design because:** happens after the tap, in system UI.

### ② Notifications toggle — blocked with no dialog to ask

- **Concern:** behaviour · failure
- **Requirement:** R12
- **What happens:** When notifications are blocked and no runtime request is possible (below
  Android 13, or the app switch is off in system settings) and the user taps → the app's system
  notification settings open (app details as a fallback). On return: allowed → the setting turns
  on; still blocked, or no settings screen could open → the R5 toast shows and the toggle stays off.
- **Not shown in the design because:** spans a trip out of the app and back.

### ③ Notifications toggle — shows the effective state

- **Concern:** state
- **Requirement:** R11
- **What happens:** When More returns to the foreground → the toggle is re-checked and shows on only
  while the setting is on **and** notifications are permitted (e.g. permission revoked in system
  settings → shows off; the stored setting is kept).
- **Not shown in the design because:** depends on system state that changes outside the app.

### ④ Notifications toggle — turning it off, quick repeated taps

- **Concern:** behaviour · rule · privacy
- **Requirement:** R6, R14
- **What happens:** When the user turns it off → FCM auto-init is disabled and the token is deleted,
  so the device stops receiving. When on/off taps come quickly → they apply one at a time, in order;
  a later "on" never starts before the earlier "off" (token deletion) finishes.
- **Not shown in the design because:** background work with no visible state.

<!-- v2-redesign:start -->

## Annotations — Start of the week and month

![](../screenshots/screens/calendar-start-more-calendar-annotated.png) ![](../screenshots/screens/calendar-start-month-day15-annotated.png)

### ① Week row — "Phone's region" is a rule, not a day

- **Concern:** rule · data · **Requirement:** REQ-MORE-4 R1, R2, C2
- **What happens:** While nothing is chosen the row shows the day the phone's region gives, and follows the phone when its region changes. When the value is not read yet the row is there without a value.
- **Not shown in the design because:** depends on the phone.

### ② Month row — two ways in

- **Concern:** navigation · **Requirement:** REQ-MORE-4 R1, R12
- **What happens:** The same sheet opens from here and from Monthly budget; back and close return to the page it was opened from. If the app locks meanwhile, the picked day is still there after unlocking.
- **Not shown in the design because:** happens after the tap.

### ③ Days — a choice, nothing is saved yet

- **Concern:** behaviour · edge case · **Requirement:** REQ-MORE-4 R3–R5, C8, C11
- **What happens:** Each tap updates the dates of the current month. After 28 the note about shorter months appears. TalkBack reads "Day 15", selected or not. Closing the sheet drops the pick.
- **Not shown in the design because:** happens after the tap.

### ④ Save — once, and it can fail

- **Concern:** failure · state change · **Requirement:** REQ-MORE-4 R6, C17
- **What happens:** A second tap while saving does nothing. When it works the sheet closes and every screen counts with the new dates at once; entries are not changed. When it fails the sheet stays with the pick and says "Couldn’t save the day. Try again."
- **Not shown in the design because:** failure and timing.
## v2 redesign (Blue Banking) — final design, stress behaviour and annotations

> Drafted from the stable canvas designs and the requirements in `docs/product_requirements/` (status: draft until approved). Where this section conflicts with the older per-state notes above, **this section wins**; the older images show the previous skin.

### States (light · dark · annotated)

| State | Light | Dark | Annotated |
|---|---|---|---|
| More | ![](../screenshots/screens/v2/More-C1-TogglesFirst-light.png) | ![](../screenshots/screens/v2/More-C1-TogglesFirst-dark.png) | ![](../screenshots/screens/v2/More-C1-TogglesFirst-annotated.png) |
| More · Currency | ![](../screenshots/screens/v2/More-Currency-light.png) | ![](../screenshots/screens/v2/More-Currency-dark.png) | ![](../screenshots/screens/v2/More-Currency-annotated.png) |
| More · Language | ![](../screenshots/screens/v2/More-Language-light.png) | ![](../screenshots/screens/v2/More-Language-dark.png) | — |
| More · Theme | ![](../screenshots/screens/v2/More-Theme-light.png) | ![](../screenshots/screens/v2/More-Theme-dark.png) | — |
| More · Google Drive Sync | ![](../screenshots/screens/v2/More-Sync-light.png) | ![](../screenshots/screens/v2/More-Sync-dark.png) | ![](../screenshots/screens/v2/More-Sync-annotated.png) |
| More · Sync · Syncing | ![](../screenshots/screens/v2/More-Sync-Syncing-light.png) | ![](../screenshots/screens/v2/More-Sync-Syncing-dark.png) | ![](../screenshots/screens/v2/More-Sync-Syncing-annotated.png) |
| More · Sync · Failed | ![](../screenshots/screens/v2/More-Sync-Failed-light.png) | ![](../screenshots/screens/v2/More-Sync-Failed-dark.png) | ![](../screenshots/screens/v2/More-Sync-Failed-annotated.png) |
| More · Import picked | ![](../screenshots/screens/v2/More-Import-light.png) | ![](../screenshots/screens/v2/More-Import-dark.png) | ![](../screenshots/screens/v2/More-Import-annotated.png) |
| More · Import · Progress | ![](../screenshots/screens/v2/More-Import-Progress-light.png) | ![](../screenshots/screens/v2/More-Import-Progress-dark.png) | ![](../screenshots/screens/v2/More-Import-Progress-annotated.png) |
| More · Import · Error | ![](../screenshots/screens/v2/More-Import-Error-light.png) | ![](../screenshots/screens/v2/More-Import-Error-dark.png) | ![](../screenshots/screens/v2/More-Import-Error-annotated.png) |
| Data export | ![](../screenshots/screens/v2/Data-Export-light.png) | ![](../screenshots/screens/v2/Data-Export-dark.png) | ![](../screenshots/screens/v2/Data-Export-annotated.png) |
| Data · Export · Error | ![](../screenshots/screens/v2/Data-Export-Error-light.png) | ![](../screenshots/screens/v2/Data-Export-Error-dark.png) | ![](../screenshots/screens/v2/Data-Export-Error-annotated.png) |

### Scrolling and stress behaviour

Areas not listed as scrolling are fixed and must fit in every variant. Stress artboards are **not yet drawn** for this screen: the behaviour below is the contract, and each screen gets a stress screenshot test (compact 360×640, 130% and 200% font, landscape 844×390, long content) when implemented.

| Variant | Behaviour |
|---|---|
| Scroll / pinned | Hub scrolls under the header; sub-screens scroll with primary actions pinned. |
| Compact 360×640 | Tool grid 3 → 2 columns; switch rows keep one line with subtitle ellipsis. |
| Font 200% | Tool grid 1 column; switch rows wrap subtitle to 2 lines; row height grows. |
| Long content / localisation | Subtitles up to 2 lines; account email ellipsises in the middle. |
| Expanded / landscape | Tablet: two columns (switches + tools | preferences). |

### Annotations

Numbers match the markers on the annotated images. Only product concerns the design cannot show are listed; layout, tokens and sizes live in the sections above and in the images.

#### ① PIN lock row

- **State:** More
- **Concern:** behaviour · privacy
- **Requirement:** REQ-MORE-1 R3
- **What happens:**
  - When turned on → PIN setup opens; if cancelled the switch returns to off.
  - When turned off → the current PIN is requested first; wrong PIN keeps it on.
- **Not shown in the design because:** Flow and cancel behaviour.

#### ② Drive sync row

> Replaced by REQ-SYNC-2: see "Annotations — Google Drive".

- **State:** More
- **Concern:** behaviour · privacy
- **Requirement:** REQ-MORE-1 R4
- **What happens:**
  - The row opens the Sync screen and is not a bare switch; nothing is sent to Google until the user connects.
  - The row subtitle reflects the state: Not connected, Syncing…, Synced {time}, Sync failed.
- **Not shown in the design because:** State and privacy guarantee.

#### ③ Notifications row

- **State:** More
- **Concern:** behaviour · failure
- **Requirement:** REQ-MORE-1 R5, REQ-NOTIF-1
- **What happens:**
  - Turning it on requests the permission on Android 13+; if denied the switch stays off and the message "Allow notifications in system settings…" shows.
  - Subtitle must not promise reminders the app does not send.
- **Not shown in the design because:** Permission flow and copy rule.
- **Open question:** Q1: copy.

#### ④ Currency change

- **State:** More · Currency
- **Concern:** rule
- **Requirement:** REQ-MORE-1 R8
- **What happens:**
  - Save is disabled until the choice differs; saving changes the home currency for new entries and display; existing entries keep their stored currency and conversion.
- **Not shown in the design because:** Data effects are not visible.
- **Open question:** Q2.

#### ⑤ Disconnect

> Replaced by REQ-SYNC-2: see "Annotations — Google Drive".

- **State:** More · Google Drive Sync
- **Concern:** behaviour · failure
- **Requirement:** REQ-MORE-1 R11
- **What happens:**
  - When Disconnect is tapped → a confirm explains local data stays; confirming stops syncing and leaves the Drive folder untouched.
  - If Sync now fails → the row shows Sync failed with Retry; no data is lost.
- **Not shown in the design because:** Confirmation and failure state.

#### ⑥ Import

- **State:** More · Import picked
- **Concern:** failure · privacy
- **Requirement:** REQ-MORE-1 R12, REQ-IE-1 R5, R6
- **What happens:**
  - The file is parsed on this device; invalid rows are listed and nothing is written when blocking errors exist.
  - While importing → a progress indicator and the button disabled; completion shows "42 records imported" and returns to More.
- **Not shown in the design because:** Failure, progress and privacy are not shown.
- **Open question:** REQ-IE-1 Q1/Q2.

#### ⑦ Clear data

Replaced by the annotations of [37 Clear data](37-clear-data.md) (REQ-MORE-5).

#### ⑧ Export password

- **State:** Data export
- **Concern:** privacy · rule
- **Requirement:** REQ-IE-1 R2, R3
- **What happens:**
  - An empty password exports an unencrypted file; with a password the zip is encrypted; the password is never stored or logged.
  - The file goes to the system share sheet only — nothing is uploaded.
- **Not shown in the design because:** Privacy rules.

#### ⑨ Syncing state

> Replaced by REQ-SYNC-2: see "Annotations — Google Drive".

- **State:** More · Sync · Syncing
- **Concern:** state
- **Requirement:** REQ-MORE-1 A1
- **What happens:**
  - While syncing, the main button is disabled and shows Syncing…; the screen can be left; sync continues in the background and the result is shown next time.
  - Progress is indeterminate when the size is unknown; never blocks logging.
- **Not shown in the design because:** Transient and background behaviour.

#### ⑩ Sync failed

> Replaced by REQ-SYNC-2: see "Annotations — Google Drive".

- **State:** More · Sync · Failed
- **Concern:** state · recovery
- **Requirement:** REQ-MORE-1 A2
- **What happens:**
  - Failure shows what happened in plain words and that local records are safe; Try again retries; Disconnect stays available.
  - Failure never deletes or overwrites local records; the last successful sync time stays visible.
- **Not shown in the design because:** Error paths are not part of the populated mock.

#### ⑪ Import progress

- **State:** More · Import · Progress
- **Concern:** behaviour
- **Requirement:** REQ-IE-1 A1
- **What happens:**
  - Import runs in one step: all rows apply or none do; Cancel stops without changing existing records.
  - Leaving the screen asks to confirm; the progress shows processed of total rows.
- **Not shown in the design because:** Atomicity and cancel semantics are not visible.

#### ⑫ Import error

- **State:** More · Import · Error
- **Concern:** state · recovery
- **Requirement:** REQ-IE-1 A2
- **What happens:**
  - The first invalid row and reason are shown; nothing is imported.
  - Choose another file restarts the picker; the error never includes the full file path or content.
- **Not shown in the design because:** Error content and the atomic rule are not visible.

#### ⑬ Export error

- **State:** Data · Export · Error
- **Concern:** state · recovery
- **Requirement:** REQ-IE-1 A3
- **What happens:**
  - Typical causes (no space, file write blocked) are named; Try again re-runs the same export; no partial file is left behind.
- **Not shown in the design because:** Error paths are not part of the populated mock.

<!-- v2-redesign:end -->

---

## REQ-PRD-1 additions (draft — stage 2)

| State | Condition | Requirement |
|-------|-----------|-------------|
| Reminders off / on | **Reminders** switch, off by default, separate from Push notifications; on shows the reminder list note | R22 |
| Reminders denied | permission denied on Android 13+ → switch returns to off + snackbar with **Settings** | R22 |
| On-device AI row | own section **On this phone**; chevron row showing the model status | R26 |

- Reminders use no network; lock-screen text never shows names or amounts (R18, R21, R22).

## REQ-PRD-2 additions (built)

### Reminders blocked (R4)

- When notifications are blocked at system level and the switch is turned on, it returns to off, the row subtitle reads "Notifications are off for Pro Expense" in the danger colour, and an **Open settings** `ProTextAction` row opens the app's notification settings. The row returns to normal on resume once notifications are allowed.
- Images: `reminders-{off,on,blocked}-*.png`.

### REQ-PRD-2 annotations

1. **Notifications blocked row** — When Reminders was switched on and the system refused or blocked the permission → the switch stays off and a "Notifications are blocked" row with **Open settings** appears; it opens the app's own notification settings and disappears on return once the permission is granted (R4).
2. **Newer backup dialog (Import)** — When a backup's `format.json` names a newer version → nothing is imported; the dialog offers **Choose another file** and **Close**. A `format.json` with no readable version is refused as unreadable; a backup without the file imports as version 1 (R1; `ExportImportZipRoundTripTest`).

## Your profile (REQ-MORE-3)

> Opened from the corner of More. Mockups: canvas "Pro Expense — Profile (REQ-MORE-3)".

States, mockups and their tests: the first table under [States](#states).

- **Composition:** `ProFlatHeader`; `ProAvatarEditSlot` (Hero 96) with `ProAvatarBadge`; greeting `sheetTitle`, currency line `caption`, both centred; eyebrow label with an `n/30` counter as in the friend form; `ProfileNameField`; helper `caption`; `ProButton` Primary Lg pinned at the bottom; `ProPicturePicker` in `ProBottomSheetHost`. No new token.
- **Overflow:** picture and form scroll together; Save and its error line stay pinned. The picture sheet scrolls. The greeting wraps and is never cut: two lines at normal size, three at 200% font.
- **Keyboard:** does not open by itself, because the page has two things to edit.
- **Navigation:** on-screen back and system back → More at the same scroll position, edits dropped; an open sheet closes first. Not drawn while the app is locked; after unlocking, the page is still open with its edits.

- **Name with Google:** grey field with a muted person icon and a 48 dp pencil button; the pencil turns it into the usual field in the same place. Google states drawn before this (updating, copy off, no Drive access, not reached, refused, newer app) show the open field; the locked one of "Google · copy on" applies to all of them.
- **Crop your picture:** `ProPictureCropHost` over the page: `ProFlatHeader`, the photo with the square (white border, four round handles in white and `primary`, dimmed outside, dashed circle as the picture will look), hint `body`, `ProButton` Primary Lg pinned at the bottom. The photo shrinks before anything is cut.
- **Google Drive section (REQ-ONB-2):** under the name, `GoogleProfileCard` as on the profile step, then the email address where the card does not show it, and "Remove Google account". Hidden without Google services. Removing asks first and keeps name, picture and the copy in Drive.
## Annotations — Your profile

| Corner | Your profile | Picture sheet |
|---|---|---|
| ![Corner · annotated](../screenshots/screens/more-profile-corner-annotated.png) | ![Your profile · annotated](../screenshots/screens/more-profile-annotated.png) | ![Picture sheet · annotated](../screenshots/screens/more-profile-picture-annotated.png) |

### ① Corner picture — opens Your profile

- **Concern:** behaviour · state · **Requirement:** R1, R8 (C1, C10)
- **What happens:** When tapped → Your profile opens; TalkBack reads "Open your profile, <name>". When a saved photo is still being read → the initial or the last picture stays, never a blank circle. When a stored photo cannot be read → the initial.
- **Not shown in the design because:** happens after the tap and while loading.

### ② Back — what is dropped

- **Concern:** behaviour · **Requirement:** R6 (C7, C12)
- **What happens:** When back is pressed with the sheet open → only the sheet closes. When pressed with unsaved edits → More, edits dropped, no question asked. When pressed while saving → nothing until the save has finished.
- **Not shown in the design because:** depends on what is open.

### ③ Picture — a photo being prepared, and the lock

- **Concern:** state · edge case · **Requirement:** R7, R10 (C13)
- **What happens:** When a photo is being prepared → the old picture stays under the ring and Save is off. When another choice is made meanwhile → the late photo is ignored. When the app locks while a photo is chosen → name, picture and the page are still there after unlocking. When Android ends the app meanwhile → the name and a chosen avatar are kept; a chosen photo must be chosen again.
- **Not shown in the design because:** happens across the photo picker and app lifecycle.

### ④ Name counter — the limit

- **Concern:** rule · **Requirement:** R3, R4 (C3, C4, C5)
- **What happens:** When a 31st character is typed or pasted → it is refused, never cut from the text. When only spaces at the ends differ → not a change. When emptied → allowed; Home and this page greet without a name. When a longer name was saved before → it can be shortened, or kept while changing only the picture.
- **Not shown in the design because:** data-dependent.

### ⑤ Error line — a failed save

- **Concern:** failure · **Requirement:** R5 (C6)
- **What happens:** When saving fails → page and edits stay, neither name nor picture is changed anywhere, TalkBack reads the message; the next edit clears it.
- **Not shown in the design because:** says nothing about what was stored.

### ⑥ Save — name and picture together

- **Concern:** behaviour · state · **Requirement:** R4 (C2)
- **What happens:** When saved → More and Home show the new name and picture at once, never the old ones first. When tapped twice → one save.
- **Not shown in the design because:** happens between two screens.

### ⑦ Choose a photo — what is kept of it

- **Concern:** privacy · rule · **Requirement:** R7, R9 (C14)
- **What happens:** When a photo is chosen → a small square copy is kept in the encrypted database; the original is not touched and no photo permission is asked. The picture is not exported. It leaves the phone only in the encrypted profile copy, when the user turned that on (REQ-ONB-2). "Delete all data" removes it.
- **Not shown in the design because:** storage.

### ⑧ Refused photo

- **Concern:** failure · **Requirement:** R7 (C9)
- **What happens:** When the file is not an image, is damaged or is over 25 MB → the message shows here and the picture stays as it was.
- **Not shown in the design because:** the picture shows the message, not the causes.

### ⑨ Crop — what a finger, a screen reader and the lock do

- **Concern:** behaviour · accessibility · state · **Requirement:** R6, R7 (C13, C15, C16)
- **What happens:** When dragged past an edge → the square stops there. When a corner is pulled too far → it stops at the smallest size and the opposite corner stays. When a swipe starts on a corner at the edge of the screen → it resizes, it does not go back. With a screen reader → six actions move and resize it and its place is read out. When the app locks → the photo and the square are still there after unlocking. When the part cannot be cut → back to the sheet with the refusal message.
- **Not shown in the design because:** happens under the finger.

### ⑩ Locked name — when

- **Concern:** rule · **Requirement:** R2 (C17)
- **What happens:** When signed in with Google and there is a name → locked. When there is no name, or no Google account → open as before. When back is pressed → the change is dropped and the name is locked next time.
- **Not shown in the design because:** depends on the account.

## Annotations — Google Drive

| Signed out | Both on | Access needed | Your profile |
|---|---|---|---|
| ![Signed out · annotated](../screenshots/screens/more-drive-start-annotated.png) | ![Both on · annotated](../screenshots/screens/more-drive-on-annotated.png) | ![Access needed · annotated](../screenshots/screens/more-drive-access-annotated.png) | ![Your profile · annotated](../screenshots/screens/more-profile-google-on-annotated.png) |

### ① Continue with Google — one window

- **Concern:** behaviour · privacy · **Requirement:** REQ-SYNC-2 R2, R5 (C3)
- **What happens:** When tapped → Google's sign-in, then one Drive permission for everything that is on. When tapped twice → one window. When permission is declined → signed in, both switches off, a message says Drive access was not given. When the window is closed → nothing is stored.
- **Not shown in the design because:** it happens in Google's own windows.

### ② Switches before signing in

- **Concern:** rule · **Requirement:** REQ-SYNC-2 R3, R4
- **What happens:** When switched → only the choice changes; nothing is sent and Google is not called. When both are off → the button waits. When sign-in fails → the choices are kept, also after turning the phone.
- **Not shown in the design because:** it happens over time.

### ③ Account card — one account for the app

- **Concern:** rule · **Requirement:** REQ-SYNC-2 R1, R2, R14 (C1, C14–C16)
- **What happens:** When signed in at first launch, in Your profile or here → the same account everywhere. When the app is updated from a version with two accounts → the profile account stays; records stay on only if their address was the same.
- **Not shown in the design because:** it depends on what was stored before.

### ④ Profile switch

- **Concern:** behaviour · failure · **Requirement:** REQ-SYNC-2 R3, R5 (C8)
- **What happens:** When turned on → permission is asked only if Google requires it, then Drive is read before it is written. When declined → off again, message, records untouched. When Google cannot be reached → stays on, "No connection". When turned off → stops at once; the copy in Drive stays.
- **Not shown in the design because:** the outcome depends on Google's answer.

### ⑤ Records switch

- **Concern:** behaviour · failure · **Requirement:** REQ-SYNC-2 R3, R5, R10, R11 (C2, C8, C9)
- **What happens:** When turned on → as Profile, then the first sync starts at once. When turned off during a sync → the sync stops after the step that changes records on the phone, automatic sync goes off, no failure is shown.
- **Not shown in the design because:** it happens over time.

### ⑥ State line

- **Concern:** state · **Requirement:** REQ-SYNC-2 R8, R15, R16 (C11, C17, C18)
- **What happens:** When a new sync runs → the line says Syncing…, never off or a problem first. When one of the two has a problem → only its own line says so. When the state changes → TalkBack reads it politely. Off has no line.
- **Not shown in the design because:** order of states.

### ⑦ Sync automatically, Wi-Fi only

- **Concern:** rule · **Requirement:** REQ-SYNC-2 R7, R10
- **What happens:** When an automatic sync has no permission → it stops without opening a window; the row and More say access is needed. When records are turned off or the account is removed → automatic goes off and stays off until the user turns it on.
- **Not shown in the design because:** background behaviour.

### ⑧ Remove Google account

- **Concern:** behaviour · privacy · **Requirement:** REQ-SYNC-2 R9 (C10)
- **What happens:** When confirmed → a running or waiting sync stops, then the account, both choices and Google's hint are forgotten; the old address is never shown with both switches off. Profile, records and Drive files stay. When cancelled or back → nothing changes.
- **Not shown in the design because:** what stays is not visible.

### ⑨ Bottom button — also the retry

- **Concern:** behaviour · **Requirement:** REQ-SYNC-2 R8
- **What happens:** When something is on → updates everything that is on. When a problem is shown → the same button tries again. When working → it waits. When nothing is on → no button.
- **Not shown in the design because:** the button looks the same after a problem.

### ⑩ Access box

- **Concern:** failure · recovery · **Requirement:** REQ-SYNC-2 R6, R7 (C4–C7)
- **What happens:** When Google no longer gives permission without a window → this box. When Drive rejects the permission once → renewed silently, no box. When Allow access is declined → box and switches stay as they are.
- **Not shown in the design because:** the silent path is invisible.

### ⑪ Your profile card

- **Concern:** behaviour · **Requirement:** REQ-SYNC-2 R2, R3
- **What happens:** When tapped → Google Drive; back returns here with the unsaved name and picture. When signed out → the sign-in offer as before. When the app locks → the same screen is there after unlocking.
- **Not shown in the design because:** it happens between screens.

## Annotations — Google Drive, protected copy (REQ-SYNC-3)

### ① Newest months first

- **Concern:** state change
- **Requirement:** R8, C9
- **What happens:**
  - The newest two months can be used at once; older ones follow. "Synced" is not said while one is missing.
  - When the sync stops half-way → the next one continues with the missing months.

### ② One part not readable

- **Concern:** failure
- **Requirement:** R14, C15
- **What happens:**
  - All other parts still sync. The phone that wrote the part writes it again; the line goes away after the next good sync.

### ③ Drive copy from a newer app

- **Concern:** rule
- **Requirement:** R31–R34, C43–C46
- **What happens:**
  - Phones with different app versions sync together as long as the form of the copy is the same. What an older app cannot show is kept and appears after its update.
  - Only when the form changes → "Update the app to sync"; the app keeps working offline.

## Annotations — Cloud sync row and reminder (REQ-SYNC-3 R37–R40)

### ① Reminder strip

- **Concern:** rule · state change
- **Requirement:** R37, C59–C61, C67
- **What happens:**
  - Only a step the user must do shows it: the Drive PIN or Google's permission. Offline, syncing and errors that repeat by themselves do not.
  - When both are missing → permission first; the PIN is asked for after it.
  - When Online mode is turned off → the strip goes at once, and returns with the switch.

### ② Switch on the row

- **Concern:** behaviour
- **Requirement:** R40, C66
- **What happens:**
  - When switched → acts at once and stays in More. Turning on starts one automatic sync.
  - The switch in Cloud sync always has the same position.

### ③ Online / Offline

- **Concern:** state change · accessibility
- **Requirement:** R38, C63, C65
- **What happens:**
  - Offline while the switch is off or Drive cannot be reached. The last known state stays until the next try.
  - The account stays connected; nothing is deleted.
