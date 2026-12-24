# TD-REP-1 — Report service: calendar page, report builder, files and month-ready reminder

> **Service:** `feature:reports` · **Requirements:** [REQ-REP-2](../../product_requirements/reports/REQ-REP-2.md) · **Screens:** 12, 30, 31, 32
> **Status:** ✅ Implemented

## Scope

REQ-REP-2 R1–R25: `feature:reports` in full, small additions to `core:domain`, `shared`,
`feature:notifications` and `feature:importexport`, and the wiring in `app`. Not covered: iOS screens,
iOS PDF/picture writers, the Home week card, the Plans and People screens.

## External interactions

| Surface | Added / changed / removed | App writes or reads it | Existing installs and data |
|---------|---------------------------|------------------------|----------------------------|
| Database schema | None | Reads only | Safe |
| Shared preferences & keys | Added `reports_last_tab`, `reports_download_choices` (version, format, paper, language, parts, currencies, category IDs, order, privacy ticks), `reports_month_ready`, `reports_month_ready_sent` | Both | Safe: missing keys mean the first setup. No amounts, names, notes or passwords |
| Files on the device | Added private cache folder `reports/` (one file at a time) and one copy where the user chooses; FileProvider gains that path | Writes | Safe |
| Export & import format | None. A report is a separate, one-way file | — | Safe |
| Network API | None | — | Safe |
| Push messages | None; the reminder is local | — | Safe |
| Android system & other apps | Added save window (`ACTION_CREATE_DOCUMENT`); share sheet, daily WorkManager check and notification permission already exist | Both | Safe |

## Solution per requirement

| Requirement | Solution | Where |
|-------------|----------|-------|
| R1–R4 | `ReportPeriod` (Week, Month, Year, Custom) with `previous()`, `next()`, `comparedWith(today)`, `tiles()` | `feature:reports` commonMain, `kotlinx-datetime` |
| R5, R6 | `ReportsStateHolder` holds period, tab, selected day; last tab in the key-value store | `feature:reports` |
| R7 | `ReportFilter` (dates, category, currency, kind) drives the entry list; entry, person, plan, budget use callbacks | `feature:reports`, `app` |
| R8–R13 | `ReportBuilder`: one pure builder per tab | `feature:reports` commonMain |
| R14 | `ReminderKind.MONTH_READY`, destination `Reports`, own switch and own marker | `feature:notifications`, `app` |
| R15–R22, R25 | `ReportOptions`, `ReportDocumentBuilder`, four writers, `ReportChoicesStore`, `ReportMaker` (one running job, cancellable) | `feature:reports`; ZIP and save in `app` |
| R23 | Repository flows combined in `ObserveReportUseCase` | `feature:reports` commonMain |
| R24 | Shared code returns dates and cents; screen and writers format with the chosen locale | `feature:reports` |

## New dependencies

No new dependency — `feature:reports` adds `kotlinx-datetime`, already in the project; PDF and picture use
Android's `PdfDocument` and `Bitmap`; the ZIP uses `zip4j`, already used by the backup export.

## Current state

- `feature/reports/…/GenerateReportPeriodUseCase.kt` and small helpers are shared; dates, labels and
  windows live in the Android `entry/ReportsFeatureEntry.kt`, which reads all entries once.
- Reports is hosted twice: `ShellRoute.Reports` in `ExpenseApp.kt` (from Home) and `MoreStep.Reports` in
  `MoreFlow.kt` (from More), with different callbacks.
- `PlanConverter`, `SpentLine`, `sumSpent` are in `feature:plan`, which `feature:reports` may not use.
- The ZIP writer is in `feature:importexport` and empties `cache/exports/` on every export.
- The app relocks on `ON_STOP` unless "Stay unlocked while switching apps" is on. The save window and the
  share sheet both cause `ON_STOP`.
- `RemindersController.setEnabled(false)` clears all sent markers and stops the daily check.

## Technical challenges

