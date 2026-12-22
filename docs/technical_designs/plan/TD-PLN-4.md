# TD-PLN-4 — Confirm a bought item: popup, one atomic save, tick that stays

> **Service:** `feature:plan` (with `core:data`, `core:storage`, `shared`, `app`) · **Requirements:** [REQ-PLN-1](../../product_requirements/plan/REQ-PLN-1.md) E5, E14–E19 · **Screens:** 23
> **Status:** ✅ Implemented

## Scope

Cases C6, C21, C24–C38. Not covered: trips, group costs, the expense entry itself, adding a new category from the item form.

## Solution per requirement

| Requirement | Solution | Where |
|-------------|----------|-------|
| E14 popup first | The checkbox calls a new `onConfirmItem`; **Record** keeps `onRecord` | `EventItemsSection`, `EventsFlow` |
| E15 save, link, tick | `ConfirmItemBought` builds the expense; `PlanItemRepository.confirmBought` writes expense and tick in one transaction | `feature:plan` commonMain, `core:data`, `core:storage` |
| E15 no rate | The use case returns `NeedsRate`; the flow calls the existing `onRecordItem` with the title and amount | `feature:plan`, `app` unchanged |
| E16 tick only | The same call without an expense | same |
| E17 final | The update only touches a row that is not bought; nothing sets `bought` back | `Plan.sq` |
| E19 item category | `PlanItem.categoryId`, chosen in the item form with `CategoryPicker`; missing or unknown → default category | `core:domain`, `core:storage`, `EventItemSheetContent`, `ConfirmItemBought` |
| E18 Record stays | Status line shows **Record** for a bought item with no linked expense | `EventItemsSection`, `PlanPageBuilder` |

## New dependencies

None.

## Current state

- `EventItemsSection.kt` `EventItemRow`: the checkbox and the **Record** link both call `actions.onRecord(row)`; a bought row without an expense shows only "Bought".
- `EventsFlow.kt` → `PlansFeatureEntry.kt` → `ExpenseApp.kt`: `onRecordItem` opens the expense entry; a `LaunchedEffect` in `PlansFeatureEntry` finds the new record and calls `PlanItemUseCases.linkRecord`, a second, separate write.
- `SqlDelightFinanceRecordRepository.upsert` stamps the checksum and releases item links in one transaction. `SqlDelightPlanItemRepository.upsert` replaces the whole item row. Both use the same database.
- `LogExpenseUseCase` lives in `feature:logging`, which `feature:plan` must not depend on.
- `ProAlertDialog` has no content slot, no unavailable or loading Confirm, no back handling and no scrolling.
- `EventItemSheetContent` has title, cost and priority. `CategoryPicker` in `shared` is used by the expense entry and the default-category screen; `app` already builds its default and custom lists with their types.
- `PlanCsv` items are read by position with a minimum column count, and sync carries the same CSV.
- The item sheet always shows "$" and "USD", also for a plan in another currency.
- Rates: the app stores only plan rates (`PlanRate`, plan units for one unit of a currency). There is no app-wide rate table.

## Technical challenges

| # | Challenge | Why it is hard here | Requirement |
|---|-----------|---------------------|-------------|
| 1 | Expense and tick are saved together or not at all | They live in two repositories; today they are two writes | E15, C29, C30 |
| 2 | Save an expense from a plan | The save logic is in another feature | E15 |
| 3 | A popup with a switch, a field and a saving state | The shared popup only holds text and two buttons, and 17 files use it | E14, E15 |
| 5 | An item needs a category that can later be deleted | The item outlives the category; older data has none | E19 |
| 4 | No wrong state between Confirm and the ticked row | Items and records arrive in separate emissions | E14, E17 |

## Options

### 1 — Saving together

| Criterion | A — One storage call, one transaction | B — Two saves, undo the first if the second fails | C — Reuse today's "find the new record" link |
|---|---|---|---|
| Architecture fit | one method on `PlanItemRepository` | no contract change | no contract change |
| Risk | none left half-saved, even if the app is killed | app killed between the two leaves an expense without a tick; the user saves it twice | same as B, and it guesses which record is new |
| Testability | storage test plus fake | needs failure and kill cases | hard |
| Size | small–medium | small | smallest |

