# TD-PLN-2 — Plan setup screen, trip currency, group budget and friends

> **Service:** `feature:plan` · **Implements:** [REQ-PLN-4](../../product_requirements/plan/REQ-PLN-4.md) · **Amends:** [TD-PLN-1](TD-PLN-1.md) · **Status:** 📝 Proposed (stage 3 review)

## Scope
S1–S10 of REQ-PLN-4. No new module and no new dependency; the schema gains one small table and drops two group-only uses.

## Solution per requirement
| Req | Solution |
|-----|----------|
| S1, S2 | New route `PlanSetupScreen` in `ui/` replaces `EventCreateSheet` (kept `EventCreateFormState`, extended with `dates`, `friends`, `fund`, `budget`). One ViewModel-free hoisted state in `EventsFlow`, saved with `rememberSaveable` so rotation keeps it. A `dirty` check drives the discard dialog on both the arrow and system back. Edit plan reuses the screen (`mode = Edit`). |
| S3 | `CurrencyPickerScreen` (searchable list from `CurrencyCatalog`, recents from the plans' currencies and the last used) in `shared/ui/design` so other features can reuse it; replaces the chip row. |
| S4 | The existing `DateRangePickerScreen` (`shared/ui/design`) is reused; presets stay chips. |
| S5 | Group budget = existing `plan.limit_cents` (PC1); `Plan.limitCents` for groups now means the group's **total budget** against the group's whole Spent. "My share" is removed: `sumSpent` for groups counts every linked record in full. Fund stays in `plan_fund_entry`. |
| S6 | String keys renamed (`group_new_name` → `group_new_friend`, en/th/my). |
| S7 | `FriendPickerScreen`: `LazyColumn` over `FriendRepository.observeAll()`, query held in state, selection kept in a `Set<String>` independent of the query, index header only when > 30 rows, cap of 9 enforced in the pure `FriendSelection` class (commonMain, tested). |
| S8 | Group expense = the standard quick-log entry opened with `RecordLink.ToPlan(planId)` preselected (same path as "record from item", new callback `onRecordForPlan(planId)` in `PlansFeatureEntry` → `ExpenseApp`). "Pay from fund" is one chip in the plan link section of the entry, stored in the new `plan_fund_payment(record_id, plan_id)` table. |
| S9 | `GroupDetailScreen` drops the owes and settled sections; `GroupBalances`, `GroupExpenses` split code and `GroupSheets` split UI are deleted; `plan_pair_settlement` table and the shared-cost use by groups are removed (never released, no migration). |
| S10 | Pre-launch rule (TD-PLN-1): schema edited in place, no data migration needed; the S10 mapping applies only to preview data. |

## Options
| Challenge | A (recommended) | B | Why |
|-----------|-----------------|---|-----|
| Setup screen state | Hoisted state in the flow + `rememberSaveable` | New ViewModel per screen | The flow already hoists create state; a VM adds a module-wide pattern change for one form |
| Group expense entry | Reuse quick-log with a `ToPlan` preselection | A second, group-only entry | The user asked for "the same as the original entry"; one entry means one place to fix |
| Fund payment marker | New table `plan_fund_payment` | A flag column on `finance_record` | The record table is shared by every feature and sync format; a plan-owned table keeps `core:domain` free of plan concepts |
| Friends list scale | `LazyColumn` + in-memory filter | Paged DB query | Friends are a local list of at most thousands; in-memory filter keeps search instant and selection simple |

## Chosen design
### Class relationships
```mermaid
classDiagram
  class EventsFlow
  class PlanSetupScreen
  class CurrencyPickerScreen
  class FriendPickerScreen
  class FriendSelection
  class PlanFundPayments
  EventsFlow --> PlanSetupScreen
  PlanSetupScreen --> CurrencyPickerScreen
  PlanSetupScreen --> FriendPickerScreen
  PlanSetupScreen --> DateRangePickerScreen
  FriendPickerScreen --> FriendSelection
  PlansFeatureEntry --> PlanFundPayments
  PlansFeatureEntry ..> ExpenseApp : onRecordForPlan
  ExpenseApp --> QuickLogFlow : ToPlan prefill
```
`FriendSelection(maxFriends = 9)`: `toggle(id)`, `query`, `visible(all)`, `chosen`, `canChoose`. `PlanFundPayments`: `put(recordId, planId)`, `remove(recordId)`, `paidTotal(planId)`.

### Database schema
```mermaid
erDiagram
  plan ||--o{ plan_fund_payment : "fund pays"
  finance_record ||--o| plan_fund_payment : marks
  plan_fund_payment { text record_id PK
    text plan_id FK
    int updated_at }
```
| Table | Column | Change | Type | Key |
|-------|--------|--------|------|-----|
| `plan_fund_payment` | `record_id`, `plan_id`, `updated_at` | added (sync stamp + tombstone like the other plan tables, bundle gains a `payments` part) | text, text, int | PK `record_id`; index `plan_id` |
| `plan_pair_settlement` | all | removed (and from export, import, sync bundle, clear data) | | |
| `shared_cost` | `plan_id`, `paid_from_fund` | no longer written by groups; columns stay for the Shared Costs feature | | |
| `plan` | `limit_cents` | meaning for groups: total budget | | |

## UX description
New plan opens full screen from the type chooser; Create is enabled when the name and type rules hold (PC1) and, for groups, one friend is chosen. Pickers are full screens above it: back returns with entries intact. Group detail's "＋ Add expense" opens the quick-log entry with the plan chip set.

## State matrix
| Screen | State | Condition |
|--------|-------|-----------|
| Setup | pristine / dirty / invalid hints / saving | `dirty` = any field differs from its initial value; Create disabled while saving |
| Friend picker | loading / list / searching / no match / cap reached | loading until the first `observeAll()` emission; no match only when the query is non-blank **and** the list has settled |
| Currency picker | list / searching / no match | as above |
| Group detail | no budget / within / over; fund short | PC3–PC4, G4 |

| Transition | Allowed while settling | Forbidden |
|------------|------------------------|-----------|
| Type in friend search | previous list stays until the filter result is computed (same frame; pure function) | "No friend matches" for a non-blank query before the list has loaded; losing earlier ticks |
| Return from a picker | entries intact | blank form |
| Save plan | form disabled with progress | hub showing the old list without the new plan after closing |
| Add expense (quick log) → back | detail shows the new expense once saved | detail with spent not matching the list |

## Navigation stack
Hub → (type chooser) → Setup → Currency / Friends / Date range → back to Setup → Create → plan detail (Setup removed from the stack). Detail → Add expense (quick-log route, `ShellRoute.QuickLog`) → back to Detail. System back = arrow everywhere; Setup asks to discard when dirty. Back from the picker never discards the form. PIN lock draws above all of them (existing shell rule).

## Shared components
| Role | Decision |
|------|----------|
| Header with back and trailing Create | reuse `ProScreenHeader` / existing trailing action component |
| Currency list row | extract-to-`ui/design` (`CurrencyPickerScreen`) |
| Search field | reuse the design-system search field used in Journal |
| Checklist row (friend) | new `ProCheckRow` in `ui/design` (second use: Shared Costs people) |
| Discard dialog | reuse the existing confirm dialog |

## Engineering report
Challenges: keeping form state across pickers and rotation; scaling the friend list; preselecting a plan in the shared quick-log entry without making `feature:logging` depend on `feature:plan` (the existing `onRecordItem` callback route in `ExpenseApp` already composes them at the app layer — reused); keeping sync consistent with the new/removed tables.

## Engineering trade-offs
- Fund payment table vs flag column: one more sync part, but no change to the shared record format.
- Dropping settle: loses the owes view until cloud sync; the old code (about 900 lines incl. tests) is deleted rather than hidden.
- `limit_cents` reused for the group budget: no column change, but its meaning depends on type (documented in `Plan.kt` KDoc).

## Impact analysis
Callers searched: `EventCreateSheet`/`EventCreateFormState` (EventsFlow, previews, `EventBudgetScreenshotTest`, `TripCurrencyPickerTest`), `GroupBalances` and settle code (`GroupDetailScreen`, `GroupHost`, `PlanRecap`, hub card, `SqlDelightPlanRepositories`, sync bundle, import/export, clear data, tests), `shared_cost.paid_from_fund` (Shared Costs untouched). Affected outside the module: `ExpenseApp` (new callback), `feature:logging` entry gets a "Pay from fund" chip through its existing link section (no feature→feature import), export/import/sync bundle formats, 12 screenshot baselines, strings en/th/my. Must not regress: Event and Trip detail, hub, archive, sync of other plan tables.

## Build plan
1. Pure logic: `FriendSelection`, group spent/budget rule, fund payments (tests first). 2. Storage: `plan_fund_payment`, remove pair settlement, export/import/sync/clear. 3. Pickers (`CurrencyPickerScreen`, `FriendPickerScreen`, `ProCheckRow`). 4. `PlanSetupScreen` + flow wiring + discard. 5. Group detail, remove split/settle code. 6. Quick-log link + fund chip. 7. Strings, baselines, docs.

## Test plan
Unit: `FriendSelectionTest` (kept across search, cap 9), group spent counts in full, fund left = put in − payments, storage/sync round trip for payments. UI: setup screen states, discard on arrow and system back, picker transitions (no flash of "no match"), Roborazzi for the new screens light and dark, group detail, wording test for "New friend". Back-stack tests per the navigation section.

## Risks and mitigations
| Risk | Mitigation |
|------|------------|
| Large deletion of settle code breaks hub/recap | grep + compile + existing hub tests updated first |
| Quick-log chip leaks plan concepts into logging | chip is a generic "pay from" option supplied by the app layer |
| Friend list performance | lazy list with stable keys, in-memory filter |

## Assumptions & sources
Read: `TD-PLN-1`, `Plan.kt`, `PlansFeatureEntry` (record-from-item), `ExpenseApp` shell routes, `FriendRepository`, `shared/.../DateRangePickerScreen.kt`, `LoggingFeatureEntry` link kinds. Assumed: pre-launch (no migration), the S9 removal of settling, and that the entry's existing plan link UI can host one extra chip.

## Open questions
None blocking; defaults taken: friend index threshold 30, recent currencies = last 5 used.
