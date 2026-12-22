# TD-PLN-2 — Plan setup screen, plan currency, group budget and friends

> `DateRangePickerScreen` named below was replaced by `DateRangePickerSheet` (TD-UI-4).

> **Service:** `feature:plan` · **Implements:** [REQ-PLN-4](../../product_requirements/plan/REQ-PLN-4.md) · **Amends:** [TD-PLN-1](TD-PLN-1.md) · **Status:** ✅ Implemented

## Scope
S1–S10 of REQ-PLN-4. No new module and no new dependency; the schema gains one small table and drops two group-only uses.

## Solution per requirement
| Req | Solution |
|-----|----------|
| S1, S2 | New route `PlanSetupScreen` in `ui/` replaces `EventCreateSheet` (kept `EventCreateFormState`, extended with `dates`, `friends`, `fund`, `budget`). One ViewModel-free hoisted state in `EventsFlow`, saved with `rememberSaveable` so rotation keeps it. A `dirty` check drives the discard dialog on both the arrow and system back. Edit plan reuses the screen (`mode = Edit`). |
| S3 | A plan-side screen composing `SearchField` + `CurrencyPickerContent` (the More › Currency form) over `CurrencyCatalog`, recents from the plans' currencies; replaces the chip row. |
| S4 | The existing `DateRangePickerScreen` (`shared/ui/design`) is reused behind the existing date pills; presets dropped. |
| S5 | Group budget = existing `plan.limit_cents` (PC1); `Plan.limitCents` for groups now means the group's **total budget** against the group's whole Spent. "My share" is removed: `sumSpent` for groups counts every linked record in full. Fund stays in `plan_fund_entry`. |
| S6 | String keys renamed (`group_new_name` → `group_new_friend`, en/th/my). |
| S7 | `FriendsInlineSection` inside `PlanSetupScreen` (no separate screen, manual-audit feedback): chips for the chosen friends, a search over `FriendRepository.observeAll()` and at most 5 suggestions from the pure `FriendSelection.suggest` (commonMain, tested) with a "N more" count, so a list of any size stays short on a scrolling form; the chosen friends live in the setup form state (saved with it); cap of 9 enforced in `FriendSelection`. |
| S8 | Group expense = the standard quick-log entry opened with `RecordLink.ToPlan(planId)` preselected (same path as "record from item": `PlanItemRecordRequest` with `knownRecordIds`, new callback `onRecordForPlan(planId)` in `PlansFeatureEntry` → `ExpenseApp`). The entry is unchanged; when the new record appears and the group has fund money left, the plan side stores it in `plan_fund_payment(record_id, plan_id)` and shows the toast "Paid from the fund · Change". |
| S9 | `GroupDetailScreen` drops the owes and settled sections; `GroupBalances`, `GroupExpenses` split code and `GroupSheets` split UI are deleted; `plan_pair_settlement` table and the shared-cost use by groups are removed (never released, no migration). |
| S10 | Pre-launch rule (TD-PLN-1): schema edited in place, no data migration needed; the S10 mapping applies only to preview data. |

## Options
| Challenge | A (recommended) | B | Why |
|-----------|-----------------|---|-----|
| Setup screen state | Hoisted state in the flow + `rememberSaveable` | New ViewModel per screen | The flow already hoists create state; a VM adds a module-wide pattern change for one form |
| Group expense entry | Reuse quick-log with a `ToPlan` preselection, entry unchanged | A second, group-only entry, or a fund chip inside the entry | The user asked for "the same as the original entry"; one entry means one place to fix, and `feature:logging` learns nothing about plans |
| Fund payment marker | New table `plan_fund_payment` | A flag column on `finance_record` | The record table is shared by every feature and sync format; a plan-owned table keeps `core:domain` free of plan concepts |
| Friends list scale | `LazyColumn` + in-memory filter | Paged DB query | Friends are a local list of at most thousands; in-memory filter keeps search instant and selection simple |

