# TD-HOME-5 — Home for each kind of user

> **Service:** `app` (Home) · **Requirements:** REQ-HOME-4, with amendment A1 · **Screens:** 27 (Home, Debt sheet, Customize Home, Quick access), 18 Friends
> **Status:** ✅ Implemented · **Review:** full

## Scope

R1–R28 and C1–C33 of REQ-HOME-4, in two steps on one branch: step 1 is R1–R19 and R25–R28, step 2 is R20–R24. Not covered: everything the requirement lists as out of scope.

## Solution per requirement

| Requirement | Solution | Where |
|-------------|----------|-------|
| R1, R4, R27, R28 main card, loading, error | `HomeCard`, a sealed model with `Loading` and `Error`, built once from settled inputs | `app` `HomeModel.kt` |
| R2, R3 running plans | `RunningPlans.of(summaries, lastExpenseDays, today)` | `feature:plan` commonMain |
| R5–R7 plan figures, Add currency | `PlanHomeFigures`; reuses `canSpendPerDayCents`, `computeTripOverview`, `summarize`; `nextExpenseCurrency(plan, linked)` | `feature:plan` commonMain |
| R8, R11–R13 month | `SafeToSpend.of(...)` replaces `SpendPace.month`; `BudgetAlert` stays | `core:domain` commonMain |
| R9, R15 usual day | `UsualDay.of(dailyTotals)` | `core:domain` commonMain |
| R10, R14 bills | `BillsToPay.of(rules, monthEnd, homeCurrency)` walks `RepeatSchedule.nextAfter` | `core:domain` commonMain |
| R16–R19 sections | one lazy item per section, in the order of `HomeLayout` | `app` `HomeScreen.kt` |
| R20–R24 customizing | `HomeLayout` (pure rules) and `HomeLayoutStore` (preferences) | `core:domain` commonMain; `app` |
| R25 sheets | `LedgerSummary.of(ledger, source)` | `core:domain` commonMain; `app` sheets |
| R26 dot, reminder line | `LoanNudge.late(...)` returns all late loans; opened ones are remembered by ID | `core:domain`; `app`; `feature:loan` Friends |

## New dependencies

No new dependency. Compose, Koin, kotlinx-datetime and the project's reorder helper cover it.

## Current state

- `ExpenseApp.kt` (1,723 lines) collects every flow and builds `HomeUiState` inline. Plans, debts and records fall back to `emptyList()`, so "not loaded" and "none" look the same.
- The budget is read once (`ExpenseApp.kt:377`). A read error is ignored and `monthlyBudgetLoaded` still turns true, so a failed read looks like "no budget".
- `HomeScreen.kt` puts all sections in one `header` item, then a `day` item. `SpendPace.month` knows nothing about bills.
- `QuickAccessPrefs` keeps `tile_order` in `quick_access_prefs` and drops unknown names.
- The quick access sheet is composed **outside** the `gate.allowsHomeOverlays()` block (`ExpenseApp.kt:1316`); the toasts and dialogs are inside it.
- `Plan` has one currency; `tripCurrency` always equals it (`PlanUseCases.kt`). A group cost has a group budget and no personal share (REQ-PLN-4 S5, S8).

## Technical challenges

| # | Challenge | Why it is hard here | Requirement |
|---|-----------|---------------------|-------------|
| 1 | One correct card from six sources | flows arrive one by one; a wrong first card would flash | R1, R4, R27, R28 |
| 2 | Bills to pay | rules store only the next due date; overdue months and the 31st must count correctly | R10, R14 |
| 3 | Order, hidden sections and shortcuts | today's saved order must survive; bad data must not break Home | R20–R24 |
| 4 | Debt and Split answers over Home | one person can owe and be owed, in two currencies; nothing may show above the lock | R25 |
| 5 | A dot that clears and comes back only for another loan | "late" is computed and nothing records what was seen | R26 |

## Options

**1 — building the card**

| Criterion | A — pure model builder | B — new `HomeViewModel` | C — extend the inline code |
|---|---|---|---|
| Architecture fit | rules leave `ExpenseApp`; the flows stay there, like the other tabs | matches the target pattern | grows a 1,700-line file |
| iOS | rules in `commonMain` | same | rules stay in Android code |
| Product principles | equal | equal | equal |
| Blast radius | Home only | also moves capture, delete, undo and week state | Home only |
| Risk, reversibility | low | high: 5 working flows rewired | false states stay likely |
| Testability | plain unit tests | needs flow tests for everything | needs Compose tests |
| Effort | medium | large | small |

