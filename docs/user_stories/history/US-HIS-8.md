# User Story

> **ID:** US-HIS-8 · **Service:** `feature:history` · **Screen:** 05 Journal
> **Priority:** 🔴 Must · **Status:** ✅ Implemented · **Persona:** any user

## Title

> Filter by date range

---

## User Story

**As** any user
**I want to** narrow the Journal to a specific date range
**So that** I can review spending for a trip, a pay period, or any span that isn't "everything"

---

## Description

### Background

PRD Record History Feature #8 promises "filter by date, category, or currency." Category filtering
already existed ([US-HIS-3](US-HIS-3.md)); date never did — Journal had no way to narrow beyond
scrolling day-by-day or the free-text search. A date-range chip alongside the existing category
chips keeps the affordance consistent with how filtering already works on this screen.

### Scope

**In Scope**

* A date-range picker reachable from a chip in the existing filter row.
* Narrowing the day-grouped list to an inclusive start–end range.
* Clearing the range from the same chip.

**Out of Scope**

* Currency filter — not applicable until a Journal can contain mixed currencies in practice at
  scale; multi-currency logging itself is [US-CUR-4](../currency/US-CUR-4.md).

---

## Acceptance Criteria

### Scenario 1 — Opening the picker

**Given**

* No date range is active.

**When**

* I tap the calendar icon in the filter row.

**Then**

* A date-range picker sheet opens with Clear/Apply actions.

### Scenario 2 — Applying a range

**Given**

* I pick a start and end date and tap Apply.

**When**

* The sheet closes.

**Then**

* The calendar icon is replaced by a chip showing the picked range (e.g. "May 1 – May 15"), and
  the list narrows to that inclusive range, combined with any active category filter or search.

### Scenario 3 — Clearing the range

**Given**

* A date range is active.

**When**

* I tap the chip's clear (×) affordance, or Clear inside the sheet.

**Then**

* The range is removed and the full list (subject to any other active filters) returns.

### Scenario 4 — Picking one day (REQ-HIS-2 R15)

**Given**

* The Journal shows its days under the header, opening with today in the centre and the whole current week listed.

**When**

* I tap a day, or spin the days until it stops in the centre.

**Then**

* That day is in the centre, highlighted, and the list narrows to that single day (the same inclusive range as
  picking it twice in the date picker). Tapping the centre switches between the day and its whole week.
* A day with nothing logged shows "Nothing logged on <day>" with a button to add an entry.

### Scenario 5 — Moving between weeks

**Given**

* The week strip is visible.

**When**

* I tap the previous or next arrow.

**Then**

* The same weekday a week before or after moves to the centre, never past today, and that whole week is listed; the next arrow is disabled on the current week, since
  future days hold no records.

### Scenario 6 — Whole local days (REQ-HIS-2 R2)

**Given**

* Entries at 00:05 and 23:55 on May 20 in the phone's time zone.

**When**

* I choose May 20, or a range that ends on it.

**Then**

* Both are listed and none from another day.

### Scenario 7 — The list follows the week (REQ-HIS-2 R7)

**Given**

* The Journal shows a week.

**When**

* I use an arrow, spin to another week, or tap This week.

**Then**

* The dates follow at once and the total reads "–"; total and list change together once the new week is loaded, and the previous list stays until then.
* This week shows the whole current week with today in the centre, also in the middle of a spin.

### Scenario 8 — Spinning to a far day (REQ-HIS-2 R14, R16)

**Given**

* Today is in the centre.

**When**

* I drag or flick the days.

**Then**

* They follow my finger one day per step with a light tick, roll on after a flick through earlier months and years, and
  always stop with one day exactly in the centre. Only the day they stop on is read.
* Days after today never reach the centre.

### Scenario 9 — Spinning again before the day is read (REQ-HIS-2 R17)

**Given**

* The days stopped in another week that is still being read.

**When**

* I spin again.

**Then**

* Only the last stop is listed, and the days are never pulled back.

### Scenario 10 — The day cannot be read (REQ-HIS-2 R17)

**Given**

* The days stopped on a day in another week.

**When**

* Reading it fails.

**Then**

* The days return to the one still listed, its list stays, and a message says so.

### Scenario 11 — The card stays still (REQ-HIS-2 R17)

**Given**

* Any phone width and text size.

**When**

* The days pass a new month or year.

**Then**

* The card keeps its height.

---

## Functional Requirements