| # | Challenge | Why it is hard here | Requirement it serves |
|---|-----------|---------------------|-----------------------|
| T1 | One set of figures for screen, day tap and file | The counting rule is applied by each caller today | R7, R8, R21 |
| T2 | Plan costs inside Reports | Features may not depend on each other | R13 |
| T3 | Saving a file when the app locks itself | The save window removes the Reports screen before the result arrives | R21, C24 |
| T4 | Protected ZIP owned by another feature | Module rule; the shared folder is emptied by the backup export | R17 |
| T5 | PDF and picture in three scripts | Thai and Myanmar need correct shaping and line breaks | R16, R24 |
| T6 | No flash of empty or mixed content | Dates, tab and data change independently | R2–R6, R23 |
| T7 | A second reminder switch | Today one switch owns the schedule and the markers | R14 |
| T8 | Reports opened from two places | Two hosts would need every new callback twice | R7 |

## Options

| Challenge | Option A | Option B | Recommended |
|-----------|----------|----------|-------------|
| T1 | SQL totals per figure: fast, but the rule is repeated in about ten queries | Shared code over the period's entries: one rule, testable, iOS; reads more rows | **B** |
| T2 | Copy the plan rule: small, drifts | Move `PlanConverter`, `SpentLine`, `sumSpent` to `core:domain`: import changes in 6 files and 2 tests | **B** |
| T3 | Pause the lock for the save: simple, weakens the lock | Save host in `ExpenseApp`, outside the locked shell, with the pending file remembered | **B** |
| T4 | Depend on `feature:importexport`: breaks the module rule | `ReportFileProtector` contract in `feature:reports`, implemented in `app` on a folder-neutral ZIP helper | **B** |
| T5 | PDF library: more features, new dependency and size | Android's own `PdfDocument` + `StaticLayout`: system shaping, own page breaks | **B** |
| T6 | Separate flows per part, joined in the UI | One settled `ReportsUiState` per period; the old one stays until the new one is complete (as the Journal does) | **B** |
| T7 | Reuse the existing switch: turning one on starts the others | Two switches, two marker sets; the daily check runs while either is on | **B** |
| T8 | Keep both hosts | More opens `ShellRoute.Reports`; `MoreStep.Reports` is removed | **B** |

**Rejected** options cost less at first but duplicate a rule, weaken the lock or add a dependency.

## Chosen design

- **Module impact** (dependency order)

| Module | Change |
|--------|--------|
| `core:domain` | Receives `PlanConverter`, `SpentLine`, `sumSpent` with their tests; new `personalSpending()` on top of `countsAsPersonal()` |
| `shared` | New `ProLoadingOverlay`, `ProCalendarTiles`, `ProTopicTabs`, `ProFoldCard`; tri-state `ProCheckbox`; container colour for `ProBottomSheet`; five `calendarLevel…` and four mark colour tokens |
| `feature:reports` commonMain | `ReportPeriod`, `ReportInputs`, `Report`, `ReportBuilder`, `ObserveReportUseCase`, `ReportsStateHolder`, `ReportOptions`, `ReportDocument`, `ReportDocumentBuilder`, `CsvReportWriter`, `TextReportWriter`, `ReportMaker`; contracts `ReportFileWriter`, `ReportFileProtector`, `ReportChoicesStore` |
| `feature:reports` androidMain | Screens, `PdfReportWriter`, `PictureReportWriter` |
| `feature:importexport` | The ZIP helper takes its target folder; the backup export keeps `exports/` |
| `feature:notifications` | One reminder kind, one destination, a second switch with its own markers |
| `app` | `ReportSaveHost`, protector adapter, one Reports route with all callbacks, month fact in `ReminderFactsBuilder`, FileProvider path |

- **Contracts:** all results use `Result<T>`; no public repository contract changes.
- **Data:** no schema change. Amounts are `Long` cents, never `Amount`, because a period may exceed the single-entry limit.
- **Logic:** percentages use the largest-remainder method so they add up to 100. Low, middle and high split the days with spending into three equal groups by rank; equal amounts share a level. Repeating bills are the due dates of active rules from their source entry onward.
- **Files:** names keep letters and digits of every language and drop `/ \ : * ? " < > |`. CSV is UTF-8 with a byte-order mark; text starting with `=`, `+`, `-` or `@` gets a leading apostrophe.
- **Save:** `ReportMaker` writes to `cache/reports/`; `ReportSaveHost` keeps `{file, target name}` in saved state, launches the save window, copies on the result, deletes the cached file and shows the toast once the shell is unlocked. The start-up clean-up skips a pending file.
- **Platform seams and iOS:** rules, CSV and text compile and run for iOS; PDF, picture, protector and save are Android implementations of shared contracts.
- **Errors:** a failed source gives the error state with Try again. A failed or cancelled file leaves no partial file; a half-written copy is deleted where the location allows it.
- **Security and privacy:** no network, no new permission, nothing logged; the password lives in memory for one run.

