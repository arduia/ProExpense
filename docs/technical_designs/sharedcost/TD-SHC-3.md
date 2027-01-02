# TD-SHC-3 — People in a split

> **Service:** `feature:sharedcost` · **Requirements:** REQ-SHC-3 · **Screens:** 10, 12, 18
> **Status:** ✅ Implemented (approved by the requester)

## Scope

REQ-SHC-3 R1–R20. Not covered: part payments for people who are not friends.

## External interactions

| Surface | Before → after | Direction | Existing installs and data |
|---------|----------------|-----------|----------------------------|
| Database schema | version 10 → 11: view `split_row` gains `person_id`, `is_friend`; no table or column changes | both | migration (view only), then the clean-up |
| Shared preferences & keys | none | — | safe |
| Files on the device | none | — | safe |
| Export & import format | `participants_json`: each person gains optional `person` and `friend` | both | safe: older backups import; an older app ignores the fields |
| Network API (Drive files) | `format.json` version 4 → 5; the "copy deleted" marker 5 → 6. Row contents unchanged | both | breaking for a second phone until it is updated: it stops with the existing message and writes nothing |
| Push messages | none | — | safe |
| Android system & other apps | none | — | safe |
| Libraries, SDKs & build plugins | none | — | safe |

## Solution per requirement

| Requirement | To build | General solution | Built with | Where |
|-------------|----------|------------------|------------|-------|
| R1, R18 | Stop saving everybody | Remove `linkFriends`; link loans only | Kotlin (own code) | `SharedCostFeatureEntry`, `linkPeople` |
| R5, R7 | One person per bill | The person's ID and friend mark travel with each participant; the ledger groups friends by name, others by share | SQLDelight (existing), shared rules (own code) | `Participant`, `PersonLedger`, `SplitWriter` |
| R2, R3 | Icons and saving | One shared component; save, then the icon follows the stored data | Compose (existing) | `ui/design`, both features |
| R4, R8–R11 | Same-name questions | One decision in `core:domain` returns what to ask; one shared sheet shows it | shared rules (own code) | `core:domain`, `core:data`, `ui/design` |
| R6 | Repeated name | Pure check on the draft | shared rules (own code) | `feature:sharedcost` `commonMain` |
| R13–R16 | From splits | One combined flow feeds friends and group | coroutines Flow (existing) | `PeopleModel`, `PeopleFeatureEntry` |
| R17 | Clean-up | Repeatable step with a totals check | SQLDelight (existing) | `core:storage` |
| R19 | Reports lines | Sum the others by direction | shared rules (own code) | `PeopleBuilder` |
| R20 | Failure message | Existing toast | Compose (existing) | both features |

## New dependencies and version changes

| Dependency or schema | Version | Why | Breaking and migration | Stability | Security and licence | How to go back |
|----------------------|---------|-----|------------------------|-----------|----------------------|----------------|
| SQLDelight schema | 10 → 11 | The view must show who each share belongs to | View dropped and created again | Same tool as `1.sqm`–`9.sqm` | Same encrypted file | A new migration; an older app cannot open version 11 (normal) |
| Drive format | 4 → 5 | An older app would join people of one name again | Older phones stop until updated | Existing check in `SyncRun` | No new data leaves the phone | A version 6 later |

No library is added or changed.

## Current state

- `core/domain/.../PersonLedger.kt`: groups shares, loans and payments by `PersonKey.of(name)` and currency.
- `core/storage/.../SplitWriter.kt`: finds each person by name; `RowIds.splitShare` builds the share ID from split and person.
- `People.joinSameNames()` points everybody of one name at one row, also after every sync (`SqlDelightSyncRowRepository.settle`).
- `linkPeople()` marks everybody in a loan or split as a friend: `ExpenseApplication`, `BackupRestore`, `SqlDelightSyncDataRepository`.
- `SharedCostUiState` and `SaveSharedCostInput` carry names only.
- `SyncRun.DELETED_JSON` already uses version 5; `DriveBackupTest` checks that it stays above the format version.
- "Person %1$d" has one wording in all languages (only `values/strings.xml`).

