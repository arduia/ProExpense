# TD-PLN-1 — Plan service: core, three flows, removal of the old events service

> **Service:** `feature:plan` · **Requirements:** Plan core PC1–PC14, REQ-PLN-1 (Events), REQ-PLN-2 (Trips), REQ-PLN-3 (Group costs) · **Screens:** 22 Plans hub, 23 Event, 24 Trip, 25 Group cost
> **Status:** ✅ Implemented

## Scope

Replace the unreleased `feature:eventbudget` with `feature:plan`: one Plan core (limit, spent, left, tone,
lifecycle, linking) and three flows (Events, Trips, Group costs) with a new domain model, contracts, storage and
tests. Remove the old service and every reference to it. **Not covered:** reporting, notifications, changing a
plan's type after creation, debt simplification across three or more people, live exchange rates.

## Solution per requirement

| Requirement | Solution | Where |
|-------------|----------|-------|
| PC1, PC6, PC9 | `Plan` model; `ValidatePlanInput` (name, case-insensitive unique name, limit range, date order); currency editable only while no expense is linked | `core:domain`, `feature:plan` commonMain |
| PC2–PC4 | `PlanSpent` pure function per type from the observed records flow (no cache column); conversion rule (below); `ComputePlanProgress` (left, ratio, tone via the existing `EventBudgetTone`, percent rounded down within / up over) | `feature:plan` commonMain, `shared` |
| PC5 | `PlanHubState` (filters, sort, per-type card summary, archived count) | `feature:plan` |
| PC7, PC10 | Lifecycle use cases: close, reopen, archive, unarchive, delete (unlink records and shared costs in one transaction). Closed is read-only with no grace period | `feature:plan`, `core:storage` |
| PC8, PC12 | `PlanRepository.observeActive` read by the quick log through `core:data` (no feature-to-feature dependency); link kind `PLAN:<id>`; Home header takes the highest ratio | `core:data`, `feature:logging`, `app` |
| PC11 | New tables in export, import, sync and clear-data; unknown fields ignored on read | `core:storage` |
| E1–E11 | `PlanItem`; templates are constant data; planned totals per priority; `plan_item.linked_record_id`; deleting a record clears the link and keeps `bought` | `feature:plan` events package |
| T1–T11 | `trip_currency_code`; trip days, day grouping (before / during / after) on stored local dates; daily budget; can-spend per day; pace; planned vs spent per category | `feature:plan` trips package |
| G1–G13 | `plan_person` keyed by `person_key`; fund entries; shared costs with `plan_id` and `paid_from_fund`; **You↔friend settle and fund money reuse the People ledger**, friend↔friend pairs are plan-only (see challenge 5) | `feature:plan` groupcosts package, `core:data`, `core:storage` |

## New dependencies

No new dependency — SQLDelight, Koin, Compose and kotlinx-datetime already cover it.

## Current state

Facts read from the code (paths relative to the repository root):

- **Old service** `feature/eventbudget/` (~2,700 lines: use cases, `EventsFlow`, list, detail, create and actions sheets, entry, DI). `Event` (`core/domain/.../Event.kt`) has `status` ACTIVE / CLOSED / ARCHIVED, required dates and budget; table `event_record` in `core/storage/.../Event.sq` holds `cached_spent_cents`.
- **Records** `finance_record` stores `amount_cents`, `currency_code`, `home_amount_cents`, `home_currency_code` and `tag_type` / `tag_id` (`RecordLinkTag.EVENT`). The manual exchange rate exists **only per record** (`SaveExpenseUseCases`: `exchangeRateRaw` → `home_amount_cents`); there is no rate store. `sumAmountByEventLink` sums `COALESCE(home_amount_cents, amount_cents)` — home currency only.
- **Spent today** `ExpenseApp` already derives `spentByEvent` from the observed records flow; `SqlDelightFinanceRecordRepository.recomputeEventCacheIfLinked` also writes the cache — two sources of truth.
- **People ledger** `PersonLedger` (`core/domain`) is user↔person only, built from splits, loans and `Settlement` rows (`settlement` table, `person_key`, direction `THEY_PAID_ME` / `I_PAID_THEM`, **global per person, not per event**). `eventBalances(eventId)` filters open items by event. Pairs that do not involve the user are not in it. Friends are keyed by name (`PersonKey`).
- **Shared costs** `shared_cost` has `event_id`, `payer_participant_id`, `settled_participant_ids_json`; the schema is "pre-launch, edited in place" and there are no `.sqm` migration files.
- **Navigation** `HomeNavTab` is Home, Budget, Add, Journal, More; the events tab is `features.eventBudget.EventsTab` in `ExpenseApp`; detail is state-driven inside the tab (`selectedEventId`, step transition) with `HomeTabBackHandler`. `EventBudgetTone` (`shared`) already implements PC3 (≤1 on track, ≤1.1 over, else significantly over).
- **Quick log** `ObserveTagOptionsUseCase` reads `EventRepository` and `DebtRepository`; `SaveExpenseUseCases` maps `TagOptionKind.EVENT` to `RecordLink.ToEvent`.

