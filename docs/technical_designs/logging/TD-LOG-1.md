# TD-LOG-1 — Tax on an expense

> **Service:** `feature:logging` · **Requirements:** REQ-LOG-2
> **Screens:** 04, Expense detail, 13, 33 (new)
> **Status:** ✅ Implemented

## Scope

Storing, calculating, entering and reading back the tax, and carrying it through export, import and sync. Not covered: Reports.

## External interactions

| Surface | Added / changed / removed | App writes or reads it | Existing installs and data |
|---------|---------------------------|------------------------|----------------------------|
| Database schema | Version 5 → 6: 2 columns on `finance_record`, 3 on `app_meta` | Both | Migration, additive |
| Shared preferences & keys | `expense_draft`: 2 optional keys, `tax_cents` and `tax_basis_points` | Both | Safe; absent means no tax |
| Files on the device | None | — | Safe |
| Export & import format | CSV: 2 columns at the end; JSON: optional `tax` object | Both | Safe; older files import, older apps ignore the columns |
| Network API | Drive `expenses.csv`: 2 columns after `updated_at`; format version unchanged | Both | Safe, see challenge 1 |
| Push messages | None | — | Safe |
| Android system & other apps | None | — | Safe |

## New dependencies

No new dependency.

## State before the change

- `FinanceRecord` has one amount and its home-currency value. All writes go through `writeRecord` in `RecordWriter.kt`.
- `canonicalPayload()` starts with `v2`; every record's checksum depends on it.
- `parseExpensesCsv` reads by position; `SyncTable` finds `updated_at` by name.
- `SyncMerger` applies the Drive row when the text differs and the change times are equal.
- `SqlDelightSharedCostRepository.update` and `SqlDelightLoanRepository.upsert` write the linked expense anew from the bill or loan. Sync writes bills and loans directly and does not touch the expense.
- Undo, note edit, plan unlinking and category removal copy the whole record, so they keep a new field without a change.
- `QuickLogFlow` already opens Details from **Save** when an exchange rate is missing; the tax error follows that path.
- Default category and theme live in the single `app_meta` row behind `AppMetaLocalStore`.

## Technical challenges

| # | Challenge | Solution |
|---|-----------|----------|
| 1 | A phone on an older version sends expenses back without the tax; the equal change time lets that copy win and erase it | A file without the tax columns says nothing about tax, so the local one is kept; it is also kept when the change time is equal. Plan descriptions already follow this rule |
| 2 | A new field in the checksum would make every existing expense look altered | `v3` only for an expense with tax; `v2` stays as it is for the rest |
| 3 | Editing a shared bill or a loan rewrites its expense and would drop the tax | The tax is carried over and fitted to the new total |
| 4 | An unusable tax in a file or row could make the whole expense unreadable | It is read as an expense without tax |

## Design

- **Domain (`core:domain`):** `TaxPercent` (hundredths of a percent, 1–10,000), `IncludedTax(amount, percent?)`, `TaxCalculator`, and `FinanceRecord.tax`, null by default. Whole-number arithmetic only, so there is no floating-point drift; the largest amount times the factor stays within a 64-bit number.
- **Settings (`core:data`, `core:storage`):** `TaxSettingsRepository` on `app_meta`, disabled by default. Its `offersTax(category)` is the single rule used by the chip and the row.
- **Logging (`feature:logging`):** `SaveExpenseInput` gains the tax; the save and update use cases validate it and return a new outcome `InvalidTax`. The view model holds the setting as *not yet read*, *off* or *on*; not yet read draws like off. The entry state, its saver and the draft gain the tax.
- **View model:** it now collects two sources, so `StatefulViewModel.setState` in `shared` updates its state atomically; before, two updates at the same time could lose one.
- **Amount step on short windows:** the amount and categories scroll above the keypad, whose keys keep a tappable size.
- **App:** `MoreStep.Tax`, the settings row, and the Tax included fact on Expense detail.
- **Errors:** an unreadable setting counts as off; a failed save keeps the page or entry open with the existing message.
- **iOS:** all rules in `commonMain`; no platform code and no new `expect`/`actual`.

```mermaid
classDiagram
  class FinanceRecord {
    +money Money
    +tax IncludedTax
  }
  class IncludedTax {
    +amount Amount
    +percent TaxPercent
    +fitTo(amount)
  }
  class TaxCalculator {
    +included(amount, percent, currency)
  }
  class TaxSettings {
    +enabled Boolean
    +usualPercent TaxPercent
    +categoryIds Set
    +offersTax(category)
  }
  class TaxSettingsRepository {
    <<interface>>
    +observe()
    +save(settings)
  }
  class AppMetaTaxSettingsRepository
  class LoggingViewModel
  class SaveExpenseInput
  class RecordWriter
  FinanceRecord --> IncludedTax
  IncludedTax ..> TaxCalculator
  TaxSettingsRepository ..> TaxSettings
  TaxSettingsRepository <|.. AppMetaTaxSettingsRepository
  LoggingViewModel --> TaxSettingsRepository
  LoggingViewModel --> SaveExpenseInput
  SaveExpenseInput --> IncludedTax
  RecordWriter --> FinanceRecord
```

