# REQ-HIS-2 — Journal: find any entry, read a week at a glance, fix it in place

> **Service:** `feature:history` · **Screens:** 05 Journal (week, search, filter), 06 Journal Detail (delete) · **Priority:** 🔴 Must (R1–R4) / 🟡 Should (R5–R12)
> **Status:** ✅ Implemented (design option A4, compact week)
> **Builds on:** REQ-HIS-1 (delivers its unbuilt R1, R2 dots, R5–R8 and R12), REQ-UI-3, REQ-UI-4, REQ-PRD-1 R3 · **Changes:** US-HIS-7 (delete rule, see R10)
> **Amendment 1 — date spinner (R14–R18):** ✅ Implemented, option A (sideways spinner). Replaces the week swipe in R7 and REQ-UI-3 R1 for the Journal.

## Summary

The Journal must answer three everyday questions in seconds: *where is that entry*, *what did I spend
that week*, and *can I correct it here*. Search and date selection must return everything they
promise, totals must agree with Home and Reports, and the common corrections must not need a second
screen.

## Use cases

| # | Use case | For | Priority |
|---|----------|-----|----------|
| U1 | Find an entry by what I remember: a word, an amount, a category or a person | everyone | 🔴 |
| U2 | See everything from one day or a span of days | Siti, Carlos | 🔴 |
| U3 | Trust the total: income is never added to spending | everyone | 🔴 |
| U4 | Read a week at a glance: which days have entries, how much was spent | Siti, Maya | 🟡 |
| U5 | Fix, delete or repeat an entry from the list | Maya | 🟡 |
| U6 | Combine filters: several categories, a kind, a currency | Carlos | 🟡 |
| U7 | Never reach a dead end: an empty week leads to the last entry | everyone | 🟡 |

## Scope

**In scope** — U1–U7 on the Journal; the same day, week and month totals as Home and Reports.

**Out of scope**
- A written diary note per day (PRD Financial Journal) and "a year ago today" — Phase 2.
- Selecting several entries to recategorise or delete — later, when asked for.
- Charts and category breakdowns — owned by REQ-REP-1.
- **Log again** chips on an empty today — REQ-HIS-1 R10, unchanged.

## Current behaviour

- **Search** matches the note only (`FinanceRecord.sq`, `selectRecordsPage`), while the field says
  "Search notes, amount, category…". US-HIS-2 promised all three.
- **Dates:** the picker and week strip pass UTC midnight of the chosen day as both bounds
  (`JournalWeek.toggle`), and the query keeps `recorded_at <= end`. Entries later on the last day are
  therefore left out, and the bounds are not in the phone's time zone.
- **Day total** adds every listed record, income included (`groupByDay`); Home and Reports count
  expenses only.
- **Week strip:** the arrows move the strip but not the list; the only dot marks today.
- **Filter:** one category or kind at a time. `RecordHistoryFilter.currency` exists but is not passed
  to the paged query, and no control offers it.
