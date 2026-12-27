# REQ-MORE-4 — Choose the day the week and the month start on

> **Service:** `app` (More, Home, reminders) + `feature:history` + `feature:reports` + shared date components · **Screens:** 03 Home, 05 Journal, 12 Reports, 13 More (hub, Monthly budget), 26 Date range picker, 30 Choose dates · **Priority:** 🟡 Should
> **Status:** ✅ Implemented — option A, approved by the requester 2026-12-26

## Summary

People plan their money from payday to payday, and not everyone's week starts on the same day. Two
settings let the user choose the day a week starts on and the day a month starts on. Every place that
shows a week or a month follows them, so the budget, the week card, the Journal and Reports always
agree.

## Scope

**In scope**
- Two settings in More: **Week starts on** and **Month starts on**.
- Every in-app week and month: the Home month card and week card, the Journal month total and week
  strip, Reports, the calendars in date pickers, the monthly budget, budget and month-ready reminders.

**Out of scope**
- The phone home-screen widget — removed from the app (2026-12, `design-system-spec/screens/21-home-widget.md`).
- Weekly or two-week budgets, a year that starts in another month, "last working day" rules — post-MVP.
- Dates of repeating bills, loans, plans and entries: none of them change.
- Backup and sync of the two settings — no setting is in either today (REQ-SYNC-1).

## Current behaviour

- **Week:** Home (`HomeWeekNavigation.kt`), Reports and the date pickers (`regionFirstDayOfWeek`)
  use a first day taken from the device; the Journal always starts on Monday (`JournalWeek.weekStart`).
  On a phone set to a Sunday-first region the Journal's week and Home's week cover different days.
- **Month:** always the 1st to the last day: Home (`monthExpenseCents`, `daysRemainingAfterToday`),
  Journal (`JournalLoader.monthOf`), Reports (`ReportPeriod.month`), picker presets
  (`DateRangePreset`), reminders (`ReminderFactsBuilder`).
- The budget screen says "Resets automatically on the 1st of each month".

## Requirements

**Settings**

| ID | Requirement |
|----|-------------|
| R1 | More › Settings shall show **Week starts on** and **Month starts on** after Monthly budget, each with its current value. |
| R2 | Week starts on shall offer **Phone's region** (default, with the day it gives), **Monday**, **Sunday** and **Saturday**. |
| R3 | Month starts on shall offer days **1 to 31**; the default is 1. |
| R4 | In a month without the chosen day, the month shall start on that month's last day. Day 31: Jan 31 – Feb 27, Feb 28 – Mar 30, Mar 31 – Apr 29. When a day after 28 is selected the setting says so: "In shorter months it starts on the last day." |
| R5 | While a month day is being chosen the dates it gives for the current month shall be shown ("This month: May 15 – Jun 14") before anything is saved. |
| R6 | Both choices shall be kept on this phone, survive a restart, and apply to every screen without restarting the app. No entry, bill, loan or plan is changed. Clear data resets both to the defaults. |

**Where the week applies**

| ID | Requirement |
|----|-------------|
| R7 | The Home week card, its list of weeks and its comparison; the Journal week strip, week total and previous-week row; the Reports week, its comparison and **This week**; and the columns of every calendar grid shall start on the chosen day. |
| R8 | The same week shall have the same dates and the same total on Home, in the Journal and in Reports. |

**Where the month applies**

