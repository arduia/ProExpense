# TD-HIS-3 — Journal date spinner

> **Service:** `feature:history` · **Requirements:** REQ-HIS-2 Amendment 1 (R14–R18, C16–C25) · **Screens:** 05 Journal
> **Status:** ✅ Implemented

Light review: one screen, one module, no storage change.

## Scope

The day row of the Journal's week card becomes a sideways spinner whose centre is the selected date. Not covered: Home's week card, Reports' week swipe, the date range sheet.

## External interactions

| Surface | Change | Existing installs |
|---|---|---|
| Database, preferences, files, export and import, network, push, Android system | none; the same local query reads three more days either side of the week | safe |

## Current state

- `JournalWeekStrip.kt` draws seven fixed `JournalWeekDay` cells; `weekSwipe` moves one week per swipe.
- `JournalStateHolder` keeps what was asked for in `wanted` and the last complete content on screen until the next is read. `selectDay` works only inside the loaded week and toggles.
- `JournalListScreen` composes the card twice: in the list (hidden while pinned) and flat at the top.

## Technical challenges and options

| # | Challenge | A | B | C | Chosen |
|---|---|---|---|---|---|
| 1 | Momentum that always ends with a day in the centre | `LazyRow` with `rememberSnapFlingBehavior(list, SnapPosition.Center)` | `HorizontalPager` with fixed page size | own drag and decay code | **A**: real momentum and laziness over 46,000 days from a library already in the app; B is made for page steps, C is code to own |
| 2 | List, total and dates never disagree while the spinner is ahead | Holder keeps `centre` beside the shown content; "waiting" is derived from the two | a separate `isMoving` flag | clear the list on every move | **A**: no flag can go stale; C flashes an empty list |
| 3 | Entry dots on days outside the week | Read three days either side with the week | read each day as it passes | dots only in the week | **A**: seven visible days never reach further than that; one query |

## Chosen design

**Module impact:** `feature:history` only. `commonMain`: `JournalWeek`, `JournalModels`, `JournalLoader`, `JournalStateHolder`. `androidMain`: new `JournalDaySpinner.kt`; `JournalWeekStrip`, `JournalUi`, `JournalFlow`, `JournalListScreen`, `HistoryFeatureEntry`, `JournalUiMapper`.

**State**

- `JournalUiState.centre: LocalDate` is the day in the centre as last asked for; never after today.
- `selectedDay` stays the one day the list shows, or null for the whole week.
- *Waiting* = `weekStart(centre) != content.weekStart`.
- `JournalContent.Week.daysWithEntries: Set<LocalDate>` holds the days with entries from three days before the week to three days after. Totals, days and counts still cover the week only.

**Holder**

| Call | Result |
|---|---|
| `centreOn(day)` (spinner stopped, or a day tapped) | `day` limited to today. Same week: `selectedDay = day` at once and a pending read is replaced by one for this week. Other week: `centre = day`, week read, then content and `selectedDay` change together |
| `toggleWeek()` (centred day tapped) | `selectedDay` between null and `centre`; while waiting it changes only what is asked for |
| `stepWeek(±1)` | `centre` moves seven days, limited to today; whole week |
| `showThisWeek()` | `centre = today`; whole week |
| `showDay`, `showEntry`, `applyRange`, `clearRange`, `resume` | as today, and set `centre` to the day, the entry's day, the last day of the range or today |
| read fails | `centre` returns to the day of the shown content and `centreReturns` grows, so the spinner rolls back even when the state never showed the new day; the message shows |

**Spinner (`JournalDaySpinner`)**