- **Rows:** tap opens detail, hold opens the quick note. Edit, Delete and Log again by swipe exist on
  Home (`ProSwipeActionsRow`) and not here.

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | Search shall match the note, category name, amount, and the name of a linked person, plan or split; case-insensitive, over all dates unless a range is applied. "42" matches 42.00 and 142.50. |
| R2 | A chosen day or range shall list every entry from 00:00 on the first day to the end of the last day, in the phone's time zone. |
| R3 | Day, week and month totals shall count spending by the same rule as Home and Reports. Income is shown separately in green with "+", and never added to spending. |
| R4 | Totals shall cover every matching entry, not only the entries loaded so far. |
| R5 | An empty search field shall show up to 5 recent searches, newest first, removable one by one or with **Clear all**, and category suggestions. Recents stay on the device, are not exported or synced, and are removed by Clear data. |
| R6 | Search results shall show the number of entries and total spent, and highlight the matched text. |
| R7 | The list shall follow the shown week: arrows, swipe and **This week** change strip and list together. After the week's last entry a **Previous week** row shows that week's dates, entry count and spending, and opens it. The week card stays pinned at the top while the list scrolls. |
| R8 | The strip shall mark each day that has entries matching the active filter, and the week card shows the week's spending under its dates. Income shows on its day. The header shows the spending of the month of the week's last shown day. All of them follow the active filter. *(REQ-MORE-4)* The month is the chosen one that holds that day, named by its dates when it does not start on the 1st. |
| R9 | Swiping a plain expense or income row shall reveal **Edit** and **Delete** on one side and **Log again** on the other, identical to Home, with the same accessibility actions. Split and loan rows do not swipe. |
| R10 | Deleting by swipe shall remove the entry at once and offer **Undo** for 5 seconds; Undo restores the entry with its links. An entry that repeats, or belongs to a plan, still asks first. Delete from detail still asks first. |
| R11 | A filter sheet shall combine kind (one), categories (any number) and currency (one; shown only when entries use more than one). Its button states how many entries will show. The category chips stay for one-tap filtering. |
| R12 | A week with no entries shall say so and offer **Add entry** and **Go to {date}** of the nearest earlier entry; the second is hidden when there is none. |
| R13 | **Repeats** shall be in an expense's **⋯** menu, between Edit and Delete, with its current choice and next date; the entry's page shows it only when a repeat is set *(amended by REQ-HIS-3 R9; Edit moved to the page, REQ-HIS-3 R5)*. |
| R14 | *(Amendment 1)* The days on the week card shall be a date spinner in the manner of the iOS date picker: it moves one day per step with a light tick, follows the finger, keeps rolling after a flick back through earlier months and years, and always stops with one day exactly in the centre. |
| R15 | *(Amendment 1)* The day in the centre is the selected date. When the spinner stops, that day is chosen and the list shows its entries. Tapping another day brings it to the centre. Tapping the centred day switches between that day and its whole week. |
| R16 | *(Amendment 1)* The Journal opens with today in the centre and the whole current week listed. Days after today are dimmed and cannot be centred: the spinner returns to today. |
| R17 | *(Amendment 1)* The dates on the card are the Monday-to-Sunday week of the centred day and follow it while it moves, with the year once when it is not this year. The total is that week's, "–" until it is read. The earlier list stays until the chosen day's entries are read. The card shall not change height while it moves. If they cannot be read, the spinner returns to the day still listed and the usual message is shown. *(REQ-MORE-4)* The week is seven days from the day chosen in More, Monday to Sunday only when that is Monday. |
| R18 | *(Amendment 1)* **This week** shall show whenever the card is not on the whole current week. It centres today and lists the whole current week, also in the middle of a spin. The arrows move one week and list that whole week. With reduce-motion on, both apply at once. The arrows, a tap on a day and **This week** are the routes without a drag. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Search "coffee": one note match, one category match | Both listed and highlighted, with count and total | R1, R6 |
| C2 | Search "42" | An entry of 42.00 is listed | R1 |
| C3 | Search "Aiko", who has a loan | The loan is listed | R1 |
| C4 | Choose May 20 with entries at 00:05 and 23:55 local time, phone at UTC+7 | Both listed; none from May 19 or 21 | R2 |
| C5 | Range May 11–17 | Entries on May 17 are included | R2 |
| C6 | A day with an $18.00 expense and a $2,400.00 salary | "$18.00" and "+$2,400.00" separately | R3 |
| C7 | 60 entries in one week | Week total covers all 60 before scrolling | R4 |
| C8 | Sixth distinct search; a repeated search | Oldest drops off; the repeat moves to the top | R5 |
| C9 | Previous week by arrow, swipe or row | Strip, totals and list change together; the empty state never appears first | R7, R8 |
| C10 | Food filter on | Dots, totals and list count Food only | R8 |
| C11 | Swipe, Delete, Undo within 5 s | The same entry is back with its totals and links | R9, R10 |
| C12 | Swipe-delete a repeating entry | Asks first | R10 |
| C13 | Food + Transport, THB | Only entries matching all; the button count equals the list | R11 |
| C14 | Empty week; empty week before the first entry | "Go to {date}"; no such button | R12 |
| C15 | Nothing matches the search | "No matches" only after the search has settled | R1 |
| C16 | *(Amendment 1)* Drag by two days from Thu May 21 | Two ticks; Tue May 19 in the centre and its entries listed | R14, R15 |
| C17 | Flick hard several times | A day in an earlier month, then an earlier year; the dates show that year | R14, R17 |
| C18 | Today in the centre, drag toward later days | The spinner returns to today | R16 |
| C19 | The spinner stops in another week; its days are still being read | Old list stays, "–" as total; no empty message appears first | R17 |
| C20 | The spinner stops; the read fails | It returns to the day still listed, with the message and **Try again** | R17 |
| C21 | Spin again before the first stop is read | Only the last stop is shown; the spinner is never pulled back | R14, R17 |
| C22 | **This week** during a spin, on another day of this week, or on a day last year | Today in the centre, the whole current week; the button is gone | R18 |
| C23 | Tap a day beside the centre; tap the centred day twice | It moves to the centre and is listed; its week; the day again | R15 |
| C24 | The spinner passes a new year on a 360 dp wide phone | Card height stays the same | R17 |
| C25 | Previous week by arrow from Thu May 21 | Thu May 14 in the centre, the whole week May 11–17 listed | R18 |