## Technical challenges

| # | Challenge | Why it is hard here | Requirement |
|---|-----------|---------------------|-------------|
| C1 | Two people with one name | The name is the identity in the ledger, payments, answers, plans and backup | R7–R11 |
| C2 | Cleaning existing data without changing an amount | Payments are not tied to a bill; they cover the oldest first | R17 |
| C3 | Two phones and older backups | Another phone or file may still follow the old rule | R18 |

## Options

**C1**

| Criterion | A — ID for everybody everywhere | B — friends by name, others by share | C — keep the name, add a number ("Mira 2") |
|-----------|-------------------------------|--------------------------------------|--------------------------------------------|
| Architecture fit | Good, cleanest model | Good | Weak: meaning inside text |
| iOS compatibility | Same | Same | Same |
| Product principles | Good | Good | Adds clutter |
| Blast radius | Loans, payments, plans, reminders, answers, backup | Splits, ledger, Friends, Reports | Splits |
| Risk and reversibility | High: every record type migrates | Low: no table change | Renaming stored names |
| Testability | Good | Good | Good |
| Effort | Large | Medium | Small |

**Recommended:** B. Friends' names are unique, so the name stays safe for them. **Rejected:** A, risk to money data without a visible gain; C, clutter the change is meant to remove.

**C2**

| | A — paid marks from today's allocation | B — keep payments on the separated people | C — leave "Person N" as they are |
|-|----------------------------------------|-------------------------------------------|----------------------------------|
| Amounts | Same | Cannot be assigned to one bill | Same |
| List cleaned | Yes, except an open part payment | Yes | No |

**Recommended:** A.

**C3**

| | A — raise the Drive version | B — repair after every sync | C — nothing |
|-|------------------------------|-----------------------------|-------------|
| Older phone | Stops safely | Its joins cannot be told from real ones | Undoes the change |

**Recommended:** A, with the clean-up of "Person N" repeated after a sync, because a copy written earlier may still bring them in.

## Chosen design

- **Domain:** `Participant(id, name, personId: String? = null, isFriend: Boolean = false)`. `LedgerItem` gains `shareId`, the share that closes the item: the debtor's. When somebody else paid, that is the user's own share, not the payer's. `PersonBalance` gains `isFriend`; the key of a person who is not a friend is `share:<their share ID>`. Payments and answers apply to friends only. `UnnamedPerson.matches(name)` recognises "Person N".
- **AddFriendCheck** (domain, pure): input name, this bill, friends, bills → `SaveNow`, `AskBills`, `AskSameFriend`, `AskName`, `AlreadyOnBill`.
- **Contract** `SplitPeopleRepository` (`core:data`): `billsNamed(name)`, `addFriend(shareId?, draft, photo?, alsoShareIds)`, `joinToFriend(shareId, friendId)`, `setPaid(shareId, paid)`; all `Result<T>`, each one transaction.
- **Writer:** keep the person row when the participant brings one and it is not a friend (a new name respells it); else a friend of that name, never for "Person N"; else a new person row. **A share that exists keeps its row and ID** when its person changes, so an edit on another phone still meets the same row. `RowIds` formulas do not change.
- **Loans, plans, payments:** `idOf` finds friends only; a person it creates is a friend at once. `linkPeople` covers loans. `joinSameNames`, renaming, counting and deleting cover friends and people in loans, payments or plans.
- **Unused people:** a person who is not a friend is removed with their last share.
- **Clean-up** (`TidySplitPeople`; app start, after restore, after sync; one transaction):
  1. First start after the update: link typed names as today, so that nobody who would be in Friends is missing.
  2. For each friend "Person N" without picture, info, note, loan or plan: run the ledger; mark covered shares paid.
  3. If nothing is partly paid: each share gets its own person, with an ID made from the old person and the split; the friend mark is removed.
  4. Compare the totals per currency; a difference rolls everything back.
