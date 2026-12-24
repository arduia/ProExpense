# TD-HOME-6 — Week chart

> **Service:** `app` (Home), `feature:reports`, shared design system · **Requirements:** REQ-HOME-5 · **Status:** ✅ Implemented

## Scope

REQ-HOME-5 R1–R23. Not covered: the Journal week strip, Month view.

## External interactions

| Surface | Added / changed / removed | App writes or reads it | Existing installs and data |
|---|---|---|---|
| Database schema | none | reads entries as today | safe |
| Shared preferences & keys | none | — | safe |
| Files on the device | none | — | safe |
| Export & import format | none | — | safe |
| Network API | none | — | safe |
| Push messages | none | — | safe |
| Android system & other apps | changed: touch feedback for a selection change, segment tick on Android 14 and later (before: text-handle tick) | app asks the system to vibrate | safe; no permission |

## Solution per requirement

| Requirement | Solution | Where |
|-------------|----------|-------|
| R1–R7, R12, R15 | `WeekSummary.of(…)`: day totals, categories, average, comparison, biggest expense (Home) | `core:domain` commonMain |
| R3, R4, R8–R11, R19–R21 | `ProWeekChart` with one gesture handler | `shared` `ui/design` |
| R5, R6, R12, R13, R22 | `ProCategoryStrip` | `shared` `ui/design` |
| R16–R18 | `homeWeekOptions` for the list, `HomeWeekNavigation.shiftWeek` to move, menu on `ProAnchoredCard` | `app` |
| R23 | `ReportsWeekBarsCard` draws `ProWeekChart` | `feature:reports` |

## New dependencies

No new dependency — Compose covers it.

## Current state

- `app/.../ui/home/HomeWeekCard.kt` draws the card; `buildHomeWeek` in `app/.../ui/HomeDashboard.kt` builds its state from personal records; `HomeWeekNavigation` owns the selected day, hoisted in `ui/ExpenseApp.kt`.
- `feature/reports/.../ui/ReportsWeekCard.kt` draws the same bars a second time, inside the period pager.
- Per-day totals: `expenseTotalsPerDay` in `feature/reports/.../GenerateReportPeriodUseCase.kt`, also used by the Reports entry point and `SpendingTotalsAgreeTest`.
- Shared week pieces in `shared/.../ui/design/WeekGestures.kt` and `WeekStepperHeader.kt` (Journal uses both).

## Technical challenges and options

Each option table below ends with the recommendation.

**1 — One gesture area for slide, tap, hold and page scroll**

| Criterion | A — one handler over the whole chart | B — separate handlers per bar, as today |
|---|---|---|
| Sliding across days | natural: position gives the day | a slide belongs to the bar where it began |
| Page scroll and the Reports swipe | decided once: sideways is claimed, vertical is released | several handlers compete |
| Screen reader | each day keeps its own node with actions | same |
| Testability | one set of gesture tests | many combinations |

**Recommended:** A.

**2 — Where the rules live**

| Criterion | A — `core:domain` | B — reuse the Reports rules from `app` | C — stay in `HomeDashboard.kt` |
|---|---|---|---|
| Home and Reports agree | one source | one source, but Home depends on Reports' shape | two copies |
| iOS | shared | shared | Android only |
| Blast radius | day totals move out of `feature:reports` | small | none |

**Recommended:** A. **As built:** Home uses `WeekSummary`; Reports keeps its own per-day total, and the test that Home, Journal and Reports agree keeps the two the same.

**3 — The week menu**

| Criterion | A — `ProAnchoredCard` | B — bottom sheet | C — Material menu |
|---|---|---|---|
| Fit | the app's own floating card; closes on back and outside tap | heavy for one choice | new look, not themed |
| Work | needs a width setting and a scrolling list | small | theming |

**Recommended:** A.

## Class relationships

```mermaid
classDiagram
  class WeekSummary {
    +days: List~WeekDayTotal~
    +categories: List~WeekCategory~
    +averageCents: Long
    +comparison: WeekComparison?
    +of(records, dayStarts, end, elapsedDays) WeekSummary
  }
  class WeekCategory {
    +categoryId: CategoryId?
    +centsPerDay: List~Long~
    +biggest: FinanceRecord
  }
  class HomeWeekState
  class HomeWeekCard
  class ReportsWeekBarsCard
  class ProWeekChart
  class ProCategoryStrip
  class ProAnchoredCard
  WeekSummary --> WeekCategory
  HomeWeekState --> WeekSummary
  HomeWeekCard --> HomeWeekState
  HomeWeekCard --> ProWeekChart
  HomeWeekCard --> ProCategoryStrip
  HomeWeekCard --> ProAnchoredCard
  ReportsWeekBarsCard --> ProWeekChart
```

