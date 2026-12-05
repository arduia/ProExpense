# Implementation — feature/screen-redesigns

> The why and how for this session. Written once at planning time, then amended as decisions
> change. Every plan produced in this session (including plan-mode output) is recorded here, on
> the branch. Live progress goes in `status.md`, not here.

## Goal and scope

Redesign the app's screens one at a time against the design canvas, refining each screen on the canvas first and marking it stable before implementation. Screens are refined in sequence; only stable screens are implemented.

**Non-goals:** screens not yet marked stable; the data model and budget rules (see open decisions below).

## Stable designs

| Screen | Status | Canvas boards (artifact "Pro Expense — Finance Tracker Design", page "Home (stable)") |
|--------|--------|------------------------------------------------------------------------------|
| Home | STABLE, ready for implementation (2026-12-05) | "Home · over safe pace (base)", "Home · on pace", "Home · why over", "Home · over budget" |
| Journal | STABLE, ready for implementation (2026-12-05) | Page "Journal (stable)": "Journal · empty day", "empty today", "empty week", "filtered", "filter, no matches", "search results", "search recent", "search no results" |
| Events | STABLE, ready for implementation (2026-12-05) | Page "Events (stable)": ring grid list, hero ring detail, daily bars detail, create (quick sheet and full form), empty (templates and ghost ring), over budget (ring and bars), closed (recap and bars) |
| More | STABLE, ready for implementation (2026-12-05) | Page "More (stable)": 3 switches (PIN lock, Drive sync, Notifications; all Off by default), 6 tool tiles (Reports, Debt tracker, Shared costs, Events, Categories, Import and export), 4 preferences (Currency, Monthly budget, Language, Theme) |

Home design, as approved:
- Header band (tint) with greeting and notifications bell.
- Ring card: budget used %, "safe to spend" per day, left of budget and days to go.
- Week chart (M–S): today highlighted, tappable days; the selected day gets a caption (date, total, entries) and a pace bar below the chart.
- Pace bar states: over (amber, "$X over your $Y/day safe pace"), on pace (green), over-budget month (full red ring, "$X over").
- "Why over" variant: biggest entry called out ("Groceries $42.00 is 67% of today") and the day list sorted biggest-first.
- Quick access row (Goals, Reports, Debt, Split) and the selected day's entries below; bottom nav with centre Add button.

Journal design, as approved:
- Tint header with month context and two 44dp buttons: search and date picker; search replaces the header with a focused field and Cancel; empty field shows recent searches (removable, clear all) and category suggestions; typing shows scope chips (category, month), "N results for ‘q’" with total, day-grouped results with highlighted matches; no matches shows a clear-search empty state.
- Week strip card (prev/next week, day cells with a dot where entries exist, selected day filled) above the day-grouped entry list.
- Category chip row (44dp, fade at the right edge) filters entries; the strip's dots follow the filter; list header shows the filter total with "Clear filter".
- Empty states: empty past day (add entry for that date), empty today (add plus one-tap "Log again" chips), empty week (add, or jump to last entry), filter with no matches (clear filter).
- Day totals always match their entries and amounts use two decimals everywhere (the old design showed a wrong Today total and mixed formats).

Events design, as approved: list is the ring grid (L2, 2-column cards with a New event tile); detail keeps the hero ring (D1) and the daily bars (D2); create, empty, over-budget and closed states each have two variants on the page. The variants were all kept when marked stable, so implementation must pick one per state or follow the page order. Sample data: Bali Trip $760 of $2,000 (38%), Birthday party $445 of $400 (111%).

Open Events decisions: one detail layout (D1 vs D2 or merged); create as sheet vs full form; how event spend per day is tracked for the bars.

Open Journal decisions: how text search combines with an active category filter (proposed: search within the filter, shown as a removable tag); whether the date-range picker stays beside the week strip.

Open product decisions to settle before coding the Home logic: how safe-per-day is calculated; whether an over-pace day changes the safe amount for the remaining days; the data source for the week chart (week vs month totals). Placeholder numbers on the canvas ($130 budget, $80.90 spent, $8/day, 6 days) are not product values.

## Plan

Approved by the user: 2026-12-05 — implement all new and updated screens in 11 phases, starting with Phase 0; implementation model Opus.

Ordered steps, in dependency order. Each phase: previews per state, Roborazzi baselines, `./gradlew verifyAll`, `compose-product-auditor` post-implementation pass, canvas render-and-compare, commit + push.

