# TD-SYNC-5 — Cloud sync status

> **Service:** `feature:sync` · **Requirements:** [REQ-SYNC-4](../../product_requirements/sync/REQ-SYNC-4.md), REQ-SYNC-3 (amended) · **Screens:** Home, More, Cloud sync
> **Status:** ✅ Implemented

**Scope.** All of REQ-SYNC-4. Not covered: the sync itself, iOS screens.

**External interactions**

| Surface | Change | Existing installs and data |
|---------|--------|----------------------------|
| Database schema | None; one more reader of the existing sync columns | Safe |
| Shared preferences and keys | None | Safe |
| Files, export and import format | None | Safe |
| Network | No new request; a tap starts the existing sync | Safe |
| Push messages | None | Safe |
| Android system | None: no permission, intent, widget or notification | Safe |

**New dependencies.** None.

**Technical challenges**

| # | Challenge | Chosen solution | Rejected |
|---|-----------|-----------------|----------|
| 1 | "Synced" must include the newest change (R2) | Ask the existing `hasSomethingToSend()` again after each change and after each sync | Counting saves in memory: lost when the app closes |
| 2 | No flash of "waiting" between syncing and synced (R8) | Keep "syncing" until the check after the sync has answered | A fixed delay: hides the flash, but not reliably |
| 3 | Only a tap may show a message (R14) | `syncNow()` reports its result on a separate flow for taps on Home | Watching the last failure: automatic syncs would show it too |
| 4 | Opening Cloud sync from Home and returning to Home (R13) | A new screen `ShellRoute.CloudSync` that shows the existing flow | Switching to the More tab: back would end in More |

**Chosen design**
- **`shared`:** `ProCloudStatusIcon` with `ProCloudSign` (five signs, turning arrows, reduced motion); a plain `Cloud` glyph; tokens for the 34 dp icon, its line and the turning time.
- **`feature:sync` `commonMain`:** `pendingChanges()` (is something waiting?), `CloudStatus` with the pure function `cloudStatus(state, pending)`; `GoogleDriveController.cloudStatus` as the one source; `tapSync()` with its result flow.
- **`feature:sync` UI:** status card in `GoogleDriveScreen`; `cloudSyncRow()` and the Records line follow `CloudStatus`; new texts.
- **`app`:** `HomeUiState` gets the status, `HomePageActions` gets tap and hold; the card places the sign; the shell adds the screen and shows the message; the More row uses the plain cloud.
- **iOS:** all rules are in `commonMain` without platform code.
- **App PIN from Home:** changing or turning off the Drive PIN asks for the app PIN. That question lives inside `MoreFlow` today (`afterAppPin`); it moves to a small shared `AppPinQuestion` in `app`, used by More and by the new screen.
- **Push messages:** `closeOverlays()` in `ExpenseApp` also closes `ShellRoute.CloudSync`.
- **Tap:** `tapSync()` holds the syncing state for at least 1.2 seconds, in the controller, so tests run it in virtual time. It never asks for permission.
- **Errors:** if the check for waiting changes fails, the state counts as waiting, never as synced.

**Class relationships**

```mermaid
classDiagram
  class SyncRowRepository {
    <<interface, existing>>
    +observeChanges() Flow
    +hasSomethingToSend() Boolean
  }
  class SyncEngine {
    <<existing>>
    +phase StateFlow
    +sync() SyncOutcome
  }
  class PendingChanges {
    <<new>>
    +state Flow
  }
  class CloudStatus {
    <<new>>
    Unknown
    Synced
    Waiting(reason)
    Syncing
    NeedsUser(reason)
    Off(reason)
  }
  class GoogleDriveController {
    <<changed>>
    +state StateFlow
    +cloudStatus StateFlow
    +tapSync()
    +tapFailed Flow
  }
  class ProCloudStatusIcon {
    <<new, shared>>
  }
  PendingChanges --> SyncRowRepository
  PendingChanges --> SyncEngine
  GoogleDriveController --> PendingChanges
  GoogleDriveController --> CloudStatus
  HomeMainCard --> ProCloudStatusIcon
  CloudSyncScreen --> ProCloudStatusIcon
  HomeMainCard ..> CloudStatus
  CloudSyncScreen ..> CloudStatus
  MoreRow ..> CloudStatus
```

