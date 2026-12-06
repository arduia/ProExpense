# Audit — Stage 3: Technical solution and mockup review

> Run: feature/home-week-card-ux · Requirement: REQ-HOME-2 (R13–R21) · Technical design: `docs/technical_designs/app-shell/TD-HOME-3.md` · Review: light (UI/UX impact, small, no storage / repository / dependency change) · Approved design option: the stage 1 sample (Design canvas: none available, HTML renders)

# Part A — Technical solution (for approval)

## 1. Requirement → solution

The approved requirement makes the Home week card interactive (swipe, week navigation, past weeks, long-press add, open in Journal, value label, motion, haptics, accessibility). The solution computes past weeks from the records Home already observes, keeps one hoisted selection value (the selected day), and adds three small additive contracts: a Quick log start date, `JournalTabState.showDay` / `clearDateRange`, and a shared week stepper header extracted from Journal.

## 2. Options and recommendation

**Single viable approach family, one real alternative.** A — extend what exists (recommended): all logic in `app` as pure functions, additive entry parameters. B — per-week repository query: rejected, new contract and a loading flash for data that is already in memory. C — gestures on the current week only: rejected, does not meet R14/R15/R17. Detail: TD-HOME-3 "Options".

## 3. Planned technical design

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

## 4. Class relationships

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

## 5. Database schema

**No schema change:** past weeks are computed from `observeAll()` in memory; no entity, query or migration is added.

## 5a. Navigation stack and shared components

| Screen | Entered from | On-screen back → | System back → | `BackHandler` owner · order |
|--------|--------------|------------------|---------------|-----------------------------|
| Home | tab, start, back from Journal | none | exit app | none on Home; `HomeTabBackHandler` is disabled on Home |
| Quick log (from long-press) | long-press on a day | close → Home | same | `QuickLogFlow` overlay, composed after the tabs, so its handler wins |
| Journal (one day) | caption row | Home tab | `HomeTabBackHandler` → Home (same as the Home tab) | `HomeTabBackHandler`, composed before the overlays |

Root rule: tab → Home → exit. PIN lock: Quick log and Journal render only through `isOverlayVisible(..., pinConfigured, unlocked)` / the existing tab gate; nothing draws above the lock. Journal day filter: set by `showDay`, cleared by `clearDateRange` when the user leaves Journal back to another tab (Q11).

