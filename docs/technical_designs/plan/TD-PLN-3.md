# TD-PLN-3 — Connected plans: one converted amount, links that stay true, one plan route

> **Service:** `feature:plan` · **Requirements:** REQ-PLN-5 (R1–R20, C1–C19) · **Screens:** 22, 23, 24, 25, 06, 18, Home plan header
> **Status:** ✅ Implemented

## As built

Option A of each trade-off (T1–T4) was built. Where the code differs from the sections below:

- The shared piece is the bar alone (`ProBar`); Reports keeps its own category row, which looks different.
- The old group expense sheet is replaced by the fund switch on an expense's **Part of** card.
- A plan's page keeps the older **Balances** list at its bottom, so data already on screen is not hidden.
- With more than one foreign currency, the rate sheet shows currency choices.
- Header tint, warning box colour, tab eyebrow, friend-page header case and edit wording follow the app's existing
  shared components where the flat mockup differs.
- The shared `ProCheckbox` no longer applies its own minimum touch size; the row around it is the touch target.
- State-transition tests are `PlanDetailTest`, `PlanDetailTransitionTest`, `PlanSetupTransitionTest`,
  `RecordRouteTest` and `PlanHubTest`, in place of the names in the state matrix.

## Scope

All of REQ-PLN-5, one PR, built in the order numbers → relations → screens. Not covered: splitting or settling
inside a plan, sharing between devices, limit notifications, a rates screen for the whole app.

## Solution per requirement

| Requirement | Solution | Where |
|-------------|----------|-------|
| R1, R2, R5 | One stateless `PlanDetailScreen` with type sections; pinned footer slot (Add expense / Reopen plan) | `feature:plan` UI |
| R3 | `TripOverview` rows drawn as `PlanBarRow` lists; `daysElapsed` tells which days to show | `feature:plan` |
| R4 | `PlanSetup` opened with `focus = LIMIT` | `feature:plan` |
| R6 | Hub model carries `archivedCount` in every state; trip cards take per-day from `TripOverview` | `PlanHub.kt` |
| R7 | Edit form keeps null dates; save results mapped to form errors, including an archived duplicate | `PlanUseCases`, setup UI |
| R8 | New `plan_*` strings in en, th, my; wording test | resources |
| R9 | `AmountInput` receives cents, never whole units | setup, item, trip budget forms |
| R10 | `PlanConverter` is the only way from an expense to plan money | `feature:plan` commonMain |
| R11 | Per-plan rate `plan_rate`; "Exchange rate for this plan" sheet | storage, UI |
| R12 | Paid amount read from the linked expense through `PlanConverter` | `PlanItems.kt` |
| R13, R14, R18 | Routes `Record(id)`, `Plan(id)`, `Person(key)`; return to an open route instead of stacking it twice | `app` shell |
| R15 | Item link released in the same transaction as the expense delete or move | `core:storage` |
| R16 | Fund entries stop writing settlements; stored ones removed with a tombstone | `GroupUseCases`, `core:storage` |
| R17 | `GroupUseCases.removeFund`; `fundHistory()` merges entries and payments | `feature:plan` |
| R19 | Friend rename rewrites plan keys; friend delete counts plans | `SqlDelightFriendRepository` |
| R20 | Category delete removes `trip_category_plan` rows in the same transaction | `SqlDelightCategoryRepository` |

## New dependencies

No new dependency — existing SQLDelight, Navigation 3, Koin and coroutines cover it.

## Current state

- `PlansFeatureEntry.kt` builds every plan screen in composition. Spent goes through `sumSpent` (`PlanSpent.kt`), but trip days, categories, the recap and pace add `money.amount.valueInCents` directly.
- `sumSpent` knows two cases only: same currency, or a home amount when the plan uses the home currency.
- No rate is stored. `SaveExpenseUseCases` converts a typed rate to `home_amount_cents` and drops the rate. There is no rates screen, although the requirement and PC2 name one.
- `GroupUseCases.addFund` records a `THEY_PAID_ME` settlement and keeps its id in `plan_fund_entry.settlement_id`. `PersonLedger.build` is called from `ObservePeopleUseCase` and `ReminderWorker`.
- Settlements have no tombstone (`SyncFiles.SETTLEMENTS` has `kind = null`), so a deleted one returns at the next sync.
- `PlanItemRepository.clearRecordLink` has no production caller. `SqlDelightFinanceRecordRepository.delete` ends repeats but not item links.
- `SqlDelightFriendRepository.rewriteNames` and `countRecords` cover loans, splits and settlements, not plans.
- `ShellBackStack.open` moves an open route to the top. Journal shows an expense only when its row is in the loaded pages; `PLAN_ONLY` records are never there.
- `selectedEventId` in `EventsFlow.kt` is `remember`, so it is lost on process death.

