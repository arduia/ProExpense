# TD-UI-3 — Weekly widgets: shared week gestures on Home, Journal and Reports

> **Service:** `app` + `feature:history` + `feature:reports` + `shared` · **Requirements:** REQ-UI-3 (R1–R8, C1–C15) · **Screens:** 03 Home week card (code only), 05 Journal week strip, 12 Reports Week view
> **Status:** 📝 Proposed  *(→ ✅ Approved → ✅ Implemented)* · **Review:** full (new shared components, two feature contracts change, new back-stack row)

## Scope

All of REQ-UI-3 option A. Not covered: Home behaviour changes, Journal entry dots, Reports Month view, a pre-filled date for Journal's empty-day **Add entry** (a pre-existing gap in REQ-HIS-1 R11 — see Q5).

## Current state

- `app/.../ui/home/HomeWeekCard.kt` — Home's week card holds the reference behaviour as **private** code: `daySwipe` (R13), the **This week** pill inside `HomeWeekHeader` (R14), the held-value bubble in `HomeWeekValueLabel` (R18), the date caption row in `HomeDaySummary` (R17); long-press through `proSelectableLongClickable` (`shared/.../ui/design/Interaction.kt`).
- `feature/history/.../ui/JournalWeekStrip.kt` + `JournalFlow.kt` — the strip is `JournalWeekStrip(weekStart, today, selectedDay, onDayClick, onWeekShift)`; `weekStartEpochDays` is local `rememberSaveable` state in `JournalFlow`; the day filter (`dateRangeStart/End`) is hoisted in `JournalTabState` (`HistoryFeatureEntry.kt`) with `showDay(year, month, day)` and `clearDateRange()`.
- `feature/reports/.../entry/ReportsFeatureEntry.kt` builds one `ReportsUiState` per period (`weekWindow`, `weekBars`); `dailyBars` is a list of seven 0..1 fractions only. `ReportsFlow.kt` is a `HorizontalPager` over `periods` (page 0 = the latest period, `weeksBack = 0`); `ReportsScreen.kt` draws `ReportsWeekBarsCard`.
- `app/.../ui/ExpenseApp.kt` — wires Home's long-press (`quickLogRecordedAtMillis` + `shellStack.open(ShellRoute.QuickLog)`), Home's day open (`journalTabState.showDay`, `journalDayFromHome`, cleared when the user leaves Journal), `JournalTab(...)` and `ShellRoute.Reports -> ReportsFlow(...)`.

## Options

Decision 1 is the one that shapes everything else; the rest are in "Engineering trade-offs".

| Criterion | A — extract Home's private pieces to `shared/ui/design`, features take callbacks | B — copy the code into each feature | C — a new `feature:weekui` module shared by the features |
|-----------|-----|-----|-----|
| Architecture fit | `shared` is below every module; features keep depending only on `core`/`shared`; the shell wires actions | no dependency issue, but three copies | `feature:*` → `feature:*` is forbidden unless it is a `core`/`shared` module; Compose UI does not belong in a new `core` |
| iOS compatibility | Android-only UI in `shared/androidMain`, no KMP change; week arithmetic that is pure stays `commonMain` | same | extra KMP module needs iOS targets for no gain |
| Product principles | one behaviour everywhere (REQ-UI-3 R8) | the three drift apart again | same as A |
| Blast radius | `shared` (4 new components), `HomeWeekCard.kt` refactored, 2 feature contracts, `ExpenseApp.kt` | feature files only, but Home keeps its private code | module graph + 3 features |
| Risk and reversibility | Home refactor is behaviour-preserving and covered by its existing tests | lowest now, highest later (AGENTS.md: extract the second use) | high |
| Testability | shared pieces get one bounds test per role (C15) | three tests per role | as A |
| Effort and size | ~14 files + tests | ~10 files | ~20 files |

**Recommended:** A — it is the only option that satisfies R8 without a rule-breaking dependency, and Home's own tests prove the extraction preserves behaviour.
**Rejected:** B — it duplicates the gestures the requirement says must stay identical; C — adds a module whose only content is three composables that belong in `shared`.

## Chosen design

