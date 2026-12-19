## TD-PLN-1 — Plan service: core, three flows, removal of the old events service

> **Service:** `feature:plan` · **Requirements:** Plan core PC1–PC14, REQ-PLN-1, REQ-PLN-2, REQ-PLN-3 · **Screens:** as in the PRDs
> **Status:** 📝 Proposed

### Scope
Replace `feature:eventbudget` with `feature:plan`: the Plan core plus the Events, Trips and Group costs
flows, with a new domain model, repository contracts, storage and tests. Remove the old service and every
reference to it. Out of scope: reporting, notifications, changing a plan's type, debt simplification.

### Solution per requirement
| Requirement | Solution | Where |
|-------------|----------|-------|
| PC1, PC6, PC9 | `Plan` model; `ValidatePlanInput` (name, uniqueness, limit range, date order); currency edit allowed only while `linkedCount == 0` | `core:domain`, `feature:plan` commonMain |
| PC2–PC4 | `PlanSpent` per type (linked records for Event / Trip, Your share for Group), conversion with `CurrencyRateRepository`, unrated amounts excluded and counted; `ComputePlanProgress` (left, r, tone, percent rounded down within / up over) | `feature:plan` commonMain |
| PC5 | `PlanHubState` (filters, sort keys, per-type card summary, archived count) | `feature:plan` commonMain + androidMain UI |
| PC7, PC10 | Lifecycle use cases: close, reopen, archive, unarchive, delete (unlink records and shared costs in one transaction) | `feature:plan`, `core:storage` |
| PC8, PC12 | `PlanRepository.observeActive(types = EVENT, TRIP)` read by the quick log in `feature:logging` through `core:data` — no feature-to-feature dependency; Home header picks the highest r | `core:data`, `feature:logging`, `app` |
| PC11 | New tables and fields in export, import, sync and clear-data; unknown fields ignored on read | `core:storage` |
| E1–E11 | `PlanItem`; templates as constant data; planned totals per priority; record-from-item links `plan_item.linked_record_id`; deleting a record clears the link (keeps `bought`) | `feature:plan` events package, `core:storage` |
| T1–T11 | `trip_currency_code` on the plan; trip days, day grouping (before / during / after, device time zone), daily budget, can-spend per day, pace, planned vs spent | `feature:plan` trips package |
| G1–G13 | `plan_person` (friends, fund holder flag); `plan_fund_entry` (money put in); `SharedCost` rows with `plan_id` and `paid_from_fund`; `GroupBalances` nets per pair: fund entries (owed back by the holder), fund-paid expenses (paid by the holder), direct payers, minus `plan_settlement` rows; settle = insert a `plan_settlement` of the pair's current net; R9 share record reused | `feature:plan` groupcosts package, `core:data` `SharedCostRepository` |

### New dependencies
None — SQLDelight, Koin, Compose and kotlinx-datetime already cover it.

### Current state
- `feature/eventbudget/…` (use cases, `EventsFlow`, list, detail, create and actions sheets, entry, DI).
- `core/domain`: `Event.kt`, `Ids.kt` (`EventId`), `RecordLink.kt` (`ToEvent`, `EVENT:<id>`), `SharedCost.kt` (`eventId`, `payerId`, `settledParticipantIds`), `PersonLedger.kt` (`eventId`).
- `core/data`: `EventRepository.kt`, `SharedCostRepository.kt`.
- `core/storage`: `Event.sq`, `SharedCost.sq`, `SqlDelightEventRepository`, `EventMapper`, import / export, sync, clear-data.
- Consumers: `app` (`ExpenseApp`, `FeatureUiRegistry`, `HomeScreen`, `QuickAccessPickerSheet`, catalog, build and detekt baselines), `feature:logging` (event chip), `feature:history`, `feature:debt` (`PeopleUseCases`), tests and screenshot tests.

