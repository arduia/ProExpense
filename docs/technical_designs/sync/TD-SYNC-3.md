# TD-SYNC-3 — One Google Drive connection for the profile and the records

> **Service:** `feature:sync`, `core:data`, `core:storage`, `app` · **Requirements:** REQ-SYNC-2 · **Screens:** 13 More → Google Drive, Your profile, More row, Data security
> **Since [TD-SYNC-4](TD-SYNC-4.md):** the screen is called Cloud sync and Data security is gone.
> **Status:** ✅ Implemented · **Builds on:** [TD-SYNC-1](TD-SYNC-1.md), [TD-ONB-3](../onboarding/TD-ONB-3.md)

> The Drive files themselves are described in [TD-SYNC-4](TD-SYNC-4.md).

## Scope

REQ-SYNC-2 R1–R17: account, permission, choices, states and screens. **Not covered:** what the Drive files contain, how they are merged and uploaded (step 2), iOS sign-in.

## External interactions

| Surface | Before → after | App | Existing installs and data |
|---------|----------------|-----|----------------------------|
| Database schema | no schema change. The three `app_meta` connection columns are read once, emptied, then unused | reads, then empties | safe |
| Preferences & keys | sealed Google account: 5 flags → 6 (records on/off). Drive token store and its key: deleted. Last failure value `SIGN_IN_EXPIRED` → `ACCESS_NEEDED` | both | migration: the account is converted at first start. An older app reading the new form shows "signed out"; no data is affected |
| Files on the device | none | — | — |
| Export & import | none | — | — |
| Network (Google Drive) | same calls, files and content. The token is requested from Google for each run instead of being stored | both | safe: another phone on the older version keeps syncing with the same files |
| Push | none | — | — |
| Android system | Google's sign-in window: two → one. Google's sign-in hint is cleared for both. The waiting background sync is cancelled when records are turned off | calls | safe |

## Current state

| Part | Where |
|------|-------|
| Account and copy of the profile | `GoogleProfileController`, `KeystoreGoogleAccountStore` |
| Account of record sync | `SyncAccountRepository` → `AppMetaSyncRepository` (`app_meta`) |
| Token of record sync | `DriveAuthManagerImpl` writes it once; `EncryptedSyncTokenStore`; read by the `DriveRemoteDataSource` binding |
| Google itself | `GoogleAccess` / `PlayGoogleAccess`, already used by both |
| Screen and row | `SyncController`, `MoreSyncScreen`, `SyncConnectFlow`, `MoreFlow` |
| Background | `AutoSyncCoordinator`, `WorkManagerAutoSync`, `AutoSyncWorker` |

## Technical challenges and options

### C1 — One account owned in one place

| Criterion | A: new `DriveConnection`, used by both | B: record sync asks `GoogleProfileController` | C: keep both accounts, compare them |
|---|---|---|---|
| Architecture fit | one owner, two users | records depend on the profile feature's class | two owners of one fact |
| Product principles | one way out by construction | same | the two can still drift apart |
| Blast radius | both controllers change | profile controller grows | smallest |
| Risk | covered by the 31 profile tests that exist | same | R1 is not guaranteed |
| Testability | connection tested alone | only through the profile | many combinations |
| iOS | common code | common code | common code |

**Recommended: A.** Rejected: B mixes two jobs in a class of 278 lines; C keeps the cause of the problem.

### C2 — Permission that lasts longer than an hour

| | A: ask Google at each run, renew once when rejected | B: store the token with its expiry | C: refresh token on a server |
|---|---|---|---|
| Good | nothing secret stored; already proven for the profile | fewer calls to Google Play services | long-lived |
| Watch out | Google Play services is called before each run | a secret at rest; Google does not promise the lifetime | needs a server: against the product rules |

**Recommended: A**, as a `DriveRemoteDataSource` wrapper, so `SyncEngine`'s order of reading and writing is not touched (R17).

### C3 — Old connections

