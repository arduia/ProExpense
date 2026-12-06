# Implementation — feature/home-week-card-ux

> The why and how for this session. Written once at planning time, then amended as decisions
> change. Every plan produced in this session (including plan-mode output) is recorded here, on
> the branch. Live progress goes in `status.md`, not here.

## Goal and scope

Interactive Home week card per REQ-HOME-2 R13–R21.

**Non-goals:** an Android launcher widget; changing budget or pace rules; any new screen.

## Plan

Approved by the user: yes — stage 1 (2026-12-06, `approved`) and stage 3 (2026-12-06, `approved`).

**The plan is the approved technical design `docs/technical_designs/app-shell/TD-HOME-3.md`** (build plan steps 1–8, test plan). Stage 4 added the stress rules and annotations ⑧–⑮ in `design-system-spec/screens/03-home.md`.

## Decision log

Decisions the agent took without asking after the stage 3 approval; the requester can overrule any row at the manual audit.

| # | Stage | Question | Options considered | Chosen | Why | Cost to change | Docs updated |
|---|-------|----------|--------------------|--------|-----|----------------|--------------|
| D1 | 4 | How a value label that is wider than its cell is shown (R18) | ellipsis; always compact; ladder full → whole units → short form, clamped inside the card | the ladder, rounded down, centred and clamped | keeps the exact figure whenever it fits, never overstates, never leaves the card at 200% font | one formatter + one layout | REQ-HOME-2 R18, C28; 03-home ⑪ |
| D2 | 4 | Header at 200% font / compact (S1) | truncate the range label; shrink type; wrap pill + total under the stepper | wrap, pill beside the total | the range label keeps its meaning; same FlowRow pattern as the caption row | a header layout change | 03-home layout rules |
| D3 | 4 | Label row height | fixed 16dp (stage 2); follows the label line height | follows the line height | a fixed row clips the label at 200% font | one modifier | 03-home layout rules |
| D4 | 5 | Tests that need a Journal date (`kotlinx-datetime` is not on the app test classpath) | add `testImplementation(libs.kotlinx.datetime)`; use the UTC-midnight millis literal and render the shared header with Journal's arguments | no new dependency: millis literal + shared header | TD-HOME-3 approved no dependency change; the header is one shared component, so its arguments are what Journal draws | the bounds test measures the shared header, not the whole Journal strip | TD-HOME-3 Assumptions |
| D5 | 5 | Maven Central answered 429 for a Robolectric jar | wait; resolve through Google's mirror of Maven Central via a container-only Gradle init script | the mirror, not committed | same artifacts, unblocks the test run; nothing in the repository changes | none for the project | environment only |
| D6 | 5 | How to test bar growth and reduce motion (R19, C23) | capture images under a paused clock (no frame is drawn, times out); add a test tag (cleared by the cell's semantics); test the growth start value | extract `initialBarGrowth(reduceMotion)` and test both branches | the only branch that differs is the start value; the animation itself is the platform's | the animation curve is seen only in previews and on device | REQ-HOME-2 R19, C23 |
| D7 | 5 | Two date-picker baselines changed on re-record only because "today" moved (Dec 5 → Dec 6) | revert; refresh daily; pin the picker | pinned, at the requester's request in this session: optional `initialDisplayedMonthEpochMillis` on `DatePickerScreen` / `DateRangePickerScreen` (default unchanged), tests and empty previews show May 2024 | Material's picker reads the real clock for today and offers no injection; a fixed displayed month keeps the ring out of view | two shared picker signatures gain an optional parameter | requester message (picker task) |
| D8 | 6 | Week range label in `Locale.US` (auditor F3) | localise now; follow the existing caption | follow the existing `Locale.US` caption; flag | the day caption already uses `Locale.US`; localising both changes existing baselines beyond this PR | English month names in other locales | auditor F3 |
| D9 | 6 | detekt findings on the new code (`:app:detekt` in `verifyAll`) | baseline everything; fix everything; fix genuine findings and baseline Compose idioms | fixed: line lengths, magic numbers (`THOUSAND`/`MILLION`/`BILLION`), `HomeWeekNavigation` function count (calendar helpers to top level), `HomeWeekControl` moved beside `HomeWeekActions`, `buildHomeWeek` / `HomeWeekBars` / `HomeWeekBar` split into helpers; `@Suppress` on `buildHomeWeek`'s six inputs and a test helper; baselined: composable naming, previews, composable parameter lists, the card file's function count, preview fixture numbers, and `HomeScreenContent`/`HomeShell` signature churn | follows `kotlin-lint-style` and the lint retrospective (rows on signature churn and the umbrella `app/detekt-baseline.xml`) | five `:app` baseline files and the Android baselines of `shared` and `feature:logging` change, only for this PR's functions and signatures | lint retrospective |

## Design and decisions

| Decision | Choice | Alternatives rejected and why |
|----------|--------|-------------------------------|
| | | |

## Files and modules

| Path | Change | Why |
|------|--------|-----|
| | | |

## Story and test traceability

| Story / scenario | Test or check |
|------------------|---------------|
| | |

Write `n/a` for changes with no logic or unit-test surface (docs, config, build files).

## Risks and unverified items

- none
