# TD-SYNC-4 — Normalized schema and segmented Drive format

> **Service:** `core:storage`, `feature:sync` · **Requirements:** [REQ-SYNC-3](../../product_requirements/sync/REQ-SYNC-3.md) · **Screens:** 01, 02P, 13, 15, Drive PIN, Same expense?
> **Status:** ✅ Implemented; "Reminders on Home and More" 📝 Proposed

## Scope

REQ-SYNC-3 as a whole. Not covered: iOS sign-in and encryption.

## External interactions

| Surface | Before → after | App writes or reads it | Existing installs and data |
|---------|----------------|------------------------|----------------------------|
| Database schema | version 6 → 9: 19 synced tables, 6 local tables | both | migration, one time |
| Shared preferences & keys | adds the Drive key, sealed by the Android Keystore | both | safe |
| Files on the device | a copy of the old encrypted database for 30 days | writes, then deletes | safe |
| Export & import format | version 2 → 3: adds `categories.csv` and a readable `repeat_rules.csv` | both | older backups still import |
| Network API | Drive v3: adds `changes.list`, `changes.getStartPageToken` and `files.delete`; files carry an encrypted label | both | Drive format 3 → 4; older apps stop safely |
| Push messages | none | — | — |
| Android system & other apps | none | — | — |

## New dependencies

No new library in the app: Ktor, SQLDelight, SQLCipher and the platform's encryption cover it. One **build-time** addition from the project already in use: the SQLDelight dialect `sqlite-3-24-dialect` 2.1.0, which lets the build check `ON CONFLICT DO UPDATE`. It adds nothing to the APK. SQLCipher brings its own SQLite, so Android 7 supports the statement.

## Current state

- **Sync:** `SyncEngine.kt` (format 3, whole files), `SyncMerger.kt`, `SqlDelightSyncDataRepository.kt`, `KtorDriveRemoteDataSource.kt` (list, download, upload; no delete, no change list), `AesProfileCipher.kt` (AES-256-GCM, HKDF from the account ID), `DriveConnection.kt` (account and permission).
- **Storage:** `.sqm` steps 1–5, so the database is at version 6. Every write is `INSERT OR REPLACE`. Foreign keys are not switched on. `updated_at` is set by each repository.
- **Reset and clear:** `PinLockFlow.kt` calls `clearAll()` and does not touch the Google account; `SqlDelightClearDataRepository.kt` deletes rows without a trace.
- **Keypad:** `PinKeypad`, `PinDots` and `PinKeypadGrid` are already shared in `ui/design/PinKeypad.kt`. The app-lock check can be reused through `PinVerifyFlow`.

## Technical challenges

| # | Challenge | Why it is hard here | Requirement it serves |
|---|-----------|---------------------|-----------------------|
| 1 | Send only what changed, without two phones overwriting each other | Drive offers no protected upload | R1, R2, R30 |
| 2 | The newest change wins although clocks are wrong | Phones are offline for days; every query must stamp a change | R3 |
| 3 | Old and new app versions on one account | The old app must not lose fields it does not know | R15, R31–R34 |
| 4 | Lock the copy and still let a new phone in | No server, no password; a PIN change must not upload everything again | R9, R23–R29 |
| 5 | Move all stored data once without loss | Names become people, text becomes rows, dead links exist | R21, R22, R35 |
| 6 | Change the tables without breaking 27 files that read records | Journal, Home, Reports, Plans and the widget use the same contracts | R7, R21 |

## Chosen design

One encrypted file per phone and month. Each file has one writer, so two phones can never overwrite each other, one new expense moves about 14 KB, and a new phone can fetch the newest months first.

## Database schema

`?` marks an optional column, `→` a foreign key. Every table has `id TEXT PRIMARY KEY` and the five sync columns below.

| Table | Columns | Segment | Comes from |
|---|---|---|---|
| **category** | `name`, `is_custom`, `sort_order`, `icon_id`, `color_id`, `type` | `base` | `category` |
| **person** | `name`, `name_key`, `is_friend`, `avatar_index`?, `phone`?, `email`?, `note`?, `merged_into` → person? | `base` | `friend` + every typed name |
| **person_distinct** | `person_a` → person, `person_b` → person | `base` | `person_alias`, "different people" |
| **plan** | `name`, `name_key`, `plan_type`, `start_date`?, `end_date`?, `currency_code`, `limit_cents`?, `trip_currency_code`?, `status`, `is_archived`, `description`?, `created_at`, `closed_at`? | `base` | `plan` |
| **plan_person** | `plan_id` → plan, `person_id` → person, `holds_fund` | `base` | `plan_person` |
| **plan_budget** | `plan_id` → plan, `category_id` → category, `planned_cents` | `base` | `trip_category_plan` |
| **plan_rate** | `plan_id` → plan, `currency_code`, `rate_micros` | `base` | `plan_rate` |
| **settlement** | `person_id` → person, `amount_cents`, `currency_code`, `direction`, `recorded_at`, `note`? | by month | `settlement` |
| **plan_fund_entry** | `plan_id` → plan, `person_id` → person, `settlement_id` → settlement?, `cents`, `created_at` | `base` | `plan_fund_entry` |
| **loan** | `person_id` → person, `amount_cents`, `currency_code`, `direction`, `due_at`?, `is_settled`, `record_as_transaction`, `recorded_at`, `note`? | by month | `debt_record` |
| **split** | `plan_id` → plan?, `title`, `total_cents`, `currency_code`, `is_equal`, `is_archived`, `record_as_transaction`, `recorded_at` | by month | `shared_cost` |
| **split_share** | `split_id` → split, `person_id` → person, `position`, `share_cents`?, `is_payer`, `is_paid` | by month | three JSON texts in `shared_cost` |
| **repeat_rule** | `source_record_id`?, `category_id` → category, `amount_cents`, `currency_code`, `note`?, `frequency`, `anchor_day`, `anchor_month`?, `next_due_epoch_day`, `is_active` | `base` | `repeat_rule` |
| **record** | `made_by`, `type`, `amount_cents`, `currency_code`, `home_amount_cents`?, `home_currency_code`?, `category_id` → category, `plan_id` → plan?, `plan_only`, `loan_id` → loan?, `split_id` → split?, `paid_from_fund`, `wallet_id`?, `tax_cents`?, `tax_basis_points`?, `recorded_at`, `note`? | by month | `finance_record`, `plan_fund_payment` |
| **plan_item** | `plan_id` → plan, `title`, `priority`, `expected_cents`?, `bought`, `record_id` → record?, `category_id` → category?, `position` | `base` | `plan_item` |
| **duplicate_answer** | `record_a` → record, `record_b` → record | `base` | new |
| **sync_phone** | `name`, `taken_over_by`? | `base` | new |
| **setting** | `value`?; the ID is the setting's name | `base` | new in version 8, filled from `app_meta` |
| **photo** | `jpeg`? (bytes); the ID is the person's | one per photo, `photo-…` | version 9, from `person_photo` |

