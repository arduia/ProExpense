# 27 · Home for each kind of user (REQ-HOME-4)

> **Amendment (REQ-UI-7):** a shortcut is a tile with a two-shade icon above its name, and the standard order is Reports, Split, Loans, Friends. See [39 · Service icons](39-service-icons.md); images below that differ were drawn before it.

> **Voice and photo removed (2026-12):** the app no longer has this section on Home or on Customize Home. The mockups
> still show it; every other element holds.

> Technical design: TD-HOME-5. The approved mockups are the images below.
> **Amendment (REQ-HOME-4 R23):** the fourth shortcut is **Friends** with the people icon, in place of Plans, which is in the bottom bar. The images below still show Plans there; the Roborazzi baselines show the current shortcut.
> **Amendment (REQ-UI-6 R2, R3):** This week stands before Today, the main card opens on My month, and the main card choice has two values, My month and Current plan (Automatic is gone). Images of other states were drawn before this; the Roborazzi baselines show the current order and choice.
> This replaces the layout in `03-home.md` and the sheet in `03a-home-quick-access-customize.md`.

## States

| State | Condition | Light | Dark | Implementation |
|-------|-----------|-------|------|----------------|
| Home · month with a budget (top) | budget set, no plan showing (R8) | ![](../screenshots/screens/27-home-budget-light.png) | ![](../screenshots/screens/27-home-budget-dark.png) | `HomeForEachPersonScreenshotTest.budget` |
| Home · month with a budget (end of the page) | budget set, no plan showing (R8) | ![](../screenshots/screens/27-home-end-light.png) | ![](../screenshots/screens/27-home-end-dark.png) | `HomeForEachPersonScreenshotTest.budget_end` |
| Home · month without a budget | no budget (R9) | ![](../screenshots/screens/27-home-nobudget-light.png) | ![](../screenshots/screens/27-home-nobudget-dark.png) | `HomeForEachPersonScreenshotTest.no_budget` |
| Home · trip | running trip showing (R5) | ![](../screenshots/screens/27-home-trip-light.png) | ![](../screenshots/screens/27-home-trip-dark.png) | `HomeForEachPersonScreenshotTest.trip` |
| Home · trip (with a limit) | running trip showing (R5) | ![](../screenshots/screens/27-card-trip-limit-light.png) | ![](../screenshots/screens/27-card-trip-limit-dark.png) | `HomeForEachPersonScreenshotTest.trip_limit` |
| Home · my month while a trip runs | a plan runs and My month is the setting (REQ-UI-6 R2, R3) | ![](../screenshots/screens/27-home-month-trip-light.png) | ![](../screenshots/screens/27-home-month-trip-dark.png) | `HomeForEachPersonScreenshotTest.my_month_while_a_trip_runs` |
| Home · event | running event showing (R6) | ![](../screenshots/screens/27-home-event-light.png) | ![](../screenshots/screens/27-home-event-dark.png) | `HomeForEachPersonScreenshotTest.event` |
| Home · event (two plans) | running event showing (R6) | ![](../screenshots/screens/27-card-two-plans-light.png) | ![](../screenshots/screens/27-card-two-plans-dark.png) | `HomeForEachPersonScreenshotTest.two_plans` |
| Home · group cost | running group cost showing (R6) | ![](../screenshots/screens/27-home-group-light.png) | ![](../screenshots/screens/27-home-group-dark.png) | `HomeForEachPersonScreenshotTest.group` |
| Home · group cost (no budget) | running group cost showing (R6) | ![](../screenshots/screens/27-card-group-open-light.png) | ![](../screenshots/screens/27-card-group-open-dark.png) | `HomeForEachPersonScreenshotTest.group_open` |
| Home · first day | everything loaded, no entry exists (R16) | ![](../screenshots/screens/27-home-first-light.png) | ![](../screenshots/screens/27-home-first-dark.png) | `HomeForEachPersonScreenshotTest.first_day` |
| Home · first expense popup | the first Home after a setup without Google Drive, no entry and no loan (REQ-HOME-6 R1–R3) | ![](../screenshots/screens/27-home-first-popup-light.png) | ![](../screenshots/screens/27-home-first-popup-dark.png) | `FirstExpenseScreenshotTest.popup` `FirstExpenseScreenshotTest.popup_dark` |
| Home · nothing today | today loaded and empty; no bill due; phone without voice and photo (R17–R19) | ![](../screenshots/screens/27-home-quiet-light.png) | ![](../screenshots/screens/27-home-quiet-dark.png) | `HomeForEachPersonScreenshotTest.quiet` |
| Home · many bills | more than 3 due; one in another currency (R14, R17) | ![](../screenshots/screens/27-home-bills-light.png) | ![](../screenshots/screens/27-home-bills-dark.png) | `HomeForEachPersonScreenshotTest.many_bills` |
| Home · long shortcut names | a label does not fit a quarter of the width (R23) | ![](../screenshots/screens/27-home-wide-light.png) | ![](../screenshots/screens/27-home-wide-dark.png) | `HomeForEachPersonScreenshotTest.long_shortcuts` |
| Home · loading | main card or section data not ready (R27). Since REQ-SYNC-3 R35 the section card also has the thin loading bar (`ProLoadingBar`) above its placeholders, newer than the mockup | ![](../screenshots/screens/27-home-loading-light.png) | ![](../screenshots/screens/27-home-loading-dark.png) | `HomeForEachPersonScreenshotTest.loading` |
| Home · text 200% | font scale 2.0 (C31) | ![](../screenshots/screens/27-home-large-light.png) | ![](../screenshots/screens/27-home-large-dark.png) | `HomeForEachPersonScreenshotTest.budget_font200` |
| Home · Drive PIN needed | the records in Drive wait for the PIN and the card was not closed (REQ-SYNC-3 R36) | ![](../screenshots/screens/27-home-drive-pin-light.png) | ![](../screenshots/screens/27-home-drive-pin-dark.png) | `HomeForEachPersonScreenshotTest.drive_pin` `HomeForEachPersonScreenshotTest.drive_pin_dark` |
| Home · Drive PIN needed, first day | the same with no entry yet (REQ-SYNC-3 R36) | ![](../screenshots/screens/27-home-drive-pin-first-light.png) | ![](../screenshots/screens/27-home-drive-pin-first-dark.png) | `HomeForEachPersonScreenshotTest.drive_pin_first_day` `HomeForEachPersonScreenshotTest.drive_pin_first_day_dark` |
| Card · 80% used | spent ≥ 80% of the budget (R13) | ![](../screenshots/screens/27-card-warning-light.png) | ![](../screenshots/screens/27-card-warning-dark.png) | `HomeForEachPersonScreenshotTest.card_warning` |
| Card · bills more than what is left | bills > budget − spent (R12) | ![](../screenshots/screens/27-card-bills-over-light.png) | ![](../screenshots/screens/27-card-bills-over-dark.png) | `HomeForEachPersonScreenshotTest.card_bills_short` |
| Card · over budget | spent > budget (R12) | ![](../screenshots/screens/27-card-over-light.png) | ![](../screenshots/screens/27-card-over-dark.png) | `HomeForEachPersonScreenshotTest.card_over` |
| Card · last day | no day left after today (R11) | ![](../screenshots/screens/27-card-last-day-light.png) | ![](../screenshots/screens/27-card-last-day-dark.png) | `HomeForEachPersonScreenshotTest.card_last_day` |
| Card · cannot read | reading the month failed (R28) | ![](../screenshots/screens/27-card-error-light.png) | ![](../screenshots/screens/27-card-error-dark.png) | `HomeForEachPersonScreenshotTest.card_error` |
| Customize Home | standard; changed while dragging; reset question (R20–R24) | ![](../screenshots/screens/27-customize-light.png) | ![](../screenshots/screens/27-customize-dark.png) | `CustomizeHomeScreenshotTest.customize` |
| Customize Home (Current plan chosen) | the card opens on the running plan (REQ-UI-6 R4) | ![](../screenshots/screens/27-customize-plan-light.png) | ![](../screenshots/screens/27-customize-plan-dark.png) | `CustomizeHomeScreenshotTest.customize_plan` |
| Customize Home (changed) | standard; changed while dragging; reset question (R20–R24) | ![](../screenshots/screens/27-customize-changed-light.png) | ![](../screenshots/screens/27-customize-changed-dark.png) | `CustomizeHomeScreenshotTest.customize_changed` |
| Customize Home (reset question) | standard; changed while dragging; reset question (R20–R24) | ![](../screenshots/screens/27-customize-reset-light.png) | ![](../screenshots/screens/27-customize-reset-dark.png) | `CustomizeHomeScreenshotTest.customize_reset` |
| Quick access | 4 on Home; fifth tapped; one left (R23) | ![](../screenshots/screens/27-quickaccess-light.png) | ![](../screenshots/screens/27-quickaccess-dark.png) | `CustomizeHomeScreenshotTest.quick_access` |
| Quick access (fifth tapped) | 4 on Home; fifth tapped; one left (R23) | ![](../screenshots/screens/27-quickaccess-full-light.png) | ![](../screenshots/screens/27-quickaccess-full-dark.png) | `CustomizeHomeScreenshotTest.quick_access_full` |
| Quick access (one left) | 4 on Home; fifth tapped; one left (R23) | ![](../screenshots/screens/27-quickaccess-one-light.png) | ![](../screenshots/screens/27-quickaccess-one-dark.png) | `CustomizeHomeScreenshotTest.quick_access_one_left` |
| Friends · late loan | friends with a loan that is due or 30 days old have a badge by the name (R26, A4; images are of the build, no mockup was drawn) | ![](../screenshots/screens/27-friends-loan-light.png) | ![](../screenshots/screens/27-friends-loan-dark.png) | `PeopleScreenshotTest.people_late_loan` |

