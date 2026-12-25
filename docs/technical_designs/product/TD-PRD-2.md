# TD-PRD-2 — Close the gaps left by REQ-PRD-1

> **Service:** product-wide · **Requirement:** [REQ-PRD-2](../../product_requirements/product/REQ-PRD-2.md) R1–R13, C1–C13 · **Screens:** Home People card, Record a loan, Settle up, New split, More (Reminders), Import
> **Status:** ✅ Implemented — except R2, which waits for the sync engine (sync has no push or pull yet)

## Scope

Backup format version, People card nudge, blocked-notification recovery, same-person prompt on the loan form, settlement date, split event picker, name-rule documentation, tests, lint debt and the release check. **Not built:** people data in Drive sync (no sync engine exists), the model release.

## Solution per requirement

| Requirement | Solution |
|-------------|----------|
| R1 | `format.json` `{"version":2}` written by the export zip writer; `ImportZipReader` reads it (absent = 1; > 2 → `ZipRead.NewerVersion`); the import flow shows the refusal dialog and imports nothing |
| R2 | Recorded only: the sync screen copy is checked to make no claim about people data; no code |
| R3 | `LoanNudge` (pure, `core:domain`) computes the oldest late unsettled loan from `PeopleData`; `PeopleCard` shows the banner; **Remind** reuses the existing share intent of Person detail |
| R4 | `NotificationPermission.state(context)` returns Granted / Denied / Blocked; More shows the blocked row and **Open settings** (`ACTION_APP_NOTIFICATION_SETTINGS`); re-read on resume |
| R5 | `SimilarName.closeTo(name, knownKeys, answered)` (pure); `DebtAddSheet` shows the prompt after the Person field loses focus; the answer calls the existing `AnswerSamePersonUseCase` |
| R6 | `RecordSettlementUseCase` already takes `atEpochMillis`; add the `SettleCheck.InFuture` refusal; Settle sheet gets a **Paid on** field (date picker capped at today) |
| R7 | `SaveSharedCostInput.eventId` already exists; the form gets an **Event** row fed by an `eventOptions` list the app passes in; sheet `EventPickerSheet` |
| R8 | Docs only: REQ-PRD-1 R17 text amended to the built rule |
| R9 | `RunRemindersUseCase` extracted from `ReminderWorker.doWork` (injectable store, clock, poster); tests for it, share cancel, event share and the People card |
| R10 | Transition and back-stack tests per the state matrix and navigation table below |
| R11 | Run `TabScreensStressScreenshotTest.reports_week_short_font200` against the merge-base to find the cause; restore or document |
| R12 | Wrap the long lines the PRD-1 phases baselined; regenerate the affected detekt baselines |
| R13 | `scripts/release-check.sh` runs `assembleProductionRelease` and records APK size in `docs/release_readiness.md` |

## New dependencies

None.

## Current state

- `core/domain`: `PersonLedger`, `SimilarName`, `Settlement`, `SettleCheck`; `LOAN_NUDGE_DAYS = 30` lives in `feature/notifications/ReminderPolicy.kt`.
- `feature/debt`: `PeopleUseCases.kt` (`ObservePeopleUseCase`, `RecordSettlementUseCase(atEpochMillis)`, `AnswerSamePersonUseCase`), `ui/DebtAddSheet.kt`, `ui/people/PeopleScreen.kt`, `PersonDetailScreen.kt`.
- `feature/sharedcost`: `SharedCostUseCases.kt` (`SaveSharedCostInput.eventId`), form under `ui/`.
- `feature/importexport`: `ImportZipReader.kt`, the export zip writer, `ImportDataFlow`.
- `app`: `MoreFlow.kt` (reminder switch and permission launcher), `ExpenseApp.kt` (event balances and share intents), `reminders/ReminderWorker.kt`, `HomePeopleCard`.
- Sync: `DriveRemoteDataSource` is a transport nothing calls; `SyncUseCases.kt` has connect and disconnect only.

## Options

| Decision | Option 1 | Option 2 | Choice |
|----------|----------|----------|--------|
| Where the 30-day rule lives | Keep in `feature:notifications`; duplicate in `feature:loan` | Move to `core:domain` `LoanNudge`, used by both | **2** — features cannot depend on each other, and one rule must drive the card and the notification |
| Backup version | `format.json` in the zip | Version column inside each CSV header | **1** — one place, readable by any tool, absent = old |
| Event options into the split form | `feature:sharedcost` reads events | `app` passes `eventOptions` | **2** — no feature → feature dependency |
| Reminders permission state | Boolean granted | Three states (Granted / Denied / Blocked) | **3 states** — "Blocked" needs to show a different row |
| Worker testability | Test through WorkManager test builder | Extract the body into `RunRemindersUseCase` | **extract** — plain JVM test with fakes, no framework |

