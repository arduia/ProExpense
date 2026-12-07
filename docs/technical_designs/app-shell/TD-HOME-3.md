# TD-HOME-3 — Interactive Home week card

> **Service:** `app` (Home) with small additive contracts in `feature:history`, `feature:logging` and `shared` · **Requirements:** REQ-HOME-2 R13–R21, C12–C26 · **Screens:** 03 Home (week card); Quick log and Journal are opened, not changed
> **Status:** ✅ Implemented (approved at the stage 3 review, 2026-12-06) · **Review:** light (UI/UX impact, small, no repository / storage / dependency change)

## Scope

Covers the swipe, week navigation, past weeks, long-press add, open-in-Journal, value label, motion, haptics and accessibility rules (R13–R21). Not covered: the budget and pace rules, any new screen, a launcher widget, per-week budgets.

## Current state

| Area | Today (file) |
|------|--------------|
| Card | `app/.../ui/home/HomeWeekCard.kt` — bars, caption, pace line; `onSelectDay(index)`, `onToggleWhy` |
| Selection | `HomeScreen.kt` `HomeScreenContent`: `rememberSaveable` caption key + why key — **lost on a tab switch** because `ExpenseApp` renders tabs in a `when` |
| Week data | `ui/HomeDashboard.kt` `buildHomeWeek(records, symbol, safePerDayCents, now, toItem)` — the current week only; `records` = `financeRecordRepository.observeAll()` (all records, in memory) at `ExpenseApp.kt:170` |
| Empty-day Add | `HomeDashboardCards.kt` `HomeDayEntries(onAddClick)` → `onLogFirstExpense` (no date) |
| Quick log | `features.logging.QuickLogFlow(...)` in `ExpenseApp.kt:462,628`; `LoggingFeatureEntry.QuickLogFlow` has `initialDraftState` (which also switches on `restrictSensitiveData`) but no date parameter; `ExpenseEntryState.recordedAtEpochMillis` exists |
| Journal | `JournalTabState` (marker interface) backed by `JournalTabStateImpl` with `dateRangeStart/End` (UTC-midnight millis, `JournalWeek`); the state lives above the tab and **survives tab switches** |
| Back | `HomeTabBackHandler`: a non-Home tab → Home; Home → exit |
| Haptics | precedent in `shared/.../ui/design/Reorderable.kt` (`LocalHapticFeedback`: `LongPress`, `TextHandleMove`) |
| Motion | `ProExpenseTheme.motion` (`screenDurationMillis` 280, `fadeDurationMillis` 200); `rememberProReduceMotion()` |

## Options

Decisions that matter are compared in "Engineering trade-offs"; the overall approaches:

| Criterion | A — Extend what exists (recommended) | B — Per-week repository query + new contracts | C — Minimum: gestures only on the current week |
|-----------|--------------------------------------|-----------------------------------------------|------------------------------------------------|
| Architecture fit | all new logic in `app` as pure functions; features get two additive entry parameters | new repository method + Room query | fits, but R14/R15/R17 unmet |
| iOS compatibility | no `commonMain` change except `JournalTabState` methods (plain ints) | new KMP contract and storage work | none |
| Product principles | offline, instant (records already in memory) | extra async load, a flash on each week | speed yes, scope no |
| Blast radius | `app`, small additive API in `feature:history` / `feature:logging`, one shared component | storage + repository + tests | `app` only |
| Risk and reversibility | low; defaults keep old callers | medium | low |
| Testability | pure functions + Compose UI tests | needs fakes for a new query | easy |
| Effort and size | ~10 files + tests | ~16 files | ~6 files |

**Recommended:** A — the records are already observed in full, so past weeks are a pure computation; B adds surface for no gain. **Rejected:** B (needless contract), C (does not meet the approved requirement).

## Chosen design