## Composition

| Element | Component · tokens |
|---------|--------------------|
| Greeting, bell, PIN reminder | unchanged `HomeHeader`, `NoticeBanner` |
| Drive PIN card | `ProAlertBanner` with the `Reminder` tone: `surface`, `line`, amber icon only, **Enter PIN** and a close icon |
| Main card | new `HomeMainCard` on `ProCard`; plan states have a `tagSoft` border at half strength |
| Card labels | new `ProCardLabels`: 32dp pills in 48dp targets, selected `primaryTint` and `onPrimaryTint`; amber dot `tag` |
| Main figure | Prompt; `success` safe to spend, `danger` over, `onSurface` otherwise; the unit is smaller, on the same line |
| Bar | `ProBar` extended to two parts: `primary` spent, `warningAccent` bills, 8dp high, 2dp gap |
| First expense popup | `ProInviteDialog`: the card of every dialog (16dp corners, 24dp margin), three category badges 50, 70 and 50dp, title `sheetTitle`, text `body`, `ProButton` Lg over the full width, close icon 48dp at the top right |
| Card button | `ProButton` with plus |
| Section title and count | `ProSectionHeader`, `ProSectionHeaderCount` (muted, never link-coloured) |
| Shortcut | `ProShortcutTile`: 24dp two-shade icon above the label, `surface`, 1dp `line`; four in a row, or two per row when any label does not fit |
| Bills | `HomeRow` in `HomeBillsSection`, `ProSwipeActionsRow` |
| Voice and photo | two `HomeRow`s in one `ProCard`, or one Turn on row |
| Today | `TransactionRow` in one card |
| This week | `HomeWeekCard` without the pace line and "Why?" |
| Customize Home link | `ProTextAction`, centred; shown once the sections have loaded |
| Customize screens | `ProFlatHeader`; `ProSelectRow` (extracted from the current sheet): check or plus · badge · title and line · Edit · handle |
| Main card choice | `FilterChip` × 2, blue when chosen (`ProChoicePill` is a drop-down) |
| Reset question | `ProAlertDialog`: Keep mine, Reset |
| Friends late badge | `ProInfoPill` (Warning) beside the name, under it when the row is too narrow; not tappable, read with the row |