**Recommended:** A. **Rejected:** B, a rewrite the requirement does not ask for, and possible later on top of A; C, it keeps "not loaded" equal to "none".

**2 — bills to pay**

| Criterion | A — compute from the rules | B — store upcoming bills in a table |
|---|---|---|
| Architecture fit | pure function on existing data | new table and sync |
| iOS | shared | shared |
| Product principles | same | same |
| Blast radius | none outside Home | database migration, export format |
| Risk, reversibility | none to undo | stale rows give wrong money |
| Testability | direct | needs database tests |
| Effort | small | medium |

**Recommended:** A. **Rejected:** B, a second copy of the truth.

**3 — saving the layout**

| Criterion | A — the existing preferences file | B — database table | C — DataStore |
|---|---|---|---|
| Architecture fit | same place as today's order | layout is not user data | second preferences system |
| iOS | rules shared, storage per platform | shared | shared |
| Product principles | not exported, as required | would need an export decision | same as A |
| Blast radius | two new keys | migration | new dependency |
| Risk, reversibility | old order read as it is | irreversible step | order must be migrated |
| Testability | existing test pattern | database tests | new pattern |
| Effort | small | medium | medium |

**Recommended:** A. **Rejected:** B and C, both add a migration for no gain.

**4 — sheet figures**

| Criterion | A — summary of `PersonLedger` | B — the Debt and Split screens' own lists |
|---|---|---|
| Architecture fit | one source, same as Friends | two sources in two features |
| iOS | shared | mixed |
| Product principles | equal | equal |
| Blast radius | none | both features |
| Risk, reversibility | part payments are counted | the Debt list ignores part payments |
| Testability | direct | harder |
| Effort | small | medium |

**Recommended:** A. **Rejected:** B, a part payment would make Home and Friends disagree.

**5 — remembering the dot**

| Criterion | A — IDs of late loans already seen | B — time the sheet was last opened |
|---|---|---|
| Architecture fit | one preference | one preference |
| iOS | rule shared | rule shared |
| Product principles | no name or amount stored | same |
| Blast radius | none | none |
| Risk, reversibility | exact | a loan late by a moved due date is missed |
| Testability | direct | needs clock cases |
| Effort | small | small |

**Recommended:** A. **Rejected:** B, it cannot tell which loan was seen.

## Chosen design

- **Module impact, in order:** `core:domain` → `feature:plan` → `feature:loan`, `feature:history` (one entry parameter each) → `shared` (components) → `app`.
- **Contracts:** no repository contract changes. Entry points gain defaulted parameters: `DebtOverlay(startWithAdd: Boolean = false)`, `JournalTabState.openSearch()`.
- **Data:** amounts stay integer ×100. A foreign bill is counted by number, never converted. Plan money goes through `PlanConverter`; expenses without a rate are left out and the plan page says so, as today.
- **Money rules:**
  - `BillsToPay.of`: for each active rule in the home currency, start at `nextDueEpochDay` and step with `nextAfter` while the date is on or before the month's end. `otherCurrencyBills` counts rules with at least one such date.
  - `SafeToSpend.of` returns exactly one of `Over(overCents)`, `BillsShort(shortCents)`, `LastDay(leftCents)`, `PerDay(cents, leftCents)`, checked in that order.
  - `UsualDay.of`: median of daily totals above zero in the 28 days before today, null under 7 days; with an even count, the mean of the middle two. Shown in whole units.
- **Loading:** `HomeInputs` fields are nullable; null means not loaded. The card is `Loading` until records, budget, rules, plans and rates are all there. Bills, Today and the week each wait only for their own data.
- **Errors:** record and rule flows are caught with `catch`; a budget `Result.Error` is kept instead of dropped. Any of them gives `HomeCard.Error`; **Try again** raises a retry key that collects and reads again. While retrying, the error card stays with its button disabled.
- **Selection:** the tapped label is a plan ID or "month" in `rememberSaveable`, cleared by a new app start. If that plan is no longer running, the setting decides.
- **Layout data:** `HomeLayoutCodec` drops unknown names, removes duplicates and puts a missing section at its standard place. `Events`, the saved name of the former Plans shortcut, is read as `Friends` in the same place (R23). Unknown main card setting → Automatic. Empty shortcuts → the standard four.
- **UI:** `HomeScreen.kt` becomes one lazy list: greeting, PIN reminder, card, sections, link. Stateless composables take the model; previews use fakes.
- **Platform and iOS:** only `HomeLayoutStore` is Android code. No `expect`/`actual` needed.
- **Security and privacy:** no network, permission, log or notification. Sheets and Customize Home compose only inside `ShellGate.Shell`. Seen-loan IDs hold no name or amount.