**All tables, columns and links**

![Database schema with descriptions](images/TD-SYNC-4-schema.png)

| Sync column | Type | Meaning |
|---|---|---|
| `changed_at` | INTEGER NOT NULL | Change time in milliseconds, always rising; `-1` marks a placeholder for a parent row that has not arrived |
| `changed_by` | TEXT NOT NULL | Phone that changed the row last |
| `deleted_at` | INTEGER? | Set when deleted; the content columns are emptied in the same step |
| `sync_month` | TEXT? | `2026-12`, from the row's date in UTC; `split_share` takes it from its split; empty means `base` |
| `extra` | TEXT? | Unknown fields as JSON |

| Local table | Holds |
|---|---|
| `sync_clock` | Phone ID and last change time |
| `sync_file` | Every known Drive file: ID, label, checksum last read or written |
| `sync_unknown` | Rows of tables this app version does not know |
| `app_meta`, `profile_picture`, `recent_search` | As today |

- **IDs from content:** `record` uses the maker signature. `split_share`, `plan_person`, `plan_budget`, `plan_rate`, `person_distinct` and `duplicate_answer` use a hash of the IDs they connect, so two phones create the same row. The user is the person `me`.
- **Uniqueness:** only the ID is unique. Unique names caused the endless sync failure and are now checked when typing.
- **Indexes:** `(sync_month, changed_by)` on every synced table; `recorded_at` on `record`, `loan` and `settlement`; every foreign key; `(amount_cents, currency_code, type)` on `record` for the pair check.
- **Removed:** `finance_record_tombstone`, `people_tombstone`, `person_alias`, `plan_fund_payment`, `dirty`, `last_synced_at`, `integrity_algo` and `integrity_hash` (the encryption detects changes in Drive, SQLCipher on the phone).

**Settings (R41, version 8).** The app goes on reading and writing `app_meta`. `AppMetaLocalStore` writes a changed notebook setting into `setting` in the same transaction, and `takeInSettings()` copies received ones back; both use the one list in `SharedSettings`. The budget has one row per home currency, `monthly_budget:USD`. A setting nobody changed has no row, so a new phone cannot push its defaults. The update gives existing settings change time 1, so any later change wins. `SyncedTablesTest` fails when a new table or setting is on neither the synced nor the local list. Older apps keep the rows in `sync_unknown`; the Drive format stays 4.

**Home currency (R42, version 9).** One more shared setting, taken in before the budget because the budget row depends on it. Its row is written with change time 1 by `settle()`, after everything in Drive was read and only when there is none, so the first phone of a copy decides and a phone that joins follows. From then on a change is stamped like any other.

**Friend photos (R43, version 9).** `photo` replaces the local `person_photo`. It is the only synced table with a BLOB column; in a Drive file the bytes are Base64. `sync_month` holds `photo-` and the last 8 bytes of the ID in hex: short enough for Drive's limit of 124 bytes for a file property, and two photos that share it only share a file. `SyncRun` reads these segments after the months and leaves them out of the restore progress. Removing a photo clears the bytes and keeps the deletion mark. `observePhotoVersion()` gives the app a new photo loader after each change, so that pictures on screen are read again.

**What starts an automatic sync (R44).** Every write of a synced table moves `sync_clock` through its stamp trigger, and `AutoSyncCoordinator` listens to that. `hasSomethingToSend()` finds what the clock does not tell: changes left from before the app was closed, and rows an update filled in, which have no owner yet. It is asked when the app comes to the front, after a sync and when a switch changes. `AutoSyncWorker` asks WorkManager for another try with its growing waits while `isWorthARetry` holds.

**Change time, in the database.** Triggers stamp every local change, so no query can forget it. Rows from Drive bring their own time and are left alone:

```sql
CREATE TRIGGER record_stamp_update AFTER UPDATE ON record
WHEN new.changed_at = old.changed_at AND new.changed_by = old.changed_by
  AND (new.amount_cents IS NOT old.amount_cents OR … every column of the record … OR new.deleted_at IS NOT old.deleted_at)
BEGIN
  UPDATE sync_clock SET last = max(last + 1, seen + 1, CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER));
  UPDATE record SET changed_at = (SELECT last FROM sync_clock),
                    changed_by = (SELECT phone_id FROM sync_clock), sync_month = … WHERE id = new.id;
END;
```

