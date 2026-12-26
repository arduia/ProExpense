# REQ-HOME-5 — Week chart

> **Service:** `app` (Home), `feature:reports`, shared design system · **Screens:** Home (week card), Reports (Week) · **Priority:** 🟡 Should
> **Status:** ✅ Implemented — approved by the requester

## Problem

A person who glances at the week card sees which day was the biggest, but not whether the week is going well: there is no average, no scale and no comparison, and the week's total is the smallest text on the card. The card needs to answer "how is my week?" at a glance, with details on touch.

## Summary

The week card on Home shows the average per day, the change from the week before, a bar for each day and the week's main categories. Days and categories filter each other by touch, with light vibration. A menu lists every week with its total. Reports uses the same bars.

## Scope

**In scope**
- Home week card: week menu, average, comparison, bars, category strip, category filter, sliding, vibration
- Week view in Reports: the same bars and sliding

**Out of scope**
- Insights about other currencies, shared costs or income; the Journal week strip; month charts; the phone home-screen widget; budgets and forecasts; new data

## Current behaviour

- `HomeWeekCard.kt`: range label with ‹ ›, week total in small text, bars up to 64dp, value on the selected day only, swipe moves one day (REQ-HOME-2 R13–R21).
- `ReportsWeekCard.kt`: a second drawing of the same bars; tapping selects a day; a sideways swipe changes the period (REQ-UI-3 R4).
- The average per day is calculated for Reports but not shown in its Week view.

## Requirements

**What the card shows**

| ID | Requirement |
|----|-------------|
| R1 | The card shall show the average per day as its largest text: the week's expenses ÷ 7, or ÷ the days up to and including today for the current week, rounded down to the cent. *(REQ-MORE-4)* The week and its days so far count from the chosen first day. |
| R2 | Below it: "{total} spent", then the difference from the week before as "{amount} more than" or "less than the week before", or "same as the week before". For the current week, the comparison covers the same number of days of the week before: "less than by Thu last week". It is left out when no entry exists before the shown week. *(REQ-MORE-4)* The week before starts on the same chosen day. |
| R3 | Each day up to today shall have a bar from zero, scaled to the week's biggest day, with its amount above it, rounded to the nearest whole unit: "$36". Over 0 and under 1 shows "<$1". An amount that does not fit takes the short form of REQ-HOME-2 R18, rounded down: "$13.7K". |
| R4 | A past day without spending shall show a 2dp mark and no amount. A day after today shall show only its letter. |
| R5 | The strip shall show up to three categories, largest first, and **Other** for the rest. With only one category there is no strip and no category can be chosen. The user's own "Other" category always counts in Other. Equal amounts are ordered by name. |
| R6 | Each category shall show its name on one line, cut with "…" when too long, and its amount, shortened as in R3 when it does not fit. |
| R7 | Only expenses count, in the home currency, by the same rules as Home and Reports today. Event-only expenses are left out. The card's total shall equal the Reports total for the same week. |

**Touch**

| ID | Requirement |
|----|-------------|
| R8 | Sliding sideways on the bars shall select the day under the finger. The headline shows that day's amount and date, the line below its distance from the average ("$10.15 above the average", or "Nothing spent"), the strip and amounts that day's categories. Days after today are ignored. |
| R9 | On lifting, the headline and strip return to the week; the day stays selected and shows in the last row. A tap selects the day in the same way. |
| R10 | A vertical movement that starts on the bars shall scroll the page and select nothing. |
| R11 | Holding a day still shall only show the values of R8; lifting selects that day. The card does not add entries: holding opens nothing. |
| R12 | Tapping a category, on the strip or its name, shall show only its amounts on the bars, at the week's scale; the headline shows its total, share of the week and average per day; the last row its biggest expense, amount and day. Other can be chosen too. |
| R13 | Tapping the category again, or its ✕ button beside the headline, shall show everything again. |
| R14 | With a category chosen, sliding shall show that category's amount on the day and "of {day total} that day". |
| R15 | The last row shall open the day in Journal (REQ-HOME-2 R17) or, with a category chosen, its biggest expense. The expense is named by its note, else its category; a loan or split as "Loan" or "Split", without a person's name. |

**Weeks**

| ID | Requirement |
|----|-------------|
| R16 | The week's name shall open a menu of all weeks from the current one back to the week of the first entry, each with its total, weeks without spending included. *(REQ-MORE-4)* All listed weeks start on the chosen day. |
| R17 | Choosing a week shall show it with the same weekday selected; choosing This week selects today. The chosen category stays if the new week shows it, else everything is shown. |
| R18 | The menu shall close when a week is chosen, on a tap outside, on back, and when the app locks. |

**Feel**

| ID | Requirement |
|----|-------------|
| R19 | One light tick when the selected day, category or week changes; the long-press vibration when Add opens; nothing at any other moment. It follows the phone's touch feedback setting. |
| R20 | Bars grow from zero when a week appears and move to new heights on a change (about 300 ms). With reduced motion every change is immediate. |
| R21 | Every gesture shall have another route: each day is a button that states its date, amount and entries, with the actions Add entry, Previous day and Next day; each category is a switch that states its amount and share. In right-to-left layouts everything is mirrored. |
| R22 | At 200% text nothing shall be cut or overlap: categories become a list, the last row wraps, bar amounts grow up to 150%. |

**Reports**

