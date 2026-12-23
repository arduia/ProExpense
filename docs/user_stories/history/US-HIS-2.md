# User Story

> **ID:** US-HIS-2 · **Service:** `feature:history` · **Screen:** 05 Journal
> **Priority:** 🔴 Must · **Status:** ✅ Implemented · **Persona:** any user

## Title

> Find a past entry

---

## User Story

**As** any user
**I want to** search by keyword, note, or amount
**So that** I can find a specific entry fast

---

## Description

### Background

As the Journal grows, scrolling day-by-day stops scaling. A single search field covering
category, note, and amount text gives a fast path to any entry, flattening day grouping while a
query is active so results aren't broken across day headers.

### Scope

**In Scope**

* Search field at the top of Journal.
* Flattened (non-grouped) result list while searching.
* "No matches" empty state.

**Out of Scope**

* Category chip filtering — covered by [US-HIS-3](US-HIS-3.md).

---

## Acceptance Criteria

### Scenario 1 — Search field present

**Given**

* I open Journal.

**When**

* I view the top of the screen.

**Then**

* A search field plus category filter chips are present.

### Scenario 2 — Results span the whole Journal

**Given**

* Search is active.

**When**

* Results render.

**Then**

* Matches from every week are listed under their days (changed by REQ-HIS-2: the day heading carries the date).

### Scenario 3 — No matches

**Given**

* A search has no matches.

**When**

* Results render.

**Then**

* A centered "No matches" illustration echoes the query and suggests trying a different keyword, amount, or note.

### Scenario 4 — Everything I remember finds it (REQ-HIS-2 R1)

**Given**

* Entries with a matching note, category name, amount, or linked person, split or plan name.

**When**

* I search for it.

**Then**

* Each is found whatever week it is in, ignoring letter case; "42" finds 42.00 and 142.50; `%` and `_` match themselves.
* With a date range applied, only that range is searched.

### Scenario 5 — Count, total and highlight (REQ-HIS-2 R6)

**Given**

* A search has more matches than fit on one page.

**When**

* Results show.

**Then**

* The number of entries and the spending cover every match, and the matched text is highlighted.

### Scenario 6 — Recent searches (REQ-HIS-2 R5)

**Given**

* I have searched before.

**When**

* I open search with an empty field.

**Then**

* My last 5 searches show, newest first and without repeats, each removable, with Clear all, above category suggestions.
* A search is remembered when I open a result or press search. Recents are never exported or synced, and Clear data removes them.

### Scenario 7 — No false "No matches" (REQ-HIS-2)

**Given**

* I am typing.

**When**

* The new search has not finished.

**Then**

* The previous results stay; "No matches" shows only for a finished search.

---

## Functional Requirements

* [ ] Search matches against category name, note text, and amount.
* [ ] An active query lists matches from every week, under day headings.
* [ ] Each flattened result row shows amount, category, date, note.
* [ ] Zero results renders a "No matches" empty state referencing the query.
* [ ] Search totals and count cover every match, not only loaded rows.

---

## Non-Functional Requirements

* [ ] **Performance** — search filters responsively as the user types (no visible lag at typical record counts).

---

## Business Rules

* Search is local/offline only — no network lookups.

---

## UI / UX Notes

* **Design / Mockup:** [`05-journal.md`](../../../design-system-spec/screens/05-journal.md) → "Search · results" / "Search · no matches".
* **Empty States:** "No matches" illustration + query echo + suggestion text.

---

## Dependencies

* **Story/Task:** [US-HIS-1](US-HIS-1.md) (default grouped view), [US-HIS-3](US-HIS-3.md) (category filter).

---

## Definition of Done

* [ ] Acceptance criteria met
* [ ] Code reviewed
* [ ] Unit tests completed
* [ ] Screenshot (Roborazzi) test for results/no-matches states passes
* [ ] Documentation updated
* [ ] Product Owner accepted

---

## Notes

* **Gap fix (2026-07):** search matched note text only, despite the search field's own placeholder
  ("Search notes, amount, category…") promising otherwise. Extracted the filtering into a testable
  `filterJournalDays()` in `JournalFlow.kt` that also matches the row's resolved category label
  (real name for custom categories via `CategoryRepository`, falling back to
  `expenseCategoryLabel`) and its formatted amount string. Covered by
  `JournalFlowFilterTest.invoke_matchesSearchAgainstCategoryLabel` /
  `invoke_matchesSearchAgainstAmount` (`app/src/test/.../JournalFlowFilterTest.kt`).