**Recommended: A.** Money is never saved twice or left without its tick. **Rejected:** B — a kill between writes duplicates an expense; C — two writes and a guess.

### 2 — Building the expense

| Criterion | A — In `feature:plan` through `core:data` | B — Callback to `app`, which calls `feature:logging` |
|---|---|---|
| Architecture fit | allowed by the module rules | allowed, but `app` holds a business step |
| Atomic with the tick | yes | no: `LogExpenseUseCase` writes on its own |
| Size | small | medium |

**Recommended: A.** The expense is simple (title, amount, now, default category, event). **Rejected:** B — it cannot join the transaction.

### 3 — The popup

| Criterion | A — Extend `ProAlertDialog` with optional parameters | B — New popup component | C — Bottom sheet |
|---|---|---|---|
| Consistency | one popup in the app | a second popup that drifts | not the approved design |
| Blast radius | defaults keep the other callers as they are | none | — |

**Recommended: A.** Existing baselines prove nothing else moved. **Rejected:** B — duplicates the shared popup; C — differs from the approved option.

### 4 — State

| Criterion | A — Plain state holder in commonMain | B — `remember` variables in `EventsFlow` | C — New Android ViewModel |
|---|---|---|---|
| Testability | every in-between state recorded in a unit test | only through the UI | good |
| Fit | shared with iOS | matches today, but `EventsFlow` already holds about 20 variables | `feature:plan` has no ViewModels |

**Recommended: A.** **Rejected:** B — transitions cannot be proven cheaply; C — a new pattern for one popup.

### 5 — The item's category

| Criterion | A — Optional column, default used when empty | B — Required column | C — Remember it outside the database |
|---|---|---|---|
| Old and imported items | work as they are | need a value written for each | work |
| Deleted category | cleared in the same transaction | must be rewritten to another | stale entry |
| Export, import, sync | one more column at the end | the same, but older files fail | missing |

**Recommended: A.** **Rejected:** B — breaks older files; C — not exported or synced.

## Chosen design

- **Module impact:** `core:domain` → `core:data` → `core:storage` → `shared` → `feature:plan`. `app` passes `defaultCategoryId` and the category lists (expense types only) to `PlansTab`, and uses the item's category in the `onRecordItem` prefill.
- **Contract:** `PlanItemRepository.confirmBought(itemId: String, record: FinanceRecord?): Result<Boolean>`. True when this call ticked the item; false when it was already bought, and then nothing is written.
- **Storage:** in one transaction: read the item; missing → error; bought → false; write the record if given; `UPDATE plan_item SET bought = 1, linked_record_id = :recordId WHERE id = :id AND bought = 0`. The record write (checksum, insert, release of links) moves from `SqlDelightFinanceRecordRepository` into one internal function that both repositories call.
- **Logic (`commonMain`):** `ConfirmItemBought(plans, items, newRecordId, now)` returns `Ticked`, `NeedsRate`, `InvalidAmount`, `NotEditable` or `Failed`.
  - Amount: the item's cost read again at Confirm when it is above 0, else the typed amount; above 0 and at most 999,999,999.99.
  - Expense: note = item title, plan currency, `RecordType.EXPENSE`, the item's category if it still exists as an expense category, else the default, now, `RecordLink.ToPlan(planId)`.
  - Home amount: same currency → same money. A plan rate for the home currency → plan cents ÷ rate, rounded half up to the home currency's minor unit; over the limit → `InvalidAmount`. No such rate → `NeedsRate`.