New: `WeekSummary`, `WeekCategory`, `ProWeekChart`, `ProCategoryStrip`. Changed: `HomeWeekState`, `HomeWeekCard`, `ReportsWeekBarsCard`, `ProAnchoredCard` (optional width). `ProWeekStepperHeader` and `weekSwipe` stay for Journal.

**Database schema:** no change; everything is calculated from existing entries.

## Main sequence

```mermaid
sequenceDiagram
  participant U as User
  participant C as ProWeekChart
  participant K as HomeWeekCard
  participant A as ExpenseApp state
  U->>C: slide to Saturday
  C->>C: position gives the day, ignore days after today
  C->>K: day changed
  K->>U: light tick, headline and strip of Saturday
  U->>C: lift
  C->>K: slide ended
  K->>A: selected day = Saturday
  K->>U: headline of the week returns
```

## UI architecture

- The selected day stays where it is today, in `ExpenseApp`; the chosen category sits beside it and survives rotation. The day under the finger lives only in the card.
- The category is remembered by its ID. When the shown week no longer has it, the card treats it as not chosen, so no stale filter can show.
- Names, bars, strip and headline come from one `WeekSummary`, so they always change in the same frame.
- Week totals for the menu are calculated when it opens, in one pass over the entries.
- Days are cut at local midnights, so a change of clocks keeps every entry on its own day.
- New theme tokens: bar colours and four strip colours in light and dark, chart height, bar width.
- `HapticFeedbackType.SegmentTick` on Android 14 and later; today's `TextHandleMove` before that.
- **iOS:** the rules build for both iOS targets; the drawing stays in Android code like the other shared components.

## State matrix

| State | Condition |
|-------|-----------|
| Loading | entries not read yet |
| Week, in progress or past | entries read, no category, no finger down |
| Empty week | entries read, the week has no expense |
| Day | finger sliding or resting on a day |
| Category | a category chosen that the week shows |
| Category and day | both |
| Menu open | the week's name tapped, the app unlocked |

| Before | Trigger | After | Never in between | Proof |
|--------|---------|-------|------------------|-------|
| Loading | entries arrive | Week or Empty | $0, "Nothing logged this week" | model states recorded |
| Week | slide, then lift | Day, then Week | another day's strip under this day's headline | frames stepped |
| Week | category tapped | Category | bars of one category with another's headline | frames stepped |
| Category | week chosen | Category or Week | the old week's bars under the new name; an empty week | model states recorded |
| Category | its last entry deleted | Week | "$0 on Fun" | model states recorded |
| Menu open | app locks | Closed | any total over the PIN screen | lock test |
| Day | hold completes | Add | the week jumping to another day | gesture test |

## Navigation stack

| Screen | Entered from | Back returns to |
|--------|--------------|-----------------|
| Week menu | the week's name | Home, menu closed; the next back exits Home as today |
| Journal, day | last row | Home, same week, day and category |
| Expense detail | "Biggest: …" | Home, same week and category |
| Add | hold | Home, same week and day |

## Impact analysis

| Changed | Used by | Protected by |
|---------|---------|--------------|
| Home day totals now from `core:domain`; Reports unchanged | Home card, `SpendingTotalsAgreeTest` | that test, Reports unit tests |
| `buildHomeWeek`, `HomeWeekState` | `HomeModel`, previews, `HomeDashboardTest` | updated tests |
| `ProAnchoredCard` width | its existing users | default keeps today's width |
| Reports bars take the slide | the period swipe | gesture test for C21 |
| Week baselines on Home and Reports | screenshot tests | new baselines, compared with the designs below |

## UX description

- **Goal and entry points:** see how the week is going; the card on Home, and Week in Reports.

| Action | Where | What happens | Feedback | Reversible? |
|---|---|---|---|---|
| Slide sideways | bars | the day under the finger is selected and described | one light tick per day | slide back |
| Tap | a day | selects it; shown in the last row | light tick | tap another |
| Hold still | a day | Add opens for that day | hint, then long-press vibration | back |
| Tap | category name or strip | bars show only that category | light tick | tap again or ✕ |
| Tap | week name (Home) | week menu opens | ripple | back or tap outside |
| Choose | menu row | that week is shown | light tick | choose again |
| Tap | last row | Journal on that day, or the biggest expense | ripple | back |