## Non-functional constraints

- Fully offline; no new permission and no network call.
- Results appear without visible lag with 10,000 entries.

## Required verification

- Unit tests for R1–R6 and R10–R12, including time zones either side of UTC.
- Storage tests for the paged query and its totals.
- Roborazzi per designed state, light and dark; state matrix with every transition recorded.
- The same totals from Journal, Home and Reports for one data set.
- *(Amendment 1)* Unit tests for R15–R17 with a delayed and a failing read; gesture tests on the wheel for C16–C18
  and C22–C23, left-to-right and right-to-left; every transition C16–C25 with its in-between states recorded; a height test for C24;
  Roborazzi for opened, one day and mid-spin, light and dark; momentum and haptic by hand on a device.
- `verifyIosCompat`; swipe and search checked by hand on a device.

## Impact

- **Screens:** 05, 06; Home rows for R10 (Q2) · **Modules:** `feature:history`, `core:data`, `core:storage`, `app` · **Other requirements:** REQ-HIS-1, REQ-UI-3, REQ-HOME-2 R17, US-HIS-7
- **Design:** needed · approved option: **A4 compact week**, canvas "Pro Expense Journal enhancement"
- **Stage 3 (technical design):** [TD-HIS-1](../../technical_designs/history/TD-HIS-1.md).

- **Amendment 1:** Journal week card only · `feature:history`, one shared edge fade in `shared` · Reports keeps its
  week swipe (REQ-UI-3) · **Stage 3:** light review, for the mockups and the state model.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| *(Amendment 1)* Purpose: jump to another week or day easily; like the iOS date spinner, in steps, the centre is the selected date | the requester |
| *(Amendment 1)* A selected day lists that day and its week keeps the total | REQ-HIS-2 "One day" state, unchanged |
| Currency filter belongs here | PRD §Record History, feature 8 |
| Swipe actions match Home | REQ-PRD-1 R3 |
| Recents: 5, device-only | REQ-HIS-1 Q4 |
| Undo lasts 5 seconds | `Motion.kt`, `undoToastDurationMillis` |

## Resolved questions

| Question | Approved answer |
|----------|------------------|
| Q4 *(Amendment 1)* Sideways or up and down? | Sideways |
| Q5 *(Amendment 1)* What does the list show after a spin? | Only the centred day; a tap on it shows its whole week |
| Q6 *(Amendment 1)* Should Home and Reports get the same spinner? | Not in this change |
| Q1 Does search start from the whole Journal or the shown week? | Whole Journal |
| Q2 Should Home's swipe-delete follow R10 too? | Yes, one behaviour in both places |
| Q3 Does the active filter persist between weeks? | Yes, until cleared or the Journal tab is left |