- **"First start" is stored** as the schema's own step: the 10 → 11 upgrade runs step 1 in Kotlin, as `SchemaSevenPeople` does today. No flag is needed.
- **Sync:** the new version is written before the first row is sent, so no older phone can write in between.
- **Errors:** a failed save changes nothing and shows the message (R20).
- **Security and privacy:** same encrypted database, no name in logs, no new permission or call.

### Class relationships

```mermaid
classDiagram
  class Participant {
    +personId (new)
    +isFriend (new)
  }
  class PersonLedger {
    +build() changed
  }
  class AddFriendCheck {
    <<new>>
    +check()
  }
  class SplitPeopleRepository {
    <<interface, new>>
    +billsNamed()
    +addFriend()
    +joinToFriend()
    +setPaid()
  }
  class SqlDelightSplitPeopleRepository {
    <<new>>
  }
  class TidySplitPeople {
    <<new>>
  }
  class PeopleModel {
    +friends() changed
    +fromSplits() new
  }
  class PersonFriendIcon {
    <<composable, new>>
  }
  class AddFriendSheets {
    <<composable, new>>
  }
  PersonLedger --> Participant
  PeopleModel --> PersonLedger
  PeopleFeatureEntry --> PeopleModel
  PeopleFeatureEntry --> SplitPeopleRepository
  SharedCostFeatureEntry --> SplitPeopleRepository
  SharedCostFeatureEntry --> AddFriendCheck
  PeopleFeatureEntry --> AddFriendCheck
  SplitPeopleRepository <|.. SqlDelightSplitPeopleRepository
  SqlDelightSplitPeopleRepository --> SplitWriter
  TidySplitPeople --> PersonLedger
  SharedCostFeatureEntry --> AddFriendSheets
  PeopleFeatureEntry --> AddFriendSheets
  AddFriendSheets --> PersonFriendIcon
```

### Database schema

```mermaid
erDiagram
  SPLIT ||--o{ SPLIT_SHARE : has
  PERSON ||--o{ SPLIT_SHARE : "friend: many bills, others: one"
  PERSON ||--o{ LOAN : "always a friend"
  PERSON ||--o{ SETTLEMENT : "friends only"
  PERSON {
    text id PK
    text name_key
    int is_friend
  }
  SPLIT_SHARE {
    text id PK
    text person_id FK
    int is_paid
  }
```

| Table or view | Column | Change | Type · null · default | Index |
|---------------|--------|--------|-----------------------|-------|
| `split_row` (view) | `person_id` | added | text, never null | existing `split_share_person_id_idx` |
| `split_row` (view) | `is_friend` | added | integer 0/1; also 1 when joined with a friend | — |

**Migration:** `10.sqm` recreates the view; step 1 of the clean-up follows in the same upgrade. Amounts stay integers ×100. An older app cannot open version 11. Tests: `SchemaUpgradeTest` with "Person 2" on two bills: unpaid, covered and part paid.

## UX description

Goal: split a bill without filling Friends, and add somebody in one tap.

| Action | Where | What happens | Feedback | Reversible |
|--------|-------|--------------|----------|------------|
| Add | Add icon | Saves, or opens a sheet | Icon changes, toast, announcement | No |
| Paid back / Paid | From splits page | The whole share is settled | Row leaves, toast | Undo |
| Open a bill | Row in From splits | The saved split opens | Screen transition | Back |
| See all | Last row of the group | From splits page | Screen transition | Back |

- **Inert:** group label, bill title, sheet background text.
- **Targets:** both icons' area 48dp; a tap on the icon never reaches the row below it.
- **Limits:** up to 20 people; the bills sheet scrolls with Save friend pinned; a long bill title ends in "…"; the amount moves under the name when needed.
- **Without gestures:** everything is a tap.
- **Back:** closes a sheet without saving.

## State matrix

| Screen | State | Condition |
|--------|-------|-----------|
| Details, saved split | friend / add / no icon | `isFriend` / named and not a friend / "You", or unnamed on the details step |
| Friends | loading | combined data is null (as today) |
| Friends | friends and group / friends only / group only / empty | which of the two settled lists has rows |
| From splits | list / all settled | settled list has rows / is empty |
| Same-name sheet | bills / same friend / name | result of `AddFriendCheck` |