## Technical challenges

| # | Challenge | Why it is hard here | Requirement it serves |
|---|-----------|---------------------|-----------------------|
| 1 | One core, three flows in one module | Type rules can leak into the limit logic | PC2–PC4 |
| 2 | Spent differs by type | Group Spent is Your share, not linked records | PC2, G3 |
| 3 | No double counting | "Save my share" makes a record that must not add to the Group's Spent again | G7, G10 |
| 4 | Foreign currency with manual rates | Rates exist only per record; a plan in a currency that is not the record's or the home currency has no rate | PC2, T2 |
| 5 | Debts across a fund and direct payers | The People ledger is user↔friend only and global per person; a plan also needs friend↔friend pairs and a fund | G2, G6, G7 |
| 6 | Where Spent lives | A cache column and a derived value already disagree in two places | PC2, PC8 |
| 7 | Removing the old service cleanly | Many consumers, baselines and documents | all |

## Options

Challenge 5 is the one with a real choice; the others have one viable answer (stated in the chosen design).

| Criterion | A — Plan-only ledger (own tables for fund, settlements, pairs) | B — Reuse the People ledger for You↔friend, plan tables only for friend↔friend (hybrid) | C — Extend the People ledger to any pair |
|-----------|-----------------------------------------------------------------|--------------------------------------------------------------------------------------------|-------------------------------------------|
| Architecture fit | Duplicates People money rules | Reuses `Settlement`, People rows and settle sheet | Rewrites a shipped contract |
| iOS compatibility | Same | Same | Same |
| Product principles | Two places show different balances for the same friend | One truth for "what Min owes me" everywhere | One truth |
| Blast radius | New tables only | `plan_fund_entry`, `plan_pair_settlement`; `settlement` untouched | `PersonLedger`, People screens, sync |
| Risk and reversibility | High: People and Plan diverge | Low | High |
| Testability | Medium | High (ledger tests already exist) | Medium |
| Effort and size | Medium | Medium | High |

**Recommended:** B — Min's debt to You looks the same in People and in the plan, the existing settle sheet and part-payment rules are reused, and only the pairs People cannot express live in the plan. **Rejected:** A (two truths for one debt), C (changes a contract outside this feature).

## Chosen design