New: `IncludedTax`, `TaxCalculator`, `TaxSettings`, `TaxSettingsRepository`, `AppMetaTaxSettingsRepository`. Changed: the others.

## Database schema

```mermaid
erDiagram
  FINANCE_RECORD {
    text id PK
    integer amount_cents
    text currency_code
    integer tax_cents "new, nullable"
    integer tax_basis_points "new, nullable"
  }
  APP_META {
    integer id PK
    integer tax_enabled "new, default 0"
    integer tax_basis_points "new, nullable"
    text tax_category_ids "new, default shopping"
  }
```

**Migration:** version 5 → 6 in `5.sqm`, five `ALTER TABLE … ADD COLUMN` statements. No row is rewritten and no index is needed. `tax_enabled` defaults to 0, which gives R1 on update. An app downgrade is not supported, as today.

## Export and sync format

| File | Change |
|------|--------|
| Data export CSV | `tax_cents`, `tax_percent` after the existing 11 columns; empty when there is no tax |
| Data export JSON | `"tax":{"cents":400,"percent":"8"}`, left out when there is no tax |
| Drive `expenses.csv` | The same two columns after `updated_at`. The header always names them; a row without tax ends where it ends today, so its text is unchanged and no expense is sent again after the update |

Import reads the new columns by name. In a sync file the local tax is kept, fitted to the incoming amount, when the header has **no** tax columns or when the change times are equal. Only a **newer** row under a header **with** the columns and no value means the tax was removed.

**Remaining limit:** an expense edited on an older app version, then passed on by a third phone that never held the tax, arrives as newer and without tax, and the tax is lost. It needs three phones on mixed versions and an edit; updating the older phone ends it.

## Main sequence

```mermaid
sequenceDiagram
  actor U as User
  participant A as Amount step
  participant V as LoggingViewModel
  participant S as TaxSettingsRepository
  participant D as Database
  V->>S: observe settings
  S-->>V: on, 8%, Shopping
  U->>A: 54.00, Shopping
  V-->>A: offer chip
  U->>A: tap chip
  A-->>U: Incl. $4.00 tax
  U->>A: Save
  A->>V: amount 54.00, tax 8%
  V->>V: calculate and validate
  V->>D: write record, checksum v3
  D-->>U: saved, total counts 54.00
```

## Decisions

| Decision | Reason |
|----------|--------|
| The tax is stored in columns on the expense | One read; an expense has one tax |
| Amount and percent are both stored | The amount is the truth, the percent is optional |
| The setting lives in the `app_meta` row | Encrypted, one writer |
| Chosen categories are one text list | Short list; unknown ids are ignored |
| "Not read" is a state of its own | Nothing appears and then disappears while loading |
| One keypad sheet serves the usual percent and the tax of an expense | Same role, same component |

## State matrix

| Screen | State | Condition |
|--------|-------|-----------|
| Amount | No chip | Setting not read, off, or category not chosen; and no tax entered; or income |
| Amount | Waiting | Offered, and the amount is 0 or the tax rounds to 0 |
| Amount | Offered / chosen | Offered without / with a tax |
| Amount, Details | Over amount | Exact tax above the amount |
| Details | No row / Add tax / tax row | Same rule as the chip |
| Tax page | Reading | Setting not read |
| Tax page | Off / on / percent missing | Draft switch and percent |
| Tax page | Save failed | Repository returned an error; draft kept |
| Expense detail | Row / no row | The expense has a tax / has none |


| Screen | Before | Trigger | Allowed while settling | After | Never shown |
|--------|--------|---------|------------------------|-------|-------------|
| Amount | Setting not read | Read finishes | No chip | Chip only if on and category chosen | Chip that disappears |
| Amount | Food | Pick Shopping | No chip | Chip offered | Chip already chosen |
| Amount | Shopping, chip chosen | Pick Food | Tax kept | Chip stays, chosen | Tax removed |
| Amount | Chip chosen | Digit typed | Previous figure | New tax figure | Tax above the amount for a percent |
| Tax page | Off | Switch on, no percent | — | Percent sheet | Save available without a percent |
| Amount | Chip chosen, exact tax | Tap, then tap again | — | The same exact tax | The usual percent in its place |
| Amount | Exact tax above the amount | Save | — | Details with the reason | Saved expense, silent failure |
| Tax page | Reading | Read finishes | Header only | Off or on | Off that turns on |
| Tax page | On | Save fails | Draft kept | Draft and message | Page closed, draft lost |
| Tax page | Saved | Back to More | Previous value | New value | Off while on |

Each row gets a test that records every state between the trigger and the result.