| | A: decide once at first start, by email address | B: everyone signs in again |
|---|---|---|
| Good | most people notice nothing | simplest |
| Watch out | one-time code | breaks R14 for people whose accounts match |

**Recommended: A.**

### C4 — Stopping a running sync

| | A: cancel the run; the merge step finishes first | B: let the run finish |
|---|---|---|
| Good | "off" means off within seconds, no half-applied merge | no new code |
| Watch out | the merge is not one database transaction, so it must not be cut | uploads after the user said no: against R9, R10 |

**Recommended: A.** Drive may hold some newer files with the earlier `format.json`; the engine already handles this after a lost connection (REQ-SYNC-1 C10).

## Chosen design

### Class relationships

```mermaid
classDiagram
  class DriveConnection { <<new>> state signIn(profile, records) access(mayAsk) update() forget() }
  class RenewingDriveRemote { <<new>> one token per run, renewed once }
  class GoogleDriveController { <<new, replaces SyncController>> state signIn setProfile setRecords setAuto setWifiOnly syncNow allowAccess remove }
  class GoogleProfileController { <<changed: no account of its own>> }
  class SyncEngine { <<changed: checks records on, stop()>> }
  class AutoSyncCoordinator { <<changed: records on>> }
  class LegacyConnection { <<new interface>> email() clear() }
  class GoogleAccess { <<existing interface>> }
  class GoogleAccountStore { <<existing interface, one more flag>> }
  class DriveRemoteDataSource { <<existing interface>> }
  class GoogleProfile { <<core data, changed>> turnOnCopy() }
  DriveConnection --> GoogleAccess
  DriveConnection --> GoogleAccountStore
  DriveConnection --> LegacyConnection
  RenewingDriveRemote --> DriveConnection
  DriveRemoteDataSource <|.. RenewingDriveRemote
  SyncEngine --> DriveRemoteDataSource
  SyncEngine --> DriveConnection
  AutoSyncCoordinator --> DriveConnection
  GoogleProfile <|.. GoogleProfileController
  GoogleProfileController --> DriveConnection
  GoogleDriveController --> DriveConnection
  GoogleDriveController --> SyncEngine
  GoogleDriveController --> GoogleProfile
```

**Removed:** `DriveAuthManager`, `DriveAuthManagerImpl`, `ConnectDriveAccountUseCase`, `DisconnectDriveAccountUseCase`, `EncryptedSyncTokenStore` (replaced by a clean-up of its file and key), `SyncController`, `SyncUiState`, `SyncAccountRepository.setConnected` and `setLastSyncAt` (the time is already kept with the sync result).

### Rules and where they live (`commonMain`)

| Rule | Where |
|------|-------|
| One account; states `Unavailable`, `Loading`, `SignedOut`, `SignedIn(account)` | `DriveConnection` |
| One question to Google at a time; one question covers both choices at sign-in | `DriveConnection.access`, behind a mutex |
| A choice is stored as on only after permission was given, or when Google could not be reached. Declined → stays off | `DriveConnection`, `GoogleDriveController` |
| 401 or 403: token dropped, one new token, same call repeated; second rejection ends the run | `RenewingDriveRemote`, one per run |
| No permission without a window → `ACCESS_NEEDED` | `RenewingDriveRemote` → `SyncEngine` |
| `sync()` does nothing unless records are on; the worker waits until the account has been read | `SyncEngine` |
| `stop()` cancels and waits; the merge runs in `NonCancellable`; a stopped run records neither success nor failure | `SyncEngine` |
| Remove: stop records → stop profile → automatic off and result cleared → account forgotten → Google's hint cleared | `GoogleDriveController.remove` |
| Sync now covers whatever is on, and is the retry for every problem | `GoogleDriveController.syncNow` |

**Second rejection.** Drive also answers 403 when its space is full or it is too busy, so a second rejection says "Couldn’t use Google Drive", not "allow access".

**First-launch step.** Unchanged for the user. After a declined permission the copy is stored as off; the card keeps saying "Drive access was not given" with **Turn on** while the step is open.

### Database schema

