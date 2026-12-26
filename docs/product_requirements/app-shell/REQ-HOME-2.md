# REQ-HOME-2 — Home shows a safe daily pace, a week chart and a "why over" view

> **Service:** `app` (Home) · **Screens:** 03 Home (4 states: over pace, on pace, why over, over budget) · **Priority:** 🔴 Must
> **Status:** 📝 Draft — derived from the stable canvas design (2026-12-05); awaiting review
> **Amended 2026-12-06 (✅ approved, ✅ implemented on `feature/home-week-card-ux`, TD-HOME-3):** R13–R21 — interactive week card (swipe, week navigation, long-press add, open in Journal, touch value, haptics); approved at pipeline stage 1, with Q10–Q12 settled at the stage 3 review (TD-HOME-3)
> **Builds on:** REQ-HOME-1 (bell → Notifications), US-HOME-1…4, US-MORE-2 (monthly budget)

> **Amended by REQ-HOME-5:** sliding replaces the one-day swipe and no longer changes the week (R13); a week menu replaces ‹ › and the This week pill (R14); every bar shows its amount (R18); holding a day on Home no longer adds an entry (R16).

## Summary

Home answers one question at a glance: *"Am I on track this month?"* A ring card shows budget used and
a **safe-to-spend per day** figure; a week chart lets the user inspect any day of the week and see
whether that day was over or on the daily safe pace; the selected day's entries sit below. When the
user is over pace, a "why" view calls out the biggest entry. Without a monthly budget, Home keeps its
existing spending-only header (US-HOME-1 S1).

## Scope

**In scope**
- Header band: weekday + date, greeting with profile name, notifications bell (REQ-HOME-1).
- Ring card with two states: budget set (percent used, safe-to-spend/day, left of budget, days to go) and
  over budget (full ring, "Over budget", amount over).
- Week chart (Mon–Sun) with today highlighted, tappable days, a caption for the selected day
  (date, total, entry count) and a pace line under it.
- "Why over" view: the biggest entry of the selected day and the day's list sorted biggest-first.
- Quick-access tiles (Goals, Reports, Loan, Split) and the selected day's entries list.
- Fresh-user empty state (already in US-HOME-3; its header is restyled to the same band).

**Out of scope**
- Changing how the monthly budget is set (US-MORE-2) or any new budget type (weekly, per category).
- Forecasts, streaks, notifications about pace (post-MVP; REQ-NOTIF-1 forbids producers).
- Multi-currency totals beyond the home-currency conversion already stored per entry.

## Current behaviour

- Header reflects usage pattern only; there is no safe-to-spend figure, week chart or pace line
  (US-HOME-1). Recents are a flat day-grouped list (US-HOME-2).
- Quick-access tiles exist (US-HOME-4); the Split tile opens New Split directly
  (REQUIREMENTS-SYNC-2026-07-12).

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | When a monthly budget is set, the ring card shall show: percent of budget used (rounded to a whole percent, capped at 100 for the ring fill), **Safe to spend** per day, "**$left** left of **$budget**" and "**N days to go**". |
| R2 | **Safe to spend per day** = max(0, budget − spent this month) ÷ days remaining after today, shown to whole currency units (rounded down); with 0 days remaining it shows the whole amount left. *(proposed default — see Q1)* |
| R3 | When spent > budget the ring shall be full in the over state and the card shall show "Over budget", the overspend amount and "$spent of $budget"; Safe to spend is not shown. |
| R4 | When no monthly budget is set the card shall show total spent for the month only (no ring, no safe pace, no percent). |
| R5 | The week chart shall show Monday–Sunday of the current week (week start follows the device locale *(Q3)*), one bar per day scaled to the week's largest day; today is highlighted; days after today are empty and not tappable. *(REQ-MORE-4)* The week starts on the day chosen in More, else on the region's. |
| R6 | Tapping a day selects it (default: today); the caption below shows the day's date, total and entry count ("1 entry" / "N entries"). Tapping the selected day again keeps it selected. |
| R7 | Under the caption a pace line compares the selected day's total with the safe pace: **over** ("$X over your $Y/day safe pace", amber), **on pace** (total ≤ safe pace: "Right on your $Y/day safe pace", green). With no budget or no safe pace the pace line is hidden. |
| R8 | For a day over pace, a "why" affordance shall expand a callout naming the day's biggest entry — "{note or category} {amount} is {n}% of today" — and re-sort that day's list biggest-first with a "Biggest first" label. Collapsing restores time order. |
| R9 | The entries list below shall show the selected day's entries (note or category, category, time, signed amount), most recent first; an empty selected day shows "Nothing logged" with an add action *(wording as Journal empty day, REQ-HIS-1 R11)*; the add action opens Quick log dated the selected day, by the same date rule as R16 *(amended 2026-12-06, Q10)*. |
| R10 | Every amount on Home shall use the home currency's minor units (or whole units only where R1/R2 say so) in the home currency, and a day's total shall equal the sum of its listed entries. |
| R11 | Quick-access tiles shall keep their destinations: Events, Reports, Loan list, Split → New Split; Events opens the event budget tracker. |
| R12 | Editing, adding or deleting an entry from any screen shall update the ring, week chart, pace line and list without a manual refresh. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Budget $130, spent $80.90, today May 25, 6 days left | 62%; Safe to spend $8/day; "$49 left of $130" | R1, R2 |
| C2 | Selected day May 25 total $62.90, safe pace $8 | "$54.90 over your $8/day safe pace" (amber) | R7 |
| C3 | Selected day May 24 total $8.00, safe pace $8 | "Right on your $8/day safe pace" (green) | R7 |
| C4 | Over day, tap "why" | Callout "Groceries $42.00 is 67% of today"; list biggest-first | R8 |
| C5 | Budget $75, spent $80.90 | Full ring, "Over budget $5.90 over", "$80.90 of $75"; no safe pace | R3 |
| C6 | No budget set | Total spent only; no ring, pace line or percent | R4 |
| C7 | Last day of the month (0 days remaining) | Safe to spend = whole amount left | R2 |
| C8 | Tap a future day | Nothing happens | R5 |
| C9 | Selected day has 1 entry | Caption reads "1 entry" | R6 |
| C10 | Delete an entry from Journal, return to Home | Totals, chart and pace update | R12 |
| C11 | Spent exactly equals budget | 100% ring, "Over budget" not shown; safe to spend $0 | R1, R3 |