| Screen | Before | Trigger | While settling | After | Forbidden | Test |
|--------|--------|---------|----------------|-------|-----------|------|
| Split | add icon | tap | add icon, not tappable | friend icon, toast | no icon; two saves | `SplitAddFriendTest` |
| Split | add icon | tap, save fails | add icon, not tappable | add icon, message | friend icon | same |
| Friends | any filter | filter, search | previous lists | both lists new | "No friends yet"; one list new, one old | `FromSplitsTest` |
| Friends | add icon | tap | row in place | friend icon in place | the person in both lists | same |
| From splits | rows | Paid back | row in place | row gone, toast | "All settled" with rows left | `FromSplitsTest` |
| From splits | toast | Undo | list without the row | row back in place | paid twice | same |
| Edit person | name | typing | — | message for this name | Done on with a repeated name | `SplitNameCheckTest` |

Friends and group come from one emission, so one can never be newer than the other. "Empty" is read from the settled data, not from a cleared list.

## Navigation stack

| Screen | Entered from | On-screen back | System back | Owner |
|--------|--------------|----------------|-------------|-------|
| From splits | Friends; Reports lines | Friends; Reports | same | `PeopleOverlay`, after the list, as the person page |
| Saved split | Row in From splits or group | That list, same place | same | `SharedCostsFlow.goBack` |
| Sheets, New friend | Add icon | Close | same | sheet host, composed last |

Root rule: tab → Home → exit, unchanged. PIN lock covers all of it: these are routes and sheets inside the unlocked shell.

## Shared components

| UI role | Plan | Component | Screens |
|---------|------|-----------|---------|
| Friend / add icon | new: nothing shows a status and an action in one place | `ProPersonName` (the name with its mark), existing `UserPlus` glyph and a new "user check" glyph | 10, 18 |
| Same-name sheets | new, shared by two features | `ProBottomSheetHost`, `ProCheckbox`, existing buttons | 10, 18 |
| Header, chips, rows, toast, label | reuse | existing `ui/design` | 18 |
| New friend form | reuse, one optional action beside the error | `NewFriendForm` | 10, 18 |

## Engineering report

| Area | The design | When this changes later |
|------|------------|-------------------------|
| Database schema | View only | A person already has an ID per bill; part payments need no new table |
| Code relationships | Two features meet only in `core:*` and `ui/design` | A third place uses the same check and sheets |
| Data storage | Person rows in the encrypted database, in backup and sync | New optional fields are ignored by older readers |
| APIs and contracts | One new contract; `linkAll` covers loans only | Callers of `FriendRepository` are unchanged |
| Integration | `app` opens bills and the page | iOS uses the same rules |

## Engineering trade-offs

| # | Decision | Options and cost | Recommended | Why |
|---|----------|------------------|-------------|-----|
| 1 | Identity of a person | A all by ID, large · B friends by name, others by share | B | Smallest risk for money data |
| 2 | Share ID when a person is joined | A new ID by formula: another phone's later edit can bring the old share back as a fifth person · B keep the row | B | One row, one share |
| 3 | When to clean up | A once · B repeat | B | Another phone's older copy can bring "Person N" back |
| 4 | Reports | A keep netting by name · B each direction on its own | B | "Person 2" who paid and owed are two people; the net is equal |

## Impact analysis

| Changed | Callers found (grep over all modules) | Must not regress | Protected by |
|---------|---------------------------------------|------------------|--------------|
| `PersonLedger.build` | `ObservePeopleUseCase`, `PeopleBuilder`, `ReminderWorker` | Totals, reminders (loans only) | `PersonLedgerTest`, `ReminderFactsBuilderTest` |
| `eventBalances` | `ExpenseApp` (plan page lines) | One line per person; two with one name give two lines | `PersonLedgerTest` |
| `linkPeople`, `linkAll` | `ExpenseApplication`, `BackupRestore`, `SqlDelightSyncDataRepository` | Loan people become friends | `SqlDelightFriendRepositoryTest` |
| `idOf`, `joinSameNames` | `SplitWriter`, `SqlDelightLoanRepository`, `PlanWriter`, payments, answers, `settle` | Plans and loans find the same friend | `PlanLinksTest`, `SeveralPhonesTest` |
| Participant JSON | Backup and the old Drive import | Old files import | `FriendSyncAndExportTest` |
| `FORMAT_VERSION`, `DELETED_JSON` | `SyncRun` | Deleted copy still recognised, also the version 5 marker | `DriveBackupTest` |
| Friend picture on a split row | `FriendOptions`, `FriendPhotoSource` (by name) | No picture for another person of the same name | new test |

