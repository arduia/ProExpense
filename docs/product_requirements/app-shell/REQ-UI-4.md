# REQ-UI-4 — One quick date range picker

> **Service:** shared design system + `feature:plan` + `feature:history` · **Screens:** 05 Journal, 22–25 Plans (New / Edit plan) · **Priority:** 🟡 Should
> **Status:** ✅ Implemented (option A)

## Summary

Picking a start and an end date takes one short, forgiving step, and looks the same everywhere. One
picker replaces the two the app has today. Its main button is always visible, also with the keyboard
open.

Requester: "use button visible when the keyboard is shown", then "make a new picker with better ux for
date range selection", then "approved option A, the one sheet picker. start date is auto
selected."

## Scope

**In scope**
- One shared date range picker for plan dates (event, trip, group costs) and the Journal's date filter.
- The keyboard and system back rules, also for the full-screen single-date pickers (expense date and
  time, loan due date), which share the frame that has the defect.

**Out of scope**
- A new look for the single-date pickers.
- The week strip and the bar shown after a Journal range is applied (REQ-HIS-1, REQ-UI-3).
- Typing dates by hand; repeating dates.

## Current behaviour

- Plans use a full-screen picker (`DateRangePickerScreen`); the Journal uses a sheet
  (`JournalDateRangeSheet`). Fields, quick choices, buttons and wording differ.
- In the plan picker, tapping Start clears both dates and End cannot be tapped, so moving one end
  means picking both again. The button stays disabled until a second day is tapped, so a one-day plan
  needs the same day twice.
- The keyboard opened by the plan name stays up and covers the button (`PickerScreenShell` makes no
  room for it). The frame does not handle system back, so back reaches the form underneath.
- The Journal offers Today / This week / This month; REQ-HIS-1 R13 asks for Today, Last 7 days, This
  month, Last month, This year and From/To fields.

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | One shared picker is used for plan dates and the Journal filter: a bottom sheet with title, **Clear**, close, **Start** and **End** fields, quick choices, one month, and one main button. |
| R2 | The highlighted field is the one the next tapped day changes. **On opening with no dates, today is already set as the start** (requester). Start is highlighted on opening; after a start is chosen, End is highlighted. Tapping either field highlights it and clears nothing. |
| R3 | Changing one end keeps the other. When a new start is after the end, the end is cleared and asked for again. When a tapped end is before the start, that day becomes the start and the end is asked for again. |
| R4 | A start alone is a complete one-day choice: End reads "Same day" and the button reads "Use Jun 12 · 1 day". |
| R5 | The button always states the choice and its length, counting both ends: "Use Jun 12 – Jun 18 · 7 days". A start is always set, so it is always enabled. The year is added when it is not the current year. |
| R6 | Quick choices fill both dates in one tap, move the calendar to them and do not close the picker. Plans: Today, This weekend, Next weekend, Next 7 days. Journal: Today, Last 7 days, This month, Last month, This year. A choice is highlighted while the dates equal it. A weekend is Saturday and Sunday; on a Sunday, "This weekend" is that Sunday only. *(REQ-MORE-4)* This month and Last month run from the chosen day of the month. |
| R7 | One month is shown; arrows or a sideways swipe change it. It opens on the month of the end for a past range, of the start for a plan, else on today, which is ringed. The week starts as the phone's region sets it. *(REQ-MORE-4)* A week start chosen in More comes before the region's. |
| R8 | **The main button is never behind the keyboard.** Opening the picker closes the keyboard; if one is shown, the button sits above it and the content above scrolls. The button also stays pinned on short screens and with large text. |
| R9 | Clear removes the dates and closes the picker, as the Journal does today. It is shown only when dates were set. |
| R10 | Close, system back and a tap outside close only the picker, keep the dates as they were, and keep what was typed on the form beneath. |
| R11 | The full-screen single-date pickers follow R8, and system back closes them (R10). |
| R12 | Every day is read out with its full date and its part in the range (start, end, in range); the range is not shown by colour alone. |
| R13 | **The day picked is the day saved and shown, in every time zone.** Today a plan date picked west of UTC is saved one day early, and Edit plan opens the picker one day early east of UTC. Dates saved before this change are left as they are. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | New plan, typing the name → Dates → Jun 12 → Jun 18 → Use | Keyboard closes, button visible throughout; the form shows both dates and the typed name | R1, R5, R8 |
| C2 | Jun 12–18 set, tap End, tap Jun 20 | Jun 12–20, 9 days | R2, R3 |
| C3 | Jun 12–18 set, tap Start, tap Jun 20 | Start Jun 20, end asked for again | R3 |
| C4 | Start Jun 12, then tap Jun 10 as the end | Start Jun 10, end asked for again | R3 |
| C5 | Tap Jun 12 only, Use | One-day plan on Jun 12 | R4 |
| C6 | Journal → Last month → Use | The list shows last month; the picker reopens with Last month highlighted | R6 |
| C7 | Dec 30 – Jan 2 | Both months show their part; 4 days; the other year is written | R5, R7 |
| C8 | Keyboard shown while a picker is open | Button fully above it, content scrolls | R8, R11 |
| C9 | System back with a picker open over a half-filled plan | Only the picker closes; no "Discard this plan?" | R10, R11 |
| C10 | Clear in the Journal | Range removed, the week view returns, the empty state never flashes | R9 |
| C11 | Phone in New York, then Bangkok: pick Jun 12–18, save, open Edit plan → Dates | Jun 12–18 in the plan and in the picker | R13 |
| C12 | New plan without dates → Dates → Use | One-day plan today | R2, R4 |

## Non-functional constraints

- Offline; no new permission and no stored-data change.
- Day cells and controls meet the project's touch-target sizes; light and dark; 200% text; en, th, my.
- Month changes respect reduce-motion.

## Required verification

- Unit tests for R2–R7 (selection rules, day counts, quick choices across month and year ends, time zones).
- Tests with a keyboard shown for the range picker and both single-date pickers; back tests for each.
- State matrix: picker states and the Journal filter transitions, every intermediate state recorded.
- Screenshots of every designed state, light and dark; touch-target check with no new exception.
- `verifyAll`; a device check with a real keyboard.

## Impact

- **Screens:** Journal, New / Edit plan · **Modules:** `shared`, `feature:plan`, `feature:history`, `app` tests · **Other requirements:** REQ-PLN-4 S4 (dates), REQ-HIS-1 R13 (date filter)
- **Design:** needed · approved option: A (canvas "Pro Expense — Date range picker (REQ-UI-4)")
- **Stage 3 (technical design):** needed — shared component used by two features

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| The Journal filter moves to the same picker | REQ-UI-1 (one component per role) |
| Journal quick choices | REQ-HIS-1 R13 |
| Quick choices return for plans, inside the picker | Philosophy belief 2 (speed); REQ-PLN-4 S4 dropped them from the form so all types share one field, which stays true |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Move the Journal to the new picker in the same change? | Yes |
| Quick choices for plans? | Today, This weekend, Next weekend, Next 7 days |
