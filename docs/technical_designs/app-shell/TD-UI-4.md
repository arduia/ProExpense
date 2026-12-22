# TD-UI-4 — One quick date range picker

> **Service:** shared design system + `feature:plan` + `feature:history` · **Requirements:** REQ-UI-4 · **Screens:** 05 Journal, 22–25 New / Edit plan
> **Status:** ✅ Implemented · **Review:** full (shared component used by two features)

## Scope

All of REQ-UI-4, option A. Not covered: the look of the single-date pickers; repairing plan dates that were already saved a day off (nothing records what the user meant).

## Solution per requirement

| Requirement | Solution | Where |
|-------------|----------|-------|
| R1 one picker | `DateRangePickerSheet` on the existing `ProBottomSheetHost`; both old pickers deleted | `shared` androidMain |
| R2–R5 selection rules, day count | `DateRangeSelection`, a pure immutable class | `shared` commonMain |
| R6 quick choices | `DateRangePreset.rangeFor(today)`; the caller passes its list | `shared` commonMain |
| R7 one month | `MonthGrid` drawn by us in a `HorizontalPager` | `shared` androidMain |
| R8, R11 keyboard | close it on opening; button pinned outside the scrolling part; `imePadding` (the sheet has it, `PickerScreenShell` gains it) | `shared` androidMain |
| R9 Clear | optional header action on the shared sheet | `BottomSheet.kt` |
| R10, R11 back | the handler is composed only while the picker is visible, so it registers last and wins | sheet and shell |
| R12 reading out | full date, selected state and part-of-range text on each day | `MonthGrid` |
| R13 right day everywhere | the picker takes and returns `LocalDate`; each caller converts once | `EventsFlow.kt`, `JournalFlow.kt` |

## New dependencies

