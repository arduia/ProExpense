# TD-HIS-1 — Journal by week: complete search, true totals, swipe actions with Undo

> **Service:** `feature:history` · **Requirements:** REQ-HIS-2 · **Screens:** 05 Journal, 06 Journal Detail (delete copy unchanged), Home rows (delete)
> **Status:** ✅ Implemented

## Scope

Covers R1–R12 of REQ-HIS-2 in the approved compact-week layout. Not covered: charts, bulk edit, diary notes, the **Log again** chips of REQ-HIS-1 R10.

## Solution per requirement

| Requirement | Solution | Where |
|-------------|----------|-------|
| R1 search | One SQL predicate over note, amount text, resolved category ids and linked names | `core:storage` `FinanceRecord.sq`; category names resolved in `feature:history` |
| R2 dates | Hold `LocalDate`s; convert to local-time bounds when loading | `feature:history` `JournalDates` |
| R3, R4 totals | One spending rule in `commonMain` for loaded weeks; a SQL aggregate for search and ranges | `feature:history`, `core:storage` |
| R5 recents | New `recent_search` table in the encrypted database | `core:storage`, contract in `core:data` |
| R6 results | Count and total from the same aggregate; highlight computed from the query | `feature:history` |
| R7, R8 week | Load the whole shown week; derive dots, days and totals from it | `JournalStateHolder` |
| R9, R10 swipe, Undo | `ProSwipeActionsRow`; delete at once, `restore` on Undo | `feature:history`, `core:data`, `core:storage`, Home controller |
| R11 filter | Category set, kind and currency in the page filter; live count | `core:data`, `core:storage`, filter sheet |
| R12 empty week | `MAX(recorded_at)` before the week, same filter | `core:storage` |

## New dependencies

No new dependency — SQLDelight, kotlinx-datetime and coroutines cover it.

## Current state

- `JournalTabStateImpl` (`HistoryFeatureEntry.kt`) owns query, filter, dates and the pager as Compose state in `androidMain`, so it cannot be tested or reused outside Android. A failed load becomes an empty list (`(result as? Success)?.data.orEmpty()`), which looks like "no entries".
- `FinanceRecord.sq` `selectRecordsPage` matches the note only and compares `recorded_at <= :toMillis`, with UTC midnight passed for both ends. Checked by running that query in SQLite: choosing May 20 returned 0 of its 2 entries; a category name and "12.40" returned 0.
- `groupByDay` adds every listed record, income included.
- `delete()` removes the row, releases plan item links, stops the repeat rule and writes `finance_record_tombstone`. Nothing removes a tombstone.
- Home deletes through `HomeCaptureController`, always asks first, and offers no Undo.
- The database is at schema version 1; there are no `.sqm` files and earlier changes edited the schema in place.

## Technical challenges

| # | Challenge | Why it is hard here | Serves |
|---|-----------|---------------------|--------|
| C1 | Week view with totals that are never partial and no empty flash | The list is paged by 40; totals from loaded rows would be wrong | R4, R7, R8 |
| C2 | Search across five kinds of text | Names live in four tables; category names are localised in the app, not stored | R1 |
| C3 | Undo a delete safely | Deleting leaves a tombstone that sync would use to delete the entry again | R10 |
| C4 | Keep recent searches private | They can hold names; existing installs have no table for them | R5 |
| C5 | One spending rule | Home, Reports and Journal each sum on their own | R3 |

## Options

| Challenge | Option A | Option B | Recommended |
|-----------|----------|----------|-------------|
| C1 | **Load the shown week whole**, derive the rest in memory; page only search and ranges | Keep paging; ask SQL for totals and dots separately | **A** — list, dots and totals come from one result, so they cannot disagree |
| C2 | **One SQL predicate** with sub-selects, category ids resolved first | Load all rows and match in Kotlin | **A** — works with paging and stays fast with 10,000 entries |
| C3 | **Delete now, restore on Undo** | Hide the row, delete after 5 s | **A** — closing the app cannot bring the entry back, and Home and Reports agree at once |
| C4 | **Table in the encrypted database + first migration** | Android preferences / `NSUserDefaults` (plain text) | **A** — personal words stay encrypted |
| C4 (upgrade) | **Additive migration `1.sqm`** | Edit the schema in place, as before | **A** — in-place editing would crash installs that lack the table, unless app data is cleared |
| C5 | **Shared `spendingInHomeCents`** used by the Journal, with a cross-check test against Home and Reports | Move Home and Reports onto it now | **A** — correct result without widening the change |

Measured with 10,000 rows in desktop SQLite: totals 1.3 ms, worst-case page 0.3 ms. That is an indication only: the phone uses an encrypted database and will be slower.

## Chosen design