**No schema change.** The connection columns stay in `app_meta` and are empty after the first start. Dropping them is left to a later schema version, because it would need a migration for no benefit to the user.

### Stored account and conversion

`id`, flags, email address; sealed with an Android Keystore key as today. The sixth flag is "records on". Five flags mean "not converted yet":

| Found at first start | Result |
|----------------------|--------|
| Profile account and record connection, same address (upper and lower case ignored) | records on, automatic and Wi-Fi switches kept |
| Profile account and record connection, other address | profile account kept; records off; automatic off; last result cleared |
| Record connection only | signed out; automatic off; last result cleared |
| Profile account only | records off |

The account is written before the old connection is emptied. Six flags are never converted again, so an interrupted start cannot turn records on later. If the old connection cannot be read, nothing is converted and the next start tries again.

### Platform seams and iOS

Android only: `PlayGoogleAccess`, `KeystoreGoogleAccountStore`, `LegacyConnection`'s token clean-up, WorkManager. Everything else compiles for both iOS targets.

### Security and privacy

No Drive token is written to storage any more. Scope stays `drive.appdata`. No email address, token or record in logs; the token store's log lines go away with it. Without a client ID or Google services nothing about Google is shown or called.

## UX description

| Action | Where | What happens | Feedback | Reversible |
|--------|-------|--------------|----------|------------|
| Continue with Google | signed out | one sign-in, one permission; chosen items start | "Opening Google…", then the row states | Remove |
| Profile or Records on | signed in | permission only if Google requires it; starts at once | "Asking Google…", then checking or syncing | same switch |
| Profile or Records off | signed in | stops at once; Drive files stay | the state line leaves | same switch |
| Sync automatically, Wi-Fi only | records on | stored | switch | yes |
| Sync now | something is on | updates everything that is on | "Syncing…" | — |
| Allow access | Google asks again | Google's window | "Syncing…" | — |
| Remove Google account | signed in | asks first | signed-out screen | sign in again |

- **Inert:** account card, section titles, notes. **Touch:** whole switch row; button 52 dp; text action 48 dp.
- **Accidental tap:** Records on uploads to the user's own private folder and can be switched off at once; nothing is deleted by any tap. Remove asks first.
- **Reading order:** state lines are announced politely when they change; state is always in words, not colour alone.

## State matrix

| Screen | State | Condition |
|--------|-------|-----------|
| Google Drive | Blank under the header | `Loading` |
| | Signed out · nothing chosen · opening · problem | `SignedOut`, local choices, `signingIn`, `problem` |
| | Signed in | `SignedIn`; each row from its own choice and result |
| | Drive access needed | profile or records is on and reports it |
| | Paused | offline switch on |
| Your profile | offer · on · off · updating · access · no connection · refused · newer | profile state |
| More row | hidden · empty · one of eight values | `Unavailable` · `Loading` · otherwise |

| Before | Trigger | While settling | After | Never shown | Test |
|--------|---------|----------------|-------|-------------|------|
| Blank | screen opens | blank | real state | signed out, off | T1 |
| Signed out | Continue | opening | signed in, chosen rows working | signed in with both off | T2 |
| Signed out | window closed, failure | opening | signed out with the reason, choices kept | signed in | T2 |
| Records off | on, permission stands | asking, syncing | synced | off, never synced as a problem | T3 |
| Records off | on, declined | asking | off + message | access needed; any change to profile | T3 |
| Synced | Sync now | syncing | new result | signed out, blank | T4 |
| Syncing | records off | records off | off | a failure | T5 |
| Synced | access taken back, automatic sync | syncing | access needed | a window; signed out | T6 |
| Access needed | Allow access | asking, syncing | synced, or access needed | off | T6 |
| Both on | Remove, confirm | as before | signed out | off rows with the old address | T7 |
| Any | offline switch on, off | — | paused, then the state before | signed out; a failure | T8 |

Forbidden states are ruled out by one source: rows, More value and Data security all derive from `GoogleDriveUiState`, and `Loading` is its own value.

## Navigation stack