- Items are the days from 1900-01-01 to three days after today, each a seventh of the width. The last reachable centre is therefore today, with no extra rule.
- Stops are reported only after the user moved it, once, when it comes to rest. Moves caused by `centre` are not reported back, nor is a stop on the day it already asked for.
- The date label, year and **–** come from the day nearest the centre (`derivedStateOf`), so only the header redraws while spinning. The centre day grows and the others shrink in the draw phase.
- One `proSelectionTick()` per day passed (the tick Android has for pickers, shared with Home; `TextHandleMove` is too soft on many phones), only while the user's own spin runs.
- When `centre` changes from outside: up to 14 days away it rolls, further it jumps to 7 days away and rolls the rest. Reduce-motion: jumps.
- An arrow or **This week** takes over a running spin; an arrow counts from the days in view.
- **Constant height:** the header measures its longest dates once. It keeps one line (on 360 dp by letting the dates reach into the arrows' empty edges) or reserves the second line on every week; while a week is read it keeps the height it had.
- The centre number is the 14 sp style drawn at 18 sp, so it adds no height and needs no new text style.
- Right-to-left mirrors through `LazyRow` itself.
- `weekSwipe` is no longer used here and stays in `ui/design` for Reports.

**Errors, security, privacy:** same message as today. Nothing new stored, logged or sent. **iOS:** the state logic is in `commonMain`; no new `expect`/`actual`.

### Class relationships

```mermaid
classDiagram
  class JournalDaySpinner { <<composable, new>> centre; onStop(day); onTap(day) }
  class JournalWeekStrip { <<composable, changed>> }
  class JournalStateHolder { <<changed>> centreOn(day); toggleWeek(); stepWeek(n) }
  class JournalUiState { <<changed>> centre; selectedDay; content }
  class JournalLoader { <<changed>> week() reads nearby days }
  class HistoryRepository { <<interface, unchanged>> }
  JournalWeekStrip --> JournalDaySpinner
  JournalWeekStrip ..> JournalStateHolder : callbacks
  JournalStateHolder --> JournalUiState
  JournalStateHolder --> JournalLoader
  JournalLoader --> HistoryRepository
```

### Database schema

**No schema change:** the spinner is view state; the existing indexed date query is reused.

## UX description

| Action | What happens | Feedback | Reversible |
|---|---|---|---|
| Drag or flick the days | They roll and stop with one in the centre; that day is listed | tick per day, dates follow | spin back, **This week** |
| Tap a day beside the centre | It rolls to the centre and is listed | ripple | yes |
| Tap the centred day | Its whole week, and again the day | ripple; pale is week, solid is day | yes |
| Hold a day | It rolls to the centre and Quick log opens for it | as today | dismiss |
| Arrows | One week, whole week listed | as today | yes |
| **This week** | Today and the whole current week | button goes | yes |

- **Inert:** days after today; the rest of the card.
- **Touch targets:** each day is a seventh of the card wide and at least 48 dp tall.
- **Without a drag:** arrows, day taps, **This week**, the calendar button.
- **Accidental action:** a stray drag only changes what is shown. A vertical drag on the card still scrolls the page.
- **Back:** from one day to its week, then leaves the Journal.

## State matrix

| State | Condition |
|---|---|
| Whole week | content is a week, `selectedDay == null`, not waiting |
| One day | `selectedDay != null`, not waiting |
| Empty day / empty week | as above, and the read content has no entry there |
| Spinning | user moving the days; content unchanged |
| Waiting | `centre` in another week than the content |
| Loading / could not be read | no content yet, as today |

| Before | Trigger | Allowed while settling | After | Never shown | Test |
|---|---|---|---|---|---|
| Whole week | spin inside the week | same list | one day | empty | holder + spinner |
| Any | spin to another week | old list, new dates, "–" | one day | empty; old total under new dates; list of the new week without its day | holder, delayed read |
| Waiting | spin again | old list | last stop only | the first stop; a pull back | holder + spinner |
| Waiting | read fails | old list | earlier centre, message | empty | holder, failing read |
| Any | **This week**, arrow | old list | whole week | one day of the new week; empty | holder |
| One day | tap the centre | — | whole week | empty | holder |
| Whole week | filter or added entry | old list | same centre | centre moved | holder |
| Spinning | new year passes | — | — | card height change | layout bounds, 360 dp |

## Navigation stack

| Screen | Entered from | Back on screen | System back | Owner |
|---|---|---|---|---|
| Journal | tab; Home's day links | none (root tab) | day → week → Home | `JournalFlow` `BackHandler`, unchanged |

PIN lock covers the Journal as today.

## Shared components

| Role | Decision |
|---|---|
| Week header, arrows, total | reuse `ProWeekStepperHeader` |
| Return button | reuse `ProThisWeekPill` |
| Hold hint | reuse `ProHoldBubble` |
| Day cell | keep the existing pill, text sizes and dot |
| Spinner | new, in `feature:history`; moves to `ui/design` when a second screen needs it |

## Engineering trade-offs

| Decision | Options | Chosen |
|---|---|---|
| Who owns the position | spinner while the user moves it, holder at rest · holder always | the first: no state write per frame |
| When to read | when it stops · while it moves | when it stops: a flick over a year is one read |
| Two cards (in the page and at the top) | one position each, both led by `centre` · one shared position | the first: a list position cannot serve two lists |

## Impact analysis

| Changed | Callers found (`grep`) | Protected by |
|---|---|---|
| `selectDay` | `HistoryFeatureEntry` (tap, hold), `stepBack` | holder tests |
| `showDay`, `showThisWeek`, `showEntry` | `ExpenseApp` (Home day links, leaving the tab, opening an entry) | signatures unchanged; `JournalTabRevisitTest` |
| `onWeekShift` | arrows, **Previous week** row | kept; `JournalListScreenTest` |
| `JournalContent.Week` | `JournalLoader`, `JournalUiMapper` | loader tests: totals exclude nearby days |
| `weekSwipe` | `ReportCard` | unchanged |

## Build plan

| # | Step | Verified by |
|---|---|---|
| 1 | Holder, loader and week arithmetic, tests first | `:feature:history` unit tests |
| 2 | Spinner, week card and wiring, gesture tests | app unit tests |
| 3 | Previews, baselines, screen spec, user story | Roborazzi, `design-compare.py` |
| 4 | Full gate | `verifyAll` |

## Test plan

| Requirement | Test | Location |
|---|---|---|
| R15–R18, C16, C19–C23, C25, state matrix | holder with delayed and failing reads, every state recorded | `JournalStateHolderTest` |
| Dots near the week, totals unchanged | loader | `feature/history` `commonTest` |
| R14, C16–C18, C22, C23, both directions | drag, flick, tap on the spinner | `JournalWeekStripGestureTest` |
| C24, day cells of equal size | layout bounds at 360 dp | `JournalListScreenTest` |
| Back order, links from Home | existing tests, extended | `JournalBackOrderTest`, `JournalTabRevisitTest` |
| Six states, light and dark; 200% text, small phone, right-to-left | Roborazzi | `JournalScreenshotTest` |

**Cannot test in-session:** how momentum and ticks feel, and smoothness on a slow phone. Manual check on a device.

## Risks and mitigations

- A spin inside the scrolling page could catch vertical drags → the two directions are separate in Compose; a test drags vertically on the card.
- 46,000 items → only the visible ones are composed; keys are day numbers.

## Assumptions & sources

| Assumption | Source |
|---|---|
| Snap fling keeps momentum and is available | Compose BOM 2025.08.00; the parked prototype compiled with it |
| No caller outside the listed ones | `grep` over all modules |

## Open questions

| Question | Proposed default |
|---|---|
| How far back can it spin? | To 1900, no visible limit |
| One tick per day during a fast flick? | Yes, as on iOS; the phone's touch-vibration setting applies |
