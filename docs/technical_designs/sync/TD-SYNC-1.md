# TD-SYNC-1 — Sync engine over the export file set

> **Service:** `feature:sync` · **Requirements:** REQ-SYNC-1 (R1–R13) · **Screens:** 13 More → Google Drive Sync, More row
> **Status:** 📝 Proposed

## Scope

Push, pull and merge of expenses and people data through the Drive `appDataFolder`; change time and deletion records for people data; the sync screen state model; automatic sync with its two switches. Not covered: categories, events, repeat rules, encrypting the Drive copy, background periodic sync, iOS Drive transport (the merge logic is shared and compiles for iOS).

## Solution per requirement

| Requirement | Solution | Where |
|-------------|----------|-------|
| R1 file set | Drive holds named files `expenses.csv`, `debts.csv`, `shared_costs.csv`, `settlements.csv`, `person_aliases.csv`, `deletions.csv`, `format.json` | `DriveRemoteDataSource` (named files) · `SyncSnapshot` |
| R2 order | `SyncEngine.sync()` downloads changed remote files, merges, exports a snapshot, uploads only files whose hash changed, `format.json` last | `feature:sync` commonMain |
| R3 merge | `SnapshotMerger` merges parsed records by id on `updated_at`; tie → remote | `core:data` commonMain (pure) |
| R4 deletes | `deletions.csv` (kind, id, deleted_at) + tombstones in storage; merger drops a record when a tombstone is newer than its `updated_at` | `core:storage` · `SnapshotMerger` |
| R5 change time | `updated_at` column on `debt_record`, `shared_cost`, `settlement`, `person_alias` (0 for old rows) and a `people_tombstone` table | `core:storage` schema |
| R6 version | Remote `format.json` read first; > 2 → `SyncFailure.NewerVersion`, nothing written; missing → 1; unparsable → `Unreadable` | `SyncEngine` · reuses the export reader's rule |
| R7, R8 | `SyncOutcome(sent, received, at)` stored in `SyncStatusRepository`, shown on the screen | `core:data` · `SyncViewModel` |
| R9 | Failures map to `SyncFailure` (Offline, SignInExpired, Drive, Unreadable, NewerVersion); the merge is one DB transaction, so a failed pull changes nothing; uploads are idempotent per file | `SyncEngine` · `SqlDelightSyncDataRepository` |
| R10, R11 | Engine runs only when `SyncAccountRepository` says connected; only the Drive transport touches the network; no record content in logs | `feature:sync` |
| R12 | Copy and disclosure on the connect and status screens | UI strings |
| R13 | `AutoSyncScheduler` (WorkManager unique work, 30 s delay, `NetworkType.UNMETERED` or `CONNECTED`) fed by a local-change flow; app-open staleness check | `feature:sync` androidMain |

## New dependencies

No new dependency — Ktor (Drive transport), kotlinx.serialization, SQLDelight and WorkManager (already used by `feature:logging`) cover it. `feature:sync` gains `androidx.work` as an existing catalog entry.

## Current state

- `DriveRemoteDataSource` handles monthly files (`listRemoteMonthFiles`, `uploadMonthFile`, `downloadMonthFile`), uncalled; `KtorDriveRemoteDataSource` implements it on `appDataFolder`.
- `SyncUseCases.kt` has connect and disconnect only; `SyncAccountRepository` keeps email and last-sync time.
- Storage has `finance_record_month_sync`, `finance_record_tombstone` and the `sync_record` payload database from the monthly design; people tables have no change time and no tombstones.
- `exportGrouped()` and `importPeopleData()` produce and read the five CSV files; import upserts by id with no timestamps.

## Options

| Criterion | A — Named export files, per-record merge | B — One zip, whole-file last-write-wins | C — Extend monthly SQLite payloads |
|-----------|-------------------------------------------|-----------------------------------------|-------------------------------------|
| Architecture fit | Reuses export format; merge pure `commonMain` | Reuses export; no merge | New format beside export; contradicts REQ-PRD-2 R2 |
| iOS compatibility | Merger and engine shared; transport per platform | Same | SQLite payload per platform |
| Product principles | Two phones never lose data | A stale phone overwrites the other — data loss | Works but two formats to keep |
| Blast radius | Schema (4 columns, 1 table), parsers accept new column | Smallest | Largest (payload DB, month tracking) |
| Risk and reversibility | Moderate; additive format | Low build risk, high data risk | High |
| Testability | Pure merger tested with fakes; two-phone round trip | Trivial | Heavy |
| Effort and size | Medium | Small | Large |