**Database schema.** No schema change: `changed_at`, `changed_by` and the table of sent files already tell what is waiting. No migration.

**Main sequence**

```mermaid
sequenceDiagram
  participant U as User
  participant H as Home
  participant C as GoogleDriveController
  participant E as SyncEngine
  participant P as PendingChanges
  U->>H: taps the arrow
  H->>C: tapSync()
  C->>E: sync()
  E-->>P: running
  P-->>H: Syncing
  E-->>C: done or failed
  E-->>P: ended
  P->>P: is something waiting?
  alt nothing waiting, sync worked
    P-->>H: Synced
  else something waiting or sync failed
    P-->>H: Waiting
    C-->>H: message, only after a failed tap
  end
```

**How a state is chosen** (first match wins)

| # | Condition | Status |
|---|-----------|--------|
| 1 | Google not available, or account not read yet | Unknown |
| 2 | Signed out, or Online mode off | Off |
| 3 | Permission missing, for the profile or the records | NeedsUser (permission) |
| 4 | Records off | Off |
| 5 | Drive PIN missing | NeedsUser (PIN) |
| 6 | Records sync runs, a tap is being handled, or the check after it has not answered | Syncing |
| 7 | App too old, or copy unreadable | NeedsUser (update, unreadable) |
| 8 | Last sync failed, or never synced | Waiting |
| 9 | Not yet known whether something is waiting | Unknown |
| 10 | Something is waiting | Waiting |
| 11 | Otherwise | Synced |

**State matrix**

| Before | Trigger | Allowed while settling | After | Never in between |
|--------|---------|------------------------|-------|------------------|
| App closed | App opens | No cloud | Right sign | Off, synced |
| Synced | Expense saved | Synced for the moment of the check | Waiting | Off, no cloud |
| Waiting | Tap or automatic sync | Syncing | Synced | Waiting again, off |
| Syncing | Expense saved | Syncing | Waiting | Synced |
| Waiting | Tap without connection | Syncing | Waiting and message | Synced |
| Synced | Tap | Syncing | Synced | Waiting |
| Needs PIN | Right PIN entered | Syncing | Synced | Off |
| Any | Online mode off | — | Off | Synced |
| Off | Records turned on | Syncing | Synced or waiting | Synced before the first sync ended |

**UX description.** Screens: [36](../../../design-system-spec/screens/36-cloud-sync-status.md). Accidental taps: the worst a stray tap can do is one sync, which changes no setting. Without the gesture: TalkBack offers "Open Cloud sync" as an action, and More → Cloud sync stays.

**Navigation stack**

| Screen | Entered from | Back leads to |
|--------|--------------|---------------|
| Cloud sync | Hold or tap on Home | Home |
| Cloud sync | More | More |
| Drive PIN entry | Tap on Home | Home |

The app lock covers all of them.

**Shared components**

| Role | Component | Used by |
|------|-----------|---------|
| Cloud sign | `ProCloudStatusIcon` (new) | Home, Cloud sync |
| Setting icon | `SettingRowIcon` with the new `Cloud` glyph | More |
| Short message | `ProToastHost` (existing) | Home |

**Engineering trade-offs**

| Decision | Options and their cost | Chosen |
|----------|------------------------|--------|
| When to check for waiting changes | After every change: one grouped read per table (20 tables) on the existing `*_segment_idx` indexes · on a timer: wrong for some time | After every change, in the background; quick changes are joined |
| Where the rule lives | In each screen: three rules can differ · in `feature:sync` | `feature:sync` |
| Count of waiting changes | Exact number: reads every waiting month · no number | No number |

**Impact analysis**