- **Module impact** (dependency order): `core:data` → `core:storage` → `feature:history` (`commonMain`, then `androidMain`) → `app`.
- **Contracts** (`core:data`):
  - `RecordPageFilter` gains `categoryIds: Set<CategoryId>`, `kind` extended with `SPENT` and `INCOME`, `currency`, `searchCategoryIds` and `amountQuery`. `categoryId` is replaced by the set.
  - `FinanceRecordRepository` gains `getTotals(filter): Result<RecordTotals>` (spent, income, count), `getLatestBefore(epochMillis, filter)`, `getCurrencies()` and `restore(record)`.
  - New `RecentSearchRepository`: `observe()`, `remember(term)`, `remove(term)`, `clear()`.
- **Logic** (`feature:history` `commonMain`):
  - `JournalStateHolder(scope, repositories, clock, timeZone)` exposes `StateFlow<JournalUiState>`. `JournalTabState` stays the public face for `app` and delegates to it.
  - Dates are `LocalDate`; bounds are `[first day 00:00, day after last 00:00)` in the phone's zone, passed as end − 1 ms because the query is inclusive.
  - `spendingInHomeCents` counts `RecordType.EXPENSE` in home currency, as Home does. Loans kept out of the records are listed and never counted.
  - `DeleteWithUndo` decides ask or delete: a repeat rule or a plan link asks, anything else is deleted and held for Undo. Home and Journal both use it from `core:data`, since features may not depend on each other.
- **Search:** the query is trimmed; `%`, `_` and `\` are escaped; Thai and Burmese digits become 0–9 for the amount part. Amounts are matched as text with two decimals, original and home currency. SQLite ignores case for A–Z only.
- **Paging** in search and ranges: a page is extended to finish its last day, so a day total is never partial.
- **Opening one entry** (from Home): the week of that entry opens directly instead of paging back to it. `showDay` selects the week and the day.
- **UI:** `ProWeekStepperHeader` gains an optional supporting line with a fixed label width, so the arrows do not move when the amount changes. New stateless parts: `JournalWeekCard`, `PreviousWeekRow`, `JournalFilterSheet`, `JournalSearchHome`, `JournalLoadError`.
- **iOS:** all rules and state in `commonMain`; no new `expect`/`actual`.
- **Errors:** a failed load is its own state with **Try again** and keeps earlier content when there is any. A failed delete or Undo shows a message and reloads.
- **Privacy:** no network, no permission. Recents are encrypted, never exported or synced, and removed by **Clear data** (expenses or everything).

### Class relationships

```mermaid
classDiagram
  class JournalStateHolder {
    +state: StateFlow~JournalUiState~
    +showWeek(date)
    +selectDay(date)
    +applyFilter(filter)
    +search(text)
    +delete(id)
    +undoDelete()
  }
  class JournalTabState { <<interface>> }
  class HistoryRepository { <<interface>> }
  class FinanceRecordRepository {
    <<interface>>
    +getRecordsPage()
    +getTotals()
    +getLatestBefore()
    +restore()
  }
  class RecentSearchRepository { <<interface>> }
  class DeleteWithUndo
  class HomeCaptureController
  JournalTabState <|.. JournalTabStateImpl
  JournalTabStateImpl --> JournalStateHolder
  JournalStateHolder --> HistoryRepository
  JournalStateHolder --> RecentSearchRepository
  JournalStateHolder --> DeleteWithUndo
  HomeCaptureController --> DeleteWithUndo
  HistoryRepository <|.. DefaultHistoryRepository
  DefaultHistoryRepository --> FinanceRecordRepository
  DeleteWithUndo --> FinanceRecordRepository
  FinanceRecordRepository <|.. SqlDelightFinanceRecordRepository
  RecentSearchRepository <|.. SqlDelightRecentSearchRepository
```

New: `JournalStateHolder`, `RecentSearchRepository` and its implementation, `DeleteWithUndo`. Changed: `JournalTabStateImpl`, `HistoryRepository`, `FinanceRecordRepository`, `HomeCaptureController`.

### Database schema

```mermaid
erDiagram
  RECENT_SEARCH {
    text term PK
    integer searched_at
  }
  FINANCE_RECORD ||--o| FINANCE_RECORD_TOMBSTONE : "deleted as"