**Recommended:** A — it is the only option that meets R3/R4 without data loss and keeps one file format for backup and sync. **Rejected:** B — loses data when two phones change; C — second format, bigger blast radius, and conflicts with REQ-PRD-2 R2.

## Chosen design

- **Module impact** (dependency order): `core:domain` (`SyncSnapshot`, `SyncFailure`, `SyncOutcome`) → `core:storage` (schema, tombstone writes, `SqlDelightSyncDataRepository`) → `core:data` (`SyncDataRepository`, `SyncStatusRepository`, `SnapshotMerger`) → `feature:sync` (engine, transport, scheduler, ViewModel, UI) → `app` (wiring, More row subtitle).
- **Contracts:**
  - `SyncDataRepository { exportSnapshot(): Result<SyncSnapshot>; applyMerged(snapshot): Result<MergeReport>; observeLocalChanges(): Flow<Long> }`.
  - `SyncStatusRepository { status: Flow<SyncStatus>; setAuto(on); setWifiOnly(on); record(outcome or failure) }`.
  - `DriveRemoteDataSource { listFiles(); download(id); upload(name, existingId, bytes) }`, all `Result<T>`.
- **Data:** CSV files gain an `updated_at` column (readers ignore unknown columns, so `format.json` stays 2; verified by a test with an older-reader fixture). `deletions.csv` is a new file readers ignore. Expenses keep `finance_record_tombstone`; people kinds use `people_tombstone(kind, id, deleted_at)`. Per-file hashes (`sync_pushed_hash_<file>`, `sync_remote_hash_<file>`) live in `AppMeta`, so unchanged files are neither uploaded nor downloaded. The monthly bookkeeping (`finance_record_month_sync`, `sync_record` payload database) is removed once a caller search shows it is unused.
- **Logic:** the merger is a pure function on parsed records in `commonMain` (per id: newer `updated_at` wins, tie → remote; a tombstone newer than the record deletes it; unknown ids are added). The engine is single-flight (one `Mutex`), so manual and automatic runs never overlap.
- **UI architecture:** `SyncViewModel` combines `SyncStatusRepository.status`, account state and the engine's `StateFlow<SyncPhase>` into `SyncUiState`; the route is stateless content plus `@Preview`s. States below.
- **Platform seams and iOS:** all new `commonMain` code compiles for `iosArm64`/`iosSimulatorArm64`; `KtorDriveRemoteDataSource`, `AutoSyncScheduler` and the network check stay in `androidMain`; an iOS actual may be a stub.
- **Errors and edge handling:** `SyncFailure` is a closed set mapped to copy; the merge applies in one transaction; uploads are idempotent; `format.json` is written last so a half push never advertises a new version.
- **Security and privacy:** Drive scope stays `appDataFolder` only; tokens stay in `EncryptedSyncTokenStore`; sign-in and permission run through the shared `GoogleAccess` (TD-ONB-3); nothing syncs while disconnected; no record content in logs; the worker reads the already-open encrypted database and shows no UI, so it never draws above the PIN lock; the Drive copy is plain CSV by design (R12 disclosure).

### Class relationships

```mermaid
classDiagram
  class SyncViewModel { +state StateFlow~SyncUiState~ +syncNow() +setAuto() +setWifiOnly() }
  class SyncEngine { +phase StateFlow~SyncPhase~ +sync(trigger) SyncOutcome }
  class SnapshotMerger { +merge(local, remote) MergedSnapshot }
  class DriveRemoteDataSource { <<interface>> }
  class KtorDriveRemoteDataSource
  class SyncDataRepository { <<interface>> }
  class SqlDelightSyncDataRepository
  class SyncStatusRepository { <<interface>> }
  class AutoSyncScheduler
  SyncViewModel --> SyncEngine
  SyncViewModel --> SyncStatusRepository
  SyncEngine --> DriveRemoteDataSource
  SyncEngine --> SyncDataRepository
  SyncEngine --> SnapshotMerger
  SyncEngine --> SyncStatusRepository
  DriveRemoteDataSource <|.. KtorDriveRemoteDataSource
  SyncDataRepository <|.. SqlDelightSyncDataRepository
  AutoSyncScheduler --> SyncDataRepository
  AutoSyncScheduler --> SyncEngine
  %% new: SyncEngine SnapshotMerger SyncDataRepository SqlDelightSyncDataRepository SyncStatusRepository AutoSyncScheduler SyncViewModel · changed: DriveRemoteDataSource KtorDriveRemoteDataSource
```

### Database schema

