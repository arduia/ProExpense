# Date & Time Picker

A full-screen month calendar, shared across two entry points — transaction date+time
and debt due date — matching the Claude Design project's "Date & Time Picker — Dev
Handoff" spec (`date-picker.jsx`'s `CalendarMonth`/`PickerScreenShell` + `flow-01-screens.jsx`'s
`DateTimeSheet`). Replaces an earlier bottom-sheet, quick-pick-chip version. See
[dev sign-off](../dev-signoff/date-time-picker-signoff.md) for the fidelity verification.

![Date & time picker](../screenshots/date-time-picker.png)

## Shell (shared by both screens)

Full-screen page, not a bottom sheet or dialog — `PickerScreenShell` (`shared/.../ui/design/
PickerScreenShell.kt`). Header: Close (×) pinned left, title centered, no right action. Body
scrolls if content overflows; footer is a fixed action row at the bottom. Enters/exits via the
same push-transition (`ProMotion.forwardScreenEnter`/`forwardScreenExit`) this app's other
full-screen overlays use (`PinLockFlow`/`PinEntryScreen`) — not the bottom sheet's slide-up +
scrim, since there's no "outside" to dim on a full page.

## Two screens, one calendar

- **`DateTimePickerScreen`** (transaction date + time) — a "DATE" eyebrow label, an M3
  `DatePicker` in single-select mode, a "TIME" eyebrow label, then one bordered card containing
  the hour/minute spinner (chevron-up / big number / chevron-down per field, centered colon
  separator) **and** a compact AM/PM stack (`TimeMeridiemToggle`) side by side, plus a conditional
  future-date notice. Footer: one full-width primary Apply button — no Cancel, matching the design
  source (dismissal is the header's X).
- **`DatePickerScreen`** (debt due date, optional) — an M3 `DatePicker` filling the screen. Footer:
  secondary Clear (only rendered when `allowClear = true`) + primary button whose label mirrors
  state (`Select a date` while nothing's picked, `Use {date}` once one is). This is the one place
  the rebuild fixes a real, pre-existing gap: due date was optional in the data model but had no UI
  path back to "unset" once a date was picked — Clear closes that gap.

The date **range** picker is a separate bottom sheet: [26 · Date range picker](../screens/26-date-range-picker.md) (REQ-UI-4).

## Deliberate deviations from the design source

- **No Cancel button** on either screen (matches the source, which only has Apply/Use +
  the header's X) — a change from the old bottom sheet, which had both Cancel and Apply.
- **Debt due date's fallback/Clear affordance** is a
  functional improvement the static design mockup never had to represent, not a fidelity gap.
- **Hour/minute chevron tap targets are ~24dp** (small icon + small padding via
  `proCircularRippleClickable`, not the usual `proIconClickable`'s 48dp floor) — matching the
  design's compact chevron size on explicit user request, below this repo's usual 48dp touch-target
  guidance. A deliberate, flagged trade-off, not an oversight.

## Behavior

- Opening closes the keyboard, the button stays above one, and system back closes only the picker
  (REQ-UI-4 R11).
- Tapping a calendar day only updates local picker state — it does not commit or close the screen.
- Apply/Use combines the picked value(s) and closes; there is no explicit Cancel — the header's X
  discards local state.
- `DatePickerScreen`'s Clear calls `onClear()` then closes, independent of whatever day is
  currently selected in the calendar.

## Compose notes

Both screens are hosted in `PickerScreenShell` and theme their M3 `DatePicker`
via `DatePickerTheming.kt`'s `proDatePickerColors()`/`proDatePickerTypography()`
Date-math helpers (`startOfDay`, `addDays`, `calendarAt`) live in
`PickerDateMath.kt`, shared by both screen files. The `TimeSpinner`/`SectionEyebrow`/`FutureDateNotice` composables carry over
unchanged from the prior chip-based `DateTimePickerSheet.kt`.