A new change is later than everything made or received here (`last`, `seen`), so it wins although the clock is behind. Writing the same values again is no change. On a tie the higher `changed_by` wins.

| Special `changed_at` | Meaning |
|---|---|
| `1` | Built-in or forgotten: loses to any real change |
| `-1` | Placeholder for a parent row that has not arrived: hidden, never sent |
| `-2` | Cleared on this phone only: hidden, comes back when records are synced again |

**Writing rows.** `INSERT OR REPLACE` deletes the old row first: with foreign keys it would break links, and it would lose `extra` and the deletion mark. Every such statement on a synced table becomes `INSERT … ON CONFLICT(id) DO UPDATE SET …`, which names only the known columns. A test reads the `.sq` files and fails when `OR REPLACE` returns on a synced table.

**Foreign keys** are switched on when the database has been opened, after the migration; the migration itself ends with `PRAGMA foreign_key_check`. A row that points at something not here yet makes a placeholder first.

**Migration 6 → 7,** in one transaction, with the hashing done in Kotlin (`AfterVersion`):

1. Before opening: read the version with the key, write pending changes into the file, copy the encrypted file if there is room for it. The copy is deleted after 30 days, or at once by Reset app and Clear Data → Everything.
2. Create the new tables. Turn every friend and every typed name into a `person`; a name without a friend gets an ID from its name, so all phones make the same one.
3. Move plans, splits with their shares, loans, settlements, bills and expenses. `PLAN`, `PLAN_ONLY`, `DEBT` and `SHARED_COST` links become `plan_id`, `plan_id` with `plan_only`, `loan_id` and `split_id`. A link to something that no longer exists is removed.
4. Turn the deletion tables into rows with a deletion mark.
5. Compare counts and sums per table and currency. On any difference, roll back and keep the old database.

`ProExpenseStorage` exists at once; only its database is late. `StorageOpener` opens and updates the database in the background and repeats a failed update by itself, after 1, 2, 4 … and at most 60 seconds. Until then `HeldDispatcher` keeps every read and write without holding a thread, and `LateDriver` keeps the listeners, so screens go on loading and get their data when the database is ready. `SettingsDuringUpdate` answers for the settings row (PIN, theme, currency, first launch) with a copy read before the update; the count of wrong PINs is kept in the app's preferences meanwhile and moved into the database at the end. If that copy cannot be read, the start screen stays until the PIN is known; the app never takes "unknown" for "no PIN". `ExpenseApplication` starts seeding, repairs and sync only when the database is ready.

Migrated rows have an empty `changed_by`. At the first sync a phone adopts the owner found in Drive, or claims the row when Drive does not have it.

## Drive format 4

| File | Content | Written by |
|---|---|---|
| `format.json` | `{"version":4}`, readable, so that older apps stop; `{"version":5,"deleted":true}` after the copy was deleted (TD-MORE-5) | first updated phone |
| `key-<n>` | The data key, the kind of lock and the encrypted hint; `n` rises with every change of the PIN or hint | first phone, later any phone that syncs |
| random name | One segment | its owner only |

- **Segment:** header (magic `PESG`, version, a 4-byte mark of the key, 12-byte nonce) + AES-256-GCM of the compressed rows, one JSON object per line, padded to the next full KB.
- **Label:** owner, month and part, encrypted and stored as a private file property, so a new phone can choose the newest months without opening files. The label is bound to the content; swapped files are detected.
- **Data key:** 32 random bytes. Account lock: key from the Google account ID with HKDF, as for the profile copy. With a Drive PIN the wrapping key needs both the account ID and the PIN, stretched with PBKDF2-HMAC-SHA256 (600,000 rounds, random salt; built on HMAC because Android 7 lacks the ready-made function). Turning the PIN on, changing it or turning it off writes a new key file of about 300 bytes and deletes the old one. The data key and the segments stay.
- **Hint:** in the key file, locked with the account key only, so it can be read before the PIN.
- **Which key file counts:** the highest `n`; on equal `n` the one created last. All hold the same data key, so phones that sync are not affected.
- **Phones that sync** keep the data key in the Android Keystore. Clear Data, Reset app and removing the Google account delete it, and the phone then counts as new.
- **Two phones making the first key at once:** the key file created first wins; the other phone locks its segments again.
- **Copy deleted after a forgotten PIN:** the phone makes a new data key and new files. Another phone that still has the old key finds a key file it cannot match, counts as new, asks for the PIN if there is one, and uploads its own rows under the new key. No record is lost.
- **New identity after Clear Data:** the phone gets a new ID and names it in `sync_phone.taken_over_by`; its rows from before are read back from Drive and written into files of the new ID, then the old files are deleted.

## Future schema updates

The database version and the Drive format are separate numbers. The database version may rise with every release. The Drive format rises only when older apps could no longer sync safely.

| Change | Example | Drive format | Phone with the older app |
|---|---|---|---|
| New column | An emoji on an expense | stays 4 | Keeps the field in `extra` and sends it back |
| New table | Savings goals | stays 4 | Keeps the rows unopened in `sync_unknown` |
| New value in a known column | A fourth plan type | stays 4 | Keeps the value, shows a neutral text |
| Column no longer used | An old setting | stays 4 | Carries on; the column is still filled with a valid value |
| Column with a new meaning | Amounts with three decimals | stays 4 while both exist | A new column is added beside the old one. The old one stays the leading value until the next format |
| Change that older apps cannot handle | New encryption, removed column, other file layout | 4 → 5 | Stops with "Update the app to sync"; works offline |