- **Module impact** (dependency order): `core:domain` (Plan, PlanType, PlanItem, PlanPerson, FundEntry, `PlanId`, `RecordLink.ToPlan`, `SharedCost.planId`) → `core:data` (`PlanRepository`, `PlanItemRepository`, `PlanFundRepository`, `SharedCostRepository.planId`) → `core:storage` (tables, mappers, repositories, export / import / sync / clear-data) → `feature:plan` (commonMain rules; androidMain UI, DI, entry) → `feature:logging` (plan chip), `feature:sharedcost` (Add to plan), `feature:debt` (`planId`) → `app` (registry, routes, Home, Quick Access, tab label "Plans") → remove `feature:eventbudget`, `Event`, `EventRepository`, `Event.sq`.
- **Packages:** `core`, `events`, `trips`, `groupcosts` inside `feature:plan`; the three flow packages never import each other (Konsist rule added to `ArchitectureTest`).
- **Spent (challenge 6):** `cached_spent_cents` and the recompute hook are dropped; `PlanSpent` is a pure function of the observed records (Event, Trip) or of the plan's shared costs (Group), so the hub, Home header and detail cannot disagree.
- **Currency conversion (challenge 4):** record in the plan currency → `amount_cents`; plan currency equals the home currency → `home_amount_cents`; any other pair → the amount is left out and the plan shows "N expenses without a rate" (PC2 text). No rate store is added; the rate stays per record.
- **People ledger reconciliation (challenge 5):**
  - Shared costs inside a plan are ordinary `shared_cost` rows with `plan_id`; the People ledger sees them as it does today.
  - **Fund** = money held by You. A friend adding to the fund writes a `plan_fund_entry` **and** a People `Settlement` (`THEY_PAID_ME`, note "Fund: {plan}") in one transaction, linked by `plan_fund_entry.settlement_id`; a cost paid from the fund has `paid_from_fund = 1` and payer You. So People shows exactly what You owe or are owed.
  - **You↔friend settle** from the group writes a People `Settlement` for the amount (part payments allowed) — same sheet content as People.
  - **Friend↔friend pairs** (Min owes Su) exist only in the plan: `GroupBalances` computes them from the plan's costs and fund, and settling one writes a `plan_pair_settlement`.
  - Settlements in People are global per person, so the group view shows each friend's open balance **for this plan's items** (`PersonLedger.planBalances`, the renamed `eventBalances`); a payment made in People for the same friend reduces the same open items, which is the intended behaviour.
- **Archive:** a separate `is_archived` flag beside `status` so unarchive restores Active or Closed. **Grace period:** the old 24-hour edit window after Close is dropped — closed means read-only (PC7).
- **Friend link:** `plan_person` stores `person_key` (names), matching how records and the ledger link people, so a rename through `PersonAliasRepository` follows.
- **Logic:** limit math, percent rounding, trip days, pace, planned totals, pairwise balances and settle are pure `commonMain` functions.
- **UI architecture:** one route per detail type with a ViewModel exposing `StateFlow`; stateless content composables each with a `@Preview` per state; sheets use `ProBottomSheetHost`; the day bars use `horizontalFadingEdge`.
- **Platform seams and iOS:** no `expect`/`actual` needed; `feature:plan` declares both iOS targets and has no `java.*` / `android.*` in `commonMain`.
- **Errors and edge handling:** a failed write returns `Result.Failure` shown as a retry message; empty, settled and "all bought" states appear only after the data has settled.
- **Security and privacy:** nothing leaves the device; no new permission or network call; all new tables are in the encrypted database behind the PIN and in export / import / sync.

### Class relationships

```mermaid
classDiagram
  class Plan {
    +PlanId id
    +String name
    +PlanType type
    +LocalDate? start
    +LocalDate? end
    +String currency
    +Long? limitCents
    +String? tripCurrency
    +PlanStatus status
    +Boolean archived
  }
  class PlanType { <<enum>> EVENT TRIP GROUP }
  class PlanStatus { <<enum>> ACTIVE CLOSED }
  class PlanSpent { <<function>> +of(plan, records, costs) }
  class ComputePlanProgress
  class PlanProgress { +spent +left +ratio +tone +percent +unratedCount }
  class PlanItem { +title +priority +expectedCents +bought +linkedRecordId +position }
  class PlanPerson { +personKey +holdsFund }
  class FundEntry { +personKey +cents +settlementId }
  class TripView { +days +byDay +dailyBudget +canSpendPerDay +pace }
  class GroupBalances { +myShare +groupTotal +fundIn +fundPaid +fundLeft +pairs }
  class PersonLedger { +planBalances(planId) }
  class PlanRepository { <<interface core:data>> }
  class PlanItemRepository { <<interface core:data>> }
  class PlanFundRepository { <<interface core:data>> }
  class SharedCostRepository { <<interface core:data>> }
  class SettlementRepository { <<interface core:data>> }
  Plan --> PlanType
  Plan --> PlanStatus
  ComputePlanProgress --> PlanSpent
  ComputePlanProgress --> PlanProgress
  Plan "1" --> "0..*" PlanItem : EVENT
  Plan "1" --> "0..*" PlanPerson : GROUP
  Plan "1" --> "0..*" FundEntry : GROUP
  GroupBalances ..> PersonLedger : You and friend
  GroupBalances ..> PlanFundRepository : friend and friend
  FundEntry ..> SettlementRepository : mirrors one row
  PlanRepository ..> Plan
  PlanItemRepository ..> PlanItem
```