| ID | Requirement |
|----|-------------|
| R9 | The Home month card shall count spending, days to go, bills to pay and safe to spend over the chosen month. |
| R10 | The Journal's month total, and **This month** and **Last month** in the date picker, shall use the chosen month. |
| R11 | Reports **This month**, **Last month**, the Month choice, swiping, comparison, budget use and downloads shall use the chosen month. The calendar shows its days, with the month's name on the first day and on the 1st. |
| R12 | The monthly budget shall start again on the chosen day. The budget screen states that day and opens the same setting. |
| R13 | Budget reminders shall count the chosen month, and at most one of each kind is sent per month. "Month ready" shall be sent on the first daily check after a chosen month ends. Changing the start day never sends one for a month that had already ended. |
| R14 | When the month starts on day 1 it is named as today ("May"). Otherwise it is named by its dates ("May 15 – Jun 14") on every screen and in the month-ready reminder. In Choose dates, a month tile stands for the month that starts in it, and the button states the dates. |
| R15 | A year stays January to December, with calendar months as its tiles. Tapping one opens exactly those calendar days, so the figures agree. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Nothing chosen, region starts on Monday | Everything as before; Phone's region (Monday), Day 1 | R2, R3, R14 |
| C2 | Nothing chosen, region starts on Sunday | The Journal now starts on Sunday, like Home and Reports | R7, R8 |
| C3 | Choose Sunday on Thu May 21, 2026 | Week is May 17 – 23 on Home, Journal and Reports with one total | R7, R8 |
| C4 | Choose Saturday; today is Saturday | The week starts today; only today counts in the average | R7 |
| C5 | Choose day 15 on May 21 | Month is May 15 – Jun 14, 24 days to go | R9, R14 |
| C6 | Day 15, today is May 14 | Month is Apr 15 – May 14, 0 days to go | R9 |
| C7 | Day 15, today is May 15 | A new month: nothing spent yet, the full budget is available | R9, R12 |
| C8 | Day 31 in February, 28 and 29 days | Starts Feb 28, or Feb 29 in a leap year; no day is missing or counted twice | R4 |
| C9 | Day 25 in December | Dec 25 – Jan 24 across the year | R9, R14 |
| C10 | A bill due Jun 10, month May 15 – Jun 14 | It is in Bills to pay | R9 |
| C11 | Pick a day, close without Save | Nothing changes | R5 |
| C12 | Day 15, Reports › This month, then swipe back | May 15 – Jun 14, then Apr 15 – May 14 | R11 |
| C13 | Day 15, Reports › year, tap May | May 1 – 31, equal to the tile | R15 |
| C14 | Day 15, month-ready reminder on | Sent on the 15th, names Apr 15 – May 14, opens those dates | R13, R14 |
| C15 | Change the setting while on a past week or a report | The screen reads the new dates; no empty state or old total under new dates | R6 |
| C17 | Saving a choice fails | The sheet stays open with the pick kept and says "Couldn’t save the day. Try again."; the old value still applies | R6 |
| C16 | The setting cannot be read | Defaults are used; no error is shown | R2, R3 |

## Non-functional constraints

- Offline and on the phone; no network, no permission.
- Date rules are shared Kotlin code that also builds for iOS.
- English, Thai and Burmese wording; every date follows the app language as today.

## Required verification

- Unit tests for the week and month rules: every start day 1–31 across a leap and a normal year has no gap and no overlap; week start on each offered day; time zone with a clock change.
- One test that Home, Journal and Reports give the same total for the same week and month (R8, R9–R11).
- Storage: save and read back, defaults on an existing database (migration), reset by Clear data.
- State matrix: changing either setting and returning to Home, Journal and Reports, recording every state in between.
- Roborazzi for each designed state, light and dark, font 200% and compact for the two sheets.
- Back from each sheet, from More and from Monthly budget.
- `verifyAll`, including the iOS compile.

## Impact

- **Screens:** More hub, Monthly budget, Home, Journal, Reports, Choose dates, date range picker · **Modules:** `app`, `shared`, `core:domain`, `core:data`, `core:storage`, `feature:history`, `feature:reports`, `feature:notifications`
- **Other requirements, amended when built:** REQ-HOME-2 (R5), REQ-HOME-5 (R1, R2, R16), REQ-HIS-1, REQ-HIS-2, REQ-UI-4 (R6, R7), REQ-REP-2 (R1, R4, R9, R14), REQ-MORE-1 (R7). REQ-NOTIF-2 stays as it is: it covers push messages, and the month-ready reminder is REQ-REP-2 R14
- **Design:** needed · approved option: **A — two rows, each opens a sheet** · canvas: "Pro Expense — Start of the week and month (REQ-MORE-4)"
- **Stage 3 (technical design):** needed — stored data changes, and a rule shared by several features and money figures

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| "Widgets" are the in-app week and month cards | REQ-UI-3 "Weekly widgets"; the home-screen widget is removed |
| Short months use their last day | Monthly repeating bills already do (`RepeatSchedule`) |
| The default week follows the phone's region | REQ-HOME-2 Q3, REQ-UI-4 R7, REQ-REP-2 R4 |
| Settings are not in backups or sync | REQ-SYNC-1 scope |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Offer all seven week days? | No: Monday, Sunday, Saturday, and the region covers the rest |
| Should a year follow the chosen month day? | No: a year stays January to December |