**Rules for every update**

1. A new column is optional or has a default. A name is never reused with another meaning.
2. A field that is missing in the winning version of a row returns to its default. Without this rule phones with different app versions drift apart.
3. After every update `KeptRows` moves known fields out of `extra` and known rows out of `sync_unknown` into the new columns and tables. `StorageSchema` calls it on Android and iOS, so no migration can forget it.
4. A migration does not touch `changed_at` and `changed_by`: the triggers are removed before it and created again after it. Otherwise every update would upload everything and win over newer edits. Values it calculates must be the same on every phone.
5. Every database version has its own migration step, and a phone may skip releases.
6. A Drive format change is announced one release ahead: this release can already read the new format but still writes the old one. The next release converts the copy, in the same repeatable steps as from format 3 to 4.
7. The recipe of the maker signature and of all other calculated IDs never changes. Otherwise an old and a new app would store the same bill twice.

**Old and new app in use at the same time**

| Situation | Result |
|---|---|
| Released app of today (format 3) next to the first new version (format 4) | Not in parallel: the old app stops syncing with "Update the app to sync" and keeps its records. After its update they are merged |
| Later versions with the same format | Both sync fully in both directions |
| Old app edits a record after receiving a new field | The new field is kept |
| Both edit the same record before syncing | The newest edit wins as a whole; if it came from the old app, the new field returns to its default |
| Same bill logged on both | One entry |

**Tests kept for good:** a saved database of every version and a saved Drive copy of every format, both opened by each new release, plus the random runs with mixed app versions.

## Class relationships

```mermaid
classDiagram
  direction LR
  class SyncEngine {
    +sync() SyncOutcome
    +stop()
  }
  class DriveRemoteDataSource {
    <<interface>>
    +changesSince(token)
    +listFiles()
    +download(id)
    +upload(name, id, bytes, label)
    +delete(id)
  }
  class SegmentCodec {
    +seal(rows, label) bytes
    +open(bytes, label) rows
  }
  class SegmentCipher {
    <<interface>>
  }
  class SyncKeyStore {
    +lock StateFlow
    +unlock(file, pin)
    +relock(pin, hint)
  }
  class SyncRowRepository {
    <<interface>>
    +merge(file, rows)
    +segmentsToSend() List
    +read(segment) SegmentRows
  }
  class SqlDelightSyncRowRepository
  class LegacyDriveImport {
    +run()
  }
  class SyncRun
  SyncEngine --> SyncRun : one per sync
  SyncRun --> DriveRemoteDataSource
  SyncRun --> SyncKeyStore
  SyncRun --> SegmentCodec
  SyncRun --> SyncRowRepository
  SyncRun --> LegacyDriveImport
  SegmentCodec --> SegmentCipher
  SyncKeyStore --> SegmentCipher
  SyncRowRepository <|.. SqlDelightSyncRowRepository
```

`SyncEngine` and `DriveRemoteDataSource` are changed; the others are new. `SyncMerger`, `PlanSyncCsv` and `SyncDataRepository` remain only inside `LegacyDriveImport` and leave with format 3. 

Three new types stand outside the engine:

- `EarlySettings` (`core:storage`): the settings while the database is still being updated.
- `MakerSignature` (`core:domain`): `typed(form)`, `bill(rule, due)` and `planItem(item)` return the ID of a new expense.
- `DuplicateCheckRepository` (`core:data`): `observePairs()` lists the pairs to check, `keepBoth(pair)` and `keepOne(pair)` store the answer, and `undo(removed)` takes back a `keepOne`.

## Main sequence

```mermaid
sequenceDiagram
  participant U as User
  participant A as Phone 1
  participant D as Google Drive
  participant B as Phone 2
  U->>A: Adds an expense
  A->>A: Signature as ID, change time from the trigger
  A->>D: What changed since my last run?
  D-->>A: Nothing
  A->>D: Phone 1, December (encrypted)
  B->>D: What changed since my last run?
  D-->>B: One file
  B->>D: Download it
  D-->>B: Phone 1, December
  B->>B: Merge in one transaction
  opt Same amount and day, other maker
    B->>U: Same expense?
  end
```

## Change-over from format 3

```mermaid
flowchart LR
  a[Updated phone syncs] --> b{Old files in Drive?}
  b -->|no| f[Normal sync]
  b -->|yes| c[[Merge the old files]] --> d[[Upload own segments]] --> e[[Set format 4]] --> g[[Delete the old files]] --> f
```

Each step can be repeated. An old phone that had already started may upload readable files after step 3; the next updated phone merges and deletes them again.

## State matrix

| Screen | State | Condition |
|--------|-------|-----------|
| Google Drive | Restoring | First run on this phone; at least one month missing |
| Google Drive | Updating | Old files found, not yet deleted |
| Google Drive, More, first launch | Drive PIN needed | The key file has a PIN lock and the data key is not on this phone |
| Home, Journal | Loading | The records have not been read, also because the update is not done; the bar shows after 0.3 seconds |
| New expense | Saving | Save was tapped and the entry is not stored after 0.3 seconds |
| Google Drive | Damaged part | The last run skipped at least one file |
| Google Drive | To check | At least one unanswered pair |
| Drive PIN, adding | Choose · again · differs · hint · hint refused · turning on · offline | Steps in this order; differs when both entries are not equal; refused when the hint contains the PIN; turning on while the key file is sent; offline when it could not be sent |
| Drive PIN, entering | Empty · hint shown · checking · wrong · waiting · offline | Digits missing · asked for or after a wrong try · key being tried · key does not open · 5 or more wrong tries · key file could not be fetched |
| Same expense? | Loading · pair · nothing left | Not read yet · pairs present · read and empty |