- **Module impact** (dependency order): `shared` (week stepper header, long-click modifier) → `feature:history` (`JournalTabState.showDay` / `clearDateRange`, `JournalWeekStrip` uses the shared header) → `feature:logging` (`initialRecordedAtEpochMillis`) → `app` (navigation functions, `buildHomeWeek` offset, card, screen, `ExpenseApp` wiring, strings).
- **Contracts:** all additions are optional or additive: `buildHomeWeek(..., weekOffset: Int = 0)`; `HomeWeekState` / `HomeWeekDay` new fields with defaults; `HomeScreenContent` new callbacks with defaults; `LoggingFeatureEntry.QuickLogFlow(initialRecordedAtEpochMillis: Long? = null)`; `JournalTabState.showDay(year: Int, month: Int, dayOfMonth: Int)` and `clearDateRange()`.
- **Data:** no schema change; amounts stay ×100 in home currency (R10); past-week totals are the sum of the listed entries.
- **Logic** (`app`, new pure `HomeWeekNavigation.kt`, `Calendar`-based like `buildHomeWeek`, honouring the locale week start): selection is **one value**, the selected day's local start-of-day millis (`null` = today). Functions: `weekOffsetOf(selected, now)`, `stepDay(selected, direction, now, oldest)` (R13; never past today, never before the oldest record), `shiftWeek(selected, delta, now, oldest)` (R14: same weekday position, clamped), `canGoPrevious/Next`, `dateAtCurrentTime(day, now)` (R16). Because the week is derived from the date, a midnight rollover or week change cannot leave a stale index.
- **UI architecture:** `HomeWeekCard` becomes stateless over `HomeWeekState` + selection callbacks: `onSelectDay`, `onStepDay`, `onShiftWeek`, `onBackToThisWeek`, `onLongPressDay`, `onOpenDay`. `HomeScreenContent` takes `selectedDayMillis` / `onSelectedDayChange`, `onAddForDay`, `onOpenDayInJournal`. `ExpenseApp` owns `homeSelectedDayMillis` (`rememberSaveable`), `quickLogRecordedAtMillis` and `journalDayFromHome`.
- **Gestures:** swipe = `detectHorizontalDragGestures` on the bars row, one step per gesture when the drag passes a threshold, sign mirrored by `LocalLayoutDirection`; long-press = new `proSelectableLongClickable` (selectable semantics + `combinedClickable`, same ripple as today). The press bubble reads the cell's `interactionSource` pressed state with a 120 ms delay (Q12).
- **Motion and haptics:** bar height `Animatable` keyed by the week start, 0 → fraction over `motion.screenDurationMillis`; selection tint over `fadeDurationMillis`; `rememberProReduceMotion()` snaps both. Haptics through `LocalHapticFeedback` with the same two types `Reorderable` uses (`TextHandleMove` on a day change, `LongPress` on the long-press).
- **Platform seams and iOS:** none; `shared` and `feature:*` additions are `androidMain` UI, the `JournalTabState` methods take plain ints so `commonMain` keeps no Android types; `verifyIosCompat` is in the gate.
- **Errors and edge handling:** a day after today is never selectable or long-pressable; an empty history disables ‹; a delete in Journal refreshes the card through the existing `observeAll` flow (R12); a saved long-press entry lands on the same day.
- **Security and privacy:** no new network, storage or logging; Quick log and Journal remain behind the PIN gate (`isOverlayVisible`).

### Class relationships

```mermaid
classDiagram
  class ExpenseApp {
    <<changed>>
    homeSelectedDayMillis
    quickLogRecordedAtMillis
    journalDayFromHome
  }
  class HomeScreenContent {
    <<changed>>
    selectedDayMillis
    onAddForDay
    onOpenDayInJournal
  }
  class HomeWeekCard {
    <<changed>>
  }
  class HomeWeekNavigation {
    <<new>>
    stepDay()
    shiftWeek()
    weekOffsetOf()
    dateAtCurrentTime()
  }
  class buildHomeWeek {
    <<changed: weekOffset>>
  }
  class HomeWeekState {
    <<changed: rangeLabel, weekOffset, canGoPrevious>>
  }
  class ProWeekStepperHeader {
    <<new, shared>>
  }
  class JournalWeekStrip {
    <<changed>>
  }
  class proSelectableLongClickable {
    <<new, shared>>
  }
  class LoggingFeatureEntry {
    <<changed>>
    QuickLogFlow(initialRecordedAtEpochMillis)
  }
  class JournalTabState {
    <<changed>>
    showDay(y, m, d)
    clearDateRange()
  }
  ExpenseApp --> HomeScreenContent
  ExpenseApp --> HomeWeekNavigation
  ExpenseApp --> buildHomeWeek
  ExpenseApp --> LoggingFeatureEntry
  ExpenseApp --> JournalTabState
  HomeScreenContent --> HomeWeekCard
  HomeWeekCard --> ProWeekStepperHeader
  HomeWeekCard --> proSelectableLongClickable
  HomeWeekCard --> HomeWeekState
  buildHomeWeek --> HomeWeekState
  JournalWeekStrip --> ProWeekStepperHeader
```