## Chosen design

### Module impact

| Module | Change |
|--------|--------|
| `core:domain` | `LoanNudge`, `SimilarName.closeTo`, `SettleCheck.InFuture` |
| `feature:loan` | `ObservePeopleUseCase` exposes `nudge: LoanNudge?`; `RecordSettlementUseCase` refuses a future date; UI: nudge banner, loan prompt, Paid on field |
| `feature:sharedcost` | `EventOption`, `EventPickerSheet`, Event row; `SaveSharedCostInput.eventId` wired |
| `feature:notifications` | `ReminderPolicy` uses `LoanNudge`; `RemindersController.permissionState` |
| `feature:importexport` | `format.json` write and read; `ZipRead.NewerVersion` |
| `app` | `RunRemindersUseCase`, permission state, **Open settings**, `eventOptions`, refusal dialog |

### Class relationships

```mermaid
classDiagram
  class LoanNudge {
    <<new, core:domain>>
    +oldestLate(loans, now) Late?
    +DAYS = 30
  }
  class SimilarName {
    <<changed>>
    +closeTo(name, keys, answered) String?
  }
  class SettleCheck {
    <<changed>>
    InFuture
  }
  class ObservePeopleUseCase {
    <<changed>>
    +invoke() Flow~PeopleData~
  }
  class PeopleData {
    <<changed>>
    +nudge LoanNudge.Late?
  }
  class RecordSettlementUseCase {
    <<changed>>
  }
  class ReminderPolicy {
    <<changed>>
  }
  class RunRemindersUseCase {
    <<new, app>>
    +invoke(now)
  }
  class ReminderWorker {
    <<changed>>
  }
  class ImportZipReader {
    <<changed>>
    +read() ZipRead
  }
  class ZipRead {
    <<changed>>
    NewerVersion
  }
  class EventOption {
    <<new, sharedcost>>
  }
  ObservePeopleUseCase --> PeopleData
  PeopleData --> LoanNudge
  ReminderPolicy --> LoanNudge
  ReminderWorker --> RunRemindersUseCase
  RunRemindersUseCase --> ReminderPolicy
  ImportZipReader --> ZipRead
  RecordSettlementUseCase --> SettleCheck
```

### Database schema

**No schema change.** `settlement.recorded_at` and `shared_cost.event_id` already exist. The only new stored thing is the file `format.json` in the backup zip (not in the database):

| Field | Type | Meaning |
|-------|------|---------|
| `version` | integer | 2 from this release; absent file = 1; > 2 refused |

Old backups import unchanged. A backup made now imports on an older app as before (that app ignores the unknown file).

## UX description

**Goal:** the user sees which loan needs a chat, answers "same person?" while typing, dates a payment correctly, files a split under an event, and recovers from blocked notifications — each in one step, no new screen.

| Action | Where | What happens | Feedback | Reversible |
|--------|-------|--------------|----------|------------|
| Tap **Remind** | People card banner | Opens the editable share summary; Cancel sends nothing | share sheet | yes |
| Tap **See all** on "+N more" | People card | Opens People | navigation | yes |
| Leave the Person field | Record a loan | Close name → prompt below the field | inline banner | yes (change the name or answer) |
| **Same person** / **Different people** | Record a loan | Answer saved and remembered; prompt becomes a one-line note | note | yes (People screen) |
| Pick a **Paid on** date | Settle up | Past or today accepted; future refused | field error | yes |
| Open **Event** row, choose a row | New split | Field shows the name; **None** clears | sheet closes | yes |
| Turn Reminders on, blocked | More | Switch returns to off, blocked row + **Open settings** | row text | yes |
| Tap **Open settings** | More | System notification settings; back returns | system | n/a |

**Inert areas:** the banner body and rows never change data; only **Remind**, **See all** and the named chips and buttons act. **Touch targets:** every action ≥ 48dp. **Non-gesture alternatives:** none needed, everything is a tap. **Accidental-action check:** a stray tap on **Remind** opens a share sheet that sends nothing until the user picks a target; a stray **Same person** is reversible on the People screen; a stray picker row is changed with one tap; a settle is confirmed by the **Settle up** button and shows in Person detail.

