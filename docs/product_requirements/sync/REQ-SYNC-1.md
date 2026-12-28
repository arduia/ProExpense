# REQ-SYNC-1 — Sync engine: push and pull of expenses and people data

> **Service:** `feature:sync` · **Screens:** 13 More → Google Drive · **Priority:** 🔴 Must
> **Status:** ✅ Approved (stage 1, option B) · closes [REQ-PRD-2](../product/REQ-PRD-2.md) R2 · supersedes the monthly-payload design of US-SYNC-2…5

> **Changed by [REQ-SYNC-3](REQ-SYNC-3.md):** what is synced (R1, now also categories, plans and repeating bills), how changes are merged (R3–R5), the form of the Drive copy (R2, R6: encrypted monthly files instead of the export files) and the privacy note (R12). R7–R11, R13 and R14 stay.

## Summary

Connected users can keep their notebook on their own Google Drive: the app pushes local changes and
pulls changes made on another phone, so two devices end up with the same expenses and people data.
The Drive copy uses the same files and `format.json` version as export, so it is also a readable,
portable backup. Nothing leaves the phone until the user connects, and syncing starts from the user's tap, or automatically only when the user turns that switch on.

## Scope

**In scope**
- Push and pull of expenses/income, loans, shared costs (splits), settlements and same-person answers.
- Merge on pull, deletes carried between devices, status and result on the sync screen, failure handling.

**Out of scope**
- Categories, events, repeat rules, wallets and settings — reference-only in export today; owned by a later requirement.
- Scheduled or periodic sync (only change-triggered automatic sync is in), end-to-end encryption of the Drive copy, sharing with other people, any server.
- Connect/disconnect — unchanged (US-SYNC-1, US-SYNC-6).

## Current behaviour

- Sync only connects and disconnects; `SyncUseCases.kt` has no push or pull, and "Sync now" is a stub.
- `DriveRemoteDataSource` is scoped to the private `appDataFolder` but only knows monthly SQLite files; no use case calls it.
- Export writes `expenses.csv`, `debts.csv`, `shared_costs.csv`, `settlements.csv`, `person_aliases.csv` (plus reference files) and `format.json` `{"version":2}`; import refuses a newer version.
- Expenses have `updated_at` and deletion tombstones; people records have neither, so a delete or edit on one phone cannot be told apart from "never existed" on the other.

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | Sync shall carry expenses and income, loans, shared costs, settlements and same-person answers, stored in the Drive `appDataFolder` as the export file set (`expenses.csv`, `debts.csv`, `shared_costs.csv`, `settlements.csv`, `person_aliases.csv`) and a `format.json` with the export's version (2). `expenses.csv` names two tax columns after `updated_at`; a file without them says nothing about tax, so the local tax is kept ([REQ-LOG-2](../logging/REQ-LOG-2.md) R14). |
| R2 | **Sync now** shall pull first, then push: remote changes are merged into the phone, then the phone's changes are uploaded. Only files whose content changed are uploaded; `format.json` is written last. |
| R3 | Merge is per record: for the same id the most recently changed copy wins; on a tie the Drive copy wins. A record that exists on only one side is added to the other. Nothing is merged by asking the user. |
| R4 | A record deleted on one phone shall be deleted on the other after the next sync and shall not come back. Deleting a person's loan, split or settlement and clearing a same-person answer are carried like an expense delete. |
| R5 | A record's change time shall exist for people data as for expenses, so R3 and R4 hold for all synced types; records that predate it count as oldest. |
| R6 | When the Drive `format.json` version is above the app's, sync shall stop with "Your Drive copy is from a newer version of Pro Expense. Update the app to sync." and change nothing on either side. A missing version means 1 and is upgraded to 2 on the next push; an unreadable one stops sync as "Your Drive copy can't be read" and changes nothing. |
| R7 | The first sync on a phone that already has data and finds a Drive copy shall merge both (R3); neither side is replaced. The result shows how many records were sent and received. |
| R8 | A sync shall report its result on the sync screen — records sent, records received, time — and shows "Syncing…" while it runs. The last result and time stay after the screen is left. |
| R9 | When sync fails (offline, sign-in expired, Drive error, unreadable file) the screen shall say what happened in plain words, that local records are safe, offer **Try again**, and keep the last successful time. Sign-in expired asks the user to reconnect. A failed sync never deletes or overwrites a local record, and a failed push never leaves Drive with a half-written file set (R2 order). *Changed by [REQ-SYNC-2](REQ-SYNC-2.md) R6–R8: access is renewed silently; "Allow access" replaces reconnecting, and **Sync now** is the retry.* |
| R10 | Sync shall run only after the user has connected, on the user's tap or, when the user has turned **Sync automatically** on, after a local change; and only talks to Google Drive's `appDataFolder` with the narrow Drive scope. Tokens stay in encrypted storage; nothing in sync is logged with record content. *Changed by REQ-SYNC-2 R6: no Drive token is stored.* |
| R11 | Sync shall work behind the PIN lock (never draws above it), and all synced data is also in export and import. Disconnect keeps local and Drive data (US-SYNC-6). *Changed by REQ-SYNC-2 R9, R10: Records off or Remove Google account replaces Disconnect.* |
| R12 | The sync screen and More row shall name what syncs ("Expenses and income", "People") and no longer claim less or more than R1. The Drive copy's privacy note is shown on connect: stored in the user's private app folder, readable by Google as any Drive file, not encrypted by the app. *Changed by REQ-SYNC-2: the row is named "Google Drive".* |
| R13 | The sync screen shall offer **Sync automatically** (default off) and **Wi-Fi only** (default on, shown only while automatic is on). With automatic on, a local change to a synced record starts a sync about 30 seconds after the last change, only when connected to the allowed network; changes made meanwhile are carried by that run. It runs on app open too if the last sync is older than 1 hour or a change was not sent yet. An automatic sync that fails shows "Sync paused" with the reason, retries by itself when the problem may pass (REQ-SYNC-3 R44), else on the next change or app open, never notifies, and never blocks logging. Turning the switch off cancels a waiting sync. Disconnect turns it off. *Changed by REQ-SYNC-2 R10, R11: for a new connection automatic is on and Wi-Fi only is off; existing connections keep their settings.* |
| R14 | The superseded monthly-file sync shall be removed: its repository contract and implementation, the per-month bookkeeping table and queries, the monthly payload database and its file format code. Nothing in the app shall read or write them. The record-level `dirty` / `last_synced_at` columns stay for now (stage 1 option B). |
| R15 | Removing them shall change nothing the user can see or any file Export, Import or sync reads or writes: sync, export, import, backup and the sync screen behave as before. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Phone A has new expenses and a loan; Drive empty | Sync pushes all files; result "N sent" | R1, R2, R8 |
| C2 | Phone B syncs after C1 | B receives A's records; "N received" | R1, R2, R7 |
| C3 | Same split edited on both phones; B's change is newer | After both sync, both show B's version | R3 |
| C4 | Same record changed at the same instant on both | Drive copy wins on both | R3 |
| C5 | A deletes a loan, B syncs | The loan is gone on B and stays gone after B syncs again | R4, R5 |
| C6 | Drive `format.json` says version 3 | Stopped with the update message; nothing changed | R6 |
| C7 | Drive has no `format.json` | Read as version 1, merged, upgraded to 2 on push | R6 |
| C8 | Phone offline | "No connection" with Try again; no record changed | R9 |
| C9 | Token expired | "Reconnect Google Drive" action; no record changed | R9, R10 |
| C10 | Push stops after `debts.csv` (connection lost) | Next sync completes the push; Drive never has a new `format.json` with old data | R2, R9 |
| C11 | Phone with existing data connects to a Drive copy | Both sets kept after merge | R7 |
| C12 | PIN lock engages during sync | Sync finishes in background; nothing shown above the lock | R11 |
| C13 | Not connected | No Drive call is made anywhere | R10 |
| C15 | Automatic on, user logs 3 expenses in a minute | One sync ~30 s after the last, carrying all 3 | R13 |
| C16 | Automatic on, Wi-Fi only on, phone on mobile data | "Waiting for Wi-Fi"; syncs when Wi-Fi returns or on tap of Sync now | R13 |
| C17 | Automatic sync fails offline | "Sync paused", no notification; tried again by itself with growing waits, and on the next change or app open | R9, R13 |
| C18 | Switch turned off while a sync is waiting | Waiting sync cancelled; none runs | R13 |
| C14 | Records from before R5 on both phones | Treated as oldest; Drive wins ties; no record lost | R3, R5 |
| C19 | The app builds, all tests pass and the iOS klibs compile with the monthly sync code, tables, queries and columns removed | No reference to the removed code, table, queries or payload database remains in code, schema, docs or tests; a search for their names finds none | R14 |
| C20 | A backup made before the removal is imported, and a sync round trip runs after it | Same records and result as before the removal; the file set and `format.json` are unchanged | R15 |