- **Item form:** `EventItemFormState` and `DraftPlanItem` gain `categoryId`, so items listed while creating an event keep it. A new item starts on the default category. The cost field also takes the plan's symbol and code, because the popup sends people here to change the amount.
- **Category deleted:** `SqlDelightCategoryRepository.delete` also clears `plan_item.category_id`, in its existing transaction.
- **State holder:** `ItemConfirmState(itemId, title, fixedCents?, saveExpense, amountRaw, needsRate, saving, failed)` with `canConfirm`. Item id, switch and typed amount are saveable, so rotation keeps the popup.
- **UI:** `ItemConfirmDialog` in `feature/plan/.../ui/events/`, previews for each state, hosted in `EventsFlow`.
- **Platform seams and iOS:** none new; the logic is in `commonMain`.
- **Errors:** a failed write shows the message and keeps the entry. A plan closed or an item removed meanwhile closes the popup.
- **Security and privacy:** no network, no new data, no logging of titles or amounts; the expense goes through the same encrypted database, checksum, export and sync as any other.

### UX description

| Action | Result | Feedback | Reversible |
|---|---|---|---|
| Tap the checkbox (to buy) | Popup | fade and scale of the shared popup | yes, Cancel |
| Switch row | Amount block shows or hides; the line under the title changes | ripple on the row, state read by TalkBack | yes |
| Confirm, switch on | Expense saved, item ticked | spinner in Confirm, then the popup closes on the ticked row | tick no; the expense can be deleted |
| Confirm, switch off | Item ticked | same | no |
| Cancel, outside, back | Popup closes | fade | nothing changed |
| Record | Expense entry | screen transition | yes, until saved |

Inert: the popup card itself and the fixed amount. The worst a stray tap can do is open or close the popup; the final step needs Confirm.

### Class relationships

```mermaid
classDiagram
  class EventItemsSection { <<changed>> onConfirm onRecord }
  class EventsFlow { <<changed>> }
  class ItemConfirmDialog { <<new>> }
  class ProAlertDialog { <<changed>> content confirmEnabled confirmLoading }
  class ItemConfirmHolder { <<new>> state: StateFlow }
  class ConfirmItemBought { <<new>> }
  class PlanItemRepository { <<changed>> confirmBought() }
  class PlanRepository { <<existing>> getById() getRates() }
  class SqlDelightPlanItemRepository { <<changed>> }
  class RecordWriter { <<new, internal>> }
  class SqlDelightFinanceRecordRepository { <<changed>> }
  EventItemsSection --> EventsFlow
  EventsFlow --> ItemConfirmDialog
  EventsFlow --> ItemConfirmHolder
  ItemConfirmDialog --> ProAlertDialog
  ItemConfirmHolder --> ConfirmItemBought
  ConfirmItemBought --> PlanItemRepository
  ConfirmItemBought --> PlanRepository
  SqlDelightPlanItemRepository ..|> PlanItemRepository
  SqlDelightPlanItemRepository --> RecordWriter
  SqlDelightFinanceRecordRepository --> RecordWriter
```

### Database schema

| Table | Column | Type | Null | Default | Index |
|---|---|---|---|---|---|
| `plan_item` | `category_id` (new) | TEXT | yes | NULL | none |

Two new queries: tick an item that is not bought, and clear a deleted category. Amounts stay integers ×100.

**Migration:** none. The app is not released and the schema is edited in place (TD-PLN-1, TD-PLN-3). An installed test build must have its app data cleared (export first to keep it). **Files:** `category_id` is added as the last CSV column; older files without it still load, and older builds ignore it.

```mermaid
erDiagram
  PLAN ||--o{ PLAN_ITEM : has
  PLAN ||--o{ PLAN_RATE : has
  PLAN_ITEM |o--o| FINANCE_RECORD : linked_record_id
  CATEGORY |o--o{ PLAN_ITEM : category_id
```

### Navigation stack

| Surface | Entered from | On-screen close | System back | Handler |
|---|---|---|---|---|
| Popup | item checkbox | Cancel, outside → plan page | plan page | `BackHandler` in the popup, enabled while visible; composed after the page, so it wins |
| Popup while saving | Confirm | none | nothing happens | same handler, ignored |
| Expense entry (no rate) | Confirm | closes → plan page, not ticked | plan page | existing |

