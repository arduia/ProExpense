# REQ-HIS-1 — Journal: week strip, search with recents, filter, empty states, date range, detail actions

> **Service:** `feature:history` · **Screens:** 05 Journal (default, filtered, search results/recent/no results, filter no matches, empty day/today/week, date range) · 06 Journal Detail + actions sheet · **Priority:** 🔴 Must
> **Status:** 📝 Draft — derived from the stable canvas design (2026-12-05); awaiting review
> **Builds on:** US-HIS-1…8, US-LOG-4/5

## Summary

Journal is browsed by week: a header with month context, search and a date-range button; a **week strip**
(prev/next, day cells with a dot when entries exist) over day-grouped entries; a category chip row that
filters; and full-screen **search** with recent searches. Every empty situation has its own state that
points to the next action.

## Scope

**In scope**
- Header (month total and entry count), week strip, category chips, day-grouped list with day totals.
- Search: recent searches, suggestions, scoped results with highlighted matches, no-results state.
- Empty states: empty past day, empty today (with "Log again" chips), empty week, filter with no matches.
- Date-range picker (presets + custom range); entry detail with linked event; actions sheet (Edit, Delete).

**Out of scope**
- Quick-note long-press (US-HIS-4 stays Phase 2); export from Journal.

## Current behaviour

US-HIS-1…8: day groups with totals, search that flattens results, category filter, detail, edit/delete,
date-range filter. The week strip, recents, scope chips, "Log again" and the explicit empty states are new.

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | The header shows the current month's total and entry count and two 44dp+ icon buttons: search and date range. *(REQ-MORE-4)* The month is the one the chosen start day gives. |
| R2 | The week strip shows the 7 days of the selected week with weekday initials and dates; days with entries show a dot, the selected day is filled; prev/next arrows move by week; the label reads "May 23 – 29". *(REQ-MORE-4)* The week starts on the day chosen in More. |
| R3 | The list shows entries grouped by day (Today / Yesterday / date) newest day first, each header with the day's total, entries newest first, amounts in the currency's minor units; each day total equals the sum of its entries. |
| R4 | The category chip row ("All" + categories in the Categories order) filters the list; the strip's dots and the list follow the filter; the list header shows the filter's total with **Clear filter**. The chip row scrolls with an edge fade. |
| R5 | Search replaces the header with a focused field and **Cancel**. Empty field shows **Recent searches** (max 5, removable individually, **Clear all**) and category suggestions. |
| R6 | Typing shows scope chips (category, month), "N results for “q”" with the total, day-grouped results with matches highlighted; matching covers note, category name, amount and date text. |
| R7 | No matches shows "No results for “q”", a hint to check spelling or try a category, amount or date, and **Clear search**. |
| R8 | Submitting a non-empty search saves it to Recents (dedupe, newest first); searches are stored on device only and cleared by Clear data. |
| R9 | A filter with no entries in the visible week shows "No {Category} entries this week", a hint and **Clear filter**. |
| R10 | Empty today shows "Nothing logged today", **Add expense** and **Log again** chips built from the last 7 days' most frequent entries (note/category + last amount); one tap logs that entry for today. |
| R11 | An empty past day shows "Nothing logged on {Weekday · date}" with **Add entry for {date}** pre-filled with that date. |
| R12 | An empty week shows "No entries this week", the date of the last entry before it, **Add entry** and **Go to {date}**. |
| R13 | *(Picker replaced by REQ-UI-4.)* The date-range picker offers presets (Today, Last 7 days, This month, Last month, This year), From/To fields, a month grid, **Clear** and **Apply**; applying shows the range as the label and filters the list; clearing restores the week view. |
| R14 | Entry detail shows category, amount, date and time, note, a "Linked to" card when tagged to an event, and **Edit** / **Delete**; the actions sheet offers Edit (pre-filled) and Delete (confirms first). |
| R15 | Back from detail returns to where it was opened (Journal, Home recents, event) with the list position kept. |
| R16 | Edits and deletes update totals, strip dots, linked event balances and Home immediately (US-HIS-7 S2). |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Open Journal | Current week; today selected; dots on days with entries | R2, R3 |
| C2 | Choose Food | Only Food shown; header "Food $64.40"; strip dots follow | R4 |
| C3 | Search "coffee" | "2 results for “coffee” $13.00"; matches highlighted | R6 |
| C4 | Search "pizza" | No-results state with Clear search | R7 |
| C5 | Empty search field | Recents + suggestions | R5 |
| C6 | Remove a recent | Only that one disappears | R5 |
| C7 | Food filter, week with no Food | "No Food entries this week" | R9 |
| C8 | Today empty | "Log again" chips from last 7 days | R10 |
| C9 | Tap May 20 with nothing | Empty-day state; Add pre-fills May 20 | R11 |
| C10 | A week with nothing | Empty-week state with jump link | R12 |
| C11 | Apply May 04–May 18 | List limited to the range | R13 |
| C12 | Delete from detail | Back to list; totals updated | R14, R16 |

## Open questions

- **Q1 Search + filter.** Proposed: search within the active category, shown as a removable tag in the search field.
- **Q2 Date range beside the week strip.** Proposed: keep the icon in the header; an applied range replaces the strip with a "May 04 – May 18 · Clear" bar.
- **Q3 "Log again" amounts.** Proposed: last amount used for that note/category pair.
- **Q4 Recents storage.** Proposed: 5 items, device-local, excluded from export.