## Navigation stack

| Screen | Entered from | On-screen back and system back |
|--------|--------------|--------------------------------|
| Tax on expenses | More | More, without saving. `MoreFlow` owns the back handler, as for its other pages |
| Usual tax sheet | Tax on expenses | Closes the sheet; the sheet host's handler is composed later and wins |
| Amount step, Details | + button, Edit | Unchanged: Details → Amount → previous screen |
| Tax included sheet | Details | Closes the sheet, tax unchanged; same order of handlers |

The PIN lock covers all of them. Root rule unchanged: tab → Home → exit.

## Shared components

The existing top bar, category chip, keypad, setting row, switch and bottom sheet are reused. New: one compact chip with the states offered, chosen, waiting and error, one keypad sheet used for both the usual percent and the tax of an expense, a percent icon, and a several-choice form of the category chip.

## Impact analysis

| Changed | Consumers | Protected by |
|---------|-----------|--------------|
| `FinanceRecord` | Every record writer and reader | Null default; existing tests |
| `canonicalPayload()` | Integrity check | Test that a record without tax keeps its present checksum |
| `insertRecord` | `RecordWriter` only | Save and read-back test |
| `expensesToCsv`, `parseExpensesCsv` | Export, import, Drive sync | Round-trip and older-file tests |
| `AppMetaSnapshot` | All preferences in that row | Migration test |
| Shared bill and loan update | Linked expense | Tests for C18, for both |
| `ExpenseEntryState`, saver, draft | New entry, edit, draft, plan item, Log again, due bill | Saver and draft round trip; copies carry no tax |
| `MoreFlow`, `previewMoreHub` | More tab, UI catalogue | Existing More screenshots, updated for one row |
| `CategoryChip` | Category picker, filters | New parameter with today's behaviour as default |
| Home, Journal, Reports, plans, reminders, widget | Read amounts only | Totals test with taxed expenses |


## Test plan

| Requirement | Test |
|-------------|------|
| R1, R2, R4, C1, C2, C5, C14 | `TaxSettings` unit tests; migration 5 → 6 with existing expenses; More screenshots |
| R3, C3 | Tax page state tests and screenshots; back stack test |
| R5, R6, C4, C6–C9 | `TaxCalculator` unit tests: rounding, whole-unit currencies, 0.01%, 100%, largest amount |
| R7, R8, R10, C12, C13 | View model and entry tests; transition tests; chip and row screenshots |
| R9, C20 | Save use case test with the setting changed and unchanged |
| R11, C10, C11 | Entry state tests; Save opens Details |
| R12 | Expense detail screenshots |
| R13, C19 | Totals with taxed expenses in Journal, Home, Reports and plan |
| R14, C15–C17 | Export and import round trip; older files; merge tests at equal and newer times; three-phone test |
| R10, C18 | Shared bill and loan repository tests |
| R15, C21 | Copy, due bill and income tests |
| State test for loading | Setting held back in the test; no chip in any recorded state |
| Same role, same size | Bounds test: tax row and date row |
| iOS | `./gradlew verifyIosCompat` |

## Risks

| Risk | Mitigation |
|------|------------|
| Mixed app versions edit the same expense | Local tax kept and fitted to the amount; tests cover both change times and a third phone. The remaining limit is stated above |
| Phones on mixed versions rewrite the Drive file in turn | The header differs, so each uploads its own form. No data is lost; it ends when all are updated |
| The chip crowds the amount step | It exists only for people who turned tax on, and moves to its own line when needed |
| New columns cannot be withdrawn easily | Both are nullable and ignored when the feature is off |

**Cannot be tested in a cloud session:** a real two-phone Drive sync. A device check is proposed.

## Security considerations

| Area | Result |
|------|--------|
| PIN lock | ✅ Every tax screen is behind the lock. A draft reopened before unlocking shows only what was typed into it |
| Storage | ✅ Same encrypted local database; the record's checksum also covers the tax. An unfinished entry keeps its typed tax in the same draft store as its amount, until saved or discarded |
| Export and import | ⚠️ The tax leaves the device in an export the user makes, like the amount does; an unusable tax value is ignored and the expense is still imported |
| Network | ✅ No new call. With Drive sync turned on by the user, the tax is part of the synced expense |
| Permissions | ✅ None |
| Personal data in logs and notifications | ✅ The tax is never logged or shown in a notification |
| Money | ⚠️ Rounding and limits are fixed in the requirement (R5, R6) and tested; totals never read the tax |


## Settled behaviour

| Question | Behaviour |
|----------|---------|
| Tax on an expense whose amount is locked by a plan item | Editable, like its category and date |
| Currency changed after an exact tax was typed | The figure stays, like the amount, and is checked against it |
| Category changed to an income one | Tax hidden and not saved; it returns with an expense category |
| Draft reopened before unlocking | A typed tax is shown, no new one is offered |