- **Inert areas:** headline, comparison line, card background, days after today, vertical drags.
- **Touch targets:** week name 48dp high; each day column at least 44dp; category names at least 44dp; the thin strip reacts over a 44dp-high area across its width.
- **Non-gesture alternatives:** each day is a button with Add entry, Previous day and Next day actions; each category is a switch.
- **Accidental-action check:** a stray tap or slide only changes what is shown; Add needs a hold and saves nothing by itself; nothing can be deleted from the card.

## Shared components

| Role | Component | Used by |
|---|---|---|
| Week bars | new `ProWeekChart` (replaces two hand-built copies) | Home, Reports |
| Category strip and names | new `ProCategoryStrip` | Home |
| Floating list | reuse `ProAnchoredCard` + optional width | Home menu, onboarding |
| "This week" pill | reuse `ProThisWeekPill` | Reports, Journal |
| Day caption row | reuse `ProDayCaptionRow` | Home, Reports |

## Engineering report

| Area | Design | Later change |
|---|---|---|
| Database schema | no change | — |
| Code | screen → `WeekSummary` (`core:domain`) → shared chart | another figure is a new field on the summary |
| Data storage | nothing new | — |
| Contracts | no repository change | — |
| Integration | no feature depends on another; rules build for iOS | month bars can reuse the chart |

## Engineering trade-offs

| Decision | Options and cost | Recommendation |
|---|---|---|
| Selected category | hoisted with the day (survives rotation) · card-local (lost) | hoisted |
| Day under the finger | card-local · hoisted (recomposes the whole app tree per day) | card-local |
| Menu totals | on open · always (work on every change) | on open |
| Strip touch area | one 44dp area mapped to segments · each segment (too small) | one area |
| More than five weeks in the menu | scroll with a fade at the clipped edge · hard cut | fade |

## Test plan

| What | Test | Where |
|---|---|---|
| R1–R7, C1–C4, C12–C16, C24 | unit | `core:domain` commonTest |
| R16, R17, C11, C18–C20 | unit and model states | `app` |
| R8–R15, R21, C5–C10 | gesture tests, incl. right-to-left and page scroll | `app` Compose tests |
| R18, C17 | menu closes on lock | `app` |
| R19, R20, C25 | haptic recorder, reduced motion | `app` |
| R22, R23, C21, C23 | screenshot and gesture tests | `app` |
| C22 | Home and Reports totals and average agree | `SpendingTotalsAgreeTest` |
| Every state matrix transition | intermediate states recorded | `app` |
| Back from menu, Journal, detail, Add | one navigation test each | `app` |
| Shared bars measure the same on Home and Reports | bounds test | `app` |

## Build plan

| # | Step | Verified by |
|---|------|-------------|
| 1 | Requirement, user story, screen spec and designs | design check script |
| 2 | `WeekSummary` and tests | unit tests, iOS compile |
| 3 | `ProWeekChart`, `ProCategoryStrip`, tokens, previews | gesture and screenshot tests |
| 4 | Home card, menu, category state, wording in three languages | state, lock and screenshot tests |
| 5 | Reports card | gesture and screenshot tests, C22 |
| 6 | Full check and visual comparison with the designs | `verifyAll`, side-by-side page |

## Risks

- Sliding against page scroll and the Reports swipe is the hardest part; it is built and tested first in step 3.
- The feel of the vibration differs by phone and can only be judged by hand.
- Three amounts in one narrow row are tight in Thai and Burmese; a long name is cut, never the amount.


## Assumptions & sources

| Assumption | Source |
|---|---|
| Read: week card, dashboard builder, week navigation, app wiring, Reports card, screen, use case, shared week components, anchored card | code paths above |
| Callers searched for every changed symbol | `ProAnchoredCard` also in onboarding; `buildHomeWeek` in `HomeModel`; `expenseTotalsPerDay` in Reports entry and `SpendingTotalsAgreeTest`; `HomeWeekCard` in two shared-component tests |
| Segment tick exists in Compose | Context7, Compose haptics docs; compiles in this project |
| A week without spending in Reports keeps today's empty message | `ReportsScreen.kt` |

## Open questions

| Question | Proposed default |
|---|---|
| Shared costs count in full. Change that here? | No, separate requirement |
| Bring back persona insights? | Later, separate step |