New: Plan, PlanType, PlanStatus, PlanSpent, ComputePlanProgress, PlanProgress, PlanItem, PlanPerson, FundEntry, TripView, GroupBalances, PlanRepository, PlanItemRepository, PlanFundRepository. Changed: `SharedCost` (`eventId` → `planId`, new `paidFromFund`), `PersonLedger` (`eventBalances` → `planBalances`), `RecordLink` (`ToEvent` → `ToPlan`). Removed: Event, EventStatus, EventRepository, `cached_spent_cents`.

### Database schema

```mermaid
erDiagram
  plan ||--o{ plan_item : has
  plan ||--o{ plan_person : includes
  plan ||--o{ plan_fund_entry : funds
  plan ||--o{ plan_pair_settlement : settles
  plan ||--o{ trip_category_plan : plans
  plan ||--o{ shared_cost : groups
  plan ||--o{ finance_record : links
  plan_fund_entry }o--o| settlement : mirrors
  plan {
    text id PK
    text name
    text name_key "lower(trim(name)), unique"
    int plan_type
    text start_date
    text end_date
    text currency_code
    int limit_cents "nullable"
    text trip_currency_code "nullable"
    int status
    int is_archived
    int created_at
    int closed_at
  }
  plan_item {
    text id PK
    text plan_id FK
    text title
    int priority
    int expected_cents "nullable"
    int bought
    text linked_record_id "nullable"
    int position
  }
  plan_person {
    text plan_id FK
    text person_key
    int holds_fund
  }
  plan_fund_entry {
    text id PK
    text plan_id FK
    text person_key
    int cents
    text settlement_id "nullable, fk settlement"
    int created_at
  }
  plan_pair_settlement {
    text id PK
    text plan_id FK
    text from_person_key
    text to_person_key
    int cents
    int created_at
  }
  trip_category_plan {
    text plan_id FK
    text category_id
    int planned_cents
  }
```

| Table | Column | Change | Type · null · default | Index / key |
|-------|--------|--------|-----------------------|-------------|
| `plan` | all | added | as in the diagram; `updated_at` stamped by trigger like `settlement` | unique `name_key`; index `(is_archived, status)` |
| `plan_item`, `plan_person`, `plan_fund_entry`, `plan_pair_settlement`, `trip_category_plan` | all | added | as in the diagram, each with the sync `updated_at` stamp and tombstone trigger | index on `plan_id` |
| `shared_cost` | `event_id` → `plan_id`; `paid_from_fund` | changed / added | text null; int not null default 0 | index on `plan_id` |
| `finance_record` | `tag_type` value `EVENT` → `PLAN` | changed | text | existing `(tag_type, tag_id)` index |
| `event_record` | — | removed | | |