| UI role | Reuse / extract / new | Component (`ui/design/`) | Screens using it |
|---------|-----------------------|--------------------------|------------------|
| Previous / next week controls with a centred label (+ trailing slot) | **Extract** | `ProWeekStepperHeader` (from `JournalWeekStrip`'s header) | Home week card, Journal week strip |
| Long-pressable selectable cell | **New**, additive | `Modifier.proSelectableLongClickable` next to `proSelectableClickable` | Home week card (any future selectable long-press) |
| "This week" pill | **New, local** | built from `shapes.chip`, `primaryTint`, `primaryText` | Home week card |
| Caption row as a button | Reuse | `proClickable` + `ProIcon(ChevronRight)` | Home week card |
| Haptics | Reuse | `LocalHapticFeedback` as in `Reorderable` | Home week card, Reorderable |

Bounds tests: the extracted header measures identically on Home and Journal (touch targets 48dp, same paddings); Journal's existing baselines must not change.

## 5b. UX description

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

## 6. Engineering trade-offs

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

## 7. Impact and side effects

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

## 8. Build plan · Test plan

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

## 9. Risks · Assumptions · Open questions

- A swipe that starts at the screen edge triggers the system back gesture (exit from Home) — the swipe area is inside the card; the chevrons are the primary route (F5).
- Extracting the header could shift Journal pixels — baselines and a bounds test guard it; revert is one file.
- `showDay` / `clearDateRange` interplay with the Journal filter chips — clear only when Journal was opened from Home and the user leaves; covered by a test.
- Large histories: `buildHomeWeek` walks all records per selected week — it is memoised on the week key and already ran per recomposition input today.

| Assumption | Source |
|------------|--------|
| A5 (stage 1) corrected: haptics already exist in `shared` (`Reorderable.kt`); no seam is needed | `grep HapticFeedback` after the merge of the quick-access work |
| `observeAll()` returns every record | `ExpenseApp.kt:170` |
| Journal day ranges use UTC-midnight millis of the calendar date | `JournalWeek.utcMidnightMillis`, `JournalFlow` |
| `Calendar` first day of week = the locale's (R5, Q3) | `buildHomeWeek` today |
| Context7 library docs could not be reached (authorization needed); every API used (`combinedClickable`, `detectHorizontalDragGestures`, `LocalHapticFeedback`) already appears in this codebase | `grep` in `JournalListScreen.kt`, `CategoryListScreen.kt`, `Reorderable.kt` |

| Question | Proposed default |
|----------|------------------|
| Q10 Empty-day Add on a past day | creates the entry on the selected day (REQ-HOME-2 R9/R16 amended on approval) |
| Q11 Journal day filter after leaving Journal | cleared when the user leaves Journal for another tab |
| Q12 When the value bubble appears | after ~120 ms of holding |
| Q6–Q9 (stage 1) | as in `audit-stage-1.md` |

*Approving this review approves every proposed default; after approval the agent applies them and any later decision without asking, and lists them at the manual audit.*

# Part B — Mockup design (for approval)

## 10. Deviations from the approved sample

**None.** Polish inside the approved direction: 48dp header and caption row, a reserved 16dp label row above the bars, a pressed-day tint. The card is about 28dp taller than the stage 1 sample. One **addition** for this review: Q10 (the empty-day Add on a past day uses that day's date), which extends R9/R16.

## 11. Mockups — every screen and state

### Current week — selected day over pace (C12, C15)

| Light | Dark |
|-------|------|
| ![light](design/home-week-current-over-light.png) | ![dark](design/home-week-current-over-dark.png) |

### Current week — selected day on pace (C12, C15)

| Light | Dark |
|-------|------|
| ![light](design/home-week-current-onpace-light.png) | ![dark](design/home-week-current-onpace-dark.png) |

### Pressing a day — value label and "hold to add" (C19, C22)

| Light | Dark |
|-------|------|
| ![light](design/home-week-current-pressed-light.png) | ![dark](design/home-week-current-pressed-dark.png) |

### Past week — no pace line, This week pill (C14, C16, C18)

| Light | Dark |
|-------|------|
| ![light](design/home-week-past-week-light.png) | ![dark](design/home-week-past-week-dark.png) |

### Oldest week, empty — ‹ disabled (C17)

| Light | Dark |
|-------|------|
| ![light](design/home-week-past-oldest-empty-light.png) | ![dark](design/home-week-past-oldest-empty-dark.png) |

## 12. Design-system delta · Auditor verdict · Design open questions

- **Design-system delta:** none in colours, type, shapes or motion tokens; one extracted shared component (week stepper header) and one small local pill.
- **Auditor verdict (`compose-product-auditor`, planning):** F1 touch targets 32/44 → 48dp (fixed); F2 label overlapping a tall bar (fixed, reserved row); F3 bubble covers header controls while pressing (accepted, transient); F4 bubble flashes on a quick tap (Q12); F5 swipe from the screen edge triggers system back (mitigated, residual documented); F6 selection lost on tab switch (fixed in the technical design, hoisted); F7 stale Journal filter (Q11); F8 empty-day Add dated today (Q10); F9 label at 200% font (stage 4). Full table: `design/design-report.md`.
- **Design open questions:** Q10, Q11, Q12 with the defaults above.

# Decision requested

☐ **Approve the solution and the mockups**  ☐ **Approve a different option:** —  ☐ **Changes requested** — to the solution, or to the mockups (Part B)

**Model for implementation:** reply with the model you want (for example "Opus" or "Sonnet"); no answer means the current model continues.

Reply `approved` to start stage 4 (design detail) and then the uninterrupted implementation run.