## Interactive week card (amendment, approved 2026-12-06)

Intent: make the week card something the user *drives* — move through days and weeks with a thumb,
add an entry for a day without leaving Home, see a day's number the moment it is touched, and jump to
that day in Journal. The rules R1–R12 above stay as they are unless a row below says otherwise.

| ID | Requirement |
|----|-------------|
| R13 | **Swipe between days.** A horizontal swipe on the card's bar area moves the selection to the previous (swipe toward the start side) or next day, never onto a day after today. Swiping before the first day of the displayed week shows the previous week with its last day selected; swiping after today in the current week does nothing. In right-to-left layouts the direction is mirrored. Vertical scrolling of Home is not affected. |
| R14 | **Week navigation.** The card header carries previous (‹) and next (›) week controls. The label reads "This week" for the current week, otherwise the date range ("MAY 18 – 24"). › is disabled on the current week; ‹ is disabled at the week containing the oldest record (the current week when there are no records). While another week is shown, a **This week** pill returns to the current week and selects today. The header total is the displayed week's total. Chevrons keep the same weekday position, clamped to the last selectable day. |
| R15 | **Past weeks.** A past week shows its bars, caption, entries and total from recorded entries. The pace line and the "why" callout appear only for the current week, because safe-to-spend is a current-month figure (R2). |
| R16 | **Long-press to add.** Holding a selectable day for the system long-press time opens Quick log with the entry's date set to that day (that date at the current time of day; today = now) and a long-press haptic. Days after today do nothing. Saving or dismissing returns to Home with the same week and day selected; a saved entry updates bars, caption, totals and list (R12). |
| R17 | **Open the day in Journal.** The day caption row is a button ("Wed · May 25 ›"). Tapping it opens Journal showing only that day, the same state as picking that day in Journal's week strip; that day filter is cleared when the user leaves Journal for another tab (Q11). Back (system and on-screen) returns to Home with its week and day selection kept; Home stays the root (tab → Home → exit). |
| R18 | **Value on touch.** The selected day's bar shows its total as a label above the bar; pressing any selectable day shows that day's label (and, until the long-press fires, the hint "hold to add") while the finger is down. A label that cannot fit one line over its cell is abbreviated — whole units first ("$62"), then a short form ("$1.2K", "$999.9M", rounded down) — and stays centred over its cell, kept inside the card; the full amount stays in the caption. The label appears after about 120 ms of holding, so a quick tap only selects (Q12). |
| R19 | **Motion.** Bars grow from the baseline when the card first appears and when the displayed week changes (about 300 ms); the selected fill transitions with the selection. With reduce-motion on, every change applies immediately. Motion values come from `ProExpenseTheme.motion`. |
| R20 | **Haptics.** A light tick when the selected day changes by swipe or tap; the long-press haptic of R16. Both follow the system touch-feedback setting. |
| R21 | **Accessibility.** Every gesture has a non-gesture route: swipe ↔ tapping a day, the week controls, and accessibility actions "Previous day" / "Next day"; long-press ↔ an accessibility action "Add entry on {date}" on each day (an empty day also keeps its Add action, R9); the caption row is a button named "Open {date} in Journal". Labels do not collide at 200% font scale. |