| Before | Trigger | Allowed while settling | After | Forbidden in between |
|--------|---------|------------------------|-------|----------------------|
| Signed out | Continue with Google | Syncing | Restoring or Drive PIN needed | Synced, any record before the PIN |
| Drive PIN needed | Right PIN | Checking | Restoring | Wrong, Synced |
| Drive PIN needed | Wrong PIN | Checking | Wrong, or Waiting from the 5th | Restoring |
| Drive PIN off | Turned on | Syncing | Drive PIN on | Drive PIN needed on this phone |
| Restoring | Last month arrives | Restoring | Synced | Signed out |
| Pair | Answer | The same pair, buttons inactive | Next pair or Nothing left | Nothing left while pairs load |
| Pair | Keep one, then Undo | Message with Undo over the next pair | The first pair again | Both entries gone |
| Turning on | Key file stored | Turning on | Google Drive, "Drive PIN is on" | PIN off, Drive PIN needed on this phone |
| Turning on | No connection | Turning on | Offline, entry kept | Drive PIN on |
| Start | Its 1.8 seconds end during the update | Start | PIN lock, Home or first launch | Home while a PIN is set, a message about the update |
| Home, Journal | Update ends, also after failed tries | Loading | The records | An empty state, a message |
| Sync on | Clear confirmed | Dialog closing | Records off | Syncing |

**How the model rules them out:** `loading` is its own value and never an empty list; "Drive PIN needed" comes from the key file, not from a missing key alone; a change of PIN state is shown only after Drive has stored the key file; `shellGate` stays on `Splash` until `StorageState.Ready`.

## Reminders on Home and More

R36–R40.

| Part | Solution | Where |
|---|---|---|
| Remember that the PIN is needed | `SyncStatus.pinNeeded`, stored as `sync_pin_needed` beside the last failure. Set by a run that ends with `PIN_NEEDED`; other failures leave it; cleared by a finished sync, `reset()` and the new `pinEntered()`. A phone that already stored `PIN_NEEDED` counts as set | `core:data`, `core:storage` |
| One answer for all screens | `GoogleDriveUiState.SignedIn.pinNeeded`: records on and stored on, the flag set, and Google's permission not missing, because no PIN can be tried without it. `asksForPin` adds that Online mode is on. The last failure keeps deciding the message on the Google Drive screen | `feature:sync` |
| Clear at once | `DrivePinController.onOpen` and deleting the copy call `pinEntered()` before the sync starts | `feature:sync` |
| PIN entry over Home and More | `WithDrivePin` around the tabs, below the PIN lock. It shows the page only when it opened it, so the host inside Cloud sync never shows it twice. `DrivePinController.opener` remembers who did; the controller outlives the lock | `feature:sync`, `ExpenseApp` |
| Closed card | A saveable value in `HomeHost`; cleared when the app goes to the background, not when the phone is turned | `app` |
| Card | `ProAlertBanner` with a `Reminder` tone and an optional close button; the tones used today do not change | `shared` |
| Row | `cloudSyncRow(state)` gives the label, status, switch and reminder as one value; `MoreCloudSyncRow` draws it with the icon and paddings of the other rows; `sync` follows `budget` | `feature:sync`, `app` |
| Reminder strip | `ProReminderStrip`: one target set into the list item, on the new colour `surfaceInset`, because `paperAlt` cannot be told from `surface` in dark | `shared` |
| Cloud sync row | A single-colour icon (the plain `Cloud` since TD-SYNC-5) that `ProIcon` tints like the others; label from `feature:sync`, so the row and the screen cannot differ | `shared`, `feature:sync`, `app` |
| Switch on the row | Two targets side by side in one row, `proClickable` on the row and `proSwitchRow` (at least 48dp, own label "Online mode") at its end. Both switches call the same `setOffline` and read the same flow, so they cannot differ | `app` |
| Online mode on Cloud sync | `GoogleDriveController` gets `setOffline` over the existing `ConnectivityModeRepository`; the stored switch and its key do not change. `SignedOut` gains `offline`, `SignedIn` has it. `ProMarkCard` can hold rows below its first line | `feature:sync`, `shared` |
| Data security removed | `MoreDataSecurityScreen`, its components, `MoreStep.DataSecurity`, `ProStatusBanner`, `DataSecurityMode` with `resolveDataSecurityMode`, and their texts in all languages. `ProStatePill` stays. The open step is saved by name (`MoreStepSaver`), so one that no longer exists opens the hub | `app`, `shared`, `core:data` |
| Button and lock line | Read `pinNeeded` instead of the last failure | `feature:sync` |

| Screen | State | Condition |
|---|---|---|
| Home | No card | Not read yet, no account, records off, PIN not needed |
| Home | Card | `asksForPin` and not closed |
| Home | Closed | `asksForPin` and closed since the app was opened |
| More | Row without reminder | Everything except the two below |
| More | Permission strip | Online mode on, `accessNeeded`, Google is not being asked |
| More | PIN strip | Online mode on, `pinNeeded`, permission there |

