# REQ-PLN-5 — Connected plans: clearer screens, right numbers, two-way links

> **Service:** `feature:plan` · **Screens:** Plans hub, Event / Trip / Group cost detail (active, over, closed), Plan setup, Shared fund history, Journal expense detail, Friend detail, Home plan header · **Priority:** 🔵 Phase 2
> **Status:** ✅ Implemented · **Amends:** [REQ-PLN-1](REQ-PLN-1.md), [REQ-PLN-2](REQ-PLN-2.md), [REQ-PLN-3](REQ-PLN-3.md), [REQ-PLN-4](REQ-PLN-4.md) · **Builds on:** [Plan core](index.md#plan-core-shared-rules-referenced-by-all-three-prds)

## Summary

Plans hold the right information, but the screens bury it, some numbers are wrong, and a plan is
poorly connected to the expenses and friends it is made of. This change makes each plan answer its
main question first, corrects the money, and lets the user move from a plan to its expenses and
friends and back again.

## Scope

**In scope**
- One detail layout for the three plan types, with the next action always in reach.
- Actions that exist in the rules but not in the app: reopen, raise limit, clear dates, remove a fund entry.
- Correct amounts: cents, currency conversion, real cost of bought items.
- Relations: plan ↔ expense, plan item ↔ expense, plan ↔ friend, fund ↔ People, plan ↔ category, plan ↔ rates.

**Out of scope**
- Splitting bills and settling inside a plan (removed by REQ-PLN-4 S9) · shared editing between devices ·
  notifications about limits · new plan types.

## Current behaviour

Found by reading the code and the committed screenshots; the app was not run.

- **Links:** a linked expense row does nothing when tapped (`EventLinkedExpenseRow` ignores `onClick`), so the group's "Paid from the fund" switch cannot be reached. Journal opens a plan, but back does not return to the expense.
- **Dead ends:** "⋯" does nothing on a closed plan and nothing calls `PlanUseCases.reopen`; with only archived plans the hub shows its empty state and no way to them; Raise limit does not exist.
- **Numbers:** opening and saving an edit drops the cents of limits, item costs and budgets; trip days, pace, categories and the closed recap add raw amounts of different currencies; Home shows a plan's amount with the home currency symbol; a home-currency expense in a foreign-currency plan counts as "no rate".
- **Items:** a bought item shows the expected cost as recorded; deleting its expense leaves the item pointing at it (`clearRecordLink` has no caller).
- **Friends:** a friend's fund money is stored as "they paid me" in People. The ledger applies it to that friend's oldest open loan, so $100 put into a fund can mark a real $40 loan as repaid. Renaming a friend does not rename them in plans; deleting a friend does not check plans.
- **Setup:** dates cannot be left out or cleared; a name used by an archived plan makes Create do nothing, without a message.

## Requirements

### Screens

| ID | Requirement |
|----|-------------|
| R1 | **One layout for every plan detail:** type tile, name, status and dates; a summary card with the plan's main answer; the type's own sections; expenses. **Add expense** is pinned at the bottom of an active plan on every type and never scrolls away. |
| R2 | **The summary answers the main question.** Event: "Left to spend", with bought must-haves and what is still to buy. Trip with a budget and dates: what can be spent a day and the pace. Group cost: what is left of the group budget, with the fund as its own card. Each number appears once in the card. |
| R3 | **Trip days and categories are lists with bars,** not text lines: each trip day with its number of expenses and total against the daily budget, "Before the trip" / "After the trip" when not empty, and By category with or without a budget (T4). |
| R4 | **Over the limit:** the summary reads "Over by $N", with "New expenses add to the overspend." and **Raise limit**, which opens Edit with the limit focused (PC4). |
| R5 | **Closed plan:** the final result ("$N under" / "$N over" / spent only), "This plan is closed. Reopen it to add or change anything." and **Reopen plan** pinned at the bottom. "⋯" offers Reopen, Archive and Delete (PC7, PC10). No text mentions a 24-hour window. |
| R6 | **Hub:** Archived plans are reachable whenever one exists, also when there are no other plans. Trip cards show the amount per day; every amount is in the plan's currency. |
| R7 | **Setup:** dates are optional, shown as "Add dates" when absent, with Clear in the picker; editing a plan without dates keeps it without dates. A name used by an archived plan reads "An archived plan already has this name" with **Show it**. A save that fails keeps the entries and says so; it is never silent. |
| R8 | **Same word for the same thing:** "Left", "Spent", "Limit" for events and "Budget" for trips and groups; messages name the plan's own type or say "plan", never "event" for a trip. Sections use one header style. Every string has English, Thai and Burmese. |

### Numbers

| ID | Requirement |
|----|-------------|
| R9 | **Cents survive.** Opening and saving Edit without a change leaves every amount identical. |
| R10 | **One conversion for everything.** Spent, days, pace, categories, recap, hub and Home use the same converted amount in the plan's currency, in both directions between home and foreign currency. The parts always add up to Spent. |
| R11 | **No rate:** an expense without a usable rate shows its original amount and "No rate · Not counted"; the notice "1 expense not counted" has **Add a rate**, which opens a sheet on the plan; the saved rate counts for this plan only and never changes the expense (PC2). |
| R12 | **A bought item shows what was paid** ("Paid $790 · expected $800"); the expected cost shows only when it differs. Section totals use the paid amount for bought items and the expected cost for the rest. |

### Relations

| ID | Requirement |
|----|-------------|
| R13 | **Plan → expense → plan.** Tapping an expense, or the paid amount of an item, opens that expense; back returns to the same plan at the same place. It works for event-only expenses too, which Journal does not list. |
| R14 | **Expense → plan → expense.** The expense detail has a **Part of** card: plan name, what it pays for (the item, or "From the fund"), and what is left. Tapping it opens the plan; back returns to the expense. |
| R15 | **Item ↔ expense stays true.** When an item's expense is deleted, or moved to another plan, the item keeps its tick, loses "Paid", and offers **Record** again. |
| R16 | **Fund money is shared spending, not a repayment.** Money put into a fund never changes what the user and a friend owe each other, and People shows no payment for it. Entries already recorded that way stop counting, so a loan they covered shows as open again. |
| R17 | **Fund history:** every amount put in and paid out, newest first. A paid-out row opens its expense. An amount put in can be removed after a confirmation; "Paid from the fund" can be switched on the expense inside the group. |
| R18 | **Plan ↔ friend.** A friend in a group opens their page in People; that page lists the plans they are in with what they put in. Back returns to where the user came from. |
| R19 | **Renaming a friend renames them in every plan.** A friend who is in a plan cannot be deleted from People; the message names how many plans and keeps the calm wording rules. |
| R20 | **Deleting a category** removes its planned amount from trips; its expenses follow the existing category rule and stay in Spent. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Event, tap "Catering $850", then back | The expense opens; back shows the event at the same scroll position | R13 |
| C2 | Journal, expense → Part of → back | Returns to the expense, then to Journal | R14 |
| C3 | Delete the expense of a bought item | Item stays ticked, no "Paid", Record offered; Spent falls | R15 |
| C4 | Move that expense to another plan | Same as C3 in the first plan; Spent rises in the second | R15 |
| C5 | Limit $1,999.50, open Edit, Save | Limit is still $1,999.50 | R9 |
| C6 | USD trip with a THB expense that has a rate | Days, categories, pace and Spent all use the same converted amount | R10 |
| C7 | THB plan, home currency USD, expense in USD | Shown as "not counted" until the plan has a USD rate; after **Save rate** it is converted to THB and counted; Home shows ฿ for the plan | R10 |
| C8 | An IDR expense with no rate | "1 expense not counted"; Add a rate → save → back: counted, notice gone | R11 |
| C9 | Min owes $40; Min puts $100 in a fund | Min still owes $40; the fund shows $100 | R16 |
| C10 | Existing data where fund money covered a loan | The loan is open again; the fund total is unchanged | R16 |
| C11 | Remove a wrong $100 fund entry | Asks first; the fund falls by $100; Spent unchanged | R17 |
| C12 | Rename Min to "Min Thu"; try to delete Su, who is in one plan | Plans show "Min Thu"; Su stays, with the reason | R19 |
| C13 | Closed plan: Reopen | Active again, with Add expense; nothing else changed | R5 |
| C14 | Event at $445 of $400 → Raise limit to $500 | "Over by $45", then "$55 left" | R4 |
| C15 | The only plan is archived | The hub shows Archived plans (1), which opens the list | R6 |
| C16 | New event without dates; edit its name | Still "No dates" | R7 |
| C17 | New event named like an archived one | Inline message with Show it; nothing typed is lost | R7 |
| C18 | Trip without a budget | Days and By category; no pace, no percent | R3 |
| C19 | Save fails | Stays on the screen with the entries and a message | R7 |

## Non-functional constraints

- Offline, no network call, no new permission; names and amounts are never logged.
- Nothing of a plan, expense or friend is drawn above the PIN lock, on any of the new routes.
- Touch targets of at least 48 dp, text to 200 %, and a text equivalent for every ring and bar (PC14).
- Export, import and sync round-trip every changed row; files written before this change still import.

## Required verification

- Unit tests for R9–R12 and R15–R20, including existing data (C10) and import of an older file.
- State matrix: each transition tested with its in-between states; no empty or zero state flashes while a plan, its expenses or its rates load.
- Navigation: back and system back reach the same target on every new route (C1, C2, R11, R18), also with the PIN lock.
- Roborazzi for each designed state, light and dark, compared with the approved mockups.
- Wording test for the touched keys in English, Thai and Burmese.
- `./gradlew verifyAll`, including the iOS compile.

## Impact

- **Screens:** all plan screens, Journal expense detail, Friend detail, Home plan header, rates · **Modules:** `feature:plan`, `feature:history`, `feature:loan`, `core:domain`, `core:data`, `core:storage`, `app` · **Other requirements:** changes REQ-PLN-3 G6 (fund money owed back) and extends REQ-PLN-4 S8–S9
- **Design:** needed — sample drawn with two options · approved option: **A** — one page, next action pinned (canvas "Pro Expense — Connected plans (REQ-PLN-5)")
- **Stage 3 (technical design):** needed — repository contracts, stored data and money handling change, and several features are involved

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| "Relations" means how plans connect to expenses, items, friends, funds, categories and rates, both stored data and navigation | the request; plan core PC2, PC12 |
| Fund money creates no loan, because groups no longer split or settle | REQ-PLN-4 S9 |
| The three plan types, icons and setup flow stay as they are | REQ-PLN-4 S1, S11 |
| Three latest expenses with See all on the detail | REQ-PLN-1 E7 |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Fund money already recorded as a repayment in People: correct it? | Yes, automatically. The affected loan shows as open again. |
| May a friend who is in a plan be deleted from People? | No, the same as a friend with loans today. |
| Deliver in one PR or several? | One PR, built in this order: numbers, relations, screens. |