### Class relationships

```mermaid
classDiagram
  class ExpenseApp {
    <<changed>>
  }
  class HomeInputs {
    <<new>>
  }
  class HomeModel {
    <<new>>
    card
    bills
    today
    week
    layout
    showDebtDot
  }
  class HomeCard {
    <<new sealed>>
    Loading
    Error
    Month
    Plan
  }
  class HomeScreenContent {
    <<changed>>
  }
  class HomeMainCard {
    <<new>>
  }
  class MoneySheet {
    <<new>>
  }
  class CustomizeHomeScreen {
    <<new>>
  }
  class QuickAccessScreen {
    <<new, replaces the sheet>>
  }
  class HomeLayout {
    <<new>>
    move
    toggle
    reset
  }
  class HomeLayoutStore {
    <<new, replaces QuickAccessPrefs>>
  }
  class BillsToPay {
    <<new>>
  }
  class SafeToSpend {
    <<new>>
  }
  class UsualDay {
    <<new>>
  }
  class LedgerSummary {
    <<new>>
  }
  class LoanNudge {
    <<changed>>
  }
  class RunningPlans {
    <<new>>
  }
  class PlanHomeFigures {
    <<new>>
  }
  class PersonLedger {
    <<existing>>
  }
  class RepeatSchedule {
    <<existing>>
  }
  ExpenseApp --> HomeInputs
  ExpenseApp --> HomeLayoutStore
  HomeInputs --> HomeModel : buildHomeModel
  HomeModel *-- HomeCard
  HomeModel --> SafeToSpend
  HomeModel --> BillsToPay
  HomeModel --> UsualDay
  HomeModel --> RunningPlans
  HomeModel --> PlanHomeFigures
  HomeModel --> LoanNudge
  BillsToPay --> RepeatSchedule
  LedgerSummary --> PersonLedger
  HomeScreenContent --> HomeModel
  HomeScreenContent --> HomeMainCard
  MoneySheet --> LedgerSummary
  CustomizeHomeScreen --> HomeLayout
  QuickAccessScreen --> HomeLayout
  HomeLayoutStore --> HomeLayout
```

### Database schema

**No schema change:** every figure is computed from stored records, plans, rules, loans and splits. New preference keys in `quick_access_prefs`: `section_order`, `section_hidden`, `main_card`, `seen_late_loans`. `tile_order` keeps its key and names, so today's order needs no migration.

## UX description

- **Goal and entry points:** see how the month, trip, event or group is going, and act on it. Home is the start screen and the first tab.

| Action | Where | What happens | Feedback | Reversible? |
|--------|-------|--------------|----------|-------------|
| Switch label | main card | the card changes, nothing else moves | crossfade; "selected" is read out | tap the other label |
| Tap the card | month with a budget | Monthly budget opens | ripple | back |
| Add to plan | plan card | Add opens with plan and currency | ripple | back; nothing saved |
| Open | plan card | the plan's page | ripple | back |
| Set a budget | month without a budget | Monthly budget opens | ripple | back |
| Tap a shortcut | Quick access | its screen, a new split, or the Debt sheet | ripple | back |
| Hold a shortcut | Quick access | Customize Home | long-press haptic | back |
| Log, or swipe to skip | Bills | as today | as today | Undo for skip |
| Say, Scan, Turn on | voice and photo row | as today | ripple | back |
| Tap a day | This week | that day is selected in the chart only | tick haptic | tap another |
| Tap a person, See all, main button | sheets | the sheet closes and the screen opens | ripple | back returns to Home |
| Check or plus | Customize screens | the row moves to the other group at once | haptic; new place read out | tap again |
| Drag | row handle, or hold the row | order changes when dropped | lifted row, haptic | drag back |
| Reset | Customize Home | a question, then the standard Home | dialog | no; it asks first |

- **Inert areas:** the plan card outside its controls, a voice row's icon, section titles and counts, a Customize row's body on tap. A stray tap never changes data.
- **Touch targets:** 44dp shortcuts, 48dp labels, links, checks and handles; rows at least 56dp.
- **Non-gesture alternatives:** Move up, Move down, Move to top; "Customize Home" action on shortcuts; existing swipe alternatives.
- **Back and exit:** sheets close first. Customize changes are saved as they happen, so back never asks.
- **Accidental action:** the worst is hiding a section, undone with one tap. Reset asks first.