## Behaviour

- Home is one scrolling list; each section is one item with a stable key, so order changes and scroll position hold.
- Sections appear only when their own data has settled. Bills and voice/photo leave no gap when hidden.
- A label switch changes the card only. If the chosen plan stops running, the card follows the setting again.
- Holding any shortcut opens Customize Home with a haptic; TalkBack offers "Customize Home" as an action on each.
- Drag starts from the handle at once, or by holding the row. TalkBack: Move up, Move down, Move to top.
- Nothing on this screen draws while the app is locked. **Loans** and **Split** open their screens, with no sheet (REQ-HOME-4 A2, A3).
- Every column can grow; the page and both Customize screens scroll.

## Tokens

Existing `space*`, `cardPadding`, `touchTargetMin`, `selectIndicator`, `reorderHandleWidth`. New: `attentionDot` 9dp. Shortcut tiles use `space44`.

## Scrolling and stress

| Area | When the content outgrows the space |
|------|-------------------------------------|
| Home, Customize Home, Quick access, Friends | the page scrolls; the last item clears the bottom bar |
| Three budget figures | when one does not fit a third of the width, all go one per line, name left and amount right |
| Shortcuts | when one name does not fit a quarter of the width, all go two per row; names are never cut |
| Card labels | one line, at most 200dp, then "…"; labels that do not fit scroll with a faded edge |
| Plan button | the plan name is cut with "…"; "in IDR" stays |
| First expense popup | symbols and text scroll with a faded edge; the button and the close icon stay |
| Row titles | up to 2 lines; amounts never wrap or shrink below the list size |