### Technical challenges
| # | Challenge | Why it is hard here | Requirement |
|---|-----------|---------------------|-------------|
| 1 | One core, three flows in one module | Type rules can leak into the limit logic | PC2–PC4 |
| 2 | Spent differs by type | Group Spent is your share, not linked records | PC2, G3 |
| 3 | No double counting | "Save my share" creates a record that must not add to a Group's Spent again | G7 |
| 4 | Foreign currency with manual rates | A rate may be missing; totals must stay honest | PC2, T2 |
| 5 | Pairwise debts across a fund and direct payers | Per-cost `settledParticipantIds` cannot express netting with fund money; settlements need their own rows | G2, G6, G7 |
| 6 | Removing the old service cleanly | Many consumers, baselines and docs | all |

### Options
| Criterion | A — Dedicated tables per concern (chosen) | B — One plan table with a JSON blob | C — A table per type |
|-----------|--------------------------------------------|--------------------------------------|----------------------|
| Architecture fit | Matches the per-entity SQLDelight tables | Breaks the typed-column pattern | Duplicates the core |
| Product principles | Clean export and sync per row | Opaque to export | Fine |
| Blast radius | plan, plan_item, plan_person, plan_fund_entry, plan_settlement, trip_category_plan | One table | Three tables, three repositories |
| Risk and reversibility | Low | Medium (blob versioning) | Medium |
| Testability | Row-level tests | Parsing tests | Per type |
| Effort | Medium | Low | High |

**Recommended:** A. **Rejected:** B (opaque data, versioning risk), C (repeats the core three times).

### Chosen design
- **Module order:** `core:domain` (Plan, PlanType, PlanItem, PlanPerson, ids, `RecordLink.ToPlan`) → `core:data` (`PlanRepository`, `PlanItemRepository`, `SharedCostRepository` with `planId`) → `core:storage` (tables, mappers, repositories, export / import / sync / clear-data) → `feature:plan` (commonMain rules; androidMain UI, DI, entry) → `feature:logging` (plan chip via `PlanRepository`), `feature:sharedcost` (**Add to plan**), `feature:debt` (`planId`) → `app` (registry, routes, Home, Quick Access) → remove `feature:eventbudget`, `Event`, `EventRepository`, `Event.sq`.
- **Packages:** `core`, `events`, `trips`, `groupcosts`; the three flow packages never import each other (Konsist rule).
- **Data:** integer cents with a currency code; limit and costs ≤ 999,999,999.99. Schema written fresh and edited in place (never released). `is_archived` is a flag beside `status`, so unarchive restores Active or Closed.
- **Spent cache:** Event / Trip use the existing cached-spent transaction pattern on record save, edit and delete; Group Spent is computed from its shared costs (bounded, at most a few hundred rows).
- **Logic:** limit math, percent rounding, day grouping, pace, planned totals, pairwise balances and settle are pure `commonMain` functions.
- **UI:** one route per detail type with a ViewModel exposing `StateFlow`; stateless content composables with a `@Preview` per state; shared `ui/design` components (ring card, summary card, chips, sheets, rows); the bars row uses the shared horizontal fading edge.
- **Errors:** save failures return `Result.Failure` shown as a retry message; an empty, settled or "all bought" state is shown only once the data has loaded.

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
  class PlanProgress { +spent +left +ratio +tone +percent +unratedCount }
  class ComputePlanProgress
  class PlanItem { +title +priority +expectedCents +bought +linkedRecordId +position }
  class TripView { +days +byDay +before +after +dailyBudget +canSpendPerDay +pace }
  class GroupBalances { +myShare +groupTotal +fundIn +fundPaid +fundLeft +pairs: List~Debt~ }
  class FundEntry { +personId +cents +date }
  class Settlement { +fromId +toId +cents +date }
  class Debt { +debtor +creditor +cents }
  class PlanRepository { <<interface core:data>> }
  class PlanItemRepository { <<interface core:data>> }
  class SharedCostRepository { <<interface core:data>> }
  Plan --> PlanType
  Plan --> PlanStatus
  ComputePlanProgress --> PlanProgress
  Plan "1" --> "0..*" PlanItem : EVENT
  Plan "1" --> "0..*" PlanPerson : GROUP
  Plan "1" --> "0..*" SharedCost : GROUP via planId
  GroupBalances --> Debt
  Plan "1" --> "0..*" FundEntry : GROUP
  Plan "1" --> "0..*" Settlement : GROUP
  GroupBalances ..> SharedCostRepository
  PlanRepository ..> Plan
  PlanItemRepository ..> PlanItem
