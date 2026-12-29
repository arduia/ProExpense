# REQ-PRD-2 — Close the gaps left by REQ-PRD-1 (people, reminders, backup, tests)

> **Service:** product-wide, across `feature:loan`, `feature:sharedcost`, `feature:notifications`, `feature:importexport`, `core:domain`, `core:storage`, `app` · **Screens:** Home People card, Record a loan, Settle up, New split, More (Reminders) · **Priority:** 🟠 Should
> **Status:** ✅ Implemented — R2 (Drive sync of people data) is delivered by [REQ-SYNC-1](../sync/REQ-SYNC-1.md), the sync engine · extends [REQ-PRD-1](REQ-PRD-1.md); the numbering below is new (`R1…`) and cross-references REQ-PRD-1 as `PRD-1 R<n>`.

## Summary

REQ-PRD-1 shipped in four phases. Seven behaviours it asked for, or that its phases left out, are
missing or only half done, and several of its screens and flows have no automated proof. This
requirement closes them: the backup format says which version it is, the People card shows the loan
nudge it promised, Reminders explains how to recover from blocked notifications, a new loan asks
"Same person?" before it saves, a settlement can be dated, and a split can be logged to an event.
It also names the tests, the lint loan and the release checks that must exist before the REQ-PRD-1
features ship.

## Scope

**In:** the items below. **Out:** Drive sync of people data (the sync engine does not exist yet:
`DriveRemoteDataSource` is a transport nothing calls — see Current behaviour); the model release
itself (a maintainer action); any new product feature.

## Current behaviour (checked in the code)

- Export and import carry `debts.csv`, `shared_costs.csv`, `settlements.csv` and `person_aliases.csv`
  as optional files; the zip has **no format version**, so a reader cannot tell an old backup from a
  new one (PRD-1 R23).
- Drive sync has only connect and disconnect. No push or pull use case exists, so there is nothing
  that could carry people data yet (PRD-1 R23, sync part).
- The People card row shows a loan's age ("30 days, no due date"), with no action. The nudge
  notification exists only behind the Reminders switch (PRD-1 R18).
- Reminders turned on while notifications are blocked: the switch returns to off with a toast, no way to the phone's settings (PRD-1 R22).
- "Same person as …?" is asked on the People screen after the fact, not when the loan is recorded (PRD-1 R17).
- Settle up always dates the settlement now. The split form cannot pick an event; only event detail shows balances (PRD-1 R20).
- Name similarity: a prefix, or one letter apart for names under 5 letters, else two (PRD-1 R17 says "at most 2 letters").

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | Every backup zip shall carry a `format.json` with `{"version": 2}`. A reader shall treat a zip without it as version 1 and import it unchanged; a version above 2 shall be refused with "This backup is from a newer version of Pro Expense." and nothing imported. (PRD-1 R23, version part) *Backups locked by the app carry version 4; every earlier version still opens ([REQ-IE-2](../importexport/REQ-IE-2.md) R18).* |
| R2 | When people data (loans, splits, settlements, same-person answers) becomes part of Drive sync, it shall use the same file set and `format.json` version as export. Until the sync engine exists, sync carries no people data and the sync screen shall not claim it does. (PRD-1 R23, sync part: deferred, recorded) *Changed by [REQ-SYNC-3](../sync/REQ-SYNC-3.md): Drive sync has its own encrypted files; export keeps its files and version number of its own.* |
| R3 | The People card shall show, on a loan with no due date unsettled for 30 days or a loan reaching its due date, a nudge line with a **Remind <name>** action that opens the share sheet with the editable balance summary (PRD-1 R19). The nudge appears with Reminders off; it is independent of notifications. (PRD-1 R18) *(Replaced by REQ-HOME-4 A4: a badge beside the name on Friends, no card and no Remind.)* |
| R4 | When notifications are blocked at system level and the user turns Reminders on, the switch shall return to off and the row shall show "Notifications are off for Pro Expense" with **Open settings**, which opens the app's notification settings. The row returns to normal once notifications are allowed. (PRD-1 R22) |
| R5 | Recording a loan shall check the typed name against existing people as the user leaves the Person field; a close name shall show "Same person as <name>?" with **Same person** and **Different people** before Save, and the answer shall be remembered. Nothing is asked when the name matches exactly or no name is close. (PRD-1 R17) |
| R6 | Settle up shall show a **Paid on** date, defaulting to today and not later than today, and the settlement shall be recorded with that date. Oldest-first allocation is unchanged. (PRD-1 R16) |
| R7 | The split form shall offer an **Event** field, empty by default, listing open events; the chosen event shall be saved with the split and its balance appears in that event's Balances section. An event closed after the split keeps the link. (PRD-1 R20) |
| R8 | A name is close to another when one starts with the other, or they differ by at most 1 letter when the shorter name has fewer than 5 letters, or at most 2 otherwise. PRD-1 R17's wording shall be amended to this rule. |
| R9 | The reminder worker, share cancel, event share and the Home People card shall each have an automated test that fails if the behaviour changes. |
| R10 | Every changed or new screen of this requirement shall have its state matrix proven: each transition (settle, answer same-person, pick event, turn Reminders on with and without permission) is tested with every intermediate state recorded, and its back-stack place tested. |
| R11 | The `reports_week_short_font200` baseline shall be explained: either an intended change with a named cause, or restored. No baseline shall change without a cause. |
| R12 | Lint findings that PRD-1 phases baselined as new long lines shall be wrapped in the code and removed from the detekt baselines. |
| R13 | A release check shall exist and be run: `assembleProductionRelease` builds; the APK size and the added native libraries' share are recorded in `docs/`; a checklist names the maintainer steps (model release, catalog, device checks) that remain. |