| Variant | Images |
|---------|--------|
| 360×640 | ![](../screenshots/screens/27-customize-compact.png) ![](../screenshots/screens/27-home-budget-compact.png) ![](../screenshots/screens/27-home-first-compact.png) ![](../screenshots/screens/27-home-trip-compact.png) ![](../screenshots/screens/27-home-wide-compact.png) ![](../screenshots/screens/27-quickaccess-compact.png) |
| Landscape, expanded | ![](../screenshots/screens/27-customize-landscape.png) ![](../screenshots/screens/27-customize-reset-landscape.png) ![](../screenshots/screens/27-home-budget-expanded.png) ![](../screenshots/screens/27-home-budget-landscape.png) ![](../screenshots/screens/27-home-first-landscape.png) |
| Text 130% and 200% | ![](../screenshots/screens/27-customize-font130.png) ![](../screenshots/screens/27-customize-font200.png) ![](../screenshots/screens/27-customize-reset-font200.png) ![](../screenshots/screens/27-friends-loan-font200.png) ![](../screenshots/screens/27-home-budget-font130.png) ![](../screenshots/screens/27-quickaccess-font200.png) |
| Longest content | ![](../screenshots/screens/27-friends-loan-compact.png) ![](../screenshots/screens/27-home-budget-long.png) ![](../screenshots/screens/27-home-trip-long.png) |

First expense popup (REQ-HOME-6 C19; these images are of the build):

| Variant | Image | Implementation |
|---|---|---|
| 360×640 | ![](../screenshots/screens/27-home-first-popup-compact.png) | `FirstExpenseScreenshotTest.popup_compact` |
| Landscape | ![](../screenshots/screens/27-home-first-popup-landscape.png) | `FirstExpenseScreenshotTest.popup_landscape` `FirstExpenseScreenshotTest.popup_landscape_font200` |
| Text 200% | ![](../screenshots/screens/27-home-first-popup-font200.png) | `FirstExpenseScreenshotTest.popup_font200` |
| Text 200%, 320×568 | ![](../screenshots/screens/27-home-first-popup-narrow-font200.png) | `FirstExpenseScreenshotTest.popup_narrow_font200` |
| Thai · Burmese at 130% | ![](../screenshots/screens/27-home-first-popup-thai.png) ![](../screenshots/screens/27-home-first-popup-burmese.png) | `FirstExpenseScreenshotTest.popup_thai` `FirstExpenseScreenshotTest.popup_burmese` |

## Annotations

![](../screenshots/screens/27-customize-changed-annotated.png) ![](../screenshots/screens/27-home-budget-annotated.png) ![](../screenshots/screens/27-home-trip-annotated.png) ![](../screenshots/screens/27-quickaccess-full-annotated.png)

