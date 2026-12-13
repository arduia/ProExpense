# TD-SYNC-2 — Remove the superseded monthly Drive sync

> **Service:** `feature:sync` · `core:storage` · `core:data` · **Requirements:** REQ-SYNC-1 R14, R15 (cases C19, C20) · **Screens:** none
> **Status:** 📝 Proposed

## Scope

Delete the monthly-file sync that [TD-SYNC-1](TD-SYNC-1.md) replaced: its repository contract and implementation, the per-month bookkeeping table and queries, the monthly payload database, and the hooks that fed them. No behaviour, file format or screen changes. The `dirty` / `last_synced_at` columns on `finance_record` stay (stage 1 option B).

## Solution per requirement

| Requirement | Solution | Where |
|-------------|----------|-------|
| R14 | Delete the old contract, implementation, payload database and month table; remove the queries and write hooks only they used | `core:data`, `core:storage` |
| R15 | No change to anything the new sync, Export or Import use; their existing tests run unchanged | `core:storage` tests |

## New dependencies

None. One build setting goes: the `SyncPayloadDatabase` SQLDelight database in `core/storage/build.gradle.kts`.

## Current state

- `SyncStateRepository` (`core:data`) has one implementation, `SqlDelightSyncStateRepository`, wired in `ProExpenseStorage` and `StorageBindings`; no use case calls it (the new engine uses `SyncDataRepository`).
- `SyncPayloadDatabaseIO` (androidMain) is used only by its own test.
- `FinanceRecordMonthSync.sq` (table `finance_record_month_sync`) is read and written only by that repository and by one hook in `SqlDelightFinanceRecordRepository.update` (a backdated record marks its old month dirty).
- Still used by the new sync and kept: `finance_record_tombstone` (insert, remote apply, select), `dirty`/`last_synced_at` columns (written by `insertRecord`), `app_meta.sync_*` (connection state).

## Options

| Option | Result | Verdict |
|--------|--------|---------|
| A Code only | dead table and queries stay | rejected at stage 1 |
| **B Code, month table, payload database** | no dead code or table; two dead columns remain | **chosen at stage 1** |
| C Also the columns | cleanest, touches the main expense table | rejected at stage 1 |

## Chosen design

**Delete**

| Item | Module |
|------|--------|
| `SyncStateRepository.kt` (contract, `YearMonth`, `TombstoneRef`, `SyncRecordSnapshot`) | `core:data` |
| `SqlDelightSyncStateRepository.kt` and its test | `core:storage` |
| `SyncPayloadDatabaseIO.kt`, its test, `SyncPayload.sq`, the `SyncPayloadDatabase` block in `build.gradle.kts` | `core:storage` |
| `FinanceRecordMonthSync.sq` (table and queries) | `core:storage` |

**Edit**

| Item | Change |
|------|--------|
| `FinanceRecord.sq` | drop `selectRecordsByMonth`, `selectDirtyMonths`, `markRecordsSyncedForMonth`, `upsertRecordFromRemote`; fix the column comment to say the columns are unused |
| `FinanceRecordTombstone.sq` | drop `selectTombstonesByMonth`, `selectDirtyTombstoneMonths`, `markTombstonesSyncedForMonth`; keep insert, `applyRemoteTombstone` and the table |
| `SqlDelightFinanceRecordRepository` | remove the `monthSyncQueries` parameter and the backdating hook; the tombstone insert keeps its `year_month` value, computed by a small string helper |
| `SyncMonthBucket.kt` | return a plain `String` (the `YearMonth` type goes with the contract) |
| `ProExpenseStorage`, `StorageBindings` | remove the `syncStateRepository` field, its construction and binding, and the `monthSyncQueries` argument |
| Tests that build the repositories | drop the `monthSyncQueries` argument (about 25 call sites) |
| Docs | `module_structure.md` and `TD-PRD-1.md` lines naming the removed pieces; US-SYNC-3/4 marked superseded (history stays) |

**Schema:** edited in place, pre-launch (same policy as TD-SYNC-1); the table `finance_record_month_sync` disappears from the schema. No migration file, none exists.

## Engineering trade-offs

| Decision | Options | Chosen | Why |
|----------|---------|--------|-----|
| Dead columns | drop now / keep | keep | stage 1 option B; smallest edit to the money table |
| `YearMonth` type | keep / replace with `String` | `String` | its only job was the removed contract; one string column remains |

## Impact analysis

| Affected | Evidence | Protected by |
|----------|----------|--------------|
| New sync (`SyncDataRepository`, engine) | does not call the removed queries (grep) | `SyncMergerTest`, `SqlDelightSyncDataRepositoryTest`, `SyncEngineTest` |
| Export / Import | do not use them | `SqlDelightImportExportRepositoryTest`, `SyncFormatCompatibilityTest` |
| Expense update and delete | update loses only the month-dirty hook; delete keeps its tombstone | `SqlDelightFinanceRecordRepositoryTest` |
| iOS | shared code only shrinks | `verifyIosCompat` |

## Build plan

1. Delete files and the build block; edit the `.sq` files and the repository; fix wiring.
2. Fix test constructors; run `:core:storage` tests.
3. Docs; a search for the removed names finds none.
4. `verifyAll`.

## Test plan

- Existing storage, sync and import/export tests pass unchanged apart from constructor arguments (C19, C20).
- A backup from before the change imports; a sync round trip after it returns the same result (C20): the existing round-trip and format-compatibility tests.
- The removed-names search (`SyncStateRepository`, `SyncPayloadDatabase`, `finance_record_month_sync`) finds nothing outside history.
- Cannot test in-session: none.

## Risks and mitigations

| Risk | Mitigation |
|------|------------|
| A removed query is used somewhere unexpected | the build and the names search |
| Backdating an expense behaves differently | the removed hook only fed the deleted month table; covered by the update test |

## Assumptions & sources

- No released install has the old table (pre-launch schema policy, TD-PRD-1 and TD-SYNC-1).
- The new sync does not read `dirty` or `last_synced_at` (grep of `SyncDataRepository`, `SyncEngine`).

## Open questions

| Question | Proposed default |
|----------|------------------|
| Drop the two columns later? | Yes, in a separate change once a table rebuild is needed anyway |
