# Verification — feature/home-week-card-ux · REQ-HOME-2 (R13–R21)

## Requirement matrix

| Requirement / case | Test or manual check | Result |
|--------------------|----------------------|--------|
| R13 / C12 swipe toward the start → previous day | `HomeWeekNavigationTest.stepDay_towardStart_selectsYesterday_C12`; `HomeWeekCardInteractionTest.swipeTowardStart_stepsToPreviousDay_C12` | ✅ |
| R13 / C13 swipe toward the end from today → nothing | `HomeWeekNavigationTest.stepDay_towardEndFromToday_staysOnToday_C13`; `HomeWeekCardInteractionTest.swipeTowardEndFromToday_doesNothing_C13` | ✅ |
| R13 / C14 swipe before Monday → previous week, last day | `HomeWeekNavigationTest.stepDay_beforeMonday_showsPreviousWeekSunday_C14`; `HomeWeekCardInteractionTest.swipeFromMonday_stillStepsIntoThePreviousWeek_C14` | ✅ |
| R14 / C15 current week: › disabled, ‹ shifts, no pill | `HomeWeekCardInteractionTest.currentWeek_nextIsDisabled_previousShiftsBack_noThisWeekPill_C15`; `HomeWeekNavigationTest.canGoNext_onlyOnPastWeeks_C15`, `shiftWeek_onCurrentWeekForward_doesNothing_C15` | ✅ |
| R14 / C16 This week pill returns | `HomeWeekCardInteractionTest.pastWeek_showsRange_andThisWeekPillReturns_C16`, `thisWeekPill_acceptsATapOutsideThePill_on48dpTarget_R21` | ✅ |
| R14 / C17 oldest week: ‹ disabled | `HomeWeekCardInteractionTest.oldestWeek_previousIsDisabled_C17`; `HomeWeekNavigationTest.canGoPrevious_falseAtOldestWeek_C17`, `stepDay_atOldestWeekStart_doesNothing_C17`, `shiftWeek_pastOldestWeek_doesNothing_C17` | ✅ |
| R14 chevrons keep the weekday, clamp to today; no records = current week only | `HomeWeekNavigationTest.shiftWeek_previous_keepsWeekdayPosition_R14`, `shiftWeek_nextIntoCurrentWeek_clampsToToday_R14`, `canGoPrevious_falseWithNoRecords_R14`, `stepDay_withNoRecords_staysInCurrentWeek_R14` | ✅ |
| R15 / C18 past week: bars, totals, entries; no pace or why | `HomeDashboardTest` (past-week tests: no pace/why, range label, total); baseline `home_budget_pastWeek` | ✅ |
| R16 / C19 long-press dates Quick log on that day | `HomeWeekCardInteractionTest.longPressPastDay_addsForThatDay_C19`; `HomeWeekNavigationTest.dateAtCurrentTime_pastDay_keepsTimeOfDay_C19`, `dateAtCurrentTime_today_isNow_R16` | ✅ |
| R16 / C20 future day inert | `HomeWeekCardInteractionTest.futureDay_ignoresTapAndLongPress_C20` | ✅ |
| R17 / C21 caption opens Journal on that day; back → Home | `HomeWeekCardInteractionTest.tapCaption_opensSelectedDayInJournal_C21`; `JournalTabRevisitTest.showDay_reloadsJournalFilteredToThatDay`; `HomeWeekNavigationTest.calendarDate_isTheLocalDate_R17`; back: `TabBackNavigationTest` (tab → Home) | ✅ |
| R18 / C22 hold shows value + "hold to add" after ~120 ms; quick tap only selects | `HomeWeekCardInteractionTest.holdingADay_showsItsValueAndHint_afterTheDelay_C22`; baselines `home_weekCard_held(_dark)` | ✅ |
| R18 / C28 label ladder, max amount "$999.9M" inside the card | `HomeDashboardTest` (`barValueLabels`); baseline `home_weekCard_maxAmount` | ✅ |
| R19 / C23 growth from baseline; reduce motion starts full | `HomeWeekCardInteractionTest.withMotion_barsGrowFromTheBaseline_R19`, `reduceMotion_barsStartAtFullHeight_C23` (start value, D6) | ✅ |
| R20 haptics | code path (`TextHandleMove` on step / select; `combinedClickable` long-press haptic) | ⏭️ manual at the audit (device feel) |
| R21 / C24 a11y actions and labels | `HomeWeekCardInteractionTest.accessibility_offersStepAndAddActions_C24`, `accessibilityPreviousDay_stepsLikeASwipe_C24`, `valueLabel_isNotReadTwice_R21` | ✅ |
| C25 RTL mirrored, 200% font wraps | `HomeWeekCardInteractionTest.rtl_mirrorsTheSwipe_C25`; baselines `home_weekCard_pastWeek_rtl`, `home_weekCard_pastWeek_font200`, `home_budget_font200` | ✅ |
| C26 delete in Journal → past week refreshes | `HomeDashboardTest` (delete refresh, C26) | ✅ |
| C27 empty past day: Add dated that day | `HomeScreenNavigationWiringTest.emptyPastDayAdd_addsForThatDay_notToday_C27` | ✅ |
| Week across month / year boundaries | `HomeWeekNavigationTest.weekOffsetOf_acrossMonthAndYear`; `HomeDashboardTest` cross-month label | ✅ |

## Required verification