## Technical challenges

| # | Challenge | Why it is hard here | Requirement |
|---|-----------|---------------------|-------------|
| T1 | One converted amount in both directions | the app stores converted amounts, not rates | R10, R11 |
| T2 | Take fund money out of People for good | sync brings deleted settlements back; three readers use the table | R16 |
| T3 | Item links that stay true from every write path | expenses change in the app, by sync and by import | R15 |
| T4 | Two-way links without an endless back stack | plan → expense → plan could stack for ever; event-only expenses are not in Journal | R13, R14, R18 |
| T5 | No empty or zero flash while a linked screen loads | plan, records, items, fund and rates arrive as separate flows | verification |

## Options

### T1 — conversion

| Criterion | A — a rate per plan and currency | B — an app-wide rate table and screen | C — reuse the rate implied by other expenses |
|-----------|----------------------------------|---------------------------------------|----------------------------------------------|
| Architecture fit | one table beside the plan, converter in `commonMain` | new contract in `core:data`, touches logging and reports | no storage |
| iOS compatibility | yes | yes | yes |
| Product principles | one short entry where it is needed | a new screen to manage | money changes without the user seeing why |
| Blast radius | plan, export, sync | whole app | plan only |
| Risk and reversibility | low | medium: past totals could move | high: totals shift when an expense is added |
| Testability | pure function | pure function, more callers | order-dependent |
| Effort | small | large | small |

**Recommended:** A — the rate belongs to the trip it was used on. **Rejected:** B — app-wide scope beyond the requirement; C — silent guesses on money (kept only to prefill the field).

### T2 — fund money in People

| Criterion | A — remove the entries, with a tombstone | B — keep them, skip them when reading | C — add a `kind` column |
|-----------|------------------------------------------|----------------------------------------|-------------------------|
| Architecture fit | People never learns about plans | every reader needs plan data | People knows about funds |
| Blast radius | storage only | People, reminders, export, friend count | storage and all readers |
| Risk and reversibility | fund entry keeps all the information | an orphan counts again once the fund entry is removed | old files lack the column |
| Effort | small | medium | medium |

**Recommended:** A — one repair, no reader changes. **Rejected:** B — comes back when an entry is removed; C — a type that should not exist.

### T3 — item links

| Criterion | A — release in the repository transaction, plus a repair after sync and import | B — SQL triggers |
|-----------|-------------------------------------------------------------------------------|------------------|
| Architecture fit | as repeat rules do today | hidden from readers of the code |
| Risk | the repair covers indirect paths | `INSERT OR REPLACE` does not fire delete triggers; bulk imports would clear valid links |
| Testability | repository tests | storage tests only |

**Recommended:** A. **Rejected:** B — wrong during import.

### T4 — navigation

| Criterion | A — routes with ids, return to an open one | B — switch tabs and remember the origin |
|-----------|---------------------------------------------|------------------------------------------|
| Architecture fit | same shape as `edit:<id>` | more flags in `ExpenseApp` |
| Risk | stack changes in one tested class | back goes to Home today for this reason |
| Event-only expenses | shown by id | not possible |

**Recommended:** A. **Rejected:** B — the cause of the present dead ends.

## Chosen design

- **Module impact** (dependency order): `core:domain` (`PlanRate`) → `core:data` (`PlanRepository.observeRates/setRate`, `observeTripCategoryPlans`; `clearRecordLink` leaves the contract) → `core:storage` → `feature:plan` → `feature:history`, `feature:debt` → `app`.
- **Conversion.** `PlanConverter(plan, rates).toPlanCents(line): Long?`, first match wins:
  1. the expense is in the plan currency → its amount;
  2. its home amount is in the plan currency → the home amount;
  3. the plan has a rate for the expense's currency → amount × rate;
  4. the plan has a rate for the home currency and the expense has a home amount → home amount × rate;
  5. otherwise `null` → "No rate · Not counted".

  Each expense is rounded once, half up, to a cent; every total is the sum of those rounded amounts, so parts always equal Spent. Results are capped by the same overflow check as `convertToHomeCurrency`.