No new library. `kotlinx-datetime` 0.6.2 is already used by `app`, `feature:history`, `feature:plan` and `feature:debt`; `shared` starts to use it too (`api`, as `LocalDate` is in the picker's signature). It supports both iOS targets.

## Current state

- `shared/.../ui/design/DateRangePickerScreen.kt` (one caller, `EventsFlow.kt`) and `feature/history/.../JournalDateRangeSheet.kt` (one caller, `JournalFlow.kt`) each wrap Material's `DateRangePicker`.
- `PickerScreenShell.kt` frames the range, single-date and date-time pickers. It has no `imePadding`, does not close the keyboard and has no `BackHandler`.
- **Defect found: plan dates can shift by a day.** The Material picker returns UTC midnight, but `PlansFeatureEntry.toIsoDate()` reads it in the phone's zone and `toEditForm()` hands local midnight back. West of UTC, picking Jun 12 saves Jun 11 (checked for New York). East of UTC the save is right, but Edit plan opens the picker one day early.
- `HistoryFeatureEntry` changes `filter` one frame before `isLoadingFirstPage` turns true. If the old list was empty, `JournalListScreen` can draw an empty state for the new range in that frame.
- The sheets have no swipe-down to close, so REQ-UI-4 R10 no longer asks for it.

## Technical challenges

| # | Challenge | Why it is hard here | Requirement |
|---|-----------|---------------------|-------------|
| 1 | Moving one end without losing the other | Material's range calendar owns the tap rules and starts over on the third tap | R2, R3 |
| 2 | The same day in every time zone | three meanings of "midnight" meet at the picker | R13 |
| 3 | Button and back while a keyboard and a form are open | the form registers its back handler after an always-present picker | R8, R10, R11 |
| 4 | No empty flash in the Journal | the filter changes before loading starts | C10 |

## Options

**1 · Calendar**

| Criterion | A — own month grid | B — Material's calendar, taps re-interpreted | C — keep it, restyle only |
|---|---|---|---|
| Meets R2–R4, R7 | yes | partly: it scrolls months and its state must be fought on each tap | no |
| Architecture, iOS | rules in `commonMain`, reusable by iOS | rules tied to an Android widget | same as today |
| Blast radius | 1 new component, 2 callers | same | small |
| Risk | we own leap years, week start and accessibility → tests | breaks with Material updates | none |
| Size | M | M | S |

**Recommended:** A. The July sign-off chose Material's calendar to avoid this work; the approved tap rules now need it, and `kotlinx-datetime` does the date arithmetic.

**2 · Dates.** A — `LocalDate` in the picker, one conversion per caller (**recommended**: a day has no time zone). B — keep milliseconds and fix each label: smaller, but the next caller repeats the mistake.

**3 · Keyboard and back.** A — fix inside the picker and the shared shell (**recommended**). B — also change every sheet in the app: more risk than this needs.

**4 · Journal.** A — count "filter not loaded yet" as loading (**recommended**, one line). B — a new state holder for the Journal: right long term, too wide here.

## Chosen design

- **Module impact:** `shared` (dependency, 2 commonMain files, 2 androidMain files, sheet and shell edits, strings) → `feature:plan` (`EventsFlow.kt`) → `feature:history` (`JournalFlow.kt`, `HistoryFeatureEntry.kt`) → `app` tests and baselines. Deleted: `DateRangePickerScreen.kt`, `JournalDateRangeSheet.kt` and their strings.
- **Contracts:** `DateRangePickerSheet(visible, title, initial: DateSpan?, kind: DateRangeKind, onUse: (DateSpan) -> Unit, onClear, onDismiss, today, firstDayOfWeek)`. `DateRangeKind` (`Plan`, `History`) holds the quick choices and which end the calendar opens on. `ProBottomSheet` / `ProBottomSheetHost` gain optional `headerAction`, `contentPadding` and `allowTall`; `ProButton` gains optional `maxLines`; existing calls are unchanged.
- **Data:** no change. Plans keep ISO dates; the Journal filter keeps UTC-midnight milliseconds.
- **Logic:** `commonMain`, no Android types. The week start comes from the platform.
- **UI:** selection and shown month use `rememberSaveable`, so rotation keeps them; they are seeded again on each opening. Month names, weekdays and dates in the picker follow the app language, with Latin digits as in the rest of the app.
- **iOS:** the rules compile for both targets; no `expect`/`actual`.
- **Security and privacy:** no storage, permission or network change; the PIN lock still covers the sheet.

### Class relationships

```mermaid
classDiagram
  class DateSpan { <<new, commonMain>> +start LocalDate +end LocalDate +days Int }
  class DateRangeSelection { <<new, commonMain>> +start +end +active +span +tap(day) +highlight(field) }
  class DateRangePreset { <<new, commonMain>> +rangeFor(today) DateSpan }
  class DateRangeKind { <<new, commonMain>> +presets +focusDay(span, today) }
  class DateRangePickerSheet { <<new composable>> }
  class MonthGrid { <<new composable>> }
  class ProBottomSheetHost { <<changed>> +headerAction }
  class PickerScreenShell { <<changed>> }
  class EventsFlow { <<changed>> }
  class JournalFlow { <<changed>> }
  DateRangeSelection --> DateSpan
  DateRangePreset --> DateSpan
  DateRangePickerSheet --> DateRangeSelection
  DateRangePickerSheet --> DateRangeKind
  DateRangeKind --> DateRangePreset
  DateRangePickerSheet --> MonthGrid
  DateRangePickerSheet --> ProBottomSheetHost
  EventsFlow --> DateRangePickerSheet
  JournalFlow --> DateRangePickerSheet
```

### Database schema

**No schema change:** the picker only edits values the plan form and the Journal filter already hold.

## UX description

| Action | Where | What happens | Feedback | Reversible |
|--------|-------|--------------|----------|------------|
| Open | Dates row; Journal calendar icon | keyboard closes, sheet rises, today or the saved dates are set, Start highlighted | sheet motion | close |
| Tap a day | calendar | changes the highlighted date; after a start, End is highlighted | circle and band, tick haptic, spoken state | tap again |
| Tap Start / End | fields | only moves the highlight; the calendar goes to that date's month | border and label colour | yes |
| Quick choice | chips | both dates set, calendar moves, Start highlighted | chip selected | yes |
| Change month | arrows or sideways swipe | the month slides; dates stay | reduced motion: no slide | yes |
| Use | button | dates applied, sheet closes | form row or Journal list | reopen |
| Clear | header, only when dates were set | dates removed, sheet closes | row shows "Add dates"; week view returns | pick again |

- **Inert areas:** empty cells, month title, weekday letters. **Accidental taps:** nothing is saved before Use; a tap outside discards only the picker's changes.
- **Targets:** cells are 44dp tall and at least 45dp wide on a 360dp phone; arrows 48dp; fields 58dp; chips use the shared size.
- **No gesture needed:** arrows replace the swipe; each field and day is reachable with TalkBack.

## State matrix

| Screen | State | Condition |
|--------|-------|-----------|
| Picker | opened, no dates | `initial == null`: start = today, no end, Start highlighted |
| Picker | opened, with dates | `initial != null`: both set, Start highlighted, Clear shown |
| Picker | start only | `end == null`; button "… · 1 day" |
| Picker | both | `end != null`; band drawn, also into the next month |
| Picker | keyboard shown | keyboard inset > 0; middle scrolls, button pinned |
| Journal | loading / content / empty | loading = filter not loaded or first page loading; empty only when neither |

| Screen | Before | Trigger | Allowed while settling | After | Forbidden | Test |
|--------|--------|---------|------------------------|-------|-----------|------|
| Picker | keyboard up on the form | open | sheet rising above the keyboard | full calendar | button behind the keyboard once settled | `DateRangePickerSheetTest` |
| Picker | Jun 12–18, Start highlighted | tap Jun 20 | — | Jun 20 only, End highlighted | an end before the start | `DateRangeSelectionTest` |
| Picker | Jun 12–18 | tap End | — | same dates | any date cleared | `DateRangeSelectionTest` |
| Journal | content | Use | old rows | new rows or settled empty | empty before settling | `JournalDateRangeTransitionTest` |
| Journal | settled empty | Use a range with entries | loading | new rows | empty state for the new range | same |
| Journal | filtered | Clear | old rows, loading | week view | empty before settling | same |

The state model rules this out by deriving "empty" from a loaded filter, never from an empty list alone.

## Navigation stack

| Screen | Entered from | On-screen back → | System back → | Handler |
|--------|--------------|------------------|---------------|---------|
| Range picker, plans | New / Edit plan | the form | the form | picker, composed while visible |
| Range picker, Journal | Journal | Journal | Journal | same |
| Date and time picker | Add / Edit expense | the form | the form | `PickerScreenShell`, while visible |
| Due-date picker | debt form, People | the form | the form | same |

Root rule unchanged: tab → Home → exit. The PIN lock covers every picker.

## Shared components

| UI role | Reuse / extract / new | Component | Screens |
|---------|-----------------------|-----------|---------|
| Sheet, header, close | reuse + optional action | `ProBottomSheetHost` | all sheets |
| Quick choice | reuse | `FilterChip` | Journal, plans |
| Main button | reuse | `ProButton` | all |
| Clear | reuse | `ProTextAction` | plans, Journal |
| Chip row edge | reuse | `horizontalFadingEdge` | plans, Journal |
| Date field, month grid | new; replaces the private field of the old picker | `DateRangePickerSheet.kt`, `MonthGrid.kt` | plans, Journal |

## Engineering report

| Area | The design | When this changes later |
|------|------------|-------------------------|
| Database schema | no change | — |
| Code relationships | features depend on `shared` only | a third screen passes a title and its quick choices |
| Data storage | none | — |
| APIs and contracts | `LocalDate` in and out | limits (earliest, latest day) can be added as optional parameters |
| Integration | iOS can reuse the rules | the single-date pickers could move to `MonthGrid` |

## Engineering trade-offs

| # | Decision | Options and cost | Recommended | Why |
|---|----------|------------------|-------------|-----|
| 1 | Calendar | own grid: we test it · Material: cannot meet the tap rules | own grid | the approved behaviour |
| 2 | Date type | `LocalDate`: `shared` gains a known library · milliseconds: repeats the defect | `LocalDate` | wrong days become impossible |
| 3 | Old wrong plan dates | leave · guess and rewrite | leave | a guess could damage right dates |
| 4 | Sheet height | always six week rows · fit the month | six rows | the button never jumps between months |

## Impact analysis

| Changed | Callers found (grep) | Must not regress | Protected by |
|---------|----------------------|------------------|--------------|
| `DateRangePickerScreen` (deleted) | `EventsFlow.kt`, `PickerScreenshotTest` | choosing plan dates | new flow test |
| `JournalDateRangeSheet` (deleted) | `JournalFlow.kt`, `JournalScreenshotTest`, `JournalDateRangeSameDayTest` | one-day filter | rule kept in `DateRangeSelectionTest` and the sheet test |
| `PickerScreenShell` | `DatePickerScreen` (`DebtFlow.kt`, `PeopleFeatureEntry.kt`), `DateTimePickerScreen` (`QuickLogFlow.kt`) | their look | existing baselines unchanged |
| `ProBottomSheetHost` | every sheet | header layout | optional parameter; existing baselines |
| Journal loading flag | `JournalListScreen` | tab revisits stay instant | transition test |

## Build plan

| # | Step | Verified by |
|---|------|-------------|
| 1 | Selection rules, quick choices, month layout in `commonMain`, tests first | `:shared` tests, `verifyIosCompat` |
| 2 | `MonthGrid`, `DateRangePickerSheet`, header action, strings (en, th, my), previews | sheet tests, screenshots |
| 3 | Shell: keyboard and back | shell tests |
| 4 | Plans use the sheet; dates as calendar days | `PlanDateRangeTest` in four time zones |
| 5 | Journal uses the sheet; loading flag | transition test |
| 6 | Delete the old pickers; specs and baselines | `verifyAll`, `design-compare` |

## Test plan

| Requirement / case | Test type | Location |
|--------------------|-----------|----------|
| R2–R7, C2–C5, C7 | unit: rules, leap year, year end, weekend on each weekday | `shared` commonTest |
| R13, C11 | flow: New York, UTC, Bangkok, Kiritimati; save and reopen | `feature:plan`, `app` tests |
| R8, C1, C8 | Compose test with a simulated keyboard, each of the three pickers | `app` tests |
| R10, R11, C9 | back tests per row of the navigation table | `app` tests |
| R9, C6, C10 | transition test recording every state, delayed fake | `app` tests |
| R12 | semantics assertions | sheet test |
| Designed states | Roborazzi, light and dark, plus stress variants; touch targets | `DateRangePickerSheetScreenshotTest` |
| Same role, same size | bounds test: fields, chips, button in plans and Journal | `app` tests |

**Cannot test in-session:** a real keyboard and its animation → check on a phone: New plan, type a name, tap Dates.

## Risks and mitigations

- Our own calendar arithmetic — library functions plus tests over leap years and year ends.
- Large text or a low window — the middle scrolls, the button stays pinned; under 340dp of room the fields scroll too.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| Week start follows the phone's region | REQ-UI-4 R7; Material's calendar does this today |
| Future days stay selectable in the Journal | today's behaviour |
| Dates outside the picker keep their current format | `PlatformDateFormatter` is app-wide |

## Open questions

| Question | Proposed default |
|----------|------------------|
| With today pre-filled, does the first tap change the start or the end? | The start |
| Fix the plan dates that shift by a day in this change? | Yes, for new saves; already saved dates stay |