| ID | Requirement |
|----|-------------|
| R23 | The Week view in Reports shall use the same bars, sliding, tap, colours and vibration. Its headline is the week's total with the average below it. It has no strip, no menu and no hold to add. A sideways swipe outside the bars still changes the period. |

**Changes to existing requirements:** REQ-HOME-2 R13 (sliding replaces the one-day swipe; the week no longer changes by swipe), R14 (menu replaces ‹ › and the This week pill), R18 (amount on every bar) · REQ-UI-3 R2 and R8 (the pill stays in Journal and Reports only), R4 (bars respond to sliding) · REQ-HOME-4 R19 (refers to the new rules).

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Last week, $177.50 spent, $159.30 the week before | $25.35 a day; "$177.50 spent · $18.20 more than the week before" | R1, R2 |
| C2 | Thursday, $76.80 so far; $88.80 by Thursday last week | $19.20 a day; "$12 less than by Thu last week" | R1, R2 |
| C3 | First entry ever today, $12, Monday | "$12 a day · $12 spent", no comparison, no strip | R2, R5 |
| C4 | Past week without entries | $0, "Nothing logged this week", flat marks, "No entries" | R4, R5 |
| C5 | Slide from Tuesday to Saturday | Four changes of day, four ticks; "$35.50 · $10.15 above the average"; on lifting, $25.35 returns and Saturday stays | R8, R9, R19 |
| C6 | Slide past today | Today stays selected, no tick | R8 |
| C7 | Scroll the page starting on a bar | The page scrolls; the selected day is unchanged | R10 |
| C8 | Hold Wednesday, then lift | Wednesday's values show; nothing opens; Wednesday is selected | R11 |
| C9 | Tap Fun | $46, 26% of the week, $6.57 a day; bars only on Friday and Saturday; "Biggest: Concert ticket" | R12 |
| C10 | Fun chosen, slide to Friday | "$28 Fun · Fri, of $41 that day" | R14 |
| C11 | Food chosen, choose a week where Food is shown; then one where it is not | Food stays; then everything is shown | R17 |
| C12 | Four categories, the smallest $15 | Four names, no Other | R5 |
| C13 | The user's own "Other" is the largest category | It counts in Other, last on the strip | R5 |
| C14 | Rent of $850 on Tuesday, small amounts elsewhere | Rent's bar is full height; the others are low with readable amounts | R3 |
| C15 | $999,999,999.99 on one day | "$999.9M" on the bar, the full amount in the last row | R3, R6 |
| C16 | The biggest expense is a loan to Dewi | "Biggest: Loan" | R15 |
| C17 | Menu open, the app locks | The menu closes; nothing shows over the PIN screen | R18 |
| C18 | First entry three weeks ago | Four rows in the menu, the last one the first entry's week | R16 |
| C19 | An entry is deleted in Journal | Bars, strip, headline and menu total follow | R7 |
| C20 | The only entry of the chosen category is deleted | Everything is shown again | R13, R17 |
| C21 | Reports, slide on the bars, then swipe on the list below | Days change; then the period changes | R23 |
| C22 | Same week on Home and in Reports | Same total and average | R1, R7, R23 |
| C23 | Text at 200%; right-to-left; screen reader | Categories in a list; mirrored; every action has a button or action | R21, R22 |
| C24 | Entries still loading | Placeholder, never $0 | R1 |
| C25 | Reduced motion on, choose another week | The new bars appear at once, with the light tick | R19, R20 |

## Wording

| Text | What it should mean to the user |
|------|--------------------------------|
| "a day" | The average, without the word "average" as jargon |
| "more than" / "less than the week before" | A plain fact; no praise, no blame, no colour |
| "Nothing spent" / "Nothing logged this week" | Calm; not a fault |
| "Biggest: {name}" | The one expense that explains the category |
| "Other" | Existing word in Reports |

Thai and Burmese are written when the work is built and need a native speaker's review.

## Non-functional constraints

- Offline; no network call, permission, stored data or library added.
- Rules in shared code that also builds for iOS.
- The selected day follows the finger without visible delay with 10,000 entries.

## Security considerations

- The week menu floats above the page and must close when the app locks.
- No new stored data, network call, permission or library; export and import unchanged.
- No names of people on the card; nothing written to logs or notifications.

## Required verification

- Unit tests for R1–R7, R16, R17; one test that Home and Reports agree (C22).
- Gesture tests for R8–R15 and R23, including scrolling past the chart (C7) and right-to-left.
- A screenshot test per designed state, light and dark, with touch targets checked.
- Every transition in the state matrix, recording the states in between.
- The menu closed by the lock (C17).
- By hand on a real phone: the feel and strength of the vibration, on Android 14 or later and on an older version.

## Impact

- **Modules:** `core:domain`, `shared`, `app`, `feature:reports` · **Other requirements:** REQ-HOME-2, REQ-HOME-4, REQ-UI-3
- **New user story:** US-HOME-13 (week chart); US-HOME-2 and US-REP-4 updated

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| A shared cost is saved as its full total under one fixed category | `SqlDelightSharedCostRepository.toFinanceRecord` |
| Reports rounds its average down | `GenerateReportPeriodUseCase` |
| A rest shows the hint after 120 ms | the gesture REQ-HOME-2 R18 used |
| Entries dated after today are not expected; if imported, they count from their day on | Date picker accepts a latest date |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Shared costs count in full, under Shopping, on Home and in Reports. Should they count only the user's part? | Not in this work; it affects every total in the app and deserves its own requirement |
| Should the persona insights come back later? | Yes, as a separate step, once the new card has been used |