- **Rate.** Stored as `rate_micros` (plan units for 1 unit of the other currency × 1,000,000). Accepts more than 0, up to 6 decimals. It changes only the plan's view; the expense and its home amount never change. The sheet has one field per currency that needs it. The field is prefilled from an expense in the same plan that carries both currencies, and is applied only after **Save rate**.
- **Fund.** `addFund` writes only the fund entry; `GroupUseCases` loses its `SettlementRepository`. `PlanDataRepair` deletes every settlement named in `plan_fund_entry.settlement_id`, leaves a `SETTLEMENT` tombstone and clears the id. It runs at start, after a merge and after an import, in one transaction, and does nothing the second time. `settlement_id` stays in the table and CSV so old files still import.
- **Links.** `SqlDelightFinanceRecordRepository.delete` and `upsert` release an item whose expense is gone or now belongs to another plan. `PlanDataRepair` does the same after merge and import. `bought` is never changed.
- **UI architecture.** Building the state moves out of composition into `PlanDetailState` (`Loading` / `Missing` / `Loaded`), produced by `ObservePlanDetail` combining plan, records, items, fund, category plans and rates. The hub, Home and the "Part of" card use the same summary function. Content composables stay stateless.
- **iOS:** all rules in `commonMain`; no new `expect`/`actual`.
- **Errors:** a failed write keeps the form or sheet open with its entries and a message; a plan or expense removed while open closes back to the previous screen.
- **Security and privacy:** no network, permission or logging change. New routes are drawn inside `ShellGate.Shell`, under the PIN lock.

### Class relationships

```mermaid
classDiagram
  class PlanConverter { +toPlanCents(line) Long? }
  class ObservePlanDetail { +invoke(planId) Flow~PlanDetailState~ }
  class PlanDetailState { <<sealed>> }
  class PlanRate { currency; rateMicros }
  class PlanRepository { <<interface>> }
  class PlanItemRepository { <<interface>> }
  class PlanGroupRepository { <<interface>> }
  class GroupUseCases { +addFund() +removeFund() }
  class PlanDataRepair { +run() }
  class ShellBackStack { +open() +openOrReturn() }
  ObservePlanDetail --> PlanConverter
  ObservePlanDetail --> PlanRepository
  ObservePlanDetail --> PlanItemRepository
  ObservePlanDetail --> PlanGroupRepository
  ObservePlanDetail --> PlanDetailState
  PlanConverter --> PlanRate
  GroupUseCases --> PlanGroupRepository
  PlanRepository <|.. SqlDelightPlanRepository
  PlanDetailScreen --> PlanDetailState
  ExpenseApp --> ShellBackStack
```

New: `PlanConverter`, `ObservePlanDetail`, `PlanDetailState`, `PlanRate`, `PlanDataRepair`, `PlanDetailScreen`. Changed: `PlanRepository`, `GroupUseCases`, `ShellBackStack`. Existing: the rest.

### Database schema

```mermaid
erDiagram
  PLAN ||--o{ PLAN_RATE : uses
  PLAN ||--o{ PLAN_ITEM : lists
  PLAN ||--o{ PLAN_FUND_ENTRY : collects
  PLAN ||--o{ TRIP_CATEGORY_PLAN : plans
  FINANCE_RECORD |o--o| PLAN_ITEM : pays
  PLAN_RATE {
    text plan_id PK
    text currency_code PK
    int rate_micros
  }
```

| Table | Column | Change | Type · null · default | Index / key |
|-------|--------|--------|-----------------------|-------------|
| `plan_rate` | `plan_id` | added | TEXT · not null | primary key with `currency_code` |
| `plan_rate` | `currency_code` | added | TEXT · not null | |
| `plan_rate` | `rate_micros` | added | INTEGER · not null | |
| `plan_fund_entry` | `settlement_id` | no longer written | unchanged | |
| `settlement` | — | delete trigger writes a `SETTLEMENT` tombstone; insert clears it | | |