## State matrix

| Screen | State | Condition |
|--------|-------|-----------|
| People card | loading | `PeopleData` not yet emitted → the card is not shown at all |
| | no-balance | emitted, no open item → no card |
| | content | emitted, at least one open balance |
| | content + nudge | content and `nudge != null` |
| Loan form | no-prompt | `closeTo == null` or exact match |
| | prompt | `closeTo != null` and unanswered and name unchanged |
| | answered | answer recorded for this name |
| Settle up | valid | amount ≤ open total and date ≤ today |
| | date-error | date > today |
| | amount-error | existing checks |
| Event field | none / selected | `eventId == null` / set |
| Picker | loading | events not yet loaded → list area shows the progress row, never "No open events" |
| | empty | loaded and no open event |
| | list | loaded with events |
| Reminders | off / on / blocked | switch off; on and granted; blocked = system blocks notifications |

| Transition | Before → trigger → while settling → after | Forbidden intermediate | Test |
|------------|-------------------------------------------|------------------------|------|
| Settle a late loan | card with nudge → settle → previous card kept until the ledger emits → no nudge | banner naming a settled loan; "No one owes anything" card | `PeopleNudgeTransitionTest` |
| Name edited after prompt | prompt → edit name → prompt re-evaluated on blur | prompt for a name no longer typed | `LoanSamePersonPromptTest` |
| Change date past → future | valid → pick future → error | Settle enabled with a future date | `SettleDateTest` |
| Open picker | field → open → loading row → list or empty | "No open events" before load | `EventPickerStateTest` |
| Reminders blocked → allowed | blocked → settings → resume | blocked line after permission allowed | `RemindersRowTransitionTest` |

The state model rules out the forbidden states by deriving "empty" from a **loaded** flag and keeping the previous `PeopleData` until the next emission (`stateIn` with the last value); the nudge is computed from the same `PeopleData`, never from a separate query.

## Navigation stack

| Screen | Entered from | On-screen back → | System back → | `BackHandler` owner | PIN lock |
|--------|--------------|------------------|---------------|---------------------|----------|
| Home (nudge) | tab | exit rule | exit rule | `ShellBackStack` | content hidden while locked |
| Share sheet | Remind | closes | closes | system sheet | n/a (not shown while locked) |
| Record a loan (sheet) | Debt tracker, add | closes the sheet | closes the sheet | `DebtFlow` `ProBottomSheetHost` | hidden while locked |
| Settle up sheet | Person detail | closes | closes | `PersonDetail` sheet host | hidden while locked |
| Event picker sheet | New split | closes | closes | `SharedCostsFlow` sheet host | hidden while locked |
| More → settings | More | — | back returns to More | system | n/a |
| Import refusal | Import | closes | closes | `ImportDataFlow` | hidden while locked |

The picker and settle sheets are composed after their screens so they win back first, as the Category picker does.

## Shared components

| Role | Component | Screens | Action |
|------|-----------|---------|--------|
| Nudge banner | `ProAlertBanner` (warn) | Home budget banner, Home People card | reuse |
| Prompt body (text + two chips) | `SamePersonPrompt` | People screen, Record a loan | **extract** to `ui/design` (second use) |
| Date field | Add expense date row | Add expense, Debt due date, Settle up | reuse |
| Option row | Category picker row | Add expense, Event picker | reuse |
| Text action row | `ProTextAction` | More blocked row, banner | reuse |
| Dialog | `ProDialog` | Delete confirm, Import refusal | reuse |

## Engineering trade-offs

| Decision | Options | Recommendation and why |
|----------|---------|------------------------|
| State ownership of the nudge | compute in the card vs in `PeopleData` | In `PeopleData`: one emission, so card and nudge cannot disagree |
| Settle date as `Long` vs `LocalDate` | epoch millis (as built) vs date | Keep millis: the use case and storage already use it; picker returns midday-local to avoid time-zone off-by-one |
| Blocked detection | `shouldShowRequestPermissionRationale` vs `NotificationManagerCompat.areNotificationsEnabled()` | `areNotificationsEnabled()`: also catches the user turning the channel off in settings |
| Version marker | zip file vs header columns | zip file: one read before any CSV is parsed |

## Impact analysis