## Cases

| ID | Case | Checks |
|----|------|--------|
| C1 | Export, then import the zip: `format.json` has version 2 and all people files round-trip | R1 |
| C2 | A zip with no `format.json` imports as before; a zip with version 3 is refused with nothing imported | R1 |
| C3 | Loan to Dewi, 30 days, no due date, Reminders off: the People card shows the nudge and **Remind Dewi** opens the editable summary; cancelling sends nothing *(Replaced by REQ-HOME-4 A4: a badge beside the name on Friends, no card and no Remind.)* | R3, R9 |
| C4 | A loan reaches its due date today: the nudge shows "Due today" | R3 |
| C5 | A settled loan or a loan under 30 days shows no nudge | R3 |
| C6 | Reminders on, notifications blocked: the switch ends off, the row shows the blocked line and **Open settings**; allowing notifications and returning clears the line | R4 |
| C7 | Typing "Dewi A." with "Dewi" existing: the prompt shows before Save; **Same person** merges the balance and remembers; **Different people** remembers the opposite | R5, R8 |
| C8 | Typing "Dewi" exactly, or "Zed" with no close name: no prompt | R5 |
| C9 | Settle $20 of $45 dated Dec 10: the settlement is saved dated Dec 10, oldest split closes first; a future date is refused | R6 |
| C10 | New split with Event "Trip to Bali": the split appears in that event's Balances; with no event it appears in no event | R7 |
| C11 | Names "Ann" and "Dan" are not offered as the same person; "Annette" and "Annete" are | R8 |
| C12 | The worker run with a loan 30 days old posts one notification and a second run posts none | R9 |
| C13 | Every transition above records its intermediate states with no empty or error state flash | R10 |

## Non-functional constraints

No network use is added (PRD-1 R2). The nudge, the date and the event picker work offline and behind
the PIN lock (PRD-1 R24). Everything stays in export and import.

## Required verification

- Unit tests for R1, R3, R5–R8 and cases C1–C12; a worker test with a fake store and clock (R9).
- Roborazzi baselines for each designed state, light and dark, plus 200% font for the People card nudge and the loan form prompt.
- State matrix and back-stack tests for the changed flows (R10).
- `./gradlew verifyAll` green, including detekt with the baseline entries removed (R12); `verifyIosCompat` for every touched KMP module.
- `assembleProductionRelease` and the recorded APK size (R13).
- Device check (manual audit): notification-blocked flow on Android 13+, reminder worker overnight, permission dialog.

## Impact

- **Screens:** Home People card (03), Record a loan, Settle up, New split, More (Reminders). **Modules:** `feature:loan`, `feature:sharedcost`, `feature:notifications`, `feature:importexport`, `core:domain`, `core:storage`, `app`.
- **Data:** a new `format.json` in the backup zip; settlement and split rows already carry date and event.
- **Stage 3:** needed — the backup format and a storage-visible change (R1), a shared-cost contract change (R7) and the PIN-lock path of the nudge action (R3).

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| Sync has no push or pull yet, so R2 is deferred, not built | `DriveRemoteDataSource` KDoc ("not yet called by any use case"); `SyncUseCases.kt` (connect, disconnect only) |
| The share sheet summary of PRD-1 R19 is reused by R3 | `PersonDetailScreen`, `PeopleUseCases` (phase C) |
| The date and event fields already exist in storage | `Settlement.sq`, `SharedCost.sq` (`eventId`) |
| R8 documents what was built; a limit of 1 for short names avoids "Ann"/"Dan" false positives | `SimilarName`, TD-PRD-1 "As built — phase C" |
| The model release and catalog stay a maintainer action | AGENTS.md open core; `scripts/ai-model/build-model-release.sh` |

## Open questions (with proposed defaults)

| Question | Proposed default |
|----------|------------------|
| Nudge action: **Remind** share sheet (A) or a card-header banner (B)? | A — in-row, one tap, no new component |
| Same-person prompt: inline before Save (A) or a sheet after Save (B)? | A — asked where the name is typed, no extra step |
| Event field: chips (A) or a picker row (B)? | B — events can be many; chips would scroll |