| Before | Trigger | Allowed while settling | After | Forbidden in between |
|---|---|---|---|---|
| App start | State is read | No card, row without reminder | Card and reminder, or neither | Card for someone who does not need it |
| Card | Right PIN | PIN page | Home without the card | Card once more, also when the sync after it fails |
| Card | Online mode off, then on | – | No card; then the card again if the PIN is still needed | The card while Online mode is off |
| Card | Phone offline, or a sync starts or fails | Card | Card | No card |
| Card | Close, then another tab and back | Closed | Closed | Card |
| Closed | App left and opened again | PIN lock | Card | – |
| Reminder in More | Right PIN | PIN page | More without the reminder | Reminder |
| Cloud sync, Online | Online mode off | – | Offline, Paused, button inactive | A failure message, a sync that starts |
| Cloud sync, Offline | Online mode on | Syncing | Online and the result | The old failure as if it were new |
| Row in More, on | Switch off, also while the PIN is needed | – | Paused, no reminder | The Cloud sync screen opening, a sync that starts |
| Row in More, off | Switch on | Syncing | The result, or the reminder while the PIN is needed | The old failure as if it were new |
| PIN page | App lock, then unlocked | PIN lock | PIN page | PIN page above the lock, two PIN pages |

| Screen | Entered from | On-screen and system back → | Owner |
|---|---|---|---|
| Drive PIN, entering | Home → Enter PIN, More → Enter PIN | The tab it was opened from | the shared header in `DrivePinHost`, composed after the tab handler, so it runs first |

**Rejected:** deriving the reminder from the last failure (an offline run hides it), or letting other failures not replace `PIN_NEEDED` (Google Drive could no longer say "No connection"). A shell route for the PIN page would need the controller's page and the route kept equal.

## Navigation stack

| Screen | Entered from | On-screen and system back → | `BackHandler` owner · order |
|--------|--------------|-----------------------------|-----------------------------|
| Cloud sync | More, or Your profile | Where it was opened from | the screen's shared header, `FlatHeader` (existing) |
| Drive PIN, adding or changing | Google Drive | The step before; from the first step Google Drive. Nothing is saved before the last step; no way back while turning on | `GoogleDriveFlow` through the shared header; it is composed inside `MoreFlow`, so it runs before that flow's own handler |
| Drive PIN, entering | Google Drive, or first launch → Enter PIN | Where it was opened from | the shared header in `GoogleDriveFlow`; in the first launch `FirstLaunchFlow` through a slot filled by `app` |
| Same expense? | Google Drive → Check | Google Drive | the shared header in `GoogleDriveFlow` |
| App-lock check | Google Drive → Change | Google Drive | `PinVerifyFlow` (existing), shown by `app` through a slot |
| Dialogs | Google Drive, Clear Data, Reset PIN | Same as Cancel | `ProAlertDialog` (`dismissOnBack`) |

Root rule: tab → Home → exit. The PIN lock covers all of them.

## Shared components

| UI role | Reuse / new | Component |
|---------|-------------|-----------|
| Rows, switches, section labels | reuse | components of the Google Drive screen |
| Dialogs | reuse | `ProAlertDialog` |
| Sheets | reuse | `ProBottomSheetHost` |
| Text actions | reuse | `ProTextAction` |
| PIN keypad and dots | reuse | `PinDots`, `PinKeypadGrid` (`ui/design/PinKeypad.kt`) |
| App-lock check | reuse | `PinVerifyFlow` |
| Messages with Undo | reuse | `ProToast` with `ProToastAction` |
| "Stays with Keep one" mark | reuse | the tint pill of the design system |
| Expense card with its phone | new, one screen | `DuplicateEntryCard` in `feature:sync` |
| Start screen | extend | `SplashScreen` with a status line |

## UX description

- **Goal and entry points:** the user never manages sync. More → Google Drive holds everything; the profile step of the first launch offers the Drive PIN when it is needed.

| Action | Where | What happens | Feedback | Reversible? |
|---|---|---|---|---|
| Add PIN | Protected row | Choose, repeat, hint, then on | "Drive PIN is on" | Yes, Change → turn off |
| Change | Protected row | App-lock PIN if it is on, then change PIN, hint, or turn off | Message | Yes |
| Enter PIN | Google Drive, first launch | Checked on the phone after the 6th digit | Checking, then restoring; a wrong PIN clears the dots | — |
| Show hint | PIN screen | Hint appears | Text, announced | Yes |
| Forgot Drive PIN? | PIN screen | Explains the other phone first; deleting the copy is the second way, confirmed in the same dialog | Dialog | Deleting: no |
| Check | To check row | First pair | — | — |
| Keep both, Keep one | Pair | Answer stored, next pair | "Later entry removed · Undo" | Yes, Undo |
| Clear, Reset | Existing dialogs | Sync off first | Changed text | The Drive copy stays |

- **Inert areas:** both expense cards, the Records status text, the progress bar.
- **Touch targets:** keypad keys as in the app lock; text actions 48dp high.
- **Large text:** the PIN screens and the pair screen scroll; the buttons stay below the scrolling part.
- **Without gestures:** there is no swipe or drag.
- **Accidental-action check:** Keep one can be undone; turning off the PIN and deleting the copy ask first.

## Engineering trade-offs