### Database schema

No entity is touched.

```mermaid
erDiagram
  FINANCE_RECORD {
    string id PK
    long amount_x100
    long recorded_at_epoch_millis
  }
```

| Table | Column | Change | Type · null · default | Index / key |
|-------|--------|--------|-----------------------|-------------|
| — | — | none | — | — |

**No schema change:** past weeks are computed from `observeAll()` in memory; no query, entity or migration is added.

## UX description

- **Goal and entry points:** see a different day or week at a glance, add for that day, or look at the day in Journal; entry is the Home tab (the card is on Home only).

| Action | Where | What happens | Feedback | Reversible? |
|--------|-------|--------------|----------|-------------|
| Swipe | bars area | selects the previous / next day (crossing the week start shows the previous week); no-op at today and at the oldest record | tick haptic; caption, list and pace follow; bars tint | yes — swipe back |
| Tap a day | a day cell | selects it | tick haptic, tint | yes |
| Tap ‹ / › | header | previous / next week, same weekday position | bars grow in; label changes; announcement of the new range | yes |
| Tap **This week** | header pill (past weeks only) | back to the current week, today selected | bars grow in | yes |
| Press and hold | a day cell | after ~120 ms shows that day's amount and "hold to add" above the bar | label | release = nothing happens |
| Long-press | a day cell | Quick log opens dated that day (same Quick log, same Cancel) | long-press haptic | Cancel saves nothing; a saved entry is removable in Journal |
| Tap caption row | below the bars | opens Journal on that day | tab switch | back returns to Home |
| Tap Why? | pace line (current week) | unchanged | unchanged | yes |