## State matrix

| Screen | State | Condition |
|--------|-------|-----------|
| Card | loading | records, budget, rules, plans or rates is null |
| Card | error | a read failed |
| Card | plan | selected plan is running |
| Card | month with a budget: per day, last day, bills short, over | budget set; the matching `SafeToSpend` result |
| Card | month without a budget | budget read and null |
| Home | first day | records and plans loaded, no entry exists |
| Bills | rows, collapsed, hidden | loaded and 1–3 due, more than 3, none |
| Today | rows, See all, "Nothing logged today", placeholder | loaded with 1–5, more than 5, 0, not loaded |
| Voice and photo | two rows, Turn on, hidden | ready, can be turned on, not supported |
| Sheet | list, empty, placeholder | ledger loaded with open items, without, null |
| Customize, Quick access | rows; one left; full | layout is read synchronously, so there is no loading |

| Screen | Before | Trigger | Allowed while settling | After | Forbidden | Test |
|--------|--------|---------|------------------------|-------|-----------|------|
| Home | start | data arrives in any order | placeholders | content | $0, Set a budget, "Nothing logged today", month card before a trip card | `HomeModelTransitionTest.open_anyOrder` |
| Card | plan | tap My month | plan card | month card | loading, empty | `.switchLabel` |
| Card | error | Try again | error, button disabled | card or error | $0 | `.retry` |
| Home | bill due | log it | old figures | bill moved to Spent | bill missing from both, or counted in both | `.logBill` |
| Home | bill due | skip, then undo | old figures | new, then old figures | "none due" while others are due | `.skipBill` |
| Today | rows | add, delete, undo | old rows | new rows | "Nothing logged today" | `.editToday` |
| Week | this week | tap a day, change week | old bars | new bars | any change to Today | `.weekKeepsToday` |
| Home | plan card | the plan ends or is closed | plan card | the setting's card | empty card | `.planEnds` |
| Sheet | closed | tap Debt | placeholder | list or empty | "None" before loading ends | `MoneySheetTransitionTest.open` |
| Customize | order | drag, toggle, reset | dragged row lifted | new order | a row in both groups or in none | `HomeLayoutTest`, `CustomizeHomeTest` |

**How false states are ruled out:** null is "not loaded", an empty list is "none", and the UI cannot read one as the other. Logging a bill saves the record and moves the rule in two writes, so the model keeps the old figures until the rule has moved: `finishDueLog` marks the rule as settling, and the builder uses its last result while any rule is settling. If the second write fails, the mark is cleared and today's error message shows.

## Navigation stack

| Screen | Entered from | On-screen back → | System back → | `BackHandler` owner · order |
|--------|--------------|------------------|---------------|-----------------------------|
| Home | start, tab | none | leaves the app | none on Home |
| Debt sheet | shortcut on Home | × → Home | Home | `ProBottomSheetHost`, composed after the shell, so it wins |
| Friend's page, Debt, Split, Record a loan | sheet, shortcut | Home (the sheet does not come back) | Home | the route; an open form closes first |
| Customize Home | link, holding a shortcut | Home, same scroll | Home | shell stack; a drag is cancelled first |
| Quick access | Edit | Customize Home | Customize Home | shell stack |
| Reset question | Reset | stays on Customize Home | same | `ProAlertDialog` |
| Monthly budget | card, Set a budget | Home | Home | shell stack |
| Add with a plan | plan card | Home | Home | shell stack; the draft rule as today |
| Categories, Friends | shortcut | Home | Home | shell stack |
| Journal search | shortcut | closes search, then Home | same | Journal, then `HomeTabBackHandler` |

New fixed routes: `CustomizeHome`, `QuickAccess`. Root rule: tab → Home → exit. PIN lock: covers everything; sheets move inside the unlocked block and close on lock, routes come back after unlock.

## Shared components

| UI role | Reuse / extract / new | Component | Screens |
|---------|-----------------------|-----------|---------|
| Section title, count | reuse | `ProSectionHeader`, `ProSectionHeaderCount` | Home, Customize Home, Quick access |
| Two-part bar | extend | `ProBar(second = …)`, default none | Home, existing users |
| Select and drag row | extract | `ProSelectRow` from `QuickAccessPickerSheet` | Customize Home, Quick access |
| Card labels | new: no text pill with a dot exists | `ProCardLabels` | Home |
| Shortcut pill | new: `QuickAccessTile` stacks icon over label | `ProShortcutPill`; the old tile is deleted if nothing uses it | Home |
| Money sheet body | new | `MoneySheetContent` in `app` | Debt |
| Late loan line | reuse, moved | `ProAlertBanner` | Friends |
| Header, sheet, dialog, choices, avatar, card, buttons | reuse | `ProFlatHeader`, `ProBottomSheetHost`, `ProAlertDialog`, `ProChoicePill`, `ProAvatar`, `ProCard`, `ProButton` | all |