| # | Decision | Alternatives and their cost | Why |
|---|----------|-----------------------------|-----|
| 1 | One writer per file | Shared monthly files: fewer files, but uploads can overwrite each other | Google's guides describe no protected upload |
| 2 | Deletion mark on the row | Separate list: smaller tables, but links break | Links stay valid; expenses of a deleted plan cannot be hidden |
| 3 | Triggers set the change time | In each repository: easier to read, easy to forget | Two existing queries forgot it |
| 4 | A random data key inside a key file | Key straight from account and PIN: no key file, but every PIN change uploads everything again | All phones share one key; the PIN can change with one small file |
| 5 | JSON lines inside segments | CSV: smaller before compression, but position-based | Unknown fields survive |
| 6 | Placeholder for a missing parent | Reject the row: a file would fail because of upload order | Never blocks a sync |
| 7 | `ON CONFLICT DO UPDATE` with a newer SQLDelight dialect | Two statements per write: no build addition, but every write in two places | One statement; checked at build time |
| 8 | Copy of the old database for 30 days | No copy: less space used, no way back | The one step that cannot be undone |
| 9 | New names such as `record` and `split` | Keep old names: fewer changed queries | Every query on these tables changes anyway |

## Impact analysis

Production files that name each contract, found by search:

| Contract | Files | Must not regress | Protected by |
|----------|------:|------------------|--------------|
| `FinanceRecordRepository` | 27 | Journal, totals, reports, widget | Interface unchanged; existing tests |
| `PlanRepository` | 17 | Budgets, group fund | Interface unchanged; existing tests |
| `LoanRepository`, `FriendRepository` | 16 each | Balances, rename, delete with undo | Interfaces kept; person ID added |
| `SharedCostRepository` | 12 | Shares, who paid | New share tests |
| `PlanItemRepository`, `PlanGroupRepository` | 8 each | Bought items, group fund | Interfaces unchanged; existing tests |
| `RepeatRuleRepository` | 10 | Due card, reminders | Interface unchanged; existing tests |
| `CategoryRepository`, `SettlementRepository` | 9 each | Pickers, balances | Interfaces unchanged |
| `PersonAliasRepository` | 9 | "Same person" answers | Kept as a view on `person` and `person_distinct` |
| `DriveConnection` | 7 | Profile copy | Not changed; existing tests |
| App-lock screens | — | App lock, its own tries and waits | Not changed; the Drive PIN has its own counter |
| `ClearDataRepository`, `SyncDataRepository` | 5 each | Clear, reset, sync | New tests C22–C25 |

## Build order

| # | Step | Verified by |
|---|------|-------------|
| 1 | Reset app and Clear Data turn sync off (R18, R19) | C22–C24 |
| 2 | Schema 7, triggers, migration, repositories, start during the update (R3–R7, R21, R22, R35) | C3–C8, C27–C29, C47, C49, all existing tests |
| 3 | Maker signature (R16) | C17, C18 |
| 4 | Segment format, encryption with the account key, new engine, change-over (R1, R2, R8–R10, R14, R15, R20) | C1, C2, C9, C10, C15, C16, C25, C26 |
| 5 | Drive PIN and hint, several devices (R23–R30) | C30–C42 |
| 6 | Same expense? (R17) | C19–C21, C50, C51 |
| 7 | Mixed app versions and future updates (R31–R34) | C43–C46, C48 |

All steps are built on one branch and reach users in **one release**, so no step has to write the old Drive form.

## Evidence

| Check | Result |
|---|---|
| One expense added to 3,000 | 14,012 bytes in total; nothing new: under 5 KB |
| 8 phones, random edits, deletions and syncs | 6 of 6 runs end equal, a ninth new phone too |
| 3 phones with wrong clocks | all random runs end equal, no broken link |
| Old and new app versions, 4 phones | 60 of 60 runs end equal; updating uploads nothing |
| Update of the database from versions 1–7 | same counts and sums; same tables as a new install |
| Pairs in 10,000 expenses | 9–45 ms on a computer |

## Test plan

| Item | Test type | Location |
|------|-----------|----------|
| Merge, change time, signature | Unit, with random runs | `core:storage` and `core:domain` tests |
| Migration from versions 1–7 | Unit with saved databases | `core/storage/src/androidUnitTest` |
| Engine, segments, change-over | Unit with a stand-in for Drive | `feature/sync/src/commonTest` |
| Encryption | Unit with fixed test values | `feature/sync/src/androidUnitTest` |
| Screens and transitions | Roborazzi, Compose tests | `app/src/test` |

**Cannot be tested in a cloud session:** a real Google account, two real phones, speed on a phone. A manual check is needed.

## Risks and mitigations

- **Migration loses data** — one transaction, compared sums, a kept copy, tests from every version.
- **Large change at once** — seven steps, each with its own tests and commits.
- **The app data folder is deleted by the user in Drive** — phones write their files again at the next sync.

- **A phone without free space** — the update goes on without the copy of the old database. If even the update has no room, it is undone and repeated; the app is open, but Home and Journal keep loading until there is space.

## Security considerations

