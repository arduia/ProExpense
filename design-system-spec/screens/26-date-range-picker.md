# 26 · Date range picker

> ✅ Built (REQ-UI-4, TD-UI-4). Canvas: "Pro Expense — Date range picker (REQ-UI-4)".

One bottom sheet for choosing a start and an end day. Opened from the Dates row of New / Edit plan and from the Journal's calendar button.

## States

| State | Light | Dark | Implementation |
|---|---|---|---|
| Opened with no dates (today) | ![](../screenshots/screens/range-opened-light.png) | ![](../screenshots/screens/range-opened-dark.png) | `DateRangePickerSheetScreenshotTest.range_opened_light` `DateRangePickerSheetScreenshotTest.range_opened_dark` |
| Start chosen | ![](../screenshots/screens/range-start-light.png) | ![](../screenshots/screens/range-start-dark.png) | `DateRangePickerSheetScreenshotTest.range_start_light` `DateRangePickerSheetScreenshotTest.range_start_dark` |
| Both dates | ![](../screenshots/screens/range-both-light.png) | ![](../screenshots/screens/range-both-dark.png) | `DateRangePickerSheetScreenshotTest.range_both_light` `DateRangePickerSheetScreenshotTest.range_both_dark` |
| Across two months | ![](../screenshots/screens/range-months-light.png) | ![](../screenshots/screens/range-months-dark.png) | `DateRangePickerSheetScreenshotTest.range_months_light` `DateRangePickerSheetScreenshotTest.range_months_dark` |
| Keyboard shown | ![](../screenshots/screens/range-keyboard-light.png) | ![](../screenshots/screens/range-keyboard-dark.png) | `DateRangePickerSheetScreenshotTest.range_keyboard_light` `DateRangePickerSheetScreenshotTest.range_keyboard_dark` |
| Journal, saved dates | ![](../screenshots/screens/range-journal-light.png) | ![](../screenshots/screens/range-journal-dark.png) | `DateRangePickerSheetScreenshotTest.range_journal_light` `DateRangePickerSheetScreenshotTest.range_journal_dark` |
| This month, from another day (REQ-MORE-4) | ![](../screenshots/screens/calendar-start-picker-this-month-light.png) | ![](../screenshots/screens/calendar-start-picker-this-month-dark.png) | `CalendarStartScreenshotTest.picker_this_month` `CalendarStartScreenshotTest.picker_this_month_dark` |
| Today, not chosen | — no mockup, rendered from the build | — same tokens as the states above | `DateRangePickerSheetScreenshotTest.range_today_not_chosen` |
| Small phone 360×640, two years | — no mockup, rendered from the build | — same tokens as the states above | `DateRangePickerSheetScreenshotTest.range_stress_compact` |
| Text 130% | — no mockup, rendered from the build | — same tokens as the states above | `DateRangePickerSheetScreenshotTest.range_stress_font130` |
| Text 200% | — no mockup, rendered from the build | — same tokens as the states above | `DateRangePickerSheetScreenshotTest.range_stress_font200` |
| Tablet | — no mockup, rendered from the build | — same tokens as the states above | `DateRangePickerSheetScreenshotTest.range_stress_expanded` |
| Landscape | — no mockup, rendered from the build | — same tokens as the states above | `DateRangePickerSheetScreenshotTest.range_stress_landscape` |
| Landscape, scrolled | — no mockup, rendered from the build | — same tokens as the states above | `DateRangePickerSheetScreenshotTest.range_stress_landscape_scrolled` |
| Thai | — no mockup, rendered from the build | — same tokens as the states above | `DateRangePickerSheetScreenshotTest.range_stress_thai` |
| Burmese | — no mockup, rendered from the build | — same tokens as the states above | `DateRangePickerSheetScreenshotTest.range_stress_burmese` |
| Right to left | — no mockup, rendered from the build | — same tokens as the states above | `DateRangePickerSheetScreenshotTest.range_stress_rtl` |