```

| Table | Column | Change | Type · null · default | Index / key |
|-------|--------|--------|-----------------------|-------------|
| `recent_search` | `term` | added | TEXT · not null | primary key, `COLLATE NOCASE` |
| `recent_search` | `searched_at` | added | INTEGER · not null | — |
| `finance_record_tombstone` | — | new query `deleteTombstone` | no column change | — |

**Migration:** version 1 → 2, `1.sqm`, creates `recent_search`; no existing row is touched. SQLDelight runs it when the database is opened. An older app version cannot open the upgraded database, which only matters when downgrading a test install. Test: a version 1 database with entries is upgraded and still holds them.

**Undo and sync:** `restore` writes the entry and deletes its tombstone in one transaction, with `updated_at` later than `deleted_at`. `SyncMerger` keeps a row that is newer than its deletion, so Undo holds even if a sync ran in between.

## UX description

- **Goal and entry points:** see a week, find an entry, fix it. Opened from the Journal tab, a day or entry on Home, a day in Reports.

| Action | Where | What happens | Feedback | Reversible? |
|--------|-------|--------------|----------|-------------|
| Change week | arrows, swipe on the card, **Previous week** row | Card and list change together, list returns to the top | card slides, week announced | yes |
| Choose a day | day in the card | Only that day is listed; week total stays | filled day | tap again |
| Return to today | **This week** | Current week | as above | yes |
| Swipe left / right on an entry | row | **Edit**, **Delete** / **Log again** | same as Home | swipe back |
| Delete | swipe action | Entry leaves at once | message with **Undo**, 5 s | **Undo** |
| Filter | chip or filter button | Same week, filtered | count on the button | **Clear** |
| Search | header | Whole Journal | matches highlighted | **Cancel** |

- **Inert areas:** totals, day headers, the card outside its days and arrows.
- **Non-gesture alternatives:** arrows for the week swipe; Edit, Delete and Log again as accessibility actions; Edit and Delete in the entry's detail.
- **Back:** open swipe row → sheet or dialog → search → chosen day or range → Home.
- **Accidental-action check:** a stray swipe only reveals actions; deleting needs a second tap and can be undone.

## State matrix

| State | Condition |
|-------|-----------|
| Loading (first time only) | nothing loaded yet for any week |
| Week with entries | loaded week not empty |
| Day chosen / empty day | chosen day has / has no entries in the loaded week |
| Empty week | loaded, zero entries, an earlier entry exists or not |
| First use | loaded, no entry in the whole Journal |
| Filtered / nothing in filter | filter active, loaded week has / has no match |
| Range | range applied and loaded |
| Error | last load failed |
| Search: start / results / none | field empty / loaded with matches / loaded without |

| Trigger | While settling | After | Never shown | Test |
|---------|----------------|-------|-------------|------|
| Change week | previous list with its own card | new week | empty state; new card over old list | `JournalStateHolderTest`, `JournalTransitionTest` |
| Choose or clear a day | nothing to wait for | that day | empty state, loading | `JournalStateHolderTest`, `JournalTransitionTest` |
| Change filter | previous list and totals | filtered week | empty state, unfiltered totals under the new filter | `JournalStateHolderTest`, `JournalTransitionTest` |
| Type in search | previous results | new results | "No matches" before the search has settled | `JournalStateHolderTest`, `JournalTransitionTest` |
| Delete, Undo | row leaves / returns with totals in one step | settled | totals that disagree with the list | `JournalStateHolderTest`, `JournalTransitionTest` |
| Load fails | previous content | error, or content with a message | "No entries" | `JournalStateHolderTest` |
| Add, edit, return to the tab | previous content | refreshed | empty state | `JournalTabRevisitTest` |

One `Loaded(week, filter, rows, totals)` value replaces the previous one only when it is complete, and empty states read from it, so a cleared list cannot be mistaken for an empty one.

## Navigation stack

| Screen | Entered from | On-screen back → | System back → | Order |
|--------|--------------|------------------|---------------|-------|
| Journal | tab, Home, Reports | — | Home | after the inner states below |
| Search | header button | Journal, same week | same | 2 |
| Filter sheet, date picker, delete dialog | Journal | Journal | same | 1 |
| Entry detail | row, Home entry | where it was opened | same | unchanged |

Root rule: tab → Home → exit. The PIN lock covers the Journal, its sheets and its messages.

## Shared components

| UI role | Reuse / extract / new | Component | Screens |
|---------|-----------------------|-----------|---------|
| Week header | extend | `ProWeekStepperHeader` | Journal; Home and Reports unchanged |
| Swipe row | reuse | `ProSwipeActionsRow` | Home, Journal |
| Undo message | reuse | `ProToastHost` | Home, Journal |
| Filter chips, sheet, choices | reuse | `FilterChip`, `ProBottomSheetHost`, `ChoicePill` | shared |
| Empty and error states | reuse | `EmptyStateContent` | shared |
| Chip count badge | new | small badge on the filter button | Journal |

## Engineering report

| Area | The design | When this changes later |
|------|------------|-------------------------|
| Database schema | One small table, first versioned migration | The next change adds `2.sqm`; stored data stays |
| Code relationships | State holder in shared code behind `JournalTabState` | iOS can use the same holder |
| Data storage | Recents encrypted, outside export and sync | The limit of five is one constant |
| APIs and contracts | New filter fields have defaults | A new filter is one field and one SQL line |
| Integration | Delete and Undo shared by Home and Journal | Another list can offer Undo by calling the same class |

## Engineering trade-offs

| # | Decision | Options and cost | Recommended | Why |
|---|----------|------------------|-------------|-----|
| 1 | All-time scrolling list | Keep it beside the week · drop it | Drop | Approved layout; older entries are reached by Previous week, dates or search |
| 2 | Filter model | Set of categories · single category | Set | R11; a chip still picks one |
| 3 | Non-Latin case rules in search | Accept A–Z only · custom SQLite function | Accept | Thai and Burmese have no letter case |

## Impact analysis

| Changed | Consumers found (`grep`) | Must not regress | Protected by |
|---------|--------------------------|------------------|--------------|
| `FinanceRecordRepository` | storage implementation; test fakes in debt, plan, logging, categories, history, app | build of every module | default implementations where a fake does not need the function; `verifyAll` |
| `RecordPageFilter`, `selectRecordsPage` | `DefaultHistoryRepository`, storage tests | existing chips and plan-only exclusion | storage tests kept and extended |
| `JournalTabState` | `ExpenseApp.kt`, `UiCatalogContent.kt` | Home and Reports day links | `JournalDetailNavigation`, `JournalTabRevisit` tests |
| `ProWeekStepperHeader` | Home, Reports, Journal | their size and look | existing baselines, `WeekRolesConsistencyTest` |
| Home delete | `HomeCaptureController` tests | repeating entries still ask | updated controller tests |
| Database version | every install | stored entries | migration test |

## Build plan

| # | Step | Verified by |
|---|------|-------------|
| 1 | Stories US-HIS-1, 2, 3, 7, 8 updated for the new rules | story audit |
| 2 | Contracts and domain (`core:data`) | compile, iOS compile |
| 3 | Queries, totals, `restore`, recents, migration | storage tests |
| 4 | Dates, search input, totals, `DeleteWithUndo`, `JournalStateHolder` | unit and transition tests |
| 5 | Week card, list, swipe, empty and error states | screenshots |
| 6 | Search and filter sheet | screenshots |
| 7 | Home delete with Undo; wiring in `ExpenseApp` | app tests |
| 8 | Strings in English, Thai and Burmese | wording test |

## Test plan

| Requirement | Test type | Location |
|-------------|-----------|----------|
| R1, R4, R6, R11, R12 | storage, on real SQLite | `core/storage/src/androidUnitTest` |
| R2 | unit, zones UTC−8, UTC, UTC+7, UTC+13 and a daylight-saving day | `feature/history/src/commonTest` |
| R3 | unit, plus Journal = Home = Reports on one data set | `feature/history`, `app` |
| R5 | storage and unit; not exported, cleared with data | `core/storage`, `feature/history` |
| R7, R8 | transition tests that record every state | `feature/history`, `app` |
| R9, R10 | unit, interaction, sync merge after Undo | `core/storage`, `app` |
| Every state | Roborazzi, light and dark, against the mockups | `app` |

**Cannot test in-session:** swipe feel, TalkBack, and speed with a large encrypted database — manual check on a phone.

## Risks and mitigations

- First migration in this codebase — additive only, tested from a version 1 database.
- Widened repository contract touches many fakes — default implementations, all modules built by `verifyAll`.
- Large change in one screen — build steps are separate commits, storage first.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| Plan-only entries stay out of the Journal | `FinanceRecord.sq` `selectRecordsPage` |
| Migrations run when the driver opens the database | SQLDelight 2.1.0 documentation, "Migrations" |
| Newer row beats its deletion | `SyncMerger.kt` |

## Open questions

| Question | Proposed default |
|----------|------------------|
| **Add entry** on an empty past week: which date? | The last day of that week; it can be changed |
| Chips **Split** and **Debt** | Move into the filter sheet under **Kind** |

## As-built notes *(filled at stage 7)*

## As built

- **Undo** lives in `core:data` (`DeleteWithUndo`), so Home and the Journal share it.
- **Pinned card:** only while it takes at most a third of the height above the bottom menu.
- **First read:** when the Journal is first opened, not at app start.
- **After deleting** an entry opened from Home, the user is back on Home.
- **Add entry** on an empty week uses that week's last day, never a day after today.
- **Clearing a range** returns to the week it ended in.
- **Same totals:** `SpendingTotalsAgreeTest` compares month, week and day with Home and Reports.
- **Repeats** moved from the entry's page into its **⋯** menu (R13); back from its sheet returns to the entry.