| Item (from the requirement) | How proven | Result |
|-----------------------------|------------|--------|
| Unit tests: week building, reducer C12–C18, Quick log date C19 | `HomeWeekNavigationTest` (21), `HomeDashboardTest` additions | ✅ |
| Compose UI tests: swipe, long-press, caption, future day; Home → Journal day → back; header bounds | `HomeWeekCardInteractionTest`, `JournalTabRevisitTest`, `TabBackNavigationTest`, `WeekStepperHeaderBoundsTest` | ✅ |
| Roborazzi baselines: value label, past week, large font, dark, RTL | 8 new baselines in `HomeScreenScreenshotTest`; existing Home baselines re-recorded | ✅ |
| `compose-product-auditor` post-implementation; navigation and shared components | see below | ✅ |
| `./gradlew verifyAll` green incl. `verifyIosCompat` | Commands, run 4 | ✅ RC=0 |
| Manual: haptic and gesture feel on a device | no device in this environment | ⏭️ at the manual audit |

## Navigation matrix

| Screen | Entered from | On-screen back → | System back → | Same? | Proof |
|--------|--------------|------------------|---------------|-------|-------|
| Home | tab, start, back from Journal | none | exit | n/a | `TabBackNavigationTest.c5_…` (second back exits) |
| Quick log (long-press) | long-press a day | close → Home | close → Home | yes | same `showQuickLog` overlay as the + button, gated by `isOverlayVisible` (`OverlayVisibilityTest`); back order `QuickLogBackTest` |
| Journal (one day) | caption row | Home tab | `HomeTabBackHandler` → Home | yes | `TabBackNavigationTest.c4_…`, `c5_…`; Home's selection is `rememberSaveable` in `ExpenseApp` |

Root rule (tab → Home → exit): `TabBackNavigationTest.c5_budgetTab_backGoesHome_thenSecondBackExits`. PIN lock: Quick log renders only through `isOverlayVisible(showQuickLog, pinConfigured, unlocked)`; nothing new draws above the lock. Journal's day filter is cleared when Journal is left (`LaunchedEffect(selectedTab)` in `ExpenseApp`).

## Shared components

| Role | Shared component | Screens using it | Measured (size / inset) | Hand-built copies | Result |
|------|------------------|------------------|-------------------------|-------------------|--------|
| Week stepper (‹ label ›) | `ProWeekStepperHeader` | Home week card, Journal week strip | equal bounds on both; tap 20dp from centre lands (48dp target) — `WeekStepperHeaderBoundsTest`; Journal baselines unchanged | none (Journal's private header replaced) | ✅ |
| Long-pressable selectable cell | `Modifier.proSelectableLongClickable` | Home week card | 7 cells `weight(1f)`, equal | none | ✅ |
| Caption row button | `proClickable` + `ProIcon(ChevronRight)` | Home week card | 48dp min height | none | ✅ |

## Commands

| Command | Outcome |
|---------|---------|
| `./gradlew :app:testDevDebugUnitTest` (targeted classes, rounds 1–4) | round 1: 7 failing (test-side, see Rounds); final: green |
| `./gradlew :app:recordRoborazziDevDebug` | RC=0; 8 new Home baselines, Home baselines re-recorded, 2 picker baselines pinned (D7) |
| `./gradlew verifyAll` (run 1) | RC=1 — transient `:app:packageDevDebug` splitter failure; the task passed on its own re-run |
| `./gradlew verifyAll` (run 2) | RC=1 — `:app:detekt` on the new code; fixed and re-baselined (D9) |
| `./gradlew verifyAll --continue` (run 3) | RC=1 — only `:shared:detekt` / `:feature:logging:detekt` signature churn; every other group green (unit, Roborazzi, release, Android lint, iOS compat, module tests); baselines regenerated (D9) |
| `./gradlew verifyAll` (run 4) | RC=0 — BUILD SUCCESSFUL (groups unchanged since run 3 reused from its green run; detekt re-ran clean) |

## UI audits

- `compose-product-auditor` (post-implementation): 3 findings — F1 medium (This week pill under 48dp) fixed with `minimumInteractiveComponentSize()` + test; F2 low (value label read twice) fixed + test; F3 low (range label in `Locale.US`, like the existing caption) logged D8 for the requester. Earlier in screenshot review: held label cleared by a neighbour's first effect run — fixed, baselines re-recorded and checked.
- Design conformance: no Blue Banking canvas counterpart for the interactive week card (it extends REQ-HOME-2's card; Step 3.1 ⏭️ — no `variant-blue-*` artboard). Recorded screenshots compared side by side with the approved stage 2/4 images (`design-system-spec/screenshots/screens/v2/Home-WeekCard-*`): header, value label, held bubble, past week, oldest empty, 200% font and RTL match; deviations none.

## Rounds (5 ⇄ 6)

| Round | Findings returned | Fix commit | Re-verification | Count per failure (max 5) |
|-------|-------------------|------------|-----------------|---------------------------|
| 1 | bounds test measured the glyph; capture under a paused clock timed out; Journal test never loaded; Robolectric jar 429 | `1b98a0ed`, `ea8fb61e`, D5 mirror | targeted classes green | bounds 2, capture 1, Journal 3, 429 1 |
| 2 | held label cleared on first composition | `7a81f942` | re-recorded, image checked | 1 |
| 3 | auditor F1, F2 | `72513053` | targeted classes green, baselines unchanged | 1 |
| 4 | detekt on new code (app, shared, logging) | `2cc033e8`, `41a0d7de` | `verifyAll` run 4 | 2 |

Journal test note: in this harness a `JournalTab` first composed after a state change never issues its first load (reproduced without `showDay` too), so the test shows Journal first and then calls `showDay`, which proves the filter reaches the repository. The app's tab path is unchanged.

## Escalations

none

## Deviations from the technical design

- D4: the header bounds test renders the shared header with Journal's arguments, not the whole Journal strip (no new test dependency).
- D6: bar growth is tested at its start value, not by image capture.
- D7: `DatePickerScreen` / `DateRangePickerScreen` gain an optional `initialDisplayedMonthEpochMillis` (requested by the requester in this session; default unchanged).