- **Inert areas:** the week total and range label, the pace bar, the bars area for vertical movement (Home scrolls), the entries list (rows keep today's behaviour). Selection, navigation and Add happen only through the named controls above; nothing is saved by a gesture.
- **Touch targets:** header controls and caption row 48dp; day cells ≥ 48dp wide x 100dp high; the pill sits inside the 48dp header; ≥ 4dp between day cells.
- **States and limits:** current week, past week, oldest week, empty week, no budget (no pace line), large font (header and caption wrap; the label is clamped inside the card, stage 4), dark theme, RTL (swipe and chevrons mirrored).
- **Non-gesture alternatives:** ‹ › and tapping a day replace the swipe; accessibility actions "Previous day" / "Next day" on the bars, "Add entry on {date}" on each day, the caption row is a button "Open {date} in Journal".
- **Back and exit:** Home stays the root: system back exits from Home; Quick log closes to Home; Journal's back is the Home tab; neither changes the selection.
- **Accidental-action check:** swipe or tap can only change what is shown; a stray long-press opens Quick log, which saves nothing until Save; the caption tap only navigates and back undoes it.

## Navigation stack

| Screen | Entered from | On-screen back → | System back → | `BackHandler` owner · order |
|--------|--------------|------------------|---------------|-----------------------------|
| Home | tab, start, back from Journal | none | exit app | none on Home; `HomeTabBackHandler` is disabled on Home |
| Quick log (from long-press) | long-press on a day | close → Home | same | `QuickLogFlow` overlay, composed after the tabs, so its handler wins |
| Journal (one day) | caption row | Home tab | `HomeTabBackHandler` → Home (same as the Home tab) | `HomeTabBackHandler`, composed before the overlays |

Root rule: tab → Home → exit. PIN lock: Quick log and Journal render only through `isOverlayVisible(..., pinConfigured, unlocked)` / the existing tab gate; nothing draws above the lock. Journal day filter: set by `showDay`, cleared by `clearDateRange` when the user leaves Journal back to another tab (Q11).

## Shared components

| UI role | Reuse / extract / new | Component (`ui/design/`) | Screens using it |
|---------|-----------------------|--------------------------|------------------|
| Previous / next week controls with a centred label (+ trailing slot) | **Extract** | `ProWeekStepperHeader` (from `JournalWeekStrip`'s header) | Home week card, Journal week strip |
| Long-pressable selectable cell | **New**, additive | `Modifier.proSelectableLongClickable` next to `proSelectableClickable` | Home week card (any future selectable long-press) |
| "This week" pill | **New, local** | built from `shapes.chip`, `primaryTint`, `primaryText` | Home week card |
| Caption row as a button | Reuse | `proClickable` + `ProIcon(ChevronRight)` | Home week card |
| Haptics | Reuse | `LocalHapticFeedback` as in `Reorderable` | Home week card, Reorderable |

Bounds tests: the extracted header measures identically on Home and Journal (touch targets 48dp, same paddings); Journal's existing baselines must not change.

## Engineering trade-offs

| # | Decision | Options and their cost | Recommended | Why |
|---|----------|------------------------|-------------|-----|
| 1 | Where the selection lives | A: selected-day millis hoisted into `ExpenseApp` (`rememberSaveable`), week derived · B: week offset + day index · C: stay local in `HomeScreenContent` | A | survives the tab `when` (R17), cannot go stale at midnight; B needs two values kept consistent; C fails R17 (F6) |
| 2 | How Home opens a Journal day | A: `JournalTabState.showDay(y, m, d)` / `clearDateRange()` · B: an entry parameter `initialDay` · C: expose `onDateRangeChange` | A | the state already outlives tab switches, the call is an explicit command and the ints keep `commonMain` free of platform types; B is a one-shot parameter with replay problems; C leaks internals |
| 3 | How Quick log gets the date | A: new `initialRecordedAtEpochMillis` · B: reuse `initialDraftState` | A | B also switches on `restrictSensitiveData` (hides event/debt tags) — wrong for a normal add |
| 4 | Where past weeks come from | A: computed from the in-memory `observeAll()` list · B: a per-week repository query | A | no new contract or loading flash; a user's whole history is already held in memory for Home today |
| 5 | Swipe detection | A: `detectHorizontalDragGestures` on the bars · B: `HorizontalPager` | A | a pager would need unbounded pages and shows side padding mid-swipe (audit checklist); one step per gesture is the specified behaviour |
| 6 | Long-press on a selectable cell | A: `proSelectableLongClickable` (`combinedClickable`) · B: `detectTapGestures` | A | keeps ripple, press scale and selectable semantics identical to every other cell |
| 7 | Week stepper header | A: extract to `shared` · B: duplicate in Home | A | the role is drawn a second time; extraction keeps Journal identical and puts one change everywhere |
| 8 | Date math in `app` | A: `Calendar` (as `buildHomeWeek`) · B: add kotlinx-datetime to `app` | A | no new dependency; same locale week start as today |
| 9 | Bar animation duration | A: reuse `motion.screenDurationMillis` (280 ms) · B: new 300 ms token | A | 280 ≈ the specified 300; no token for a 20 ms difference |

## Impact analysis

| Changed symbol / contract / resource | Callers and consumers found (search used) | Must not regress | Protected by |
|--------------------------------------|-------------------------------------------|------------------|--------------|
| `buildHomeWeek` | `ExpenseApp.kt:346`; `HomeDashboardTest` (5 call sites) — `grep buildHomeWeek` | current-week output, pace and why (R5–R9) | optional `weekOffset = 0`; existing tests unchanged |
| `HomeWeekState` / `HomeWeekDay` | `HomeWeekCard.kt`, `HomeDashboardCards.kt`, `HomeScreen.kt`, `HandoffPreviewData.kt` | previews and baselines | new fields have defaults |
| `HomeScreenContent` | `HomeScreen.kt` (8 previews), `HomeShell.kt`, `UiCatalogContent.kt`, `HomeScreenNavigationWiringTest`, `HomeScreenScreenshotTest` | all existing Home baselines | new parameters default to no-ops; baselines re-verified |
| `LoggingFeatureEntry.QuickLogFlow` | impl `LoggingFeatureEntryImpl` (only); callers `ExpenseApp.kt:462,628`; `FeatureUiRegistry.kt` holds the type | draft resume, tagged add, restricted tag lists | optional parameter, default null; a test that a null date keeps today's behaviour |
| `JournalTabState` | impl `JournalTabStateImpl`; `ExpenseApp.kt:166,508`; `JournalTabRevisitTest` | tab-revisit keeps filters (`JournalTabRevisitTest`) | additive methods; the clear runs only for a Home-opened day |
| `JournalWeekStrip` header | `JournalListScreen.kt:189` (+ 2 previews) | Journal baselines pixel-identical | Journal Roborazzi tests + header bounds test |
| `proSelectableClickable` | `Fields.kt`, `DateTimePickerScreen.kt`, `Category.kt`, `HomeWeekCard.kt` | unchanged | the new modifier is separate; the old one is untouched |
| String resources | `home_*` in `app/.../values/strings.xml`, `journal_week_*` in history | existing copy | new keys only |

## Build plan

| # | Step (dependency order) | Files | Verified by |
|---|-------------------------|-------|-------------|
| 1 | `proSelectableLongClickable` and `ProWeekStepperHeader` in `shared` with previews | `shared/.../ui/design/Interaction.kt`, `WeekStepperHeader.kt` | compile; header bounds test |
| 2 | `JournalWeekStrip` uses the shared header | `feature/history/.../JournalWeekStrip.kt` | Journal baselines unchanged |
| 3 | `JournalTabState.showDay/clearDateRange` | `HistoryFeatureEntry.kt` | `JournalTabRevisitTest` + new test |
| 4 | `initialRecordedAtEpochMillis` | `LoggingFeatureEntry.kt` | logging unit test |
| 5 | Pure navigation + week offset (tests first) | `ui/HomeWeekNavigation.kt`, `ui/HomeDashboard.kt` | unit tests C12–C18 |
| 6 | Card UI: header, label row, gestures, motion, haptics, a11y | `ui/home/HomeWeekCard.kt`, `HomeDashboardCards.kt`, `HomeScreen.kt`, strings | Compose UI tests, Roborazzi |
| 7 | `ExpenseApp` wiring: hoisted selection, Quick log date, Journal day, clear on leave | `ui/ExpenseApp.kt` | navigation wiring tests (C19–C21) |
| 8 | Baselines, auditor pass, `verifyAll` | `app/src/test/screenshots/` | `./gradlew verifyAll` |

## Test plan

| Requirement / case / Required-verification item | Test type | Location |
|--------------------------------------------------|-----------|----------|
| C12–C18, R13–R15: step, week shift, bounds, past week (no pace), oldest | JVM unit | `app/src/test/.../ui/HomeWeekNavigationTest.kt`, `HomeDashboardTest` |
| C19, R16: Quick log date | JVM unit (`dateAtCurrentTime`) + Compose UI (long-press) | `HomeWeekNavigationTest`, `HomeWeekCardInteractionTest` |
| C20: future day inert | Compose UI | `HomeWeekCardInteractionTest` |
| C21, R17: Journal day and back | Compose UI wiring | `HomeScreenNavigationWiringTest` (+ a Journal-day test using a fake `JournalTabState`) |
| C22, R18: hold bubble | Compose UI | `HomeWeekCardInteractionTest` |
| C23, R19: reduce motion | Compose UI (animator scale 0) | `HomeWeekCardInteractionTest` |
| C24, R21: semantics actions | Compose UI | `HomeWeekCardInteractionTest` |
| C25: RTL, 200% font | Roborazzi stress | `HomeScreenScreenshotTest` |
| C26, R12: delete refreshes a past week | JVM unit on the week builder + the existing `observeAll` flow | `HomeDashboardTest` |
| Navigation row per screen | Compose UI | `HomeScreenNavigationWiringTest`, back-handler test |
| Shared roles measure the same | bounds test | `WeekStepperHeaderBoundsTest` |
| Screens (current, past, press, dark) | Roborazzi | `HomeScreenScreenshotTest` |
| iOS | `./gradlew verifyIosCompat` | in `verifyAll` |

## Risks and mitigations

- A swipe that starts at the screen edge triggers the system back gesture (exit from Home) — the swipe area is inside the card; the chevrons are the primary route (F5).
- Extracting the header could shift Journal pixels — baselines and a bounds test guard it; revert is one file.
- `showDay` / `clearDateRange` interplay with the Journal filter chips — clear only when Journal was opened from Home and the user leaves; covered by a test.
- Large histories: `buildHomeWeek` walks all records per selected week — it is memoised on the week key and already ran per recomposition input today.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| A5 (stage 1) corrected: haptics already exist in `shared` (`Reorderable.kt`); no seam is needed | `grep HapticFeedback` after the merge of the quick-access work |
| `observeAll()` returns every record | `ExpenseApp.kt:170` |
| Journal day ranges use UTC-midnight millis of the calendar date | `JournalWeek.utcMidnightMillis`, `JournalFlow` |
| `Calendar` first day of week = the locale's (R5, Q3) | `buildHomeWeek` today |
| Context7 library docs could not be reached (authorization needed); every API used (`combinedClickable`, `detectHorizontalDragGestures`, `LocalHapticFeedback`) already appears in this codebase | `grep` in `JournalListScreen.kt`, `CategoryListScreen.kt`, `Reorderable.kt` |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Q10 Empty-day Add on a past day | ✅ approved: creates the entry on the selected day (REQ-HOME-2 R9, C27) |
| Q11 Journal day filter after leaving Journal | ✅ approved: cleared when the user leaves Journal for another tab (R17) |
| Q12 When the value bubble appears | ✅ approved: after ~120 ms of holding (R18) |
| Q6–Q9 (stage 1) | as in `audit-stage-1.md` |

## As-built notes *(filled at stage 7)*

- Final option: A (extend what exists) as approved: selection hoisted as one day in `ExpenseApp` (`HomeWeekNavigation`), `JournalTabState.showDay` / `clearDateRange`, `QuickLogFlow(initialRecordedAtEpochMillis)`, `ProWeekStepperHeader` extracted from Journal, `Modifier.proSelectableLongClickable`.
- Folded-in decisions (the run's Decision log, removed with its tracker):
  - D1–D3 (stage 4): value label ladder clamped inside the card; header pill + total wrap under the stepper; label row follows the line height.
  - D6: `initialBarGrowth(reduceMotion)` holds the R19 rule so it is tested where it is decided.
  - D7: `DatePickerScreen` / `DateRangePickerScreen` gain an optional `initialDisplayedMonthEpochMillis` (default unchanged) so their empty screenshot tests no longer follow the real clock — requested during this run.
  - D8: the week range label follows the existing day caption's `Locale.US` format; localising both is left for the requester.
  - D4: the header bounds test renders `ProWeekStepperHeader` with Journal's arguments rather than the whole Journal strip, so the app tests need no `kotlinx-datetime`.
  - D9: detekt findings on the new code were fixed (line length, magic numbers, function count); Compose naming, previews, parameter lists and the changed signatures are in the `app`, `shared` and `feature:logging` baselines.
- Fixes found in verification: a bar's press effect no longer clears another day's held label on first composition; the This week pill has a 48dp touch target (`minimumInteractiveComponentSize`); the value label is hidden from TalkBack because the bar announces it.
- Tests: `HomeWeekNavigationTest`, `HomeDashboardTest` additions, `HomeWeekCardInteractionTest`, `WeekStepperHeaderBoundsTest`, C27 in `HomeScreenNavigationWiringTest`, `showDay` in `JournalTabRevisitTest`; 8 new Roborazzi baselines. Journal baselines unchanged.