```mermaid
erDiagram
  DEBT_RECORD { text id PK  int updated_at }
  SHARED_COST { text id PK  int updated_at }
  SETTLEMENT { text id PK  int updated_at }
  PERSON_ALIAS { text key_a PK  text key_b PK  int updated_at }
  PEOPLE_TOMBSTONE { text kind PK  text id PK  int deleted_at }
  FINANCE_RECORD_TOMBSTONE { text id PK  int deleted_at }
```

| Table | Column | Change | Type · null · default | Index / key |
|-------|--------|--------|-----------------------|-------------|
| `debt_record`, `shared_cost`, `settlement`, `person_alias` | `updated_at` | added | INTEGER NOT NULL DEFAULT 0 | — |
| `people_tombstone` | `kind`, `id`, `deleted_at` | new table | TEXT, TEXT, INTEGER NOT NULL | PK (`kind`, `id`) |
| `finance_record_month_sync`, `sync_record` payload DB | — | removed (unused monthly design) | — | — |

**Migration:** the schema is edited in place before first release (same policy as earlier phases); old rows get `updated_at = 0` and so lose ties to any real change, which is the safe side. A storage test opens a pre-change database and checks the defaults.

## UX description

- **Goal and entry points:** keep two phones in step. Entry: More → Google Drive Sync.

| Action | Where | What happens | Feedback | Reversible? |
|--------|-------|--------------|----------|-------------|
| Connect | Not-connected screen | Google consent, then the status screen | Screen change | Disconnect |
| Sync now | Primary button | One sync runs | Button "Syncing…", result chips, time | A sync merges, never replaces; deleted-by-mistake is not possible |
| Turn on automatic | Switch | Wi-Fi only row appears; a sync is scheduled after the next change | Switch, row animates in | Turn off |
| Wi-Fi only | Switch | Mobile data syncs only on tap of Sync now | Switch | Yes |
| Try again / Reconnect | Banner action | Retry or Google sign-in | Banner clears on success | — |
| Disconnect | Text action | Confirm dialog; automatic turns off | Dialog | Connect again |

- **Inert areas:** the "What syncs" card and result card do nothing on tap.
- **Touch targets:** buttons, switches and banner actions 48dp.
- **States and limits:** see the matrix; 200% font scrolls; dark theme and long email wrap.
- **Non-gesture alternatives:** none needed; no gestures.
- **Back and exit:** back returns to More; a running sync continues.
- **Accidental-action check:** worst stray tap is a sync (non-destructive) or opening the disconnect dialog (confirmed).

## State matrix

| Screen | State | Condition |
|--------|-------|-----------|
| Sync | NotConnected | account state loaded, not connected |
| Sync | Idle | connected, phase Idle, last result present or none ("Never synced") |
| Sync | Syncing | phase Syncing (manual or automatic) |
| Sync | Success | phase Idle and the last outcome succeeded in this session or stored |
| Sync | FirstMerge | success whose received count covers a first sync (no earlier success) |
| Sync | WaitingWifi | auto on, Wi-Fi only on, a sync is scheduled, only mobile data |
| Sync | Paused | last run failed Offline/Drive/Unreadable, auto on |
| Sync | Reconnect | last failure SignInExpired |
| Sync | NewerVersion / Unreadable | last failure of that kind |
| More row | Not connected / Synced {time} / Syncing… / Paused / Failed | derived from the same status |

| Screen | Before | Trigger | Allowed while settling | After | Forbidden intermediate states | Test |
|--------|--------|---------|------------------------|-------|-------------------------------|------|
| Sync | Idle | Sync now | Syncing (previous result kept visible below) | Success or failure | "Never synced"/old chips shown as new; Up to date before the run ends | `SyncStateTransitionTest` |
| Sync | Syncing | run fails | Syncing | Paused/Reconnect/… | Success flash | same |
| Sync | any | open screen | a status-loading frame with no result card | stored state | "Never synced" before the stored status loaded | same |
| Sync | Idle auto off | turn auto on | Wi-Fi row animating | Idle auto on | row missing then jumping | Compose frame test |
| Sync | any | Disconnect confirm | previous state under dialog | NotConnected | Idle with a dead button | same |

State model: `SyncUiState` has an explicit `Loading` until `SyncStatusRepository` emits; "Never synced" is derived only from a loaded status with no outcome. `Syncing` keeps the last result in the state, so nothing is cleared while the run is in flight.

## Navigation stack

| Screen | Entered from | On-screen back → | System back → | BackHandler owner · order |
|--------|--------------|------------------|---------------|---------------------------|
| Google Drive Sync | More row | More | More | `MoreFlow` overlay · sync screen first, dialog above it |
| Disconnect dialog | Sync screen | dismiss | dismiss | dialog |