**Migration:** the pre-launch schema is edited in place, as in TD-PLN-1 and TD-SYNC-1; no `.sqm` file exists. A
development install that already has a database needs a reinstall or the Android system's Clear data, because the new table
is created only with a new database; installed over old data, plan pages, export and in-app Clear data fail. Export with the
old build first to keep test data. **Data repair** (above) runs on imported and synced data.
Plan delete and clear-data also clear `plan_rate`; triggers stamp the plan like its other rows.
**Files:** new `plan_rates.csv` in the export; a `rates` column after `updated_at` in `plan_bundles.csv`, read by position only when present. A bundle without the column keeps the phone's own rates.

## UX description

Goal: from any plan, see the answer first and reach its expenses and friends in one tap. Entry: Plans, Home's plan header, an expense's "Part of", a friend's "In plans".

| Action | Where | What happens | Feedback | Reversible? |
|--------|-------|--------------|----------|-------------|
| Add expense | pinned button | quick log opens linked to the plan | saved toast, summary updates | edit or delete the expense |
| Open an expense | whole row, or the paid amount of an item | expense detail opens | ripple | back |
| Tick / Record | item checkbox or Record | quick log prefilled | item shows "Paid" after saving | delete the expense |
| Raise limit | over-limit notice | Edit opens, limit focused, keyboard up | — | yes |
| Add a rate | notice | sheet, field focused | "$20 becomes ฿714" while typing | edit from "⋯" |
| Reopen plan | pinned button, "⋯" | active again | Add expense replaces the button | close again |
| Remove a fund entry | bin in the fund history | dialog, then the fund falls | announced | add it again |
| Paid from the fund | switch on the expense | fund total changes | switch moves only after saving | switch back |
| Open a friend / plan | row | the page opens | ripple | back |

- **Inert areas:** summary card, bars, day and category rows, section headers, notices outside their action.
- **Touch targets:** 48 dp for the bin, checkbox, "Record", section actions and "⋯"; at least 8 dp between neighbours.
- **Non-gesture alternatives:** items keep Move up / Move down for TalkBack; rings and bars have a text equivalent.
- **Accidental-action check:** only Remove entry, Delete plan and Delete expense lose data, and each asks first.

## State matrix

| Screen | State | Condition |
|--------|-------|-----------|
| Plan detail | loading | not every source has emitted for this plan id |
| | missing | sources settled, plan absent → closes |
| | active · over · closed | `Loaded`, by status and left < 0 |
| | no items / no expenses | `Loaded` and that list is empty |
| | rate missing | `Loaded`, active, `withoutRate > 0` |
| Hub | loading · none · only archived · filter empty · content | `PlanHubState`, counts from the settled list |
| Expense detail | loading · content · missing | record flow by id |
| Fund history | loading · empty · content | same `Loaded` plan state |
| Setup | valid · invalid · saving · failed | form state |

| Before | Trigger | Allowed while settling | After | Forbidden in between | Test |
|--------|---------|------------------------|-------|----------------------|------|
| any | open a plan by link | loading | loaded | empty, "$0", another plan | `ObservePlanDetailTest` |
| any | open an expense by link | loading | content | blank page | `RecordRouteTest` |
| plan | expense added, moved, deleted | previous content | new totals | item unlinked while Spent still counts it | `ObservePlanDetailTest` |
| rate missing | Save rate | previous content, sheet saving | counted, notice gone | notice gone with the old total | `PlanRateTransitionTest` |
| closed | Reopen | closed content | active | both or neither button | `PlanDetailTransitionTest` |
| over | limit raised | over | left | loading | `PlanDetailTransitionTest` |
| fund history | remove an entry | dialog closed, old list | new list and total | empty list | `FundHistoryTransitionTest` |
| hub | filter change | previous cards | new cards | empty state | `PlanHubTest` (existing, extended) |
| setup | Save fails | saving | form with entries and message | detail screen | `PlanSetupTransitionTest` |

`Loaded` is emitted only when every source has a value, from one `combine`, so a half-built screen cannot exist. "Empty" is read from `Loaded` alone.

## Navigation stack