| Screen | Entered from | On-screen back | System back | Handler |
|--------|--------------|----------------|-------------|---------|
| Google Drive | More row | More | More | `MoreFlow` |
| Google Drive | Your profile | Your profile, edits kept | same | `MoreFlow`, composed after the profile's own |
| Remove dialog | Google Drive | closes | closes | dialog, last |
| Your profile | More corner | More | More | unchanged |

Your profile's open state belongs to `ProfileEditor`; one saved "Google Drive is open" value, kept above the PIN lock beside the editor, is laid over it or over More. Leaving the More tab clears it. Root rule unchanged. The PIN lock covers all of it; after unlocking, the same screen is shown.

## Shared components

| Role | Decision | Component | Used by |
|------|----------|-----------|---------|
| Header | reuse | `ProFlatHeader` (today `ProTopBar`) | same as Your profile |
| Switch row | reuse | `proSwitchRow`, `ProSwitch` | Drive screen |
| Google button | extract | `GoogleSignInButton` → `shared` `ui/design` | profile sheet, Drive screen |
| Problem box and sign-in messages | extract | from `GoogleProfileSheet` → `shared` | profile sheet, Drive screen |
| Card row with a mark tile | extract | `GoogleProfileCard`'s `CardRow`, `MarkTile` → `shared` | profile step, Your profile, Drive account card |
| Row state line | new | words, colour, optional spinner; nothing fits | both Drive rows |
| Remove dialog, toast, button | reuse | `ProAlertDialog`, `ProToastHost`, `ProButton` | Drive screen |

## Engineering trade-offs

| # | Decision | Options and cost | Recommended | Why |
|---|----------|------------------|-------------|-----|
| 1 | Where "records on" is kept | sealed account: one format step · database: two places to keep in step | sealed account | it cannot outlive the account |
| 2 | Old columns | leave empty · drop with a migration | leave | no benefit now |
| 3 | Retry | one Sync now for everything · a link in each row | Sync now | one control, always in the same place |
| 4 | Permission declined | off · on but waiting | off | the switch says what happens |
| 5 | Google not reachable when turning on | keep on, "No connection" · off | keep on | the user said yes |
| 6 | Both switches off, signed out | button disabled with a hint · sign in anyway | disabled | nothing to sign in for |

## Impact analysis

| Changed | Consumers found | Must not regress | Protected by |
|---------|-----------------|------------------|--------------|
| `SyncController`, `SyncUiState` | `MoreFlow`, `SyncConnectFlow`, `MoreScreenshotTest`, `MoreBiometricGatingTest`, `MoreFlowTestModule` | row, Data security | rewritten tests |
| `SyncAccountRepository` | engine, coordinator, storage, tests | old connection readable once | conversion tests |
| `GoogleProfile` | onboarding, `ExpenseApp`, `MoreFlow`, `FakeGoogleProfile`, `WholeAppTest` | first-launch step looks and behaves as before | its tests and screenshots, unchanged |
| More row hidden | the On-device AI row is placed after the sync row in `MoreFlow` | that row still appears | new test without Google |
| `GoogleProfileCard` | profile step, Your profile | profile step unchanged | screenshots |
| Row name | `MorePreviewData`, `MoreSettingRowConsistencyTest`, Data security text in 6 languages | wording | wording test |
| Drive files | other phones | same names and content | `SyncEngineTest` unchanged, plus C19 |

## Build plan

| # | Step | Verified by |
|---|------|-------------|
| 1 | Stories and requirements updated | review |
| 2 | `DriveConnection`, account format, conversion, tests first | `:feature:sync` unit tests |
| 3 | `RenewingDriveRemote`, `SyncEngine` guard and stop | same |
| 4 | `GoogleProfileController` on the connection, `turnOnCopy` | its existing tests |
| 5 | `GoogleDriveController`, coordinator, worker | unit tests with every state recorded |
| 6 | Shared components moved | existing screenshots unchanged |
| 7 | Google Drive screen, strings en, th, my | screenshots, touch targets |
| 8 | Your profile link, More row, Data security, navigation | app tests |
| 9 | Old code removed; `docs/google_sign_in.md` phone list updated | `verifyAll` |