### Home

![](../screenshots/screens/27-home-month-trip-annotated.png)

- **① Card labels** (rule · REQ-UI-6 R3, C3–C5): When a plan starts running → its label joins, and the card stays on My month unless Current plan is the setting. When the app starts again → the card opens on the setting.
- **② This week** (rule · REQ-UI-6 R2, C1, C2): When Home's order was never changed, or still is the old standard one → This week stands before Today after the update. When the person ordered the sections → their order stays.

1. **Main card figure** (rule, state · R10–R12, R27, C1–C9): When any of expenses, budget, bills, plans or rates is not loaded → the placeholder stays. When a bill is logged → the old figures stay until the bill has moved from Bills to Spent. When the day changes while Home is open → everything is worked out again.
2. **Shortcuts** (behaviour · R22, R23, R25): When held → Customize Home, with a haptic. When Split is tapped → a new split opens on its total, with no sheet; back returns to Home. When Loan has a late loan → an orange dot, read out as "Loans, one is late". When Loans is tapped → the Loans screen opens and the dot clears.
3. **Log** (state · R17): When saved → the bill leaves the list and the card counts it as spent. When Add is closed without saving → nothing changes. When skipped → Undo, as today.
4. **Voice and photo** (edge case · R18): When the phone cannot do it → the section is absent. When it can but is off → one Turn on row. When only one of the two works → only that row.

### First expense popup (REQ-HOME-6)

![](../screenshots/screens/27-home-first-popup-annotated.png)

- **① Popup** (state · R1–R3, R9, R11, C1–C4, C18, C20–C25): When setup ends without Google Drive → Home opens first; the popup comes once Home has not been touched for 3 seconds. When Home is scrolled or tapped → the 3 seconds start again. When the person signed in to Google, or entries or a loan exist → never. When another tab, screen or dialog is open, or the app is locked → it waits. When the phone is turned → it stays.
- **② Close icon** (behaviour · R3, R5, C5–C7): When it is tapped, or a place beside the popup (after its first half second), or system back → the first day, and it never comes back; the app stays open. When the app is closed → the same. Nothing is stored.
- **③ Try last expense** (behaviour · R4, C9, C11): When tapped → the keypad opens as from **Log your first expense**. When the keypad is closed → the first day, without the popup.

### Plan card

1. **Labels** (behaviour · R1–R3): When tapped → only the card changes. When the plan ends, is closed or deleted → the card follows the setting. When the app starts again → the choice is forgotten.
2. **Add button** (rule · R7): When tapped → Add opens with the plan and the currency of its latest expense, or the plan's currency. "in IDR" shows only when it differs from the plan's currency.

### Customize Home

1. **Main card opens on** (rule · R20): When Current plan is chosen and none is running → the month shows.
2. **Rows** (behaviour · R21, R24): When dropped or tapped → saved at once. When dropped outside the card → it returns. When leaving during a drag → the order from before the drag stays. TalkBack: Move up, Move down, Move to top.
3. **All sections hidden** (edge case · R21): When the last is hidden → the group says "Only the main card shows". The card itself cannot be hidden.

### Quick access

1. **Last shortcut** (rule · R23): When one is left → its check is pale and does nothing.
2. **Fifth shortcut** (rule · R23): When four are on Home and plus is tapped → the message; nothing changes.

### Drive PIN card (REQ-SYNC-3 R36)

- **Concern:** state change · privacy
- **What happens:**
  - When closed → hidden until the app is opened again, also from the background; turning the phone does not bring it back. More goes on saying it.
  - When the PIN is right → gone at once, also if the sync after it fails.
  - When offline → it stays. When Online mode is off or Google's permission is missing → hidden.
  - From 130% text → **Enter PIN** stands under the message.
  - It says nothing about amounts, names or the hint, and is covered by the PIN lock.

### Cloud sign on the main card (REQ-SYNC-4)

The small cloud in the top right corner, its states, tap and hold are in [36 · Cloud sync status](36-cloud-sync-status.md). The images here show Home without Google services, where there is no cloud.