0. Tokens and shared components — accessible colours (`#0277BD` fill, `#0269A4` text, `#616161` muted, status colours), 12sp text floor, 48dp tap targets (`shared/.../ui/theme`, `ui/design`).
1. Splash (stable wide-line), Onboarding, Profile Setup.
2. Home (stable pace layout) + Home without budget + Monthly budget.
3. Add expense — amount decimals follow currency minor units.
4. Journal (week strip, search, filters, date range, empty states) + Journal Detail.
5. Events (ring grid list, detail, create, empty, over, closed).
6. Debt tracker.
7. Shared costs (+ empty history).
8. Categories (+ delete confirm) and Reports (week/month, month selector).
9. More (toggles first, sync syncing/failed, import progress/error, export error).
10. PIN (setup, entry, wrong, locked, forgot, verify before change/disable, reset app).

Open product questions use the documented defaults until the user answers: safe-per-day = left ÷ days remaining after today, recomputed live; Events detail = D1 hero ring with daily bars below; PIN length 4; split save semantics as REQ-SHC-1 default.

## Design and decisions

| Decision | Choice | Alternatives rejected and why |
|----------|--------|-------------------------------|
| Tab headers (Journal, Events, More) | Shared `ProTintHeader` + `proHeaderTint` + `ProHeaderCircleButton` in `ui/design` | Per-screen copies — three screens use the same header |
| Journal week strip | Picking a day sets the existing date range to (UTC midnight, same midnight) via `JournalWeek.toggle` | New filter state — the range already drives the query and the date-range sheet |
| Journal strip and chips with rows | Rendered as the first list item, so they scroll away | Fixed above the list — the auditor found the list squeezed to ~0 in landscape and at 200% text |
| Event list | 2-column ring grid with an Active/Past/All filter and a dashed "New event" tile | Old status chips and header "New" pill — replaced by the canvas layout |
| Ring label at large text | `ProPercentRing` grows to the label's diagonal | Fixed size — the label spilled out of the ring at 200% |
| More tools | 3-column tile grid; 2 columns at ≥150% text | Always 3 — names broke mid-word at 200% |
| Reports week | 7 day bars when the period is exactly 7 days (`expenseTotalsPerDay`) | Donut for every period — canvas shows bars for a week |
| Reports day buckets | Local midnights from Calendar (androidMain) passed to commonMain | Fixed 24h slices — wrong day in DST weeks (fixed in the review auto-resolve pass) |
| Event create | Kept as a bottom sheet | Canvas full-screen create with presets — deviation, left for a follow-up |
| Debt, Shared costs, Categories, PIN | Checked against the canvas; no structural change | Already matched after the Phase 0+1 token pass |

## Files and modules

| Path | Change | Why |
|------|--------|-----|
| | | |

## Story and test traceability

| Story / scenario | Test or check |
|------------------|---------------|
| US-HIS-8 Scenario 4 (pick one day; empty day) | JournalWeekTest (toggle, selectedDay, utcMidnightMillis), `journal_empty_day` screenshot |
| US-HIS-8 Scenario 5 (move between weeks; no future week) | JournalWeekTest (weekStart, shiftWeeks, canGoForward, days) |
| US-REP-4 Scenario 4 (day-by-day bars for a week) | GenerateReportPeriodUseCaseTest `invoke_bucketsExpensesPerDayOfThePeriod`, `invoke_emptyPeriod_hasAZeroForEveryDay` |
| US-EVT duplicate name | EventDuplicateNameTest (now opens the form from the "New event" tile) |

Write `n/a` for changes with no logic or unit-test surface (docs, config, build files).

## Risks and unverified items

- Journal week strip has no per-day "has entries" dots (no data source yet); Event detail has no "By category" bar. Both are canvas deviations.
- Event create stays a bottom sheet (canvas: full screen with presets).

## Full-app pages (2026-12-05)

Canvas pages "All screens" (light) and "All screens (dark)" hold every screen in one place: stable designs replace their old counterparts (Home, Journal, Events, More) and the remaining old screens sit beside them. Boards are prefixed `A-` (light) and `D-` (dark). Old headers on the blue gradient were aligned to the new light band (Home-Empty; Splash keeps its brand gradient). Dark boards are generated from the light ones with one colour map (paper #0D1622, card #18232F, text #F2F6FB), so the old Home dark board is superseded. Dark boards are not yet checked for contrast on every screen. The old Journal main board was the week-strip variant (Journal-B-WeekStrip).
