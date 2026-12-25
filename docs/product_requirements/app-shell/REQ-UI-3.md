# REQ-UI-3 — Weekly widgets: the same fast gestures on Home, Journal and Reports

> **Service:** `app` (shell) + `feature:history` + `feature:reports` + shared design system · **Screens:** 03 Home (week card), 05 Journal (week strip), Reports (Week view) · **Priority:** 🟡 Should
> **Status:** ✅ Approved (option A)  *(→ ✅ Implemented)*

> **Amended by REQ-HOME-5:** the This week pill stays in Journal and Reports only (R2, R8); the Reports bars respond to sliding (R4).

## Summary

The app shows the week in three places — the Home week card, the Journal week strip and the Reports
Week view. Only Home lets the user *drive* its week: swipe between days, jump back with a **This
week** pill, long-press a day to log into it, open the day in Journal (REQ-HOME-2 R13–R21). Journal
and Reports make the user tap small chevrons and walk through screens for the same jobs. This
requirement brings the same fast interactions to all three, so logging into or reviewing a day takes
the fewest taps wherever the week is shown.

## Scope

**In scope**
- Journal week strip: swipe to change week, **This week** jump, long-press a day to add an entry for it.
- Reports Week view: tap a bar to read that day, open the day in Journal, **This week** jump.
- One shared implementation of the week swipe, the **This week** pill and the day long-press, used by
  all three surfaces (Home's private versions are extracted).
- Accessibility routes, haptics and reduce-motion for every new gesture.

**Out of scope**
- Home week card behaviour — already specified and implemented by REQ-HOME-2 R13–R21 (only its code
  moves to the shared helpers; no visible change in options A and B).
- New budget types (weekly, per category) and any new data on the strip beyond what the option draws
  — owned by REQ-HOME-2 / post-MVP.
- Reports Month view and the Month/Week switch — owned by REQ-REP-1.
- Journal entry dots under the days (REQ-HIS-1 R2) — a separate conformance fix, see Q4.

## Current behaviour

- **Home** (`app/.../ui/home/HomeWeekCard.kt`): swipe a day (R13), ‹ › week stepper and **This week**
  pill on past weeks (R14), long-press a day adds into it (R16), the day caption opens Journal (R17).
- **Journal** (`feature/history/.../JournalWeekStrip.kt`, `JournalFlow.kt`): ‹ › move one week; tap a
  day to filter, tap again to clear; nothing else. No swipe, no jump back to the current week
  (`JournalWeek.canGoForward` only gates ›), no way to add into a day except the empty-day
  **Add entry** action.
- **Reports** (`feature/reports/.../ReportsScreen.kt`, `ReportsFlow.kt`): Week view shows seven bars
  and a total; the body already swipes between periods (pager) and the pill has ‹ ›. The bars are not
  tappable, the day's value is not readable, and there is no jump to the current week.

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | *(Replaced in the Journal by the date spinner, REQ-HIS-2 R14–R18; C1–C3 no longer apply.)* **Swipe the week (Journal).** A horizontal swipe on the week strip card moves one week: toward the start side → previous week, toward the end side → next week, mirrored in right-to-left layouts. Swiping toward a week after the current week does nothing. One step per swipe, with the same light haptic as Home's day step. The vertical scroll of the list below is not affected. |
| R2 | **This week jump (Journal and Reports).** While the shown week is not the current week, a **This week** pill is shown beside the week label; tapping it returns to the current week (Journal: today selected as when Journal opens, C1 of REQ-HIS-1; Reports: the current week's period). On the current week the pill is not shown. The pill is the same component and wording as Home's (REQ-HOME-2 R14). |
| R3 | **Long-press to add (Journal).** Holding a selectable day (not after today) for the system long-press time opens Quick log with the entry's date set to that day — that date at the current time of day, today = now — with a long-press haptic. Days after today do nothing. Saving or dismissing returns to Journal on the same week with the same day selected; a saved entry appears in the list. |
| R4 | **Tap a bar to read the day (Reports).** In the Week view, tapping a bar selects that day: its bar is emphasised, the others are muted, and its amount is shown above it. The selected day's caption row below the bars reads "Thu · May 21" with the day's total and entry count. Today's/the latest day is selected when the week opens. Tapping the selected bar again keeps it selected. Bars do not respond to horizontal drag, so the period swipe keeps working. |
| R5 | **Open the day in Journal (Reports).** The caption row is a button ("Thu · May 21 ›") that opens Journal showing only that day — the same state as picking that day in Journal's week strip, cleared when the user leaves Journal for another tab (REQ-HOME-2 R17). System back and on-screen back return to Home (the root; Reports closes) *(Q3)*. |
| R6 | **Same accessible routes.** Every gesture has a non-gesture route: swipe ↔ the ‹ › week controls; long-press ↔ an accessibility action "Add entry on {date}" on each selectable day; the Reports bars are buttons described "{date}, {amount}" and the caption row is "Open {date} in Journal". Nothing collides at 200% font scale. |
| R7 | **Motion.** A week change cross-fades the days and bars (about 150 ms, `ProExpenseTheme.motion`); with reduce-motion on, every change applies immediately. |
| R8 | **One implementation.** The week swipe, the **This week** pill and the day long-press are single shared components/modifiers in `ui/design`; Home, Journal and Reports use them. A role that looks or measures differently across the three screens is a defect. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Journal, current week, swipe toward the start | Previous week shown, label updates, haptic | R1 |
| C2 | Journal, current week, swipe toward the end | Nothing changes | R1 |
| C3 | Journal, RTL, swipe right | Mirrored: toward the start side (right) → previous week; the C2 limit still applies | R1 |
| C4 | Journal on a past week | **This week** pill shown; tap → current week, today selected; on the current week no pill | R2 |
| C5 | Journal, long-press Tue (a past day of this week) | Quick log opens dated Tue; save → Journal on the same week, Tue selected, entry listed; dismiss → unchanged | R3 |
| C6 | Journal, long-press a day after today | Nothing happens | R3 |
| C7 | Reports Week, tap the Thursday bar | Thursday emphasised with its amount above it; caption reads "Thu · May 21 ›", total and entries | R4 |
| C8 | Reports Week, horizontal swipe on the bars or body | The period changes (existing behaviour); no bar is selected by the drag | R4 |
| C9 | Reports Week, tap the caption row | Journal opens on that day only; back returns to Home | R5 |
| C10 | Reports on a past week | **This week** pill shown; tap → current week; absent on the current week | R2 |
| C11 | A day with no spending in Reports | Bar stub, "$0", "No entries" caption; the caption row still opens Journal on that empty day | R4, R5 |
| C12 | TalkBack on any of the three | Every gesture has an action; bars read "{date}, {amount}" | R6 |
| C13 | Reduce-motion on, change week | Immediate, no cross-fade | R7 |
| C14 | 200% font, all three surfaces | No clipped or overlapping label, pill or caption row | R6 |
| C15 | Compare the **This week** pill, caption row and day cell across Home, Journal and Reports | Same component, same tokens, same measured size | R8 |

## Non-functional constraints

- Offline, no new data collected, no new permissions, no network. The long-press adds a normal local entry.
- `feature:history` and `feature:reports` must not depend on `app` or on each other (AGENTS.md
  dependency rules): the shell passes the Quick log and Journal-day actions in as callbacks, as it
  already does for Home.
- Any `commonMain` change (week arithmetic) keeps `iosArm64` / `iosSimulatorArm64` compiling.

## Required verification

- Unit tests (JVM / `commonTest`) for the shared week arithmetic and the swipe reducer: R1, R2, R3's date (today = now, past day = that date at the current time of day), R4's selection, C1–C6, C10, C11.
- Compose UI tests for the gestures and the wiring: swipe, long-press and tap on each of the three surfaces, the **This week** pill, the Quick log start date, and the back stack of C9 (Reports → Journal day → back → Home) — C5, C7–C9, C12.
- Roborazzi baselines per designed state: Journal strip (current week, past week with pill, day selected), Reports Week (day selected, past week with pill), each in light, dark, RTL and 200% font — C14.
- Layout-bounds test: the pill, caption row and day cell measure the same on Home, Journal and Reports — C15.
- `compose-product-auditor` pass on the rendered baselines; canvas render-and-compare for the screens that have a canvas counterpart.
- `./gradlew verifyAll` (includes the iOS klib compile).

## Impact

- **Screens:** 03 Home (code only, options A/B), 05 Journal, Reports Week · **Modules:** `app`, `feature:history`, `feature:reports`, `shared` (`ui/design`) · **Other requirements:** REQ-HOME-2 (R13–R21 stay as specified), REQ-HIS-1 (week strip), REQ-REP-1 (Week view), REQ-UI-2 (hit areas, press feedback), REQ-NAV-1 (back)
- **Design (stage 1 sample + stage 2 mockups + stage 4 detail):** needed — three screens change look and behaviour · approved option: **A** (Same gestures everywhere, no new chrome)
- **Stage 3 (technical design):** needed — shared `ui/design` helpers, a new callback contract on two feature modules and a new back-stack row (Reports → Journal day)

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| "Weekly widgets" = Home week card, Journal week strip and Reports Week view | the requester's answer at the start of this run |
| "Enhance" = faster interaction (fewer taps, gestures, shortcuts), not new insight or restyling | the requester's answer at the start of this run |
| The Home gestures are the reference behaviour; Journal and Reports adopt them unchanged | REQ-HOME-2 R13–R21, `HomeWeekCard.kt` |
| Long-press adds at the current time of day, today = now | REQ-HOME-2 R16 |
| Journal's current-week landing selects today | REQ-HIS-1 C1 |
| Reports keeps its period pager; bars are tap-only so the swipe still works | `ReportsFlow.kt` header comment |
| Callbacks, not module dependencies, connect the features to Quick log and Journal | AGENTS.md dependency rules, `ExpenseApp.kt` Home wiring |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Q1 Should gestures be the only route (A), or also have visible buttons (C)? | Option A (gestures + the existing taps); option C shows the cost of visible buttons |
| Q2 Which day is selected when Reports Week opens? | Today for the current week, the last day for a past week |
| Q3 After "open the day in Journal" from Reports, where does back go? | Home (Reports closes), as Home's R17 returns to Home; the alternative — back to Reports — costs a deeper stack |
| Q4 Add the entry-day dots REQ-HIS-1 R2 already requires but the strip does not draw? | Not in this requirement, except in option B where the strip shows per-day mini bars |