## Test plan

| Requirement / case | Test | Location |
|--------------------|------|----------|
| R1–R5, R9; C1–C3, C8, C10; T2, T3, T7 | `DriveConnectionTest`, `GoogleDriveControllerTest` | `feature/sync/src/commonTest` |
| R6, R7; C4–C7; T6 | `RenewingDriveRemoteTest`, `SyncEngineTest` | same |
| R10, R11; C2, C9; T5 | `SyncEngineTest`, `GoogleDriveControllerTest` | same |
| R8; C11 | row state per cause, same words for both | controller and wording tests |
| R12; C12 | More, Your profile and Data security without Google | `app` tests |
| R13; C13 | `DataSecurityUiStateTest` | `app` |
| R14; C14–C16 | conversion, including an interrupted one; account format | common and Android unit tests |
| R15, R16; C17, C18; T1, T4, T8 | recorded state sequences | controller tests |
| R17; C19 | same files as before, byte for byte | `SyncEngineTest` |
| Navigation table | one test per row, edits kept, PIN lock | `MoreFlowBackTest`, `ProfileInTheWholeAppTest` |
| Shared roles | same size on both screens | `ProfileSharedPartsTest` |
| Every designed state, light and dark, 200% text, small and landscape | screenshots | `app/src/test` |

**Cannot test here:** real Google windows, a sync more than an hour later, access taken back in the Google account. Checked by hand on a phone with a client ID, with the list in `docs/google_sign_in.md`.

## Risks and mitigations

- The profile copy regresses while its account moves → its tests are kept; only the two about where the account lives may change.
- Google Play services is slow or missing in the background → the run ends as "No connection" or "Couldn’t use Google Drive"; the next change tries again.
- People with record sync only must sign in once → the More row says "Not connected"; records stay on the phone and in Drive.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| A silent request works without a screen, from the background worker | `PlayGoogleAccess.driveAccess(mayAsk = false)` uses the app context only; to be confirmed on a phone |
| The merge is not one transaction | `SqlDelightSyncDataRepository.mergeRemote` applies rows one by one |
| Cloud backup of app data is off | `allowBackup="false"` |
| The connection is in no export | search of `core/storage` and `feature/importexport` |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Drop the unused database columns now? | No; with the next schema change |

## Second review: records at first launch, new defaults

| Part | How |
|------|-----|
| One sign-in with both choices | `GoogleSetup` implements `GoogleProfile` for first launch and Your profile: `signIn(keepProfile, keepRecords)` runs the same path as the Google Drive screen (`GoogleDriveController.signIn`), and its state joins the profile copy and the records (`SignedIn.records`) |
| Try again | `tryAgain()` repeats only what is missing; the user tapped it, so Google may ask |
| Records coming back | the ordinary first sync. It merges in both directions, so what is logged meanwhile is kept and sent |
| Defaults | `SyncStatus`: automatic on, Wi-Fi only off |
| Existing connections | `keepEarlierDefaults()` writes down the old defaults (off, on) once when an earlier record connection is found without a stored choice, so an update changes nothing for them (`RecordSettings` in `AccountConversion`) |
| Records off | `AutoSyncCoordinator` runs only while records are on; the automatic choice itself is kept |

| Before | Trigger | While settling | After | Never shown |
|--------|---------|----------------|-------|-------------|
| Signed out | Continue, both on | opening, looking, records on their way | data is back | "data is back" with one part missing |
| Records on their way | sync fails | records on their way | records not here yet, profile filled in | an empty profile |
| Signed out | Continue, both off | opening | signed in | looking; a Drive request |

Proven by `GoogleSetupTest`, `GoogleDriveControllerTest`, `AutoSyncCoordinatorTest`, `KeyValueSyncStatusRepositoryTest` and `GoogleSetupInTheWholeAppTest`. Database, backup file and Drive contents are unchanged.