Root rule: More → Home → exit, unchanged. PIN lock: the screen sits behind the lock like every More screen; the worker shows nothing.

## Shared components

| UI role | Reuse / extract / new | Component | Screens using it |
|---------|-----------------------|-----------|------------------|
| Header | reuse | `ProTopBar` | all More screens |
| Setting rows and switches | reuse | settings row, `ProSwitch` | More, Sync |
| Primary button | reuse | `ProButton` | all |
| Status banner | extract if hand-built twice | `ProNoticeBanner` (Home budget banner pattern) | Home, Sync |
| Result chips | reuse | `ProChip` | Sync, filters |

## Engineering trade-offs

| # | Decision | Options and their cost | Recommended | Why |
|---|----------|------------------------|-------------|-----|
| 1 | Auto trigger | In-process debounce (loses a pending sync if the process dies) vs WorkManager unique delayed work | WorkManager | survives process death; gives Wi-Fi constraint and delay for free |
| 2 | Change detection | Dirty flags per row vs content hash per file | hash per file | no flag to keep in step across tables; cheap |
| 3 | Format version | Bump to 3 vs additive column and file | additive, stays 2 | older v2 readers keep working |
| 4 | Where the merge lives | Storage SQL vs pure `commonMain` | `commonMain` | testable without a database, shared with iOS |
| 5 | Old monthly tables | keep vs remove | remove | never used; avoids two designs |

## Impact analysis

| Changed symbol / contract / resource | Callers and consumers found (search used) | Must not regress | Protected by |
|--------------------------------------|-------------------------------------------|------------------|--------------|
| `DriveRemoteDataSource` | `SyncUseCases`, `KtorDriveRemoteDataSource`, `SyncUseCasesTest` (grep) | connect/disconnect | existing tests updated |
| CSV parsers (`PeopleCsv`, expense CSV) | `SqlDelightImportExportRepository`, importexport tests | old backups import unchanged | round-trip test with an old fixture |
| People repositories (writes) | `PeopleRepositories`, debt and sharedcost modules | amounts and balances | existing ledger tests |
| `finance_record_month_sync` removal | repo-wide grep before removal | none | build |
| `SyncAccountRepository` | More flow, tests | connect state | tests |

## Build plan

| # | Step (dependency order) | Files | Verified by |
|---|-------------------------|-------|-------------|
| 1 | Domain types | core:domain | unit |
| 2 | Schema, tombstones, `updated_at` writes, migration test | core:storage | storage tests |
| 3 | `SnapshotMerger`, repositories contracts, CSV `updated_at` | core:data, importexport parsers | merger and round-trip tests |
| 4 | Engine, transport, status | feature:sync | engine tests with fake Drive, two-phone test |
| 5 | Scheduler | feature:sync androidMain | scheduler unit test with fake constraints |
| 6 | ViewModel and UI, previews, strings in all locales | feature:sync, app | Roborazzi, transition tests |
| 7 | Wiring, More row, stories and docs | app, docs | verifyAll |

## Test plan

| Requirement / case | Test type | Location |
|--------------------|-----------|----------|
| R3, R4, C3–C5, C14 | unit (merger, two-phone) | `core/data` commonTest |
| R6, C6, C7 | unit (engine) | `feature/sync` commonTest |
| R9, C8–C10 | unit (failures, upload order) | `feature/sync` commonTest |
| R5 | storage migration test | `core/storage` |
| R13, C15–C18 | scheduler unit | `feature/sync` androidUnitTest |
| UI states and transitions | Roborazzi + transition tests | `app` test |

**Cannot test in-session:** real Google sign-in and a real Drive round trip between two phones; automatic sync under battery saver and network changes — manual check at the audit.

## Risks and mitigations

- Merge bug can drop records — mitigation: the merger never deletes without a tombstone and always keeps the larger set on ties; property-style tests.
- Older v2 readers might choke on the new column — mitigation: fixture test; if one fails, bump to 3 (logged decision).
- Drive quota or API errors — mitigation: closed failure set, safe retry.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| WorkManager is already available | `feature/logging/build.gradle.kts` |
| Pre-release schema edits in place | earlier phases |
| 30 s debounce, 1 h staleness, Wi-Fi only default on | agent defaults, REQ-SYNC-1 R13 |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Remove the monthly tables? | Yes, once the grep is clean |
| Keep `updated_at` on `person_alias`? | Yes |

## As-built notes *(filled at stage 7)*

- Final option: <…> · Deviations: <…>
