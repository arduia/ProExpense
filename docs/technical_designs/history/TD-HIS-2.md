# TD-HIS-2 — Expense detail

> **Service:** `feature:history` · **Requirements:** REQ-HIS-3 · **Screens:** 06 Journal detail
> **Status:** ✅ Implemented

## Scope

REQ-HIS-3 R1 to R17. Not covered: split and loan pages, the Add/edit form's design, the Journal list, the plan card.

## Solution per requirement

| Requirement | Solution | Where |
|-------------|----------|-------|
| R1, R2, R3, R9, R15 | Detail-only fields on the row model, filled from the record; `detailStateFor` reads `rawNote`, never the list title | `shared` row model, `feature:history` `JournalLinkLabels.kt`, `JournalFlow.kt` |
| R4, R17 | `ExchangeRate.between(money, homeMoney)` with two outputs: four significant digits to show, full precision to reuse | `core:domain` `commonMain` |
| R5 | `onLogAgain` on `HistoryFeatureEntry.RecordDetail`; Journal host uses its existing action | `feature:history`, `app` |
| R6, R7 | `RecordNoteSheet` with the note field it shares with Quick note; focus on open; limit rule in `NoteInput.kt` | `shared`, `feature:history` |
| R8 | `isNoteLocked(recordId)` from `app`, backed by `itemLinkedRecordIds` | `app`, `feature:history` |
| R5 | Bottom bar: Edit, then Close (primary), which calls the page's back action | `feature:history` |
| R10, R11 | Action sheet with Log again and without Edit; dialog text built from name, amount, repeat and plan | `feature:history` |
| R12, R14 | Use cases return `Result<Unit>`; the page closes after success only | `feature:history` |
| R13 | `TextAutoSize.StepBased` on one line, 58dp down to 28dp whatever the text size; scrolling facts, pinned bar, stacked when the labels no longer fit | `feature:history` |
| R16 | `linkedDebtId` on the row model, opened through the existing `onOpenDebt` | `shared`, `feature:history` |

## New dependencies

No new dependency.

## Before this change

- `ui/JournalDetailScreen.kt`: stateless page. `ui/RecordDetailFlow.kt`: page, Repeats sheet, action sheet, delete dialog.
- Two hosts: `ui/JournalFlow.kt` `JournalEntryStep` (Journal, and Home, which opens the Journal tab on the entry) and `HistoryFeatureEntry.RecordDetail` (from a plan, `ShellRoute.Record` in `ExpenseApp.kt`).
- `FinanceRecord.toRowModel` fills `note` with the category name when empty and keeps the real one in `rawNote`. `homeCurrencyMoney` is not read.
- `JournalUseCases.kt`: `UpdateRecordNoteUseCase` and `DeleteRecordUseCase` drop the repository's `Result`.
- The Journal host closes the page before it deletes.
- `LoggingFeatureEntry.entryStateOf` formats the rate with `%.4f`; 0.000061 becomes 0.0001, and saving multiplies by it.
- The linked-tag card passes only `eventId`, so tapping a loan does nothing.

## Technical challenges

| # | Challenge | Why it is hard here | Requirement |
|---|-----------|---------------------|-------------|
| 1 | Give the page the stored facts without a loading flash | The Journal opens the page from a list row | R1 to R3 |
| 2 | One rate that is right for strong and weak currencies | Four decimals destroy small rates | R4, R17 |
| 3 | Leave after a delete only when it worked, to the right place | The deleted record disappears before the result handler runs | R12, R14 |
| 4 | Fix the note of a plan item without a feature dependency | Only `feature:plan` knows it | R8 |

## Options

| Challenge | Option A | Option B | Recommended |
|-----------|----------|----------|-------------|
| 1 | Detail-only fields on the row model, beside `rawNote` and `detailDateTimeLabel` | Read the record again when the page opens: clean, but adds a loading flash and a second read | A |
| 2 | One rule in `core:domain`, used by the page and the form | Rule in `feature:history` only: smaller, leaves the wrong saved value | A |
| 3 | Wait for the result; one close function, called once | Close first and show an error later (today): fast, but the entry looks deleted when it is not | A |
| 4 | Flag from `app` | `feature:history` asks `feature:plan`: breaks the module rule | A |

| Criterion | Recommended set |
|-----------|-----------------|
| Architecture fit | Rules in `commonMain`, no feature-to-feature dependency |
| iOS compatibility | `ExchangeRate` is pure Kotlin |
| Product principles | Offline, no new data |
| Blast radius | `shared` row model (defaults keep callers unchanged), `feature:logging` one function |
| Risk and reversibility | No migration; can be reverted |
| Testability | Fakes at the repository |
| Effort | About 12 production files |

## Chosen design