## Composition

| Element | Component · tokens |
|---|---|
| Sheet, title, close | `ProBottomSheetHost` with `allowTall`, so it may use 94% of the height |
| Clear, only when dates were set | `ProTextAction` in the header · `primaryText` |
| Start / End fields | at least 58dp high, equal width · `surface`, 1dp `lineStrong`; highlighted: 2dp border and label in `primaryText` |
| Quick choices | `FilterChip` in a scrolling row with a faded edge |
| Month header | title centred, 48dp arrows at the sides |
| Day | `pickerDay` 15sp, cell 44dp high, circle 40dp; start and end `primary` with `onPrimary` text; days between on a `primaryTint` band; today ringed when not chosen |
| Main button | large `ProButton`, full width, pinned, wraps to two lines |

Side padding 20dp; gaps 10dp. The month area swipes edge to edge.

**Deviations from the mockup:** the sheet title (15.5sp, mockup 20sp), the inset of the close cross and the size of the month arrows follow the parts shared with every other sheet and the Journal's week row.

## Scrolling and stress behaviour

- The calendar always keeps six rows, so the button does not move between months.
- The chips and calendar scroll, with a faded edge, when space is short. The title, fields and button stay.
- In a very low window (landscape, split screen) the fields scroll too; only the title and button stay.
- Large text wraps the dates in the fields and on the button; nothing is cut.
- Right to left: fields, arrows, week and band are mirrored.

## Annotations

![](../screenshots/screens/range-both-annotated.png) ![](../screenshots/screens/range-keyboard-annotated.png)

### ① Start and End — the highlighted field is what the next tap changes

- **Concern:** behaviour · **Requirement:** R2–R4, C2–C5
- **What happens:** When a field is tapped → only the highlight moves and its month is shown; no date is cleared. When the start moves past the end → the end is asked again. When a day before the start is tapped as end → it becomes the start. When only a start is set → the range is one day.
- **Not shown in the design because:** happens after the tap.

### ② Quick choices — fill, do not close

- **Concern:** behaviour · rule · **Requirement:** R6
- **What happens:** When one is tapped → both dates are set and the calendar moves; Use is still needed. On a Sunday "This weekend" is that Sunday only. This month and Last month run from the chosen day of the month (REQ-MORE-4).
- **Not shown in the design because:** depends on today's date.

### ③ Month — where it opens

- **Concern:** rule · **Requirement:** R7
- **What happens:** When dates are saved → a plan opens on the start's month, the Journal on the end's month but never later than today's month. When the phone asks for reduced motion → the month changes without sliding. The week starts on the chosen day, else on the one used in the phone's region (REQ-MORE-4).
- **Not shown in the design because:** data-dependent.

### ④ Days — read out loud

- **Concern:** behaviour · **Requirement:** R12
- **What happens:** When a day gets focus → the full date is read, with "Start date", "End date" or "In range", and "Today".
- **Not shown in the design because:** spoken.

### ⑤ Use — the day picked is the day saved

- **Concern:** rule · edge case · **Requirement:** R5, R13, C11
- **What happens:** When Use is tapped in any time zone → exactly those days are saved. When a date is in another year → the year is written on the button and in the field.
- **Not shown in the design because:** depends on the phone's zone.

### ⑥ Keyboard — closed on opening

- **Concern:** state · **Requirement:** R8, C8
- **What happens:** When the picker opens over a field being typed in → the keyboard closes. If one stays open → the button sits above it and the middle scrolls.
- **Not shown in the design because:** happens between two screens.

### ⑦ Close, back and Clear

- **Concern:** behaviour · **Requirement:** R9, R10, C9, C10
- **What happens:** When close, system back or the dimmed area is used → only the picker closes; dates and the typed form stay. When Clear is tapped → the dates are removed and the sheet closes; the Journal never shows an empty state before its records arrive.
- **Not shown in the design because:** happens after the tap.