## Engineering report

| Area | The design | When this changes later |
|------|------------|-------------------------|
| Database schema | no change | a new card can use stored data without a migration |
| Code relationships | pure rules, one builder, stateless UI | a `HomeViewModel` or SwiftUI Home can call the same builder rules |
| Data storage | four new preference keys | a new section or shortcut is a new name; old versions drop it |
| APIs and contracts | defaulted parameters only | callers keep compiling |
| Integration | `app` joins features; no feature depends on another | a new plan type adds one branch, which the compiler demands |

## Engineering trade-offs

| # | Decision | Options and their cost | Recommended | Why |
|---|----------|------------------------|-------------|-----|
| 1 | Card waits for all its data | wait: slightly later first card · show early: it may switch | wait | a wrong figure is worse than a short placeholder |
| 2 | Keep `SpendPace` | keep beside the new rule: two answers · replace | replace, delete what is unused | one money rule |
| 3 | Bill logged in two writes | hold the old figures · one database transaction across two repositories | hold | no contract change |
| 4 | A person who owes and is owed | net row · one row per direction | one row per direction | rows add up to the totals |
| 5 | Trip currency | last used, else the plan's · new stored field | last used | no migration; right after the first expense |

## Impact analysis

| Changed symbol | Callers found (repository search) | Must not regress | Protected by |
|----------------|-----------------------------------|------------------|--------------|
| `SpendPace.month`, `.day`, `.sharePercent` | `HomeDashboard.kt:61,113,228` only | whole-unit rounding, last day | cases moved to `SafeToSpendTest` |
| `buildHomePace`, `buildHomeWeek` | `ExpenseApp.kt`, `HomeDashboardTest` | bars, paging, day totals | existing week tests, without pace and "Why?" |
| `HomeUiState`, `HomeScreenContent`, `HomeShell` | `ExpenseApp.kt`, previews, Home tests | swipe actions, PIN reminder, first-day scroll | existing tests, updated baselines |
| `QuickAccessPrefs`, `QuickAccessOrder`, picker sheet | `ExpenseApp.kt`, `HomeShell.kt`, `HomeScreen.kt`, 5 test files | saved order | C25 test on real old values |
| `LoanNudge.of` | `ExpenseApp.kt:574`; `ReminderPolicy` uses only `DAYS` | reminder notifications | `of` keeps its result; `LoanNudgeTest` |
| `HomePeopleCard` | Home, `FollowUp*Test` | Remind opens the summary | tests move to the Friends screen |
| `DebtOverlay`, `JournalTabState` | `ExpenseApp.kt` | existing entries | defaults, existing tests |
| Home-screen widget, reminders | read no Home figure; `ReminderWorker` uses `BudgetAlert` | unchanged | no change |

## Build plan

| # | Step | Files | Verified by |
|---|------|-------|-------------|
| 1 | Requirement amendment, stories, spec | docs | story audit |
| 2 | Money and ledger rules, tests first | `core:domain` | module tests |
| 3 | Running plans, figures, currency | `feature:plan` | module tests |
| 4 | Shared components with previews | `shared` | compile, screenshots |
| 5 | `HomeModel` and transitions | `app` | unit and transition tests |
| 6 | Home sections, sheets, wiring | `app` | screenshots, navigation tests |
| 7 | Friends reminder, entry parameters | `feature:loan`, `feature:history` | feature tests |
| 8 | `HomeLayout`, store, two screens, routes | `core:domain`, `app` | unit, UI, navigation tests |
| 9 | Remove replaced code and strings; Thai and Burmese | all | `verifyAll` |

## Test plan