- **Module impact (dependency order):**
  1. `shared` — new `WeekGestures.kt` (`Modifier.weekSwipe`, `ProThisWeekPill`, `ProHoldBubble`, `ProDayCaptionRow`); no new tokens.
  2. `feature:reports` `commonMain` — `expenseCountsPerDay` next to `expenseTotalsPerDay` (pure, tested).
  3. `feature:reports` `androidMain` — `ReportsUiState.weekDays`, `ReportsFeatureEntry` fills it, `ReportsWeekBarsCard` becomes selectable, `ReportsFlow` gets the **This week** jump and `onOpenDay`.
  4. `feature:history` `androidMain` — `JournalWeekStrip` swipe, pill, long-press and held bubble; `JournalFlow` this-week/long-press logic; `JournalTab` gets `onAddForDay`.
  5. `app` — `HomeWeekCard.kt` uses the shared pieces; `ExpenseApp.kt` wires `onAddForDay` and `onOpenDay`.
- **Contracts (public API changes):**
  - `HistoryFeatureEntry.JournalTab(..., onAddForDay: (year: Int, month: Int, dayOfMonth: Int) -> Unit = { _, _, _ -> })` — month 1–12, the same triple as `JournalTabState.showDay`.
  - `ReportsFeatureEntry.ReportsFlow(..., onOpenDay: (year: Int, month: Int, dayOfMonth: Int) -> Unit = { _, _, _ -> })`.
  - `ReportsUiState` replaces `dailyBars: List<Float>` with `weekDays: List<ReportsWeekDayUi>` (empty for months): `startEpochMillis`, `barFraction`, `totalLabel`, `entryCount`, `isFuture`, `captionLabel` ("Thu · May 21"). Defaults keep every existing preview and test compiling.
  - `ProThisWeekPill(text, onClick, modifier)`, `ProHoldBubble(text, modifier)`, `ProDayCaptionRow(caption, trailing, onClick, contentDescription, modifier)`, `Modifier.weekSwipe(isRtl, threshold, onStep)` — all text passed in (strings stay in each module's `res`).
- **Data:** none stored. Amounts stay ×100 integers; labels are formatted by the entry (`AmountInput.formatMoney`), unchanged.
- **Logic:** business rules stay in `commonMain` where they are pure — `expenseCountsPerDay`, and `JournalWeek` gains `isCurrentWeek(weekStart, today)` and `stepWeek(weekStart, direction, today)` (clamped at the current week). Gestures, selection state and layout are platform UI.
- **UI architecture:** Journal — `JournalWeekUi` gains `onAddForDay(LocalDate)` and `onThisWeek()`; `JournalFlow` owns `weekStartEpochDays`, so **This week** = `weekStartEpochDays = weekStart(today)` plus today selected through the existing `onDateRangeChange`. Reports — selection is `rememberSaveable(period.periodStartEpochMillis)` inside the page, so each period remembers its day and swiping periods never shows a stale selection; default per Q2. The caption row calls `onOpenDay` with the day's local date.
- **Platform seams and iOS:** no `expect`/`actual`; the only `commonMain` changes (`expenseCountsPerDay`, two `JournalWeek` functions) are pure Kotlin; `verifyIosCompat` covers them.
- **Errors and edge handling:** future days inert and unlabelled; a day with no spending shows "$0 · No entries" and the caption row still opens that day; a week crossing a DST change keeps per-day counts correct because both per-day helpers take local-midnight day starts; the long-press date at the current time of day reuses `HomeWeekNavigation.dateAtCurrentTime`.
- **Security and privacy:** no new data, permission or network call; the new routes stay behind the PIN lock like the existing ones.

### Class relationships

```mermaid
classDiagram
  class WeekGestures {
    <<shared/ui/design · NEW>>
    +weekSwipe(isRtl, threshold, onStep) Modifier
    +ProThisWeekPill(text, onClick)
    +ProHoldBubble(text)
    +ProDayCaptionRow(caption, trailing, onClick)
  }
  class HomeWeekCard {
    <<app · CHANGED: uses WeekGestures>>
  }
  class JournalWeekStrip {
    <<history · CHANGED>>
    +onDayLongClick(LocalDate)
    +onThisWeek()
    +onWeekShift(Int)
  }
  class JournalWeekUi {
    <<CHANGED>>
    +onAddForDay(LocalDate)
    +onThisWeek()
  }
  class JournalWeek {
    <<commonMain · CHANGED>>
    +isCurrentWeek(weekStart, today) Boolean
    +stepWeek(weekStart, direction, today) LocalDate
  }
  class JournalTabState {
    <<existing>>
    +showDay(y, m, d)
    +clearDateRange()
  }
  class HistoryFeatureEntry {
    <<CHANGED: JournalTab(onAddForDay)>>
  }
  class ReportsWeekDayUi {
    <<NEW>>
    +startEpochMillis
    +barFraction
    +totalLabel
    +entryCount
    +isFuture
    +captionLabel
  }
  class ReportsUiState {
    <<CHANGED: weekDays replaces dailyBars>>
  }
  class ReportsFeatureEntry {
    <<CHANGED: ReportsFlow(onOpenDay)>>
  }
  class ReportsWeekBarsCard {
    <<CHANGED: selectable>>
  }
  class GenerateReportPeriodUseCase {
    <<commonMain · existing>>
    +expenseTotalsPerDay()
    +expenseCountsPerDay() NEW
  }
  class ExpenseApp {
    <<app · CHANGED: wires both callbacks>>
  }
  HomeWeekCard --> WeekGestures
  JournalWeekStrip --> WeekGestures
  ReportsWeekBarsCard --> WeekGestures
  JournalWeekStrip --> JournalWeekUi
  JournalWeekUi --> JournalWeek
  HistoryFeatureEntry --> JournalTabState
  ReportsFeatureEntry --> ReportsUiState
  ReportsUiState --> ReportsWeekDayUi
  ReportsFeatureEntry --> GenerateReportPeriodUseCase
  ExpenseApp --> HistoryFeatureEntry
  ExpenseApp --> ReportsFeatureEntry
```

### Database schema

No schema change: nothing is stored. The per-day totals and counts are computed in memory from records the Reports entry already loads (`financeRecordRepository.getAll()`); Journal's day filter is existing in-memory state.

```mermaid
erDiagram
  FINANCE_RECORD {
    long recordedAtEpochMillis
    long homeCurrencyAmountCents
    string type
  }
```

## UX description

- **Goal and entry points:** log into or review a specific day of a week with the fewest taps, on whichever screen shows the week — Home (unchanged), Journal (bottom nav), Reports (Home → Reports).
- **Interaction, step by step**

| Action | Where | What happens | Feedback | Reversible? |
|--------|-------|--------------|----------|-------------|
| Swipe toward the start/end | Journal week strip card | Previous/next week (mirrored in RTL); nothing past the current week | light step haptic; days cross-fade (reduce-motion: instant); label announced | yes (swipe back) |
| Tap **This week** | Journal strip header (past weeks only) | Current week, today selected | pill press feedback; label announced | yes |
| Long-press a day | Journal strip day cell | Selects that day and opens Quick log dated that day (that date at the current time; today = now) | the cell highlights and the "Hold to add" bubble shows from 120 ms; long-press haptic on open | yes — dismiss Quick log, nothing saved |
| Tap a day | Journal strip day cell | Toggles that day's filter (unchanged) | selected fill | yes |
| Tap a bar | Reports Week card | Selects that day: bar emphasised, amount above it, caption row updates | tint on the cell, step haptic when the selection changes | yes |
| Tap the caption row | Reports Week card | Reports closes, Journal opens on that day only | press feedback; Journal day filter; clears when leaving Journal | yes (back → Home, then reopen) |
| Tap **This week** | Reports card header (past weeks only) | Pager returns to page 0 (the current week) | pill press feedback | yes |
| Swipe horizontally | Reports body (bars included) | Previous/next period (existing pager); never selects a bar | pager motion | yes |
| ‹ › and period pill | both | unchanged | unchanged | yes |

- **Inert areas:** the Reports total, eyebrow and category list do not react; days after today (Journal strip and Reports bars) do nothing; the Journal strip's long-press never saves anything — it only opens Quick log, which still needs **Save**; vertical drags on the strip scroll the list.
- **Touch targets:** Journal day cells keep ≥ 48dp tall (`touchTargetMin`), cell width is the 7-way split of the card; Reports bar cells are the full day column (cell + gap, ≥ 48dp wide even at 360dp) though the drawn bar is narrower; the pill and caption row keep a 48dp target with the visual size unchanged (REQ-UI-2).
- **States and limits:** current week (no pill), past week (pill), oldest data week (‹ disabled, as today), empty day (`$0 · No entries`), 200% font (pill wraps under the label; caption row total wraps under the date), dark theme (same tokens), RTL (swipe and arrows mirrored).
- **Non-gesture alternatives:** swipe ↔ ‹ ›; long-press ↔ the custom accessibility action "Add entry on {date}" on each selectable day; bar tap is a plain button; caption row is "Open {date} in Journal".
- **Back and exit:** Quick log from Journal — back/Save returns to Journal on the same week and day; Reports → Journal day — back goes to Home (Reports closed); Reports on-screen/system back unchanged (→ Home).
- **Accidental-action check:** a stray swipe changes the shown week only (reversible, no data); a stray long-press opens Quick log, never saves (dismiss = nothing happens); a stray bar tap changes the selection only; the caption row tap changes screens, never data.

## Navigation stack

| Screen | Entered from | On-screen back → | System back → | `BackHandler` owner · order |
|--------|--------------|------------------|---------------|-----------------------------|
| Journal (tab) | bottom nav; Home caption row; **new** Reports caption row | none (tab) | tab → Home → exit | shell `HomeTabBackHandler`, composed before overlays |
| Quick log from a Journal day | long-press a Journal day | closes → Journal (same week/day) | same | `ShellRoute.QuickLog` overlay, composed later so it wins |
| Reports | Home Reports tile | back tile → Home | → Home | `ShellRoute.Reports` overlay |
| Journal opened from Reports (day filter) | Reports caption row | none (tab) | → Home | tab handler; Reports route closed first (`shellStack.close(Reports)`), then tab = Journal |

Root rule: tab → Home → exit holds. PIN lock: all routes are inside the unlocked shell; nothing draws above the lock. The Journal day filter set from Reports clears when the user leaves Journal for another tab (reusing `journalDayFromHome`, which Home's R17 already uses).

## Shared components

| UI role | Reuse / extract / new | Component (`ui/design/`) | Screens using it |
|---------|-----------------------|--------------------------|------------------|
| Week header ‹ label › | reuse | `ProWeekStepperHeader` | Home, Journal |
| **This week** pill | **extract** (Home's private pill) | `ProThisWeekPill` | Home, Journal, Reports |
| Day swipe | **extract** (Home's `daySwipe`) | `Modifier.weekSwipe` | Home, Journal |
| Day long-press + press highlight | reuse | `proSelectableLongClickable` | Home, Journal |
| Hold bubble | **extract** (Home's bubble) | `ProHoldBubble` | Home, Journal |
| Selected-day caption row | **extract** (Home's `HomeDaySummary` row) | `ProDayCaptionRow` | Home, Reports |
| Bar value label | stays in Home; Reports draws its own two-line cell (value over bar) with the same tokens | — | Home, Reports |
| Period pill | reuse | `ReportsPeriodPill` | Reports |

A layout-bounds test measures the pill, the caption row and a day cell on Home, Journal and Reports and fails on any difference (C15).

## Engineering trade-offs

| # | Decision | Options and their cost | Recommended | Why |
|---|----------|------------------------|-------------|-----|
| 1 | Where the shared pieces live | A shared extraction · B copies · C new module (Options) | A | satisfies R8 with no new dependency |
| 2 | Reports per-day data | A `weekDays` in `ReportsUiState`, built in the entry from the loaded records · B compute in the screen (needs records in UI) · C a repository query per day | A | records are already in memory; keeps the screen stateless; no storage change |
| 3 | How Journal and Reports reach Quick log / Journal | A callbacks `onAddForDay`, `onOpenDay` wired in the shell · B features depend on each other/app | A | AGENTS.md: features never depend on features; mirrors Home |
| 4 | Journal long-press selects the day first | A select, then open Quick log (C5 literally: "Tue selected" afterwards, the saved entry is visible) · B open Quick log only (an entry saved to another day than the filter is hidden) | A | the user sees the result of what they logged |
| 5 | Reports selection state | A `rememberSaveable` per period page · B hoisted in the entry (survives leaving Reports) · C none | A | smallest; a stale selection never leaks across periods; leaving Reports resets, like its period position today |
| 6 | Week stepping and "current week" arithmetic | A pure functions in `JournalWeek` (`commonMain`, unit-tested) · B inline in composables | A | testable at the logic level; iOS-ready |
| 7 | Reports bar tap vs pager swipe | A tap-only bars (no drag modifier) so the pager always wins · B custom drag on the bars | A | R4; zero gesture conflict |

## Impact analysis

| Changed symbol / contract / resource | Callers and consumers found (search used) | Must not regress | Protected by |
|--------------------------------------|-------------------------------------------|------------------|--------------|
| `HomeWeekCard.kt` private `daySwipe`, pill, bubble, caption row | only `HomeWeekCard.kt` (`grep -rn "daySwipe"`) | Home R13–R21, C12–C26 | `HomeWeekCardInteractionTest`, `HomeScreenNavigationWiringTest`, Home Roborazzi baselines (must stay byte-identical for A) |
| `JournalWeekStrip`, `JournalWeekUi` | `JournalListScreen.kt`, `JournalFlow.kt`, `JournalPreviewData.kt`, `WeekStepperHeaderBoundsTest.kt` | Journal tap-day filter, ‹ ›, REQ-HIS-1 R2–R4 | `WeekStepperHeaderBoundsTest`, `JournalScreenshotTest`, `JournalTabRevisitTest` |
| `JournalTab(...)` + new `onAddForDay` (defaulted) | `ExpenseApp.kt`, `JournalTabRevisitTest.kt` | tab revisit keeps filters | default no-op keeps the test compiling; new wiring test |
| `ReportsFlow(...)` + `onOpenDay` (defaulted) | `ExpenseApp.kt`, `MoreFlow.kt`, `ReportsPeriodNavigationTest`, `ReportsGranularitySwitchTest`, `ReportsScreenshotTest` | period pager, granularity switch, month view | defaults keep callers; existing tests unchanged |
| `ReportsUiState.dailyBars` → `weekDays` | `ReportsScreen.kt`, `ReportsFlow.kt`, `ReportsPreviewData.kt`, `ReportsFeatureEntry.kt`; none in `app/src` (`grep -rn dailyBars app/src`) | Week bars rendering, US-REP-4 Scenario 4 | updated previews + `reports_flow_weekly` baseline reviewed |
| `JournalWeek` (+2 functions) | `JournalWeekTest.kt` | existing arithmetic | extended `JournalWeekTest` |
| New string resources (hold bubble, This week, add on day, open in Journal, bar description) | `values`, `values-th`, `values-my` of `feature:history` and `feature:reports` | Android lint `MissingTranslation` | `verifyAndroidLint` |
| detekt baselines | keyed by exact signature text; every changed composable signature de-baselines | `verifyStyle` | regenerate and review the diff (`kotlin-lint-style`) |

## Build plan

| # | Step (dependency order) | Files | Verified by |
|---|-------------------------|-------|-------------|
| 1 | Shared components extracted from Home, Home refactored to use them | `shared/.../ui/design/WeekGestures.kt`, `HomeWeekCard.kt` | Home tests and baselines unchanged |
| 2 | Pure logic first: `expenseCountsPerDay`, `JournalWeek.isCurrentWeek/stepWeek` | `GenerateReportPeriodUseCase.kt`, `JournalWeek.kt` + their `commonTest` | unit tests, `verifyIosCompat` |
| 3 | Reports state and UI: `weekDays`, selectable bars, caption row, **This week**, `onOpenDay` | `ReportsPreviewData.kt`, `ReportsFeatureEntry.kt`, `ReportsScreen.kt`, `ReportsFlow.kt`, strings ×3 | Reports unit + UI tests |
| 4 | Journal UI: swipe, pill, long-press, held bubble, `onAddForDay` | `JournalWeekStrip.kt`, `JournalListScreen.kt`, `JournalFlow.kt`, `HistoryFeatureEntry.kt`, strings ×3 | Journal UI tests |
| 5 | Shell wiring | `ExpenseApp.kt` | wiring + back-stack tests |
| 6 | Previews per state, Roborazzi baselines, bounds test, lint baselines | `app/src/test/...`, detekt baselines | `verifyAll` |

~16 files plus tests; steps 1–2 ship independently.

## Test plan

| Requirement / case / Required-verification item | Test type | Location |
|--------------------------------------------------|-----------|----------|
| R1, C1–C3 swipe step and RTL mirror, limit at the current week | Compose UI + unit | `JournalWeekStripGestureTest` (app), `JournalWeekTest` (`commonTest`) |
| R2, C4, C10 **This week** on Journal and Reports | unit + Compose UI | `JournalWeekTest`, `ReportsThisWeekTest` |
| R3, C5, C6 long-press date (today = now, past day = that date at the current time), future inert | unit + Compose UI | `JournalAddForDayTest` (app), reuse `HomeWeekNavigation.dateAtCurrentTime` tests |
| R4, C7, C8, C11 selection, empty day, pager keeps winning | Compose UI + unit | `ReportsWeekSelectionTest`, `ExpenseCountsPerDayTest` (`commonTest`) |
| R5, C9 open the day; back → Home; filter clears on leaving | Compose UI wiring | `ReportsOpenDayWiringTest` (app) |
| R6, C12 accessibility actions and bar descriptions | Compose UI semantics | the three gesture test classes |
| R7, C13 reduce-motion | Compose UI | `JournalWeekStripGestureTest`, `ReportsWeekSelectionTest` |
| R8, C15 one component, same measure | layout-bounds | `WeekRolesConsistencyTest` (app) |
| C14 200% font, all three | Roborazzi | `JournalScreenshotTest`, `ReportsScreenshotTest` additions |
| Roborazzi per designed state, light/dark/RTL/200% | Roborazzi | `JournalScreenshotTest`, `ReportsScreenshotTest` |
| Navigation table (4 rows) | Compose UI | wiring tests above |
| Auditor pass, canvas compare, `verifyAll` | audit / command | stage 6 |

## Risks and mitigations

- Extraction changes Home's pixels — mitigate by keeping Home's baselines byte-identical in option A; any diff is a defect.
- Reports bar tap vs pager swipe on a bar — bars carry no drag modifier; a Compose UI test drags from a bar.
- Detekt re-baselining of changed composables — review the diff, never accept unrelated churn.
- `ReportsUiState.dailyBars` removal breaks out-of-tree previews — none exist (`grep` clean); defaults keep in-tree ones compiling.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| Page 0 of the weekly pager is the current week | `ReportsFlow.kt` (`onPrev` → `currentPage + 1`), `weekWindow(weeksBack = 0)` |
| Long-press time = the system long-press time | `proSelectableLongClickable` / `combinedClickable` |
| Journal's weeks and filter use UTC-midnight `LocalDate`; the shell converts to a local date for Quick log | `JournalWeek.utcMidnightMillis`, `HomeWeekNavigation.dateAtCurrentTime` |
| Features connect to the shell by callbacks | AGENTS.md dependency rules, `ExpenseApp.kt` Home wiring |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Q1 (REQ) Gestures only, or visible buttons too | gestures only (option A, approved) |
| Q2 (REQ) Day selected when Reports Week opens | today (current week) / the last day (past week) |
| Q3 (REQ) Back after opening a day in Journal from Reports | Home (Reports closes) |
| Q5 Pre-fill the date for Journal's empty-day **Add entry** with the same `onAddForDay` (REQ-HIS-1 R11) | yes, one extra line in the same wiring — logged as a decision at the manual audit |
| Q6 Hold bubble copy "Hold to add · Wed, May 20" and the Thai/Burmese strings | as drawn; translations added to `values-th` and `values-my` |

## As-built notes *(filled at stage 7)*

- Final option: *(pending)* · Deviations folded in from `implementation.md`: *(pending)*