### Class relationships

```mermaid
classDiagram
  class ReportsStateHolder {
    state: StateFlow~ReportsUiState~
  }
  class ObserveReportUseCase {
    invoke(period) Flow~Result~Report~~
  }
  class ReportBuilder {
    build(ReportInputs, ReportPeriod) Report
  }
  class Report {
    spending
    money
    people
    plans
    year
  }
  class ReportDocumentBuilder {
    build(Report, ReportOptions) ReportDocument
  }
  class ReportFileWriter {
    <<interface>>
    write(ReportDocument, FileFormat) ReportFile
  }
  class ReportFileProtector {
    <<interface>>
    protect(ReportFile, password) ReportFile
  }
  ReportsStateHolder --> ObserveReportUseCase
  ObserveReportUseCase --> ReportBuilder
  ReportBuilder --> Report
  ReportsStateHolder --> ReportMaker
  ReportMaker --> ReportDocumentBuilder
  ReportDocumentBuilder --> Report
  ReportMaker --> ReportFileWriter
  ReportMaker --> ReportFileProtector
  ReportSaveHost --> ReportMaker
```

`ReportSaveHost` and the implementation of `ReportFileProtector` live in `app`; everything else is new in `feature:reports`.

```mermaid
classDiagram
  class Report {
    period
    comparison
  }
  class SpendingPart {
    totalCents
    averageCents
    categories
    highestDay
    biggest
    levels
  }
  class MoneyPart {
    inCents
    outCents
    budget
    bills
    currencies
  }
  class PeoplePart {
    openCents
    people
    ownShareCents
  }
  class PlansPart {
    totalCents
    plans
    yearCents
  }
  class ReportOptions {
    format
    dates
    currencies
    totalsIn
    parts
    categories
    order
    hideNotes
    hideNames
  }
  class ReportDocument {
    title
    sections
  }
  Report *-- SpendingPart
  Report *-- MoneyPart
  Report *-- PeoplePart
  Report *-- PlansPart
  ReportDocument ..> Report
  ReportDocument ..> ReportOptions
```

### Database schema

```mermaid
erDiagram
  CATEGORY ||--o{ FINANCE_RECORD : names
  PLAN ||--o{ FINANCE_RECORD : links
  FINANCE_RECORD ||--o| REPEAT_RULE : starts
  DEBT ||--o| FINANCE_RECORD : "may create"
  SHARED_COST ||--o| FINANCE_RECORD : "may create"
```

**No schema change:** every figure comes from tables that already exist; no migration.

## UX description

- **Goal and entry points:** see what a period cost, what is left, who owes whom and what plans cost. From Home, from More, and from the month-ready notification.

| Action | Where | What happens | Feedback | Reversible? |
|--------|-------|--------------|----------|-------------|
| Tap a chip | Dates row | The period changes | Chip turns dark, figures change together | Yes, another chip |
| Tap the calendar button | End of the row | Choose dates opens | Sheet slides up | Yes, close |
| Swipe the card | Calendar card | Period before or after | Content slides, tick at the limit | Yes, swipe back |
| Slide or tap on the week bars | Spending week | Reads or selects a day | Tick, highlighted bar | Yes, tap again |
| Tap a day or month tile | Calendar | Its entries; a month tile opens that month | Ring around the tile | Yes, tap again, Back |
| Tap a tab | Bottom of the card | Figure, marks and details change | Underline moves | Yes |
| Tap a row | Details | Entries, person, plan or budget | Screen slides in | Yes, Back |
| Tap Download | Header | The builder opens on the shown dates | Sheet slides up | Yes, close |
| Save to phone / Send | Builder | Loading overlay, then the save window or share sheet | Ring, spoken message | Cancel while it runs |