## Chosen design
### Class relationships
```mermaid
classDiagram
  class EventsFlow
  class PlanSetupScreen
  class CurrencyPickerScreen
  class FriendsInlineSection
  class FriendSelection
  class PlanFundPayments
  EventsFlow --> PlanSetupScreen
  PlanSetupScreen --> CurrencyPickerScreen
  PlanSetupScreen --> FriendsInlineSection
  PlanSetupScreen --> DateRangePickerScreen
  FriendsInlineSection --> FriendSelection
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
| Setup friends section | loading / suggestions / searching / no match / cap reached / more than 5 matches | loading until the first `observeAll()` emission; no match only when the query is non-blank **and** the list has settled |
| Currency picker | list / searching / no match | as above |
| Group detail | no budget / within / over; fund short | PC3–PC4, G4 |

| Transition | Allowed while settling | Forbidden |
|------------|------------------------|-----------|
| Type in friend search | previous list stays until the filter result is computed (same frame; pure function) | "No friend matches" for a non-blank query before the list has loaded; losing earlier ticks |
| Return from a picker | entries intact | blank form |
| Save plan | form disabled with progress | hub showing the old list without the new plan after closing |
| Add expense (quick log) → back | detail shows the new expense once saved | detail with spent not matching the list |

## Navigation stack
Hub → (type chooser) → Setup (friends chosen in place) → Currency / Date range → back to Setup → Create → plan detail (Setup removed from the stack). Detail → Add expense (quick-log route, `ShellRoute.QuickLog`) → back to Detail. System back = arrow everywhere; Setup asks to discard when dirty. Back from the picker never discards the form. PIN lock draws above all of them (existing shell rule).

## Shared components
Stage 3 feedback: every new screen is composed from what exists (prototype rendered from the real components).

| Role | Decision |
|------|----------|
| Screen header | reuse `ProFlatHeader` (eyebrow + title + back), as More › Currency and the plan details |
| Setup fields | reuse the create sheet's `EventFieldGroup`, name field, date pills, `EventBudgetField`, fund rows (template chips removed with the templates) (made `internal`, moved from the sheet into the screen) |
| Bottom action | reuse `ProButton` Primary Lg pinned at the bottom, as every full screen |
| Picker field row (trip currency, choose friends) | new `PlanPickerField` in `feature:plan`: the name field's border, shape and padding + `ProAvatar` + chevron |
| Currency screen | reuse `SearchField` + `CurrencyPickerContent` (the More › Currency form) |
| Friend cards | extract `ProSelectableCard` to `ui/design` from `CurrencyPickerContent`'s row (tint + border + check) and use it in both pickers |
| Date range | reuse `DateRangePickerScreen` |
| Discard | reuse `ProAlertDialog` (Danger confirm) |
| Group detail | reuse the Event/Trip detail column: `EventDetailHeader`, `EventBudgetSummaryCard`, the group fund card, `ProSectionHeader` + `ProTextAction` "+ Add expense", `EventLinkedExpenseCard` |
| Expense entry | reuse `AddExpenseDetailsScreen` unchanged; the fund mark is set by the plan side (toast "Paid from the fund · Change") |

## Engineering report
Challenges: keeping form state across pickers and rotation; scaling the friend list; preselecting a plan in the shared quick-log entry without making `feature:logging` depend on `feature:plan` (the existing `onRecordItem` callback route in `ExpenseApp` already composes them at the app layer — reused); keeping sync consistent with the new/removed tables.

## Engineering trade-offs
- Fund payment table vs flag column: one more sync part, but no change to the shared record format.
- Dropping settle: loses the owes view until cloud sync; the old code (about 900 lines incl. tests) is deleted rather than hidden.
- `limit_cents` reused for the group budget: no column change, but its meaning depends on type (documented in `Plan.kt` KDoc).

## Impact analysis
Callers searched: `EventCreateSheet`/`EventCreateFormState` (EventsFlow, previews, `EventBudgetScreenshotTest`, `TripCurrencyPickerTest`), `GroupBalances` and settle code (`GroupDetailScreen`, `GroupHost`, `PlanRecap`, hub card, `SqlDelightPlanRepositories`, sync bundle, import/export, clear data, tests), `shared_cost.paid_from_fund` (Shared Costs untouched). Affected outside the module: `ExpenseApp` (new callback), `CurrencyPickerContent` (row extracted to `ProSelectableCard`; More › Currency and onboarding baselines must stay identical), export/import/sync bundle formats, 12 screenshot baselines, strings en/th/my. Must not regress: Event and Trip detail, hub, archive, sync of other plan tables.

## Build plan
1. Pure logic: `FriendSelection`, group spent/budget rule, fund payments (tests first). 2. Storage: `plan_fund_payment`, remove pair settlement, export/import/sync/clear. 3. Pickers: extract `ProSelectableCard`, currency screen, `FriendPickerScreen`, `PlanPickerField`. 4. `PlanSetupScreen` + flow wiring + discard. 5. Group detail, remove split/settle code. 6. Quick-log link (`onRecordForPlan`) + fund mark and toast. 7. Strings, baselines, docs.

## Test plan
Unit: `FriendSelectionTest` (kept across search, cap 9), group spent counts in full, fund left = put in − payments, storage/sync round trip for payments. UI: setup screen states, discard on arrow and system back, picker transitions (no flash of "no match"), Roborazzi for the new screens light and dark, group detail, wording test for "New friend". Back-stack tests per the navigation section.

## Risks and mitigations
| Risk | Mitigation |
|------|------------|
| Large deletion of settle code breaks hub/recap | grep + compile + existing hub tests updated first |
| Fund mark set after save could miss a record | same `knownRecordIds` diff that record-from-item already uses, with a test |
| Friend list performance | lazy list with stable keys, in-memory filter |

## Assumptions & sources
Read: `TD-PLN-1`, `Plan.kt`, `PlansFeatureEntry` (record-from-item), `ExpenseApp` shell routes, `FriendRepository`, `shared/.../DateRangePickerScreen.kt`, `LoggingFeatureEntry` link kinds. Assumed: pre-launch (no migration), the S9 removal of settling, and that the entry's existing plan link UI can host one extra chip.

## Open questions
None blocking; defaults taken: friend index threshold 30, recent currencies = last 5 used.

## Implementation notes (decisions taken during the build)

- The type chooser stays at the top of the setup screen in create mode; the title and button follow the type.
- Group detail reuses `EventDetailScreen` with the group fund card, the friends section and a "From the fund" row note; there is no separate group detail screen.
- The group's "+ Add Expense" reuses the plan-item record hook (`PlanItemRecordRequest` with `itemId = null`), so the app shell needs no new callback.
- The paid-from-fund mark is applied only when the fund had money left before the expense.
- Dates stay required (no Clear); friend lists use search plus a lazy list instead of an A–Z index.
- Friends with money in the fund are locked on the setup screen when editing a group (their chip and card do not untick).
- Manual-audit feedback ("Friend list shouldn't be in a separate screen"): `FriendPickerScreen` was removed; friends are chosen in the setup screen's FRIENDS section (`FriendsInlineSection`, `FriendSelection.suggest`).
- S10 needs no migration: the plan tables were never released.
- Searching a name that already exists in People hides "New friend" so no duplicate is created.
- **Currency for every plan type (S3):** `GroupCreateRequest.currencyCode`, `useCases.create` takes the chosen currency for events too, `edit` gets `hasLinkedExpenses` from the plan's linked records, and `EventCreateFormState.currencyLocked` disables the picker row once an expense is linked (PC9) — Spent only counts records in the plan currency, so a later change would drop them.
- **Expense linkage (S8):** `ObserveTagOptionsUseCase` offers groups as well as events and trips; `planEntryState` (feature:logging) builds the entry for Add expense / Record item in the plan's currency, dated now, default category; linked rows format each record in its own currency.
