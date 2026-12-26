# 30 · Choose dates

> From REQ-REP-2; technical design TD-REP-1.

**Purpose:** pick any week, month, year or range back to the first entry.
## States

| State | Condition | Light | Dark | Implementation |
|---|---|---|---|---|
| Week | Week is chosen; weeks from today back to the first entry | ![](../screenshots/screens/30-choose-dates-week-light.png) | ![](../screenshots/screens/30-choose-dates-week-dark.png) | `ReportsScreenshotTest.dates_week` |
| Month | Month is chosen | ![](../screenshots/screens/30-choose-dates-month-light.png) | ![](../screenshots/screens/30-choose-dates-month-dark.png) | `ReportsScreenshotTest.dates_month` |
| Year | Year is chosen | ![](../screenshots/screens/30-choose-dates-year-light.png) | ![](../screenshots/screens/30-choose-dates-year-dark.png) | `ReportsScreenshotTest.dates_year` |
| Month from another day | the month starts on another day than the 1st (REQ-MORE-4) | ![](../screenshots/screens/calendar-start-dates-month-light.png) | ![](../screenshots/screens/calendar-start-dates-month-dark.png) | `CalendarStartScreenshotTest.dates_month` `CalendarStartScreenshotTest.dates_month_dark` |
| Custom | Custom is chosen | ![](../screenshots/screens/30-choose-dates-custom-light.png) | ![](../screenshots/screens/30-choose-dates-custom-dark.png) | `ReportsScreenshotTest.dates_custom` |

## Behavior & interactions

- **Week:** Tap a week, then Show May 10 – 16 → Reports on that week
- **Month:** Tap a month, then Show May 2026 → that month; Arrows → another year. With another first day (REQ-MORE-4) a tile is the month that starts in it, and the button names its dates
- **Year:** Tap a year, then Show 2026 → that year
- **Custom:** Tap Start or End, then a day; Show 21 days → the range

## Component composition

| Element | Exact form in the final design |
|---|---|
| Sheet | The app’s bottom sheet: handle, title, close cross, one full-width button that names the choice |
| Kind of dates | The app’s four-part pill switch: Week, Month, Year, Custom; the chosen part is filled blue |
| Week list | Rows with dates, total and a round selection mark |
| Month and year tiles | Rounded tiles, 44dp or higher; chosen is filled blue, coming ones are pale |
| Custom | The app’s existing range calendar: Start and End fields, round day marks joined by a pale band, month arrows |

## Stress behaviour

| Variant | Image |
|---|---|
| custom · compact | ![](../screenshots/screens/30-choose-dates-custom-compact.png) |
| custom · font130 | ![](../screenshots/screens/30-choose-dates-custom-font130.png) |

| Variant | Behaviour |
|---|---|
| Compact 320–360dp | Everything scrolls; the day grid keeps seven equal columns and bleeds up to 2dp; the footer of the sheet is pinned |
| Text 130–200% | Header action moves under the title; the legend becomes one sentence; tabs scroll with a soft edge; amounts move under names |
| Long content | Names wrap to two lines, amounts are never cut |
| Short window | Page and sheet content scroll; sheet title and footer stay |
| Right-to-left | Mirrored; amounts and ranges keep their direction |

## Annotations

![](../screenshots/screens/30-choose-dates-custom-annotated.png)

### ① Start and End

- **Concern:** rule
- **Requirement:** R2
- **What happens:**
  - When the second date is before the first → the two swap.
  - When only one date is chosen → the button reads "Show 1 day" for that day.
  - When the sheet opens → it shows the kind of dates now in use.
- **Not shown in the design because:** depends on the order of taps

### ② Button

- **Concern:** state
- **Requirement:** R2, R3
- **What happens:**
  - When closed without the button → nothing changes.
  - When there is no entry yet → the page has no dates row, so this sheet cannot open.
- **Not shown in the design because:** an absence cannot be drawn

## Built differently from the image

| Element | In the image | In the app | Why |
|---|---|---|---|
| Year and month arrows | small arrows | the header of the app's month calendar | shared component |
| Kinds of dates at 200% text | one row | two rows | the words stay whole |