| Requirement / case / item | Test type | Location |
|---------------------------|-----------|----------|
| C1–C9 R10–R14 | unit | `core/domain` `BillsToPayTest`, `SafeToSpendTest` |
| C10 R15 | unit | `core/domain` `UsualDayTest` |
| C11–C15 R2, R3, R5–R7 | unit | `feature/plan` `RunningPlansTest`, `PlanHomeFiguresTest` |
| C16, C32 R13, R20 | unit | `app` `HomeModelTest` |
| C19 R19 | unit and wording | `HomeModelTest`, `HomeWordingTest` |
| C20–C25 R21–R24 | unit, store, UI | `HomeLayoutTest`, `HomeLayoutStoreTest`, `CustomizeHomeTest`, `QuickAccessScreenTest` |
| C26 R25 | unit | `core/domain` `LedgerSummaryTest` |
| C27 R26 | unit | `core/domain` `LateLoansTest`; `app` `DebtDotTest` |
| C28 lock | UI | `HomeSheetLockTest` |
| C29, C30 and every transition row | recorded states, delayed fakes | `HomeModelTransitionTest`, `MoneySheetTransitionTest` |
| C31 text 200% | screenshot | `HomeForEachPersonScreenshotTest` |
| C17, C18 and every designed state, light and dark | screenshot against the mockup | `HomeForEachPersonScreenshotTest`, `MoneySheetScreenshotTest`, `CustomizeHomeScreenshotTest` |
| C33 and every navigation row | UI | `HomeNavigationTest` |
| Same role, same size: shortcuts, select rows, section titles | layout bounds | `HomeSharedRolesTest` |
| iOS compile, full gate | Gradle | `verifyAll` |

**Cannot test in-session:** how dragging and haptics feel, TalkBack speech, voice and camera on a phone. A short device checklist goes in the final audit.

## Risks and mitigations

- Safe to spend drops for people with bills. The card says "with your bills set aside" and shows the amounts.
- Home is the most used screen. Rules are tested first, step 1 stands alone, and one revert restores the old Home; saved shortcut order stays readable.
- A fifth or unknown shortcut name read by an older version is dropped, as today.
- Long histories: figures are recomputed only when their data or the day changes.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| A group has no personal share, so A1 is needed | REQ-PLN-4 S5, S8; `GroupData.kt` |
| A plan has one currency | `PlanUseCases.kt` create, `TripBudget.kt` |
| The Debt list ignores part payments | `AggregateDebtsUseCase` works on loans, `PersonLedger` on settlements |
| Preferences are read before the first frame today | `ExpenseApp.kt:244` |
| Not confirmed: Thai and Burmese wording | needs a native speaker |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Accept amendment A1? | Yes |
| Which currency does Add use for a trip? | The latest trip expense's, else the plan's |
| Do four long shortcut names stay in one row? | No, two per row; names are never shortened |
| Does the week card keep its pace line and "Why?" | No; both explained a day list that is gone |

## As built

- The builder's rules are split in two files: `HomeModel.kt` (card, bills, week) and `HomeTodayModel.kt` (today's rows).
- Rules for bills and the usual day are tested in `SafeToSpendTest`; plan rules in `HomePlansTest`.
- A bill counts as settling from the tap on **Log**, so the old figures also hold while the entry is being saved.
- Nothing with an amount is built before the home currency has been read.
- `FilterChip` is used for the main card choice; `ProChoicePill` is a drop-down.
- `ProCard` can let a dragged row reach past its edge (`clipContent`).
- `SpendPace`, `QuickAccessTile`, the picker sheet, the ring, the pace line and the Friends card are deleted.
- A plan past its limit reads "X over", never a negative amount.
- Loans and splits in Today carry no name and are not in the day's total, because they are not spending.
- A bill whose entry is saved but whose next date is not gets its own message and stays listed.
- Changing what the main card opens on clears the label tapped earlier, so the setting shows at once.
- Saving from Record a loan stays on the Debt list; closing it unsaved returns to Home.
- With several late loans the Friends line shows the oldest and counts the rest. Late days are calendar days.
- Customize Home appears once the sections have loaded.

## Changed after delivery

- **Split shortcut (REQ-HOME-4 A2):** it opens a new split on its total. The Split variant of the sheet and its strings are gone; where this document says "Debt and Split sheets", only Debt is left.
- **Loans shortcut (REQ-HOME-4 A3):** it opens the Loans route. The money sheet, `LedgerSummary` and their tests are gone; every row above that names the Debt sheet no longer applies. The dot clears in `HomeHost.sawLateLoans`, when Loans opens from its shortcut or from More.
- **Late loan on Friends (REQ-HOME-4 A4):** `LateLoanReminder` and `LoanNudge.of` are gone; `LoanNudge.markFor` gives each balance one mark, and the row shows it in `ProInfoPill`, shared with the plan page. Where this document says "reminder line", "Late loan line" or "Friends line", read the badge.