- **Module impact, in order:** `core:domain` (`ExchangeRate`), `shared` (row model fields, note limit rule), `feature:history`, `feature:logging` (`entryStateOf`), `app`.
- **Contracts:** both use cases return `Result<Unit>`; a missing record is an error. `RecordDetail` gains `onLogAgain` and `isNoteLocked`; `JournalTab` gains `isNoteLocked`. All have defaults.
- **Logic:** the rate is absent when currencies match, or either amount is zero; the form then asks for one instead of assuming 1. The note may change when the new text is within 200 characters or shorter than the current one.
- **UI state:** `JournalDetailUiState` gains `isIncome`, `homeAmountLabel`, `rateLabel`; `note` becomes the recorded note only.
- **Errors:** note failure inside the sheet; delete failure as a toast above the bottom bar.
- **Lifecycle:** note text, open sheet and dialog survive rotation. A save or delete that has begun is finished even when the page goes away. Back does nothing while a save or delete runs.
- **Security and privacy:** no network, permission or new storage; no note or amount in logs.

### Class relationships

```mermaid
classDiagram
  class JournalFlow { existing host: Journal and Home }
  class HistoryFeatureEntry { changed: RecordDetail for plans }
  class RecordDetailFlow { changed: page, sheets, dialog }
  class JournalDetailScreen { changed: stateless page }
  class RecordNoteSheet { new }
  class JournalDetailUiState { changed }
  class ProTransactionRowModel { changed: detail-only fields }
  class ExchangeRate { new, core domain }
  class LoggingEntryState { changed: rate precision }
  class UpdateRecordNoteUseCase { changed: returns Result }
  class DeleteRecordUseCase { changed: returns Result }
  class FinanceRecordRepository { existing }
  JournalFlow --> RecordDetailFlow
  HistoryFeatureEntry --> RecordDetailFlow
  RecordDetailFlow --> JournalDetailScreen
  RecordDetailFlow --> RecordNoteSheet
  JournalDetailScreen --> JournalDetailUiState
  JournalDetailUiState <-- ProTransactionRowModel
  ProTransactionRowModel ..> ExchangeRate
  LoggingEntryState ..> ExchangeRate
  HistoryFeatureEntry --> UpdateRecordNoteUseCase
  HistoryFeatureEntry --> DeleteRecordUseCase
  UpdateRecordNoteUseCase --> FinanceRecordRepository
  DeleteRecordUseCase --> FinanceRecordRepository
```

### Database schema

**No schema change:** original amount, home amount, both currencies and the note are already stored. Deleting a record already stops its repeat and releases its plan item in one transaction.

## UX description

Screen spec 06, section "Expense detail". Inert areas: badge, amount, home line, Category, Date and Repeats rows. Every target is at least 48dp. No gesture is required anywhere.

## State matrix

| Screen | State | Condition |
|--------|-------|-----------|
| Page | Loading | No row listed and the read has not returned |
| Page | Content | Row listed or read |
| Page | Leaving | Record gone; last content kept |
| Note sheet | Unchanged / changed | Draft equals / differs from the stored note |
| Note sheet | Saving | Save started, no result |
| Note sheet | Failed | Result is an error |
| Note sheet | At limit | 200 characters or more |
| Page | Delete failed | Result is an error |

| Before | Trigger | Allowed while settling | After | Forbidden | Test |
|--------|---------|------------------------|-------|-----------|------|
| List | Open entry | Content at once | Content | Loading; "Add a note" for an entry with a note | `RecordDetailTransitionTest` |
| Plan | Open entry | Loading | Content | "Add a note" before the read | same |
| Sheet | Save note | Sheet, button off | Page with new note | Old note after the sheet closes; second save | same |
| Sheet | Save fails | Sheet, button off | Sheet, text kept, message | Closed sheet | same |
| Dialog | Delete | Content | Starting place | Loading; blank page; Journal when opened from Home | same |
| Dialog | Back while deleting | Dialog, button busy | Starting place, once | Closed page or a second delete | same |
| Dialog | Delete fails | Content | Content, message | Starting place | same |
| Edit form | Save | Old content | New content | Loading | same |

The state model rules these out because content comes from the record or the last one shown, and a saved note is shown at once, until the entry itself has been read again.

## Navigation stack

| Screen | Entered from | On-screen back → | System back → | Handler |
|--------|--------------|------------------|---------------|---------|
| Expense page (Journal) | Journal list, search | Where it was opened | Same | `JournalFlow` |
| Expense page (Home) | Home list | Home | Same | `JournalFlow` |
| Expense page (plan) | Plan | Plan | Same | `ShellRoute` stack |
| Note sheet, menu, Repeats, dialog | Page | Page | Page | Sheet or dialog host, composed later, so first |
| Edit form, Add form | Page | Page | Page | `ShellRoute` stack |