## Build plan

| # | Step | Files | Verified by |
|---|------|-------|-------------|
| 1 | Domain rules | `core:domain` | unit tests |
| 2 | View, writer, people, contract | `core:storage`, `core:data` | repository and migration tests |
| 3 | Clean-up | `core:storage`, `ExpenseApplication` | totals tests |
| 4 | Backup, sync version | `core:storage`, `feature:sync` | round trip, two phones |
| 5 | Icon and sheets | `shared` | Roborazzi |
| 6 | Split screens | `feature:sharedcost` | Roborazzi, state tests |
| 7 | Friends, From splits, Reports | `feature:loan`, `feature:reports`, `app` | Roborazzi, state and navigation tests |
| 8 | Wording en, th, my | resources | wording test |

## Test plan

| Requirement / item | Test type | Location |
|--------------------|-----------|----------|
| R5–R11, C4–C12, C27, C28 | unit | `core:domain`, `feature:sharedcost` `commonTest` |
| R1, R7, R17, R18, C1–C3, C18–C23 | repository, migration, sync | `core:storage`, `feature:sync` |
| R13–R16, R19, C13–C17, C24 | unit | `feature:loan`, `feature:reports` |
| R2, R3, R14, R20, C25, C26, state matrix | Compose and state | `app/src/test` |
| Every design state; icon the same size on four places; each navigation row | Roborazzi, bounds, navigation | `app/src/test` |

**Cannot test in-session:** TalkBack wording on a device; native Thai and Burmese review; two real phones on Drive (covered by the simulated two-phone test).

## Risks and mitigations

- A total changes in the clean-up: compared inside the transaction, rolled back on a difference.
- A wrong bill joined: bill, date and amount are shown, each can be unticked.
- A second phone stops syncing: existing message; release note.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| People in plans are always friends | `PlansFeatureEntry` picks with `ensure` |
| An older app stops at a newer version and writes nothing | `SyncRun.run` |
| Typed names already in Friends stay | Approved requirement |

## Open questions

| Question | Proposed default |
|----------|------------------|
| The two amounts beside "Open today" | Each direction on its own |
| Saving a friend named "Person 4" | Not possible; it counts as no name |

## As-built notes

Where the code differs from the text above, this list is right.

| Point | As built | Why |
|-------|----------|-----|
| Clean-up, step 1 | One SQL statement in `10.sqm`, not Kotlin | One rule, no logic needed |
| Clean-up, totals check | Worked out first; nothing is written when a total would differ | A roll-back would also undo the sync it runs in |
| Clean-up, part payment | "Person N" with a part payment is left as it is | R17 |
| `billsNamed` | A pure rule in `AddFriendCheck` on the splits already observed, not in the repository | No second read that could be older than the screen |
| Drive version | `10.sqm` clears the stored Drive position, so the next sync looks at the whole copy and raises the version | An older app then stops |
| Backup | `person` is written only for people who are not friends; a friend has `friend: true` | Friends are found by name |
| Questions and sheets | Owned by `feature:loan`; `app` hands them to `feature:sharedcost` | They need the New friend form, and features do not know each other |
| Icon | `ProPersonName` in `shared`; `ProTonalPill` beside it | Used by both features |
| Add in progress | Kept in `FriendFormSession`, above the PIN lock | The questions survive choosing a photo |
| Message of the person before | Cleared when the next add starts | It lay over the buttons of the sheet |
| Amounts of a split | All of a card go below the names when one does not fit | Equal rows |