| Area | Result |
|---|---|
| PIN lock | ✅ Reset app now removes the Google account and the stored key, so data cannot return by itself. ⚠️ A person holding the unlocked phone could sign in to its Google account again and restore the copy, unless the Drive PIN is on |
| Storage | ✅ All tables stay in the encrypted database. The key for Drive is held by the Android Keystore, not in the database |
| Export and import | ✅ Backups stay readable files under the user's control; categories and repeating bills are added |
| Network | ✅ Google Drive only, opt-in, with the permission already used; no new address |
| Permissions | ✅ None added |
| Personal data | ✅ No name, amount, key, PIN or hint in logs; file names and labels are encrypted or random; the phone's model name is stored encrypted |
| Drive PIN | ✅ A new phone gets no record without the PIN, even with the Google account signed in. After 5 wrong tries the keypad waits 30 seconds, doubling up to 1 hour |
| Limit of the Drive PIN | ⚠️ 6 digits give one million combinations. Someone who holds the files and the Google account ID, Google included, can try them all outside the app. Measured: 0.10 s per try on one processor core, about 7 hours for all on a 4-core server, and less on graphics cards. The PIN protects the login on a new phone, not the files against Google |
| Hint | ⚠️ Anyone signed in to the Google account in the app can read it. It is stored encrypted and may not contain the PIN |
| Damaged or swapped files | ✅ Detected, skipped and written again by the phone that owns them. ⚠️ An older genuine version put back in Drive is not recognised by a new phone |
| Dependencies | ✅ None added |

## Solution per requirement

| Requirement | Solution | Where |
|---|---|---|
| R1, R2, R30 | One encrypted file per phone and month; Drive's change list | `SyncEngine`, `SegmentCodec` |
| R3–R6 | Change time by trigger, deletion mark on the row, links by ID | `core:storage` schema, `SyncRowRepository` |
| R7 | Category and repeating bill as synced tables; two backup files | `core:storage`, `SqlDelightImportExportRepository` |
| R8 | Labels tell the month without opening the file | `SyncEngine` |
| R9, R10, R14 | AES-256-GCM, label bound to the content | `SegmentCipher` |
| R15, R31–R34 | `extra`, `sync_unknown`, separate version numbers | `core:storage`, `SegmentCodec` |
| R16 | ID made from the source of the expense | `MakerSignature`; `DefaultLoggingRepository`, `ConfirmItemBought`, repeat and import code |
| R17 | Pairs from an indexed query, answers as synced rows | `DuplicateCheckRepository` |
| R18, R19 | One "turn sync off first" step before clearing | `app` wiring of Clear Data and `PinLockFlow` |
| R20 | Repeatable change-over | `LegacyDriveImport` |
| R41 | `setting` table, `SharedSettings`, budget and default category observed by Home and More | `core:storage`, `core:data`, `app` |
| R42 | `home_currency` setting, `settle()`, home currency observed by Home, More and Reports | `core:storage`, `feature:currency`, `feature:reports`, `app` |
| R43 | `photo` table, BLOB columns in the row reader and writer, photo segments, photo loader | `core:storage`, `feature:sync`, `app` |
| R44 | `AutoSyncCoordinator`, `hasSomethingToSend()`, `isWorthARetry`, `onAppShown()` | `feature:sync`, `core:storage`, `app` |
| R21, R22, R35 | One transaction, compared sums, copy, `BackgroundStorage`, `SettingsDuringUpdate`, `ProLoadingBar` | `core:storage`, `HomeScreen`, `JournalListScreen`, `QuickLogFlow` |
| R36–R40 | `pinNeeded` kept apart from the last failure; one host over the tabs | "Reminders on Home and More" |
| R23–R29 | Key file with replaceable lock, own try counter | `SyncKeyStore`, `GoogleDriveFlow` |

## Module impact

`core:domain` (maker signature, person ID) → `core:data` (contracts) → `core:storage` (schema, migration, repositories) → `feature:sync` (engine, format, encryption, screens) → `feature:logging`, `feature:plan`, `feature:importexport`, `feature:auth`, `feature:onboarding` (small changes) → `app` (wiring, dialogs). No feature depends on another; slots filled by `app` connect them. Shared code compiles for `iosArm64` and `iosSimulatorArm64`; iOS encryption stays a stub.

## Engineering report

| Area | The design | When this changes later |
|---|---|---|
| Database schema | 19 synced tables with the same five sync columns; 6 local tables | A new column or table is one migration step; other phones keep what they do not know |
| Code relationships | Screens → existing contracts → new tables; the engine sees rows, never tables | Encryption, transport and storage can each be replaced alone |
| Data storage | Encrypted database; data key in the Android Keystore; encrypted files in Drive | Two version numbers, changed independently |
| APIs and contracts | Existing repository contracts stay; four new ones | New fields are optional with a default |
| Integration | `app` connects sync, app lock, first launch and clear | A new synced table needs one line in the list of tables |

## Assumptions & sources

| Assumption | Source |
|---|---|
| The app opens during the update and its lists load, instead of the start screen waiting | Home and Journal already have a loading state; reads and writes are suspending |
| Deleting the copy of the old database after 30 days is enough | Agent's proposal |
| Everything ships in one release | Approved open question below |

## As-built notes

- **Row merge:** a file is merged as a whole or not at all; one unreadable row marks the file as damaged.
- **Reading Drive:** the change list is used when only row files changed; anything else reads the full list. The start token of the app folder has not been tried on a real account; if Google refuses it, every sync reads the full list, which costs traffic and nothing else.
- **Labels** are encrypted the same way each time for the same content, so a phone finds its own file again after an interruption.
- **Reset app** removes the records before the PIN. If that fails, the app stays locked.
- **Update of the database:** opens in the background. The copy of the old database is made only when three times the size of the database is free. An update that fails is undone as a whole and repeated.
- **Rows whose plan no longer exists** were already unreachable and are left out; links to a missing loan, plan or split are removed.
- **The old checksum per expense** was removed: nothing checked it, and the encrypted database and files detect changes.
- **An own name in a split** is the fixed person `me`, shown as "You" in the language of each phone.
- **iOS** compiles; encryption, key store and sign-in for sync are Android only.