| Screen | Entered from | On-screen back = system back → | Owner |
|--------|--------------|--------------------------------|-------|
| Plan detail `plan:<id>` | hub, Home, expense, friend | the screen it was opened from | shell stack |
| Expense `record:<id>` | plan row, item, fund history | the plan, same scroll position | shell stack |
| Friend `person:<key>` | group row | the group | shell stack |
| Fund history | group detail | group detail | plan detail's own `BackHandler`, above the shell's |
| Setup | hub, detail | hub or detail | as above |
| Sheets and dialogs | their screen | close first | `ProBottomSheetHost`, `ProAlertDialog` |

`openOrReturn(route)`: when the route is already open, everything above it closes; otherwise it is pushed. So
plan → expense → "Part of" the same plan returns to that plan, and the stack stays bounded. Journal keeps its own
detail for its rows; "Part of" there pushes the plan and back shows the same expense.

Root rule: tab → Home → exit. PIN lock: `ShellGate` replaces the whole stack; the stack is restored after unlock.

## Shared components

| UI role | Reuse / extract / new | Component | Screens |
|---------|-----------------------|-----------|---------|
| Plan page frame with pinned action | new | `PlanDetailScreen` | three types |
| Summary with ring | reuse | `EventBudgetSummaryCard` | event, group, trip over budget |
| Amount bar | new | `ProBar` | days, categories, fund, Part of |
| Expense row with relation chip | extract from `EventLinkedExpenseRow` | `PlanExpenseRow` | three types |
| Section title and action | reuse | `ProSectionHeader` | all |
| Notice with action | reuse | `NoticeBanner` | over limit, rate, setup |
| Linked plan card | extract from `JournalLinkedTagCard` | `PartOfCard` | expense |
| Plan row | reuse | `ProOptionRow`, `PlanTypeTile` | friend |
| Loading | new | `PlanDetailSkeleton`, as the hub's placeholder | plan, expense |
| Header, sheet, dialog, switch, avatar, buttons | reuse | `ProFlatHeader`, `ProBottomSheetHost`, `ProAlertDialog`, `ProSwitch`, `ProAvatar`, `ProButton` | all |

## Engineering report

| Area | The design | When this changes later |
|------|------------|-------------------------|
| Database schema | one small table keyed by plan and currency | after launch a new column needs a migration file |
| Code relationships | every plan amount comes from `PlanConverter` | a new rate source is one more rule there |
| Data storage | encrypted database; in export and sync | new CSV columns go last and are read only when present |
| APIs and contracts | three functions added to `PlanRepository`, one removed from `PlanItemRepository` | an app-wide rate source can feed the same converter |
| Integration | routes carry ids; screens load themselves | any screen can link to a plan, expense or friend |

## Engineering trade-offs

| # | Decision | Options and their cost | Recommended | Why |
|---|----------|------------------------|-------------|-----|
| 1 | Rate on past expenses | A: changes the plan's view only · B: writes home amounts into expenses | A | Journal and Reports must not change because of a plan |
| 2 | Where detail state is built | A: `ObservePlanDetail` · B: stay in composition | A | in-between states can be tested |
| 3 | Delete or skip fund settlements | A: delete with tombstone · B: skip | A | see T2 |
| 4 | Hub card opens | A: a shell route · B: state inside the tab | A | one path for four entry points |
| 5 | One PR | A: one, in ordered commits · B: three | A | approved in the requirement |

## Impact analysis

Searched with `grep` over `app`, `core`, `feature`, `shared` (2026-12-22).

| Changed symbol | Callers and consumers | Must not regress | Protected by |
|----------------|-----------------------|------------------|--------------|
| `sumSpent` / `toSpentLine` | `GroupData.kt`, `PlanHub.kt` | existing totals in one currency | `PlanRulesTest`, `GroupCostsTest` |
| `summarize` | hub, `ExpenseApp` (Home header) | Home's choice of plan | `PlanHubTest` |
| `GroupUseCases` constructor | `PlanModule`, `GroupCostsTest` | group creation | `GroupCostsTest` (settlement assertion changes with R16) |
| `settlement` rows | `ObservePeopleUseCase`, `ReminderWorker`, export, `countRecords` | real repayments | `PersonLedgerTest`, new repair test |
| `clearRecordLink` | tests only | — | removed with its tests |
| `ShellRoute`, `ShellBackStack` | `ExpenseApp`, `ShellNavDisplay` | existing routes and restore | shell stack tests |
| `SqlDelightFinanceRecordRepository.delete/upsert` | app, sync, import | repeats, tombstones | its repository tests |
| `PlanSyncCsv`, export files | sync, import | older files | round-trip and old-file tests |
| `ReportsCategoryRow` | Reports | identical pixels | Reports baselines |