### Cases (amendment)

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C12 | Wed selected (today), swipe toward the start | Tue selected; caption, list and pace follow; tick haptic | R13, R20 |
| C13 | Wed selected (today), swipe toward the end | Nothing (Thu is a future day) | R13 |
| C14 | Monday of the current week selected, swipe toward the start | Previous week shown, its last day selected, header reads the range, no pace line | R13, R14, R15 |
| C15 | Current week | › is disabled; ‹ opens the previous week; no This week pill | R14 |
| C16 | Previous week shown, tap **This week** | Current week, today selected | R14 |
| C17 | Week containing the oldest record shown | ‹ disabled | R14 |
| C18 | Past day with entries | Bars, caption, total and entries shown; no pace line, no "why" | R15 |
| C19 | Long-press Tue (past day of the current week) | Quick log opens dated Tue; save → Tue's bar, total and list update; Home still on Tue | R16, R12 |
| C20 | Long-press a day after today | Nothing happens | R16 |
| C21 | Tap the caption row of Tue | Journal opens filtered to Tue; back returns to Home on Tue | R17 |
| C22 | Press and hold Tue without releasing | Label with Tue's total and "hold to add" shows; long-press then opens Quick log | R16, R18 |
| C23 | Reduce motion on, change week | New week appears without animation; state correct | R19 |
| C24 | TalkBack on | Previous/Next day and Add entry actions are offered; caption row announced as a button | R21 |
| C25 | RTL, 200% font | Swipe direction mirrored; header and caption row wrap without overlap | R13, R21 |
| C26 | Delete an entry in Journal, return to Home on a past week | That week's bars and totals reflect it | R12, R15 |
| C27 | Past day with no entries selected, tap the empty-day Add | Quick log opens dated that day | R9, R16 |
| C28 | Selected day total $999,999,999.99 | Value label "$999.9M" centred over the day inside the card; caption shows the full amount | R18 |

### Required verification (amendment)

- Unit tests (`app`, JVM): week building for an offset (bounds, totals, no pace for past weeks, oldest-week limit), the selection/week reducer for swipe, chevron and This week (C12–C18), the Quick log start date (C19).
- Compose UI tests: swipe, long-press, caption tap, disabled future day (C12–C14, C19–C22); Home → Journal day → back wiring (C21); touch-target and sibling-size bounds for the header controls.
- Roborazzi baselines for the new states: current week with value label, past week, large font, dark, RTL.
- `compose-product-auditor` post-implementation pass; navigation back-stack and shared-component checks.
- `./gradlew verifyAll` green, including `verifyIosCompat`.
- Manual at the audit: haptic feel and gesture feel on a device.

## Added states (design review round 2)

| ID | Requirement |
|---|---|
| A1 | With no monthly budget set, Home shows only the month's spend and a **Set a monthly budget** card; no ring, safe-per-day or pace line appears. The card carries no badge or notification and can be ignored. |
| A2 | **Monthly budget** takes one amount in the home currency (minor units, ≤ 999,999,999.99); Save is disabled at 0; clearing the amount and saving removes the budget and returns Home to A1. |

### Dismissible budget invitation (feature enhancements)

| ID | Requirement |
|---|---|
| A3 | The **Set a monthly budget** card (A1) shall carry a close (×) control at its top-right corner with an accessible name ("Dismiss"); the touch target is at least 48 dp. |
| A4 | Tapping × shall hide the card and replace it with a **single-line** invitation under the month total — "+ Set a monthly budget" as a text action, no card, no button, body-size type. Tapping the line opens the same monthly-budget editor as the card's *Set budget* button. |
| A5 | The dismissal shall persist on the device (survives restart) and is never synced or exported; it is not cleared when the budget is later set or removed — a user who removes the budget sees the single line, not the card. |
| A6 | The card and the single line are shown only when Home is loaded, a month total is shown and the user has logged at least one entry; first run (no entries) shows neither (REQ-HOME-2 R4 first-run rule is unchanged). Setting a budget replaces either with the ring card (R1). |

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C13 | No budget, card not dismissed, entries exist | Card with title, body, *Set budget* and × | A1, A3 |
| C14 | Tap × on the card | Card gone; single line "+ Set a monthly budget" under the total; week chart moves up | A4 |
| C15 | Tap the single line | Monthly-budget editor opens | A4 |
| C16 | Dismiss, restart the app | Single line shown, card not | A5 |
| C17 | Dismissed, then a budget is set | Ring card replaces the line | A6, R1 |
| C18 | Dismissed, then the budget is cleared (A2) | Single line shown again, not the card | A5 |
| C19 | First run, no entries | Neither card nor line | A6 |

## Open questions

- **Q1 Safe-per-day formula.** Proposed: (budget − spent) ÷ days after today. Alternative: include today and re-spread. Does an over-pace *today* lower tomorrow's safe amount? Proposed default: yes, it is recomputed live from "left ÷ days remaining".
- **Q2 Week chart source.** The canvas shows "This week $80.90", equal to the month total (placeholder). Proposed: the chart's header total is the **week's** spend; the ring card keeps the month.
- **Q3 Week start.** Canvas shows Monday-first. Proposed: follow the device locale, default Monday.
- **Q4 "Goals" tile naming.** *Resolved:* the tile and the screen are both named **Events**.
- **Q5 Placeholder numbers** ($130 budget, $80.90 spent, $8/day, 6 days) are not product values.