Root rule: tab → Home → exit. PIN lock covers all of them.

## Shared components

| UI role | Kind | Component | Also used by |
|---------|------|-----------|--------------|
| Note field | Shared in `feature:history` | `JournalNoteField` | Quick note |
| Header, menu button | Reuse | `ProFlatHeader`, `ProHeaderMenuButton` | Plan, friend pages |
| Badge | Reuse | `LogCategoryBadge` | Lists |
| Facts row | New, in `ui/design/` | `ProFactRow` | Page only. `DetailFieldCard` is one bordered card per field, not rows in one card |
| Buttons, stacking | Reuse | `ProButton`, `ButtonRow.kt` | App |
| Sheet, dialog, toast | Reuse | `ProBottomSheetHost`, `ProAlertDialog`, `ProToastHost` | App |
| Section heading | Reuse | `sectionHead` text style, as in the plan card | Plan card |

## Engineering report

| Area | The design | When this changes later |
|------|------------|-------------------------|
| Database schema | No change | — |
| Code relationships | Two hosts, one flow | A third host passes the same actions |
| Data storage | No change | — |
| APIs and contracts | New parameters with defaults | More actions follow the same way |
| Integration | Callbacks from `app` | A comparison card fits as another slot |

## Engineering trade-offs

| # | Decision | Options and cost | Recommended | Why |
|---|----------|------------------|-------------|-----|
| 1 | Page data | A: fields on the row, slightly wider model · B: second read, flash | A | Existing pattern |
| 2 | Rate rule | A: `core:domain`, touches the form · B: page only | A | The saved money is wrong otherwise |
| 3 | Leaving after delete | A: wait, a few milliseconds · B: leave first | A | Honest result |

## Impact analysis

| Changed | Callers found (repository search) | Must not regress | Protected by |
|---------|-----------------------------------|------------------|--------------|
| `UpdateRecordNoteUseCase` | `HistoryFeatureEntry`, its test, `JournalTabHarness` | Swipe Quick note | Existing tests |
| `DeleteRecordUseCase` (history) | `HistoryFeatureEntry` twice, its test | Repeat stops, plan item released | Storage tests |
| `detailStateFor` | `JournalFlow`, `HistoryFeatureEntry` | Custom category names | Mapper test |
| `JournalQuickNoteSheetContent` | `JournalFlow`, `UiCatalogContent`, screenshots | Quick note look | Existing baseline |
| `JournalActionsSheetContent` | `RecordDetailFlow`, `UiCatalogContent`, screenshots | Repeats row | Updated baselines |
| `entryStateOf` | Edit form, Log again | Rates such as 1.08 | `QuickLogPrefillTest`, new cases |
| Page wording | `JournalDetailNavigationTest` looks for "NOTE" | Opens from a row | Test updated |

## Build plan

| # | Step | Verified by |
|---|------|-------------|
| 1 | `ExchangeRate`, note limit rule, use-case results | Common tests |
| 2 | Row fields and page state; form rate precision | Unit tests |
| 3 | Page, note sheet, menu, dialog, strings in three languages | Previews, screenshots |
| 4 | Both hosts and `app` wiring | Transition and navigation tests |
| 5 | Spec 06, stories, baselines | `verifyAll`, design comparison |

## Test plan

| Requirement / case | Type | Location |
|--------------------|------|----------|
| C2 to C4, C19 | Unit | `core/domain/commonTest`, `QuickLogPrefillTest` |
| C1, C5, C11, C12, C17 | Unit | `app/src/test/.../ui/journal` |
| C6, C7, C15 | Unit and UI | `JournalUseCasesTest`, `RecordDetailTransitionTest` |
| C8 to C10, C13, C14, C18 | UI, navigation | `RecordDetailNavigationTest` |
| C16, every state | Screenshot | `RecordDetailScreenshotTest` |
| Wording | Unit | `JournalWordingTest` |

**Cannot test in-session:** keyboard feel and screen reader speech on a real phone.

## Risks and mitigations

- A wider rate field in the form for weak currencies — checked in the form's screenshots.
- Existing detail screenshots change — replaced and reviewed one by one.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| Home opens entries inside the Journal tab | `ExpenseApp.kt`, `initialSelectedRowId` |
| Plan expenses never carry a split or loan link | `RecordLink` holds one link |
| Whole amounts have no decimals | `AmountInput.formatMoney` |

## Settled questions

| Question | Built |
|----------|-------|
| Correct the rounded rate in the form as well? | Yes |
| Keep unsaved note text when the sheet is dismissed? | No, as Quick note does |
| Fix the note of plan items in the Journal's swipe Quick note too? | Not in this change |