## Build plan

| # | Step | Files | Verified by |
|---|------|-------|-------------|
| 1 | `PlanRate`, contracts | `core:domain`, `core:data` | compile, `checkIosTargets` |
| 2 | `plan_rate`, triggers, tombstone, CSV, sync | `core:storage` | storage tests |
| 3 | Repair, link release, friend and category rules | `core:storage` | C3, C4, C9, C10, C12 |
| 4 | Converter, detail state, fund use cases | `feature:plan` commonMain | unit tests |
| 5 | Shared components | `shared` | bounds tests, Reports baselines |
| 6 | Detail, hub, setup, rate, fund history | `feature:plan` androidMain | previews, Roborazzi |
| 7 | Part of, In plans | `feature:history`, `feature:debt` | Roborazzi |
| 8 | Routes and wiring | `app` | navigation tests |
| 9 | Strings, specs, user stories | resources, docs | wording test, `design-compare.py` |
| 10 | Full gate | — | `./gradlew verifyAll` |

## Test plan

| Requirement / case | Test type | Location |
|--------------------|-----------|----------|
| R9 / C5 | unit | `feature:plan` `PlanFormTest` |
| R10 / C6, C7 | unit, parts equal Spent | `PlanConverterTest`, `TripOverviewTest` |
| R11 / C8 | unit, transition | `PlanConverterTest`, `PlanRateTransitionTest` |
| R12 | unit | `PlanItemsTest` |
| R13, R14, R18 / C1, C2 | navigation, one test per stack row, with the lock | `app` `PlanLinksNavigationTest` |
| R15 / C3, C4 | storage | `SqlDelightFinanceRecordRepositoryTest` |
| R16 / C9, C10 | unit, storage, after sync, after an old import | `GroupCostsTest`, `PlanDataRepairTest` |
| R17 / C11 | unit, transition | `GroupCostsTest`, `FundHistoryTransitionTest` |
| R19 / C12, R20 | storage | friend and category repository tests |
| R1–R7 / C13–C19 | unit, transition | hub, setup and detail tests |
| R8 | wording in three languages | `PlanWordingTest` |
| Designed states | Roborazzi, light and dark | `EventBudgetScreenshotTest`, `GroupScreenshotTest`, new classes |
| Same role, same size | layout bounds | `PlanDetailConsistencyTest` |
| Export, import, sync | round trip, older file | storage tests |

**Cannot test in-session:** two real devices syncing through Google Drive; Thai and Burmese judged by a native speaker.

## Risks and mitigations

- An older app version on a second phone writes plans without rates — the bundle then lacks the column and the phone keeps its own rates.
- A loan shows as open again after the repair (C10) — intended; the fund keeps its total and nothing else moves.
- Fund money from a plan deleted before this change has no fund entry left, so it cannot be told from a real repayment and stays in People — named at review; the user can see it in the friend's page.
- `ExpenseApp.kt` is large and shared — routes are added beside existing ones, in their own commit.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| No released database exists | `Plan.sq` header, TD-PLN-1, TD-SYNC-1, TD-PRD-1 |
| Over the limit is amber to 110 % and red above | `EventBudgetTone.kt` |
| Plan people are keyed by the normalised name | `GroupEntry.kt`, `Settlement.sq` |
| No rates screen or stored rate | search for `exchangeRate`, `ExchangeRateInput`; `CurrencyRepository` |
| `INSERT OR REPLACE` writes expenses | `FinanceRecord.sq:35` |

## Open questions

| Question | Proposed default |
|----------|------------------|
| No rates screen exists. Where is a rate added? | A sheet in the plan; the rate counts for that plan only |
| THB plan, USD expense: count it before a rate is known? | No. One tap on Add a rate, prefilled when another expense shows the rate |
| Tapping the plan on Home | Opens the plan; back returns to Home (today: the Plans tab) |