| Changed | Used by | Protected by |
|---------|---------|--------------|
| `cloudSyncRow()` | More | Existing row tests, extended |
| `GoogleDriveScreen` | More, now also Home | Screenshots of every state |
| `HomeMainCard`, `HomePageActions` | Home | Touch, bounds and screenshot tests |
| `HomeUiState` | Home previews and tests | New value has a default |

**Build plan**

| # | Step | Verified by |
|---|------|-------------|
| 1 | Icon, glyph and tokens in `shared` | Previews, screenshots |
| 2 | `PendingChanges`, `CloudStatus`, controller | Unit tests, iOS compile |
| 3 | Cloud sync status card, Records line, More row, texts | Screenshots, wording test |
| 4 | Sign on the main card, tap, hold, message, new screen | Transition, touch and back tests |
| 5 | Requirement, technical design and user story documents | Review |

**Risks**

| Risk | Mitigation |
|------|------------|
| The check for waiting changes is slow with very many records | Runs in the background on indexed columns; a storage test with 50,000 records sets a limit of 100 ms on the build machine; if it is missed, the query becomes an `EXISTS` per table |
| Blue next to the amounts draws attention | Thin lines; thin lines keep it quiet |
| Small phones with long trip names | Names scroll and fade before the sign; tested at 360 dp and 200% text |

**Cannot be tested here.** A real sync with a Google account, and how the vibration feels; both need a phone.


**Test plan**

| Covers | Test | Where |
|--------|------|-------|
| R2–R8, C1–C3, C10–C15, C19 | `CloudStatusTest`: every row of the rule table; `GoogleDriveCloudStatusTest`: every emitted state for each transition | `feature/sync/src/commonTest` |
| R9–R12, R14, C4–C9 | `GoogleDriveCloudStatusTest`: tap, result only after a tap, 1.2 seconds in virtual time | `feature/sync/src/commonTest` |
| R2, C15 | `PendingChangesSpeedTest`: `hasSomethingToSend` after save, delete and setting; 50,000 records | `core/storage/src/androidUnitTest` |
| R1, R7, R15, R19, C17, C18 | `HomeCloudSignTest` (touch, bounds, spoken text) and `HomeCloudSignScreenshotTest` | `app/src/test` |
| R13, C16, C20 | `ShellBackStackTest`, `HomeCloudSignInTheWholeAppTest`: hold, both ways back, push message, saved stack | `app/src/test` |
| R16, R17, R18 | `GoogleDriveScreenshotTest`, `MoreScreenshotTest`, `MoreSettingRowConsistencyTest` | `app/src/test` |
| R20 | `GoogleDriveWordingTest`: all keys in three languages, no harsh words | `app/src/test` |

**Sources read.** `GoogleDriveController`, `GoogleDriveUiState`, `SyncEngine`, `AutoSyncCoordinator`, `SqlDelightSyncRowRepository`, `Sync.sq`, `GoogleDriveFlow`, `GoogleDriveScreen`, `GoogleDriveRow`, `GoogleDriveText`, `MoreFlow`, `MoreCloudSyncRow`, `HomeTop`, `HomeMainCard`, `HomeMonthCard`, `HomePlanCard`, `CardLabels`, `ExpenseApp`, `ShellRoute`; callers searched for `hasSomethingToSend`, `observeChanges`, `cloudSyncRow`, `HomeMainCard`, `HomeUiState`, `ProIconGlyph.CloudDrive`.

**Decided while building**

| Topic | As built |
|-------|----------|
| End of a sync | `SyncEngine.ended` counts finished syncs, so an answer from before the last one counts as syncing |
| Tap | Lasts at least 1.2 seconds; a tap while syncing is ignored; it never opens a permission window |
| Right PIN | `pinEntered()` keeps "syncing" until the sync after it has settled |
| Profile copy | Checked by itself; a tap does not wait for it |
| More row | "Last synced" when the state is neither synced, waiting nor syncing |
| Sign beside card names | 5 dp higher than the names, so its middle is level with theirs |
| Check of 50,000 records | 24 ms on the build machine |

**Open questions.** None.