## Non-functional constraints

- Offline-first: logging never waits for sync; local storage is the source of truth.
- Open core: no code or gate outside this repo; no network use other than Drive.
- iOS: merge logic lives in `commonMain` and compiles for iOS; only the Drive transport is Android.
- Accessibility: status text not by colour alone; actions ≥ 48dp; works at 200% font.
- Money: amounts stay integer ×100; merge never changes an amount except by taking a whole record.

## Required verification
- Removal (R14, R15): full build, iOS klib compile and `verifyAll` pass; a search for the removed names (`SyncStateRepository`, `SyncPayloadDatabase`, `finance_record_month_sync`) finds none outside history; the export/import and sync round-trip tests pass unchanged (C19, C20).

- Unit tests for R1–R6 and R9 (merge, tombstones, version gate, failure paths) against a fake Drive; two-phone round trip test (C1–C5, C14).
- Storage migration test for R5 (schema edited in place pre-launch; confirm no released install).
- Roborazzi per designed sync-screen state and the state matrix (idle, syncing, success, failed, reconnect); transition tests recording intermediate states.
- iOS klib compile; `verifyAll`; device check of a real Drive sync (cannot run in session — flagged for the manual audit).

## Impact

- **Screens:** 13 More → Google Drive (changed), More row (subtitle states).  · **Modules:** `feature:sync`, `core:storage`, `core:data`, `core:domain`, `app`.  · **Other requirements:** REQ-PRD-2 R2 (closed), REQ-IE-1 (file format shared), US-SYNC-1…7 (updated).
- **Design:** needed — approved option: B (manual plus automatic and Wi-Fi-only switches, off by default).
- **Stage 3 (technical design):** needed — storage schema, repository contracts and a new engine.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| Drive copy is the export file set (not monthly SQLite payloads) | REQ-PRD-2 R2 |
| `appDataFolder` and narrow scope stay | `DriveRemoteDataSource`, AGENTS.md product constraints |
| Manual "Sync now" stays; automatic is an off-by-default switch (approved option B); 30 s debounce, 1 h app-open staleness, Wi-Fi only default on are the agent's defaults | stage 1 approval; US-SYNC-7 reversed for the opt-in switch |
| People records need a change time and tombstones | Loan/Settlement/SharedCost schemas have none |
| Categories/events not synced | export marks them reference-only |
| Privacy: no app-level encryption of the Drive copy | `13-more.md` Drive note |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Let users choose what syncs (option C)? | No — one set of data is simpler |
| Encrypt the Drive copy with a password? | Not now; disclosed on connect |