| Changed symbol | Callers / consumers | Protection |
|----------------|--------------------|------------|
| `ReminderPolicy.LOAN_NUDGE_DAYS` → `LoanNudge.DAYS` | `ReminderPolicy`, `ReminderPolicyTest`, `ReminderFactsBuilder` | existing tests updated to the new constant |
| `ZipRead` gains `NewerVersion` | `ImportDataFlow`, `ExportImportZipRoundTripTest` | exhaustive `when`; new round-trip and refusal tests |
| `PeopleData.nudge` | `PeopleScreen`, `HomePeopleCard`, previews | default null; previews updated |
| `RecordSettlementUseCase` refuses future | Person detail only | new test; the picker already caps the date |
| `SaveSharedCostInput.eventId` | already optional | no change for existing callers |
| `RunRemindersUseCase` | `ReminderWorker` only | worker becomes a thin wrapper |
| Detekt baselines | `feature:loan`, `core:storage`, `feature:importexport` | regenerate only the removed lines, review the diff |

Behaviour that must not regress: the reminder notifications, the People screen prompt, Person detail settle, old backups importing, the PIN lock hiding every new surface.

## Build plan

1. `core:domain`: `LoanNudge`, `SimilarName.closeTo`, `SettleCheck.InFuture` + tests.
2. `feature:importexport`: `format.json` write and read, `NewerVersion` + tests; app refusal dialog.
3. `feature:loan`: `PeopleData.nudge`, settle date, prompt, People card banner, `SamePersonPrompt` extraction.
4. `feature:notifications` + `app`: `ReminderPolicy` on `LoanNudge`, permission state, blocked row, `RunRemindersUseCase` + tests.
5. `feature:sharedcost` + `app`: Event row, picker sheet, `eventOptions` wiring.
6. Previews and Roborazzi baselines for every designed state; stress variants.
7. R11 investigation, R12 line wrapping and baseline regeneration, R13 release check.
8. `verifyAll`.

## Test plan

| Requirement / case | Type | Location |
|--------------------|------|----------|
| R1 C1 C2 | unit | `ExportImportZipRoundTripTest` |
| R3 C3–C5 | unit + transition | `LoanNudgeTest` (`core:domain`), `PeopleNudgeTransitionTest` |
| R4 C6 | unit + Compose | `NotificationPermissionStateTest`, `RemindersRowTransitionTest` |
| R5 R8 C7 C8 C11 | unit + Compose | `SimilarNameTest`, `LoanSamePersonPromptTest` |
| R6 C9 | unit | `RecordSettlementUseCaseTest`, `SettleDateTest` |
| R7 C10 | unit + Compose | `SharedCostEventTest`, `EventPickerStateTest` |
| R9 C12 | unit | `RunRemindersUseCaseTest`, `ShareCancelTest`, `EventShareTest`, `HomePeopleCardTest` |
| R10 C13 | transition + back-stack | the tests above + `FollowUpBackStackTest` (one case per navigation row) |
| Shared roles | layout-bounds | `SamePersonPromptConsistencyTest` (People vs loan form) |
| R11 | investigation | recorded in `verification.md` |
| R12 | lint | `verifyStyle` with baseline entries removed |
| R13 | build | `scripts/release-check.sh` |
| Screens | Roborazzi | `FollowUpScreenshotTest` per state, light and dark, plus 200% font |
| iOS | compile | `verifyIosCompat` |
| Device | manual | blocked-notification flow, overnight worker, permission dialog |

## Risks and mitigations

| Risk | Mitigation |
|------|------------|
| Moving the 30-day rule changes reminder timing | the same constant and predicate, the existing `ReminderPolicyTest` kept green |
| A timezone off-by-one on the settle date | picker returns local midday; test at a day boundary |
| A baseline regeneration hides a real lint defect | review each baseline diff line by line; only wrapped lines may disappear |
| Rapid taps on **Remind** | one share sheet at a time (the intent is launched once per tap and ignored while pending) |

## Assumptions & sources

See REQ-PRD-2; plus: `areNotificationsEnabled()` is available on min SDK 24 through `NotificationManagerCompat`; the Category picker row is the pattern for the Event row.

## Open questions

| Question | Proposed default (applied after approval) |
|----------|-------------------------------------------|
| Save a loan without answering "Same person?" | Yes, unanswered stays pending |
| Banner loan when several are late | the oldest |
| Settle date picker earliest date | no limit; only the future is refused |