* [ ] A calendar-icon chip in the filter row opens a date-range picker sheet.
* [ ] Applying a range filters the day-grouped list to that inclusive range.
* [ ] An active range renders as a labeled chip with an inline clear action, replacing the icon.
* [ ] The date filter combines with category filter and search (AND semantics).
* [ ] The week strip runs Monday to Sunday; the day in the centre is the selected one; tapping it switches between that day and its week.
* [ ] The strip's next-week arrow is disabled on the current week.
* [ ] A range or day covers 00:00 of its first day to the end of its last day in the phone's time zone.

---

## Non-Functional Requirements

* [ ] **Performance** — filtering by range is instant at typical record counts (client-side, no
  re-query).

---

## Business Rules

* The range comparison is inclusive of both the start and end day.
* Range comparison uses the same day-grouping key (`dayKey`) as the rest of Journal, not raw
  timestamps — a day belongs to the range as a whole unit.

---

## UI / UX Notes

* **Design / Mockup:** [`05-journal.md`](../../../design-system-spec/screens/05-journal.md) filter
  row — extends it with a calendar icon-chip; no dedicated spec screen existed for the picker
  sheet, so it reuses Material3's `DateRangePicker` inside the app's standard `ProBottomSheetHost`.

---

## Technical Notes

* `filterJournalDays()` (`JournalFlow.kt`) takes optional `startDayKey`/`endDayKey` and drops any
  `JournalDayUi` whose `id` (the day's `dayKey` grouping string) falls outside the inclusive range
  — a plain string comparison, since `dayKey` is a fixed-width, zero-padded `"YYYY-DDD"` key that
  sorts lexicographically the same as chronologically.

---

## Dependencies

* **Story/Task:** [US-HIS-1](US-HIS-1.md) (day grouping), [US-HIS-2](US-HIS-2.md) (search),
  [US-HIS-3](US-HIS-3.md) (category filter) — all three filters combine.

---

## Definition of Done

* [x] Acceptance criteria met
* [x] Code reviewed
* [x] Unit tests completed
* [x] Screenshot (Roborazzi) tests for icon/active-chip/picker-sheet states pass
* [x] Documentation updated
* [ ] Product Owner accepted

---

## Notes

* **Gap fix (2026-07):** Journal had no date filter at all, despite PRD Feature #8's "filter by
  date, category, or currency." Added a calendar-icon chip that opens a Material3 `DateRangePicker`
  sheet; picking a range renders it as a clearable chip and narrows `filterJournalDays()`'s output
  via inclusive `dayKey` string comparison, composing with the existing category/search filters.
  Covered by `JournalFlowFilterTest.invoke_dateRangeKeepsDaysWithinRangeInclusive` /
  `invoke_dateRangeExcludesDaysOutsideRange` / `invoke_dateRangeCombinesWithCategoryFilterAndSearch`
  / `invoke_noDateRangeSetReturnsAllDays`.
* **Gap fix (2026-07, follow-up audit):** `DateRangePickerState` reports UTC-midnight epoch
  millis, but `dayKey`/`shortDateLabel` were read back with the device's local `Calendar`, so the
  filter and chip label silently drifted a day off UTC-negative timezones (most of the Americas).
  `DateLabel.kt` gained UTC-aware overloads (`UtcTimeZone` + a `timeZone` param, default unchanged
  for existing local-instant callers); `JournalFlow` now reads picker-derived values through them.
  Also fixed: the active-range chip stayed hidden during search, making "No matches" misleading
  when an unseen range was still constraining results — it now stays visible (category chips still
  hide); filter state (`query`, `selectedFilterId`, date range) now survives rotation via
  `rememberSaveable`; the date-range sheet's exit now animates instead of hard-cutting. Covered by
  `DateLabelTest`, new `edge_search_with_date_range_active` screenshot baseline.
* **Verified (2026-07):** whether M3's `DateRangePicker` supports a single-day range (same day as
  both start and end) was an open question from the audit — no emulator/device was available to
  check by hand. Confirmed via `JournalDateRangeSameDayTest`, which drives the real
  `JournalDateRangeSheet` through Robolectric: tapping the same day twice sets
  `selectedStartDateMillis == selectedEndDateMillis`, enables Apply, and `onConfirm` fires with a
  single-day range. No code change was needed — this is now a permanent regression test.
* **Replaced (2026-12):** the Material3 range sheet described above is now the shared date range picker
  of REQ-UI-4; the one-day rule is kept in `DateRangeSelectionTest` and `DateRangePickerSheetTest`.
