# REQ-HIS-2 — Journal: find any entry, read a week at a glance, fix it in place

> **Service:** `feature:history` · **Screens:** 05 Journal (week, search, filter), 06 Journal Detail (delete) · **Priority:** 🔴 Must (R1–R4) / 🟡 Should (R5–R12)
> **Status:** ✅ Implemented (design option A4, compact week)
> **Builds on:** REQ-HIS-1 (delivers its unbuilt R1, R2 dots, R5–R8 and R12), REQ-UI-3, REQ-UI-4, REQ-PRD-1 R3 · **Changes:** US-HIS-7 (delete rule, see R10)
> **Amendment 1 — day wheel (R14–R18):** 📝 Proposed. Replaces the week swipe in R7 and REQ-UI-3 R1 for the Journal.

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
| R8 | The strip shall mark each day that has entries matching the active filter, and the week card shows the week's spending under its dates. Income shows on its day. The header shows the spending of the month of the week's last shown day. All of them follow the active filter. |
| R9 | Swiping a plain expense or income row shall reveal **Edit** and **Delete** on one side and **Log again** on the other, identical to Home, with the same accessibility actions. Split and loan rows do not swipe. |
| R10 | Deleting by swipe shall remove the entry at once and offer **Undo** for 5 seconds; Undo restores the entry with its links. An entry that repeats, or belongs to a plan, still asks first. Delete from detail still asks first. |
| R11 | A filter sheet shall combine kind (one), categories (any number) and currency (one; shown only when entries use more than one). Its button states how many entries will show. The category chips stay for one-tap filtering. |
| R12 | A week with no entries shall say so and offer **Add entry** and **Go to {date}** of the nearest earlier entry; the second is hidden when there is none. |
| R13 | **Repeats** shall be in an expense's **⋯** menu, between Edit and Delete, with its current choice and next date; the entry's page shows it only when a repeat is set *(amended by REQ-HIS-3 R9; Edit moved to the page, REQ-HIS-3 R5)*. |
| R14 | *(Amendment 1)* The days on the week card shall be a wheel that follows the finger and keeps spinning with momentum, back through earlier months and years. Dragging toward the end side brings earlier days, mirrored in right-to-left layouts. It always stops on a whole day, seven days in view, and never goes past the end of the current week. |
| R15 | *(Amendment 1)* When the wheel stops, the seven days in view are the shown week, whatever weekday they start on: list, dots, total, header month and **Previous week** all cover exactly those days, and the filter stays. A chosen day is let go when the days change. |
| R16 | *(Amendment 1)* The dates on the card shall follow the wheel while it moves, with the year once when it is not this year. The total shows "–" until the days in view are read; the earlier list stays until then. The card shall not change height while the wheel moves. If the days cannot be read, the wheel returns to the days still listed and the usual message is shown. |
| R17 | *(Amendment 1)* **This week** shall show whenever the first day in view is not this week's Monday. It returns to the whole current week, also in the middle of a spin. The arrows move seven days from the days in view and stop at the current week. |
| R18 | *(Amendment 1)* With reduce-motion on, arrows and **This week** move the wheel at once. The arrows and **This week** are the routes without a gesture. |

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

| C16 | *(Amendment 1)* Drag slowly by two days on the current week | The seven days starting two days earlier; list, dots and total cover those | R14, R15 |
| C17 | Flick hard several times | Days from an earlier month, then an earlier year; the dates show that year | R14, R16 |
| C18 | Current week, drag toward later days | The wheel does not move past Sunday | R14 |
| C19 | The wheel stops; its days are still being read | Old list stays, "–" as total; no empty message appears first | R16 |
| C20 | The wheel stops; the read fails | The wheel returns to the listed days, with the message and **Try again** | R16 |
| C21 | Spin again before the first stop is read | Only the last stop is shown; the wheel is never pulled back | R14, R16 |
| C22 | **This week** during a spin or on days from last year | The whole current week; the button is gone | R17 |
| C23 | Tap a day in view before its entries are read | That day once read; never "nothing logged" first | R15, R16 |
| C24 | The wheel passes a new year on a 360 dp wide phone | Card height stays the same | R16 |

## Non-functional constraints

- Fully offline; no new permission and no network call.
- Results appear without visible lag with 10,000 entries.

## Required verification

- Unit tests for R1–R6 and R10–R12, including time zones either side of UTC.
- Storage tests for the paged query and its totals.
- Roborazzi per designed state, light and dark; state matrix with every transition recorded.
- The same totals from Journal, Home and Reports for one data set.
- *(Amendment 1)* Unit tests for R15–R17 with a delayed and a failing read; gesture tests on the wheel for C16–C18
  and C22, left-to-right and right-to-left; every transition C16–C23 with its in-between states recorded; a height test for C24;
  Roborazzi for stopped mid-week and mid-spin, light and dark; momentum and haptic by hand on a device.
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
| *(Amendment 1)* A free wheel, able to reach other months and years by swiping | the requester |
| *(Amendment 1)* The list follows the days in view, so card, total and list never disagree | R7, R8 |
| Currency filter belongs here | PRD §Record History, feature 8 |
| Swipe actions match Home | REQ-PRD-1 R3 |
| Recents: 5, device-only | REQ-HIS-1 Q4 |
| Undo lasts 5 seconds | `Motion.kt`, `undoToastDurationMillis` |

## Open questions (Amendment 1)

| Question | Proposed default |
|----------|------------------|
| Q4 What does the list show after a spin? | Exactly the seven days in view |
| Q5 Do days show entry dots while the wheel is still moving? | No; they appear when it stops |
| Q6 Should Reports' week swipe turn the same way as the wheel? | Not in this change |

## Resolved questions

| Question | Approved answer |
|----------|------------------|
| Q1 Does search start from the whole Journal or the shown week? | Whole Journal |
| Q2 Should Home's swipe-delete follow R10 too? | Yes, one behaviour in both places |
| Q3 Does the active filter persist between weeks? | Yes, until cleared or the Journal tab is left |