- **Inert areas:** the figure, the comparison lines, the legend and future tiles.
- **Touch targets:** day tiles are drawn 40dp high and react over 44 × 44dp (the 4dp gaps belong to the tiles, and the grid reaches 2dp past the card's padding on narrow phones). Everything else 48dp; chips and tabs fill their pill.
- **Non-gesture alternatives:** swipe → Choose dates; every tile and bar is a button for the screen reader with one spoken label.
- **Accidental-action check:** nothing here changes or deletes an entry. The worst stray tap makes a file, which Cancel stops.

## State matrix

| Screen | State | Condition |
|--------|-------|-----------|
| Reports | Loading | No settled report yet; the overlay follows after 100 ms |
| Reports | Preparing | Other dates asked for and not ready after 100 ms |
| Reports | First use | Entries, loans, shared bills and plans all loaded and empty |
| Reports | Content | Settled report for the chosen period |
| Reports | Day selected | Settled report and a chosen day |
| Reports | Empty period | Settled report with no entry in the period |
| Reports | Empty tab | Settled report whose tab has never had data |
| Reports | Error | A source returned an error |
| Builder | Ready · nothing ticked · making · failed | Valid choices · no part ticked · `ReportMaker` running · writer failed |

| Screen | Before | Trigger | Allowed while settling | After | Forbidden in between | Test |
|--------|--------|---------|------------------------|-------|----------------------|------|
| Reports | — | Open | Loading shape at once, overlay after 100 ms and then for at least 300 ms | Content, first use or error | Any empty state | `ReportsTransitionsTest.open` |
| Reports | Content | Chip, sheet or swipe | Previous figures with the previous chip; overlay after 100 ms | New chip and new figures | Empty period; new chip with old figures | `.changePeriod` |
| Reports | Preparing | Cancel or Back | — | Previous dates | The dates that were left | `.stopPreparing` |
| Reports | Content | Tab | — | Other tab | Loading, empty tab | `.changeTab` |
| Reports | Content | Day or bar tapped, cleared | — | Day selected / content | Another day's entries | `.selectDay` |
| Reports | Content | Entry added, edited, deleted | Previous figures | New figures | Empty period unless it was the last entry | `.liveChange` |
| Reports | Error | Try again | Loading | Content or error | First use | `.retry` |
| Builder | Ready | Save or Send | Overlay, at least 500 ms | Save window or share sheet | Buttons active; two overlays; window over the overlay | `ReportMakerTest.make` |
| Builder | Making | Cancel or Back | Overlay | Ready, same choices | Save window, "saved" message | `.cancel` |
| Builder | Making | Writer fails | Overlay | Ready with message | Closed builder | `.fail` |
| Save host | Folder chosen | Result while locked | Lock | Reports with message | Reports or message above the lock | `ReportSaveHostTest.lockedResult` |

The holder publishes one complete state per period and keeps the previous one until the next is complete.
"Empty" is a property of a settled report, never of a list that is still loading.

## Navigation stack

| Screen | Entered from | On-screen back → | System back → | `BackHandler` owner · order |
|--------|--------------|------------------|---------------|-----------------------------|
| Reports | Home, More, notification | Home or More, whichever is underneath; Home from the notification | Same | Shell stack |
| Day selected | Tile or bar | — | Reports without the day | Reports, before the shell |
| Choose dates, builder | Reports | Reports (close cross) | Reports | Sheet, before Reports |
| Name, password dialog | Builder | Builder (Cancel) | Builder | Dialog, before the sheet |
| Loading overlay | Opening Reports | Home or More (Cancel) | Same | Overlay, first |
| Loading overlay | Other dates | Reports with the dates before (Cancel) | Same | Overlay, first |
| Loading overlay | Builder | Builder (Cancel) | Cancels, then builder | Overlay, first |
| Entry list | A figure | Reports, same place | Same | Reports |
| Entry, person, plan, budget | Entry list or row | Entry list or Reports | Same | Shell stack |

Root rule: tab → Home → exit, unchanged. PIN lock: covers every layer above; only the save host lives
outside, and it draws nothing.

## Shared components

| UI role | Reuse / extract / new | Component | Screens using it |
|---------|-----------------------|-----------|------------------|
| Header, sheet, segments, dialog, toast, switch, meter | Reuse | `ProFlatHeader`, `ProBottomSheet`, `SegmentedToggle`, `ProAlertDialog`, `ProToast`, `ProSwitch`, `ProBar` | Whole app |
| Week bars | Reuse | `ProWeekChart` | Home, Reports |
| Entry rows | Reuse | `TransactionRow` (`Lists.kt`) | Journal, Plans, Reports |
| Custom dates | Reuse | `DateRangePickerSheet` content and `MonthGrid` | Journal, Plans, Reports |
| In-place choices | Reuse | `ProOptionRow` | More, Welcome, builder |
| Loading overlay, calendar tiles, topic tabs, fold card | New | `ui/design/` | Reports first, usable elsewhere |
| Checkbox with a half state | Extend | `ProCheckbox` | Builder |

## Engineering report

| Area | The design | When this changes later |
|------|------------|-------------------------|
| Database schema | No change | A new source is one more flow in `ObserveReportUseCase` |
| Code relationships | Screen → state holder → use case → pure builders; files depend on `Report` only | A new tab is one part and one builder; a new format is one writer |
| Data storage | Small settings in the key-value store with a version number; files only in the private cache | A new choice gets a default when missing; an unknown version falls back to the first setup |
| APIs and contracts | Three small new contracts in `feature:reports` | iOS supplies its own implementations; the callers stay |
| Integration | One Reports route in the shell with callbacks for entry, person, plan and budget | A new link is one callback in one place |

## Engineering trade-offs

| # | Decision | Options and their cost | Recommended | Why |
|---|----------|------------------------|-------------|-----|
| 1 | Where figures are calculated | SQL: fast, repeated rule · shared code: more rows read | Shared code | One rule, tested, iOS |
| 2 | Who owns the save step | Reports: lost at the lock · `app`: one more seam | `app` | The lock stays strict |
| 3 | PDF drawing | Library: dependency and size · own: page breaks by hand | Own | Small, offline, system fonts |
| 4 | Release size | One pull request: long review · two: more overhead | One branch in reviewable commits, page first, files second | The final audit covers both |

## Impact analysis

| Changed symbol | Callers found (repository search) | Must not regress | Protected by |
|----------------|-----------------------------------|------------------|--------------|
| `PlanConverter`, `SpentLine`, `sumSpent` (moved) | `HomeModel`, `PlanLinks`, `PlanPageBuilder`, `GroupData`, `PlanDetail`, `PlanHub` | Plan and Home figures | `PlanConverterTest`, `PlanRulesTest` move with the code, assertions unchanged |
| `countsAsPersonal()` (now behind `personalSpending()`) | `DefaultHistoryRepository`, `ReminderFactsBuilder`, `ExpenseApp`, `HomeModel`, Reports | Home, Journal and reminder totals | `SpendingTotalsAgreeTest`, existing Home tests |
| `ReportsFlow`, `GenerateReportPeriodUseCase` (replaced) | `ExpenseApp`, `MoreFlow`, `FeatureUiRegistry`, 6 test classes | Week chart roles shared with Home | `WeekRolesConsistencyTest` adapted, old Reports tests replaced case by case |
| `RemindersController` | `ReminderWorker`, `RunRemindersUseCase`, `MoreFlow`, 6 test files | Loan and budget reminders | Existing tests unchanged, new two-switch tests |
| `writeZip` folder | Backup export | Backup file and password | Existing export tests |
| `ProBottomSheet`, `ProCheckbox` | All sheets, backup and import lists | Pixel-equal defaults | Existing screenshots, not re-recorded |

## Build plan

| # | Step | Verified by |
|---|------|-------------|
| 1 | Move plan rules, add `personalSpending()` | Existing plan, Home and Journal tests |
| 2 | Periods, comparison, four builders, live report | Unit tests, iOS compile |
| 3 | Shared components and tokens | Component screenshots |
| 4 | Page: tabs, dates, day, states, choose dates, entry list, one route | Screenshots, transition and back-stack tests |
| 5 | Builder and remembered choices | Screenshots, choice tests |
| 6 | Text, CSV, PDF, picture, ZIP, overlay, save host, send | File tests, lock test |
| 7 | Month-ready reminder | Policy and controller tests |
| 8 | Translations, docs, design comparison | Wording test, `verifyAll` |

## Test plan

| Requirement / case | Test type | Location |
|--------------------|-----------|----------|
| R3, R4, R9 · C2, C6, C7 (leap year, clock change, region week start) | Unit | `feature/reports/src/commonTest` |
| R8, R10–R13 · C1, C4, C11–C15 | Unit | `feature/reports/src/commonTest` |
| C3 | Unit across Home, Journal, Reports | `app/src/test` |
| R1, R2, R5–R7, R23 · C5, C8–C10, C27, C28 | State and interaction | `app/src/test` |
| R14 · C16, C17 | Unit | `feature/notifications/src/commonTest`, `app/src/test` |
| R15–R22 · C18–C22, C25, C26, C30 | Unit, file and screenshot; the PDF is rendered back, the ZIP opened | `feature/reports`, `app/src/test` |
| R25 · C31–C33; C23, C24 | State and interaction | `app/src/test` |
| R24 · C29 | Unit, screenshot in Thai and Myanmar | `app/src/test` |
| Every state, light and dark | Screenshot | `app/src/test/screenshots` |

**Cannot test in-session:** the real save window and share sheet, opening the CSV in a spreadsheet app and
the notification on a phone — no device here — checked by hand at the manual audit.

## Risks and mitigations

- Moving a shared rule changes a Home figure — existing tests move unchanged and must pass before step 2.
- Thai or Myanmar text breaks badly in the PDF — sample pages are rendered and looked at in each language before step 6 closes.
- The save result arrives while locked or after Android closed the app — pending file kept in saved state, tested with a lock in between.
- Slow with a long history — measured with 10,000 entries in step 2; the target is 300 ms for a new period.
- Large change — separate commits per build step, each green.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| Only the current budget is stored | `BudgetRepository.getMonthlyBudget` |
| A logged bill is not linked to its repeat rule, so due dates are shown | `RepeatRule`, `RepeatUseCases.kt` |
| "Stay unlocked while switching apps" is respected; then no lock shows after saving | `shouldRelockOnBackground` |

## Open questions

| Question | Proposed default |
|----------|------------------|
| What the week and year show under Money, People and Plans | Day tiles and month tiles with the tab's own marks |
| Builder still open when the app locks | It closes; choices are kept, the password is not |

## As-built notes

| Planned | Built | Why |
|---------|-------|-----|
| `ObserveReportUseCase` | `ObserveReportInputs` gives the raw inputs; the state holder builds each period from them | A new period needs no new read |
| `ReportDocumentBuilder` in shared code | The words are put together in Android's `words/`; `ReportDocument` and the text and CSV writers stay shared | Dates, plurals and money format come from Android resources |
| `ReportSaveHost` | `ReportHandover` (save window, copy, share sheet) and `ReportHandoverToast` | Saving and sending share the kept file |
| Picture through `Bitmap.compress` | `PngFile` writes the picture in strips, up to 24,000 px high | A long report does not fit in memory as one bitmap |
| Two marker sets | The month-ready switch keeps the last month it looked at | One value is enough, and an empty month stays silent for good |
| Month-ready markers sent on the first check after switching on | The month that was already over when the switch goes on is not announced | It would be news from the past |
| `ReportsTransitionsTest`, `ReportSaveHostTest` | `ReportsStateHolderTest`, `ReportsFlowTest`, `ReportDownloadFlowTest`, `ReportHandoverTest`, `WholeAppReportTest` | The states live in the holder; the copy is tested with the lock closed |

- **Figures:** a record of several kinds is listed under "Shared bills", a loan saved as a transaction under "Money lent". Group plans are left out of the trips and events total. Open balances in different currencies are never added together. The budget row shows only for the month that holds today.
- **Files:** a file is protected or finished before it is handed over; a cancelled or failed one leaves nothing. Sent copies are removed at the next app start.
- **Not testable here:** Robolectric cannot write a real PDF, so the drawn pages are checked as pictures. Opening the PDF, the save window, the share sheet, a spreadsheet and the notification need a phone.