With an open keyboard, back first closes the keyboard. The popup belongs to the plan page, so the PIN lock covers it. Tab → Home → exit is unchanged. The new back handling in `ProAlertDialog` is opt-in, so the other callers keep today's behaviour.

### Shared components

| Role | Component | Kind | Also used by |
|---|---|---|---|
| Popup | `ProAlertDialog` | extend, defaults unchanged | 17 files |
| Switch row | `proSwitchRow`, `ProSwitch` | reuse | settings, expense entry |
| Amount field | `EventBudgetField` with symbol and code | reuse, focus passed in | plan setup, item sheet |
| Error text | `EventFieldError` | reuse | plan setup |
| Category choice | `CategoryPicker` | reuse | expense entry, default category |
| Fixed amount and category | private to `ItemConfirmDialog` | new, one use | — |

### State matrix

| State | Condition |
|---|---|
| Closed | no item chosen |
| Fixed amount | cost above 0, switch on |
| Amount empty / typed | no cost or 0, switch on, amount not valid / valid |
| Tick only | switch off |
| Needs rate | switch on, currencies differ, no plan rate for the home currency |
| Saving | Confirm accepted, row not ticked yet |
| Failed | the write returned an error |

| Transition | While it settles | After | Forbidden |
|---|---|---|---|
| Tap checkbox | — | popup, switch on | the box ticked |
| Switch off, then on | — | same amount as before | typed amount lost |
| Confirm (either way) | popup, saving | popup closed, row ticked | popup closed over an unticked row; ticked box before the save; second save |
| Confirm, then failure | saving | failed, same entry | ticked box; popup closed |
| Row after saving | — | "Paid $150" | "Bought · Record" for an item that has an expense |
| Confirm, no rate | — | expense entry, prefilled | ticked box |
| Cancel, outside, back | — | closed, row as before | any write |

The holder keeps `saving` until the observed item is bought. **Record** depends on the stored link, not on the record having loaded, so it cannot flash.

## Engineering trade-offs

| # | Decision | Options and cost | Recommended | Why |
|---|---|---|---|---|
| 1 | Where the transaction lives | `PlanItemRepository`: it learns to write a record · a new repository: one more contract and binding | `PlanItemRepository` | the action is "this item is bought" |
| 2 | Double tap | guard in the UI only · guard in storage too | both | the storage guard also covers sync and restarts |
| 3 | Rate | only same currency saves directly · also use the plan's own rate | also the plan's rate | the user already typed it |
| 5 | Category chosen by default | none, must pick: one more tap per item · the default category | the default category | adding an item stays fast |
| 4 | When the popup closes | on the save result · when the row is ticked | when the row is ticked | no flash |

## Impact analysis

Callers found with `grep` over `*.kt`.

| Changed | Callers and consumers | Must not regress | Protected by |
|---|---|---|---|
| `PlanItemRepository` | `PlanItems`, `PlanDetail`, `PlanModule`, export/import, sync, two test fakes | export, import, sync | their storage tests |
| `PlanItem`, `plan_item` insert | `PlanItems`, plan repository, sync repository, `PlanCsv`, test data | import of older files, sync | `SqlDelightPlanSyncTest`, `SyncFormatCompatibilityTest`, `SqlDelightImportExportRepositoryTest` |
| Category delete | Categories screen | trip budgets still cleared | `SqlDelightCategoryEventDebtRepositoryTest` |
| Record write moved | every expense save | checksum, link release | `SqlDelightFinanceRecordRepositoryTest`, `PlanLinksTest` |
| `ProAlertDialog` | 17 files in `app` and ten features | look and behaviour | existing Roborazzi baselines |
| `ItemRowActions`, status line | event page, plan setup items | Record, drag, edit | `EventItemsRowTest`, `EventItemsReorderTest`, `EventSetupItemsTest` |
| `PlansTab` | `ExpenseApp` | recording from an item, group costs | existing tests, compile |

## Build plan