**Migration:** none — the old service was never released and the schema is edited in place (the project's pre-launch rule); the `event_record` table and its sync, export and clear-data entries are removed together. Dates are stored as ISO local dates, so day grouping does not shift with the time zone.

## UX description

*Goal and entry points:* see a plan's limit at a glance and log into it in seconds. Entries: bottom nav "Plans", the Home plan tile, the Journal linked-plan label, the quick-log plan chip.

| Action | Where | What happens | Feedback | Reversible? |
|--------|-------|--------------|----------|-------------|
| Open a plan | hub card | detail opens (step transition) | highlighted card, then the detail | back |
| Create a plan | hub **New plan** tile | type chooser, then the type's create sheet | keyboard up on the name field | cancel |
| Add an expense | detail **+ Add Expense** | quick log with the plan preselected | plan chip filled | edit / delete the record |
| Tick an item bought | item checkbox | tick, Spent unchanged | immediate tick | untick |
| Record from an item | item **+** tile (44dp, 48dp target) | quick log with title and expected amount | ticked with "recorded $X" | delete the record |
| Budget this trip | trip detail | sheet; on save the ring appears | toast | **Remove budget** with confirm |
| Add to fund | group detail | sheet with who put in how much | fund card updates | delete the entry |
| Settle | owe row | settle sheet, amount prefilled and editable, "no money moves" note | row marked, Undo toast | Undo |
| Close / reopen / archive / delete | plan actions sheet | confirm where destructive | toast | reopen, unarchive; delete not reversible |

- **Inert areas:** the summary card, day bars and fund card show data only; tapping them changes nothing. Selection, deletion and reorder happen only through named controls (checkbox, **+** tile, actions sheet).
- **Touch targets:** every control has a 48dp target; the item **+** tile is 44dp drawn inside a 48dp area; no `proIconClickable` inside compact rows.
- **States and limits:** see the state matrix; names up to 40 characters truncate with an ellipsis; 100 items; 10 friends; amounts to 999,999,999.99; layouts scroll at 130 % / 200 % font and short windows (stress variants in stage 4).
- **Non-gesture alternatives:** reorder of items has move up / down in the item menu; day bars are also listed as text rows for TalkBack.
- **Back and exit:** on-screen and system back return from detail to the hub, from a sheet to its screen; a sheet with unsaved input asks before discarding.
- **Accidental-action check:** a stray tap on a row only opens it; delete and close with open debts always confirm; settle shows Undo.

## State matrix

| Screen | State | Condition (from the UI state model) |
|--------|-------|-------------------------------------|
| Hub | loading | plans not yet read |
| Hub | empty | read settled, no plan exists |
| Hub | content | at least one plan matches the filter |
| Hub | filtered-empty | read settled, plans exist, none match the filter |
| Hub | all-archived | read settled, every plan archived, filter Active |
| Hub | archived list | filter All and the Archived row opened |
| Event detail | no items / items / over / closed | item count, ratio, status |
| Trip detail | no budget / budget on pace / over pace / no rate / closed | `limitCents`, pace, unrated count, status |
| Group detail | in progress / fund short / settled / closed | open pairs, fund left < 0, status |
| Sheets | create-error | validation failed (name taken, date order, limit range) |

| Screen | Before | Trigger | Allowed while settling | After | Forbidden intermediate states | Test |
|--------|--------|---------|------------------------|-------|-------------------------------|------|
| Hub | list for the old filter | change filter | keep the old list | list for the new filter, or filtered-empty once settled | empty / "no plans" before the new list loaded | `PlanHubTransitionTest` |
| Hub | plan in a list | archive / close | plan stays until the write lands | plan in the other list | plan missing from every list | `PlanHubTransitionTest` |
| Detail | unticked | tick bought | optimistic tick | ticked, Spent unchanged | Spent changes | `PlanItemTransitionTest` |
| Detail | item to buy | record from item | quick log open | ticked "recorded $X", Spent +$X | ticked with Spent unchanged for a frame | `PlanItemTransitionTest` |
| Detail | recorded item | delete the linked expense | | keeps the tick, loses "recorded", Spent −$X | item unticked | `PlanItemTransitionTest` |
| Trip | no budget | Budget on / off | previous view kept | budget view | ring at 0 % or "Over" before the limit is read | `TripBudgetTransitionTest` |
| Group | pair open | settle / undo | pair marked while saving | pair gone, Undo; "All settled" only when every pair is square | "All settled" before balances load; pair back for a frame after Undo | `GroupSettleTransitionTest` |
| Group | friend list | add friend | list kept | list with the friend | empty list | `GroupFriendsTransitionTest` |
| Group | balances | add shared expense | previous balances kept | recomputed | balances at zero | `GroupBalancesTransitionTest` |

How the state model rules out the forbidden states: each ViewModel state holds `Loading | Loaded(data)`; "empty" is derived only from `Loaded` with no rows; a transition keeps the last `Loaded` and marks it `refreshing` until the new result arrives. Fakes in the tests hold the result behind a `CompletableDeferred` so the in-between state exists.

## Navigation stack

| Screen | Entered from | On-screen back → | System back → | `BackHandler` owner · order |
|--------|--------------|------------------|---------------|-----------------------------|
| Plans hub (tab root) | bottom nav "Plans"; Home plan tile | — | Home tab | `HomeTabBackHandler` (tab → Home → exit) |
| Archived plans | hub Archived row | hub | hub | tab handler |
| Event / Trip / Group detail | hub card; Home tile; Journal label | hub | hub | tab handler; open sheet closes first |
| Create chooser and create sheet | hub New plan | closes the sheet | same | sheet host; keyboard first |
| Edit, add item, add expense, add to fund, settle, budget, actions | detail | closes the sheet | same | sheet host |
| Confirm dialogs | the action | cancel | cancel | dialog |
| Quick log from **+** | detail | back to the same detail | same | quick-log flow |

Root rule: tab → Home → exit, unchanged. PIN lock covers all of it; nothing draws above it.

## Shared components

| UI role | Reuse / extract / new | Component (`ui/design/`) | Screens using it |
|---------|-----------------------|--------------------------|------------------|
| Plan card (ring, left, tone) | extract | `PlanCard` (from `EventBudgetCard`, `EventRingCard`) | hub, Home tile |
| Summary card with ring | reuse | `EventBudgetSummaryCard`, `ProPercentRing` | three details |
| Checklist item row | extract | `PlanItemRow` | Event detail |
| Day bars | new | `PlanDayBars` (uses `horizontalFadingEdge`) | Trip detail |
| Fund card | new | `PlanFundCard` | Group detail |
| Who-owes-whom row | reuse | People ledger row, `ProAvatar` | Group detail, People |
| Settle sheet | reuse | People settle content | Group detail, People |
| Friend picking | reuse | `ProFriendField`, `ProFriendSuggestionRow`, `ProChoicePill` | Group create / edit |
| Notices, toast, dialog, switch, chips, sheet host, header, bottom nav | reuse | `NoticeBanner`, `ProToast`, `ProAlertDialog`, `ProSwitch`, `ProFilterChip`, `ProBottomSheetHost`, `ProFlatHeader`, `HomeBottomNav` | many |

## Engineering report

| Area | The design | When this changes later |
|------|------------|-------------------------|
| Database schema | Six typed tables, one row per concept, sync stamps like the other tables | A new plan type adds a type code and, only if needed, its own table; a new column is added in place before release and by migration after |
| Code relationships | Contracts in `core:data`; rules in `feature:plan` commonMain; flow packages isolated by a Konsist rule | A flow can be swapped or extended without touching the core; features still never import features |
| Data storage | Encrypted local database; every table in export, import, sync and clear-data | Export fields are additive; unknown fields are ignored on read |
| APIs and contracts | `PlanRepository`, `PlanItemRepository`, `PlanFundRepository`; `PlanSpent` strategy per type | A new field is a defaulted property; a new type implements one strategy |
| Integration | Quick log reads active plans through `core:data`; People ledger reused for You↔friend money; Home reads the same progress function | A new surface (reports, notifications) calls `ComputePlanProgress`, not the tables |

## Engineering trade-offs

| # | Decision | Options and their cost | Recommended | Why |
|---|----------|------------------------|-------------|-----|
| 1 | Spent source | A: derive from records · B: keep a cache column (two writers) | A | One truth; the app already derives it |
| 2 | Conversion without a rate store | A: per-record rate only, else "no rate" · B: new rates table (new feature) | A | Matches the product (rate per entry); no scope growth |
| 3 | You↔friend settle | A: People `Settlement` · B: plan table | A | One truth for the same debt |
| 4 | Friend↔friend pairs | A: plan-only table · B: extend People | A | Keeps People's contract |
| 5 | Archive | A: flag · B: status value | A | Unarchive restores Active or Closed |
| 6 | Closed grace period | A: drop · B: keep 24h | A | PC7: closed is read-only; one rule |
| 7 | Friend key | A: `person_key` · B: new friend id | A | Same key as records and the ledger; aliases follow |

## Impact analysis

Search used: `grep -rn "eventbudget\|EventRepository\|EventId\|ToEvent\|eventId\|EventBudget" --include=*.kt --include=*.kts --include=*.sq --include=*.xml --include=*.md`.

| Changed symbol / contract / resource | Callers and consumers found | Must not regress | Protected by |
|--------------------------------------|-----------------------------|------------------|--------------|
| `feature:eventbudget` module | `settings.gradle.kts`, `app/build.gradle.kts`, `ExpenseApplication` DI, 5 `app/detekt-baseline*.xml`, module baselines, Konsist `ArchitectureTest` | build, lint, architecture rule | `verifyAll`, updated Konsist rule |
| `Event`, `EventRepository`, `Ids.EventId`, `RecordLink.ToEvent` | `core:data`, `core:domain` + tests, `core:storage` (`ProExpenseStorage`, `EventMapper`, `SqlDelightEventRepository`, `FinanceRecordMapper`, `SqlDelightFinanceRecordRepository`, `SqlDelightImportExportRepository`, `PeopleCsv`) | records keep their link; export / import round trip | storage round-trip tests |
| `SharedCost.eventId`, `SharedCostRepository.eventId`, `PersonLedger.eventId` | `feature:sharedcost` `SharedCostUseCases`, `feature:debt` `PeopleUseCases`, ledger tests | Shared Costs and People behaviour outside a plan | existing ledger and use-case tests, adapted |
| `ObserveTagOptionsUseCase`, `SaveExpenseUseCases`, `LoggingFeatureEntry`, `QuickLogFlow`, `LoggingModule` | `feature:logging` | quick log tag and prefill; a plan chip | logging tests, `QuickLogPrefillTest` |
| `HistoryFeatureEntry.linkedEventId`, `JournalFlow`, `Lists.kt` `linkedEventId` | `feature:history`, `shared` | Journal linked label | history tests, screenshots |
| `EventBudgetCard`, `EventBudgetSummaryCard`, `EventBudgetTone` | `shared` ui/design, `UiCatalogContent`, `HomeScreen` | tone thresholds, Home tile | `EventBudgetToneTest`, screenshots |
| `ExpenseApp` events tab, `FeatureUiRegistry`, `HomeScreen` | `app` | tab → Home → exit; PIN lock cover | back-stack test |
| `OnboardingIllustration.EventBudget` | `feature:onboarding`, `shared` | name only, no behaviour | unchanged |
| Screenshot tests `EventBudgetScreenshotTest`, `EventDuplicateNameTest`, `TabScreensStressScreenshotTest` | `app` tests | baselines | re-recorded and verified |
| Documents REQ-PLN-1…3, TD-EVT-1, US-EVT-*, screens 07 and 08, `docs/pr-reviews/*.json` mentions | docs | no dangling reference | grep check at stage 6 |

## Build plan

| # | Step (dependency order) | Files | Verified by |
|---|-------------------------|-------|-------------|
| 1 | Domain model, ids, `RecordLink.ToPlan`, pure rules (`PlanSpent`, progress, trip, group balances) with tests first | `core:domain`, `feature:plan` commonMain | `verifyModuleTests` |
| 2 | Contracts and storage: tables, mappers, repositories, export / import / sync / clear-data | `core:data`, `core:storage` | storage round-trip tests |
| 3 | `feature:plan` module, DI, hub and core UI, `PlanCard`, previews | `feature/plan`, `shared` ui/design | compile, Roborazzi |
| 4 | Events flow (items, templates, record-from-item) | `feature:plan` events | tests, Roborazzi |
| 5 | Trips flow (days, bars, budget, categories) | `feature:plan` trips | tests, Roborazzi |
| 6 | Group costs flow (friends, fund, settle, pairs) | `feature:plan` groupcosts, `core:storage`, People reuse | tests, Roborazzi |
| 7 | Re-point consumers: logging, history, debt, sharedcost, app, Home, Quick Access | listed in the impact table | consumer tests |
| 8 | Remove `feature:eventbudget`, old docs, baselines; Konsist rule; wording tests (en, th, my) | settings, build, docs | `verifyAll` |

## Test plan

| Requirement / case / Required-verification item | Test type | Location |
|-------------------------------------------------|-----------|----------|
| PC1, PC6, PC9 validation | unit | `feature/plan/src/commonTest` |
| PC2–PC4 Spent per type, conversion, unrated, percent rounding at 100 % | unit | `commonTest` |
| PC7, PC10 lifecycle, delete unlinks | unit + storage | `commonTest`, `core/storage` tests |
| PC8, PC12 quick-log plan chip, Home highest ratio | unit | `feature/logging`, `app` |
| PC11 export / import / sync / clear-data round trip, unknown fields | storage | `core/storage` |
| E1–E11 items, templates, planned totals, record link / unlink | unit | `commonTest` |
| T1–T11 trip days, before / after, daily budget, can-spend, pace, categories | unit | `commonTest` |
| G1–G13 equal remainder, custom sum, fund left / short, transfers not spending, pairwise netting, settle part and full, undo, share record not double counted | unit | `commonTest` |
| Fund in writes a People `Settlement`; People and plan agree for the same friend | unit + storage | `commonTest`, `core/storage` |
| Every state matrix transition (table above) | state-sequence tests with a controllable fake | `app/src/test` |
| Every designed state, light and dark | Roborazzi baselines | `app/src/test/screenshots` |
| Back stack: tab → Home → exit, sheet closes first, PIN cover | Compose UI test | `app/src/test` |
| Shared roles measured equal (card, summary, header, action) | layout-bounds test | `app/src/test` |
| Wording keys (en, th, my) free of banned terms | unit | `app/src/test` |
| Package isolation of the three flows | Konsist | `ArchitectureTest` |
| iOS klibs compile | `verifyIosCompat` | gate |

**Cannot test in-session:** native-speaker review of th and my wording — flagged at the manual audit; device-only gestures — Roborazzi and Compose UI tests cover the rendered states.

## Risks and mitigations

- Type rules leak into the core — `PlanSpent` strategy per type and a Konsist rule between flow packages.
- Export, import or sync misses new data — a round-trip test per table before merge.
- Plan and People disagree on a friend's debt — one source (People `Settlement`) for You↔friend; tests cover fund-in and settle in both views.
- Records in a third currency vanish from Spent — shown as "N expenses without a rate", never silently dropped.
- Rewrite larger than an extension — core first, then each flow behind its own tests; the old service is removed only at step 8.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| Rates stay per record; plans convert only plan = record currency or plan = home currency | `SaveExpenseUseCases` (`exchangeRateRaw`), `US-CUR-4` |
| "Initial funds" is a shared fund held by You | the Group costs revision in the brainstorm |
| The 24-hour closed grace period is replaced by read-only closed | PC7 |
| The tab label changes to "Plans", the code name `HomeNavTab.Budget` stays | design report open question 1 |
| Old service data is dropped, no migration | brainstorm approval ("not released yet") |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Tab label "Budget" → "Plans" | Yes, label only |
| Settle accepts part payments | Yes, like People |
| "Save my share" records the share only | Yes (G10) |
| A payment made in People for the same friend also reduces the group's open items | Yes — one debt, one truth |

## As-built notes *(filled at stage 7)*

- Final option: B (hybrid ledger) · Deviations folded in from `implementation.md`: —