```

New: Plan, PlanType, PlanStatus, PlanProgress, ComputePlanProgress, PlanItem, PlanPerson, FundEntry, Settlement, TripView, GroupBalances, Debt, PlanRepository, PlanItemRepository. Changed: SharedCost (`eventId` → `planId`, new `paidFromFund`), PersonLedger (`eventId` → `planId`), RecordLink (`ToEvent` → `ToPlan`). Removed: Event, EventStatus, EventRepository.

### Database schema

```mermaid
erDiagram
  plan ||--o{ plan_item : has
  plan ||--o{ plan_person : includes
  plan ||--o{ plan_fund_entry : funds
  plan ||--o{ plan_settlement : settles
  plan ||--o{ trip_category_plan : plans
  plan ||--o{ shared_cost : groups
  plan ||--o{ finance_record : links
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
    int cached_spent_cents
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
    text person_id FK
    int holds_fund
  }
  plan_fund_entry {
    text id PK
    text plan_id FK
    text person_id FK
    int cents
    int created_at
  }
  plan_settlement {
    text id PK
    text plan_id FK
    text from_person_id
    text to_person_id
    int cents
    int created_at
  }
  trip_category_plan {
    text plan_id FK
    text category_id
    int planned_cents
  }
```

Linked expenses use the link kind `PLAN:<id>`; `shared_cost.event_id` and the ledger's `event_id` become
`plan_id`; the old `event_record` table is dropped. Dates are stored as ISO local dates, so day grouping
does not shift with the time zone.

### Main sequences

```mermaid
sequenceDiagram
  participant U as User
  participant Q as Quick log
  participant R as FinanceRecordRepository
  participant P as PlanRepository
  participant C as ComputePlanProgress
  U->>Q: add expense, choose plan
  Q->>R: save record (link PLAN:id)
  R->>P: update cached spent (same transaction)
  P->>C: spent, limit, rates
  C-->>U: Left, percent, within / exceeded
```

```mermaid
sequenceDiagram
  participant U as User
  participant G as Group detail
  participant S as PlanGroupRepository
  U->>G: Settle "You owe Min $36"
  G->>S: read fund entries, plan costs, settlements
  G->>G: net per pair (You owe Min $36)
  G->>S: insert plan_settlement You→Min $36
  S-->>G: balances recomputed
  G-->>U: pair removed, Undo offered
```

### Migration
None — the old service was never released. Remove `feature:eventbudget` and its `settings.gradle.kts`
entry, DI and Roborazzi baselines; replace its detekt and lint baseline entries; replace `REQ-EVT-1`,
`TD-EVT-1`, `US-EVT-*` with the plan documents and new `US-PLN-*` stories; re-point Home, Quick Access,
Reports, `feature:logging`, `feature:history`, `feature:sharedcost` and `feature:debt`.

### Test plan
- `commonTest`: validation; Spent per type, conversion and unrated; percent rounding at 100 %; items and planned totals; record-from-item link and unlink; trip days, before / after, daily budget, can-spend, pace; equal remainder and custom sum; fund left and short, transfers not spending, pairwise netting with fund and direct payers, settle, undo, new amounts after settle; share record not double counted.
- Storage: round trip per table; export / import / sync with unknown fields; clear-data; delete unlinks.
- App: Roborazzi per designed state and theme; back-stack test; shared-component size test; state-transition tests recording intermediate states (filter, tick, record, settle / undo, budget on / off).
- Wording test for en, th, my; Konsist package rule; `verifyIosCompat`.

### Risks
| Risk | Mitigation |
|------|------------|
| Type rules leak into the core | Core takes a `PlanSpent` strategy per type; Konsist rule between flow packages |
| Export, import or sync misses new data | Round-trip tests for every table before merge |
| Pairwise view diverges from Shared Costs' own balances | Splits outside a plan keep `settledParticipantIds`; inside a plan `GroupBalances` is the single source; tests cover a split moved into a plan |
| Rewrite is larger than an extension | Core first, then Events, Trips, Group costs, each behind its own tests |

---

Starting draft from brainstorm BRN-EVT-1 (final approval). Pipeline stage 3 reviews and completes it.