| # | Step | Verified by |
|---|---|---|
| 1 | Update US-PLN-1 (E5, scenarios 6 and 21, new scenarios) | review |
| 1a | `PlanItem.categoryId`, column, CSV, sync, category delete | storage tests |
| 2 | `confirmBought` contract, query, storage, shared record write | storage tests |
| 3 | `ConfirmItemBought`, home amount, `ItemConfirmHolder` | `commonTest` |
| 4 | `ProAlertDialog` extension | baselines unchanged |
| 5 | Item form category, `ItemConfirmDialog`, row and status line, strings en/th/my | previews, Roborazzi |
| 6 | Wiring in `EventsFlow`, `PlansFeatureEntry`, `ExpenseApp` | interaction tests |
| 7 | `verifyAll`, design compare, product audit | gate |

## Test plan

| Requirement / case | Type | Location |
|---|---|---|
| C24, C25, C27–C30, C32, C33, plan rate, limits | unit | `feature/plan/src/commonTest` |
| Every transition above, with a save the test completes | state sequence | `feature/plan/src/commonTest` |
| Both rows saved or neither; second call writes nothing; checksum valid | storage | `core/storage/src/androidUnitTest` |
| C34, C36, C38 | unit | `feature/plan/src/commonTest` |
| C36 delete clears, C37 export, import, sync, older file | storage | `core/storage/src/androidUnitTest` |
| C35, form starts on the default category, draft items keep theirs | Compose UI | `app/src/test` |
| C21, C26 (Cancel, outside, back), C31, row tap opens Edit item | Compose UI | `app/src/test` |
| Ten states, light and dark | Roborazzi | `app/src/test/screenshots` |
| Navigation rows, keyboard keeps Confirm visible | Compose UI | `app/src/test` |
| Buttons and switch measure the same as in other popups and rows | layout bounds | `app/src/test` |
| New strings in en, th, my | wording | `PlanWordingTest` |
| iOS | `verifyIosCompat` | gate |

**Cannot test in-session:** the real keyboard on a phone, and a native speaker's view of the Thai and Burmese text; both are listed at the manual audit.

## Risks and mitigations

- The shared popup changes for others — every new parameter has a default, and existing baselines must not move.
- Moving the record write breaks a save — its tests run unchanged first.

- A test install opens an old database without the new column and fails — clear app data; stated at the review.
- The item form gets taller — it already scrolls; stress renders in stage 4.

## Assumptions & sources

| Assumption | Source |
|---|---|
| A plan's own rate counts as "the app has a rate" | E15; `PlanRate`, the only stored rate |
| No toast after saving: the ticked row is the feedback | the popup closes onto that row |
| One transaction can span both tables | one `ProExpenseDatabase` in `ProExpenseStorage.kt` |

## Open questions

| Question | Proposed default |
|---|---|
| Plan has a rate for the home currency: save directly? | Yes |
| Show a toast after Confirm? | No |
| Which category does a new item start on? | The user's default category |
| Show the category on the item's row? | No, only in the form and the popup |
| Add a new category from the item form? | Not in this change |

## As-built notes *(filled at stage 7)*

## As built

Built as designed. Differences, all inside the approved direction:

- `ProAlertDialog` also takes `errorMessage`, shown above its buttons, so the message stays in view while the content scrolls. `EventFieldError` is not used in the popup.
- All callers of the shared popup now scroll with a fading edge when the content is too tall. Content that fits looks the same.
- The item form pins **Save item** while its fields scroll, and scrolls as a whole when less than 360 dp is left.
- A ticked checkbox takes its own tap. Before, a tap on it reached the row behind and opened the form.
- While the category list is still loading, an item's stored category is kept instead of falling back.
- When an item's category is gone and the default is not an expense category, the first expense category is used, so saving is never blocked.
- An item keeps the category it was saved with; changing the default category later does not move existing items.
- If the phone is rotated while saving, the popup asks again unless the item is already ticked, so nothing is saved twice.
- The disabled Confirm uses the shared button's look (faded fill with its outline); the mockup draws it without the outline.
