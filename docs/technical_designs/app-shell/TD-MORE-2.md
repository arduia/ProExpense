# TD-MORE-2 — Data security status and master Online / Offline switch

> **Service:** `feature:sync`, `core:data`, `core:storage`, `app` · **Requirements:** REQ-MORE-2 · **Screens:** More hub, Data security (new), Google Drive Sync
> **Status:** ✅ Implemented
> **Changed by [TD-SYNC-4](../sync/TD-SYNC-4.md), "Reminders on Home and More":** the mode, its screen and the banner were removed. The stored switch and the offline gate are unchanged.

## Scope

REQ-MORE-2 R1–R12: a derived data security mode shown on the More hub (banner + Settings row), a Data security screen with a master Online switch, and the offline gate in sync. Not covered: a third-party cloud provider (label only), pausing FCM push, cancelling a running sync.

## Solution per requirement

| Requirement | Solution | Where |
|-------------|----------|-------|
| R1–R3 mode label, loading | `DataSecurityMode` + pure `resolveDataSecurityMode(offline, drive, third)`; `null` while Drive loads | `core:data` commonMain, `DataSecurityUiState` in `app` |
| R4–R5 master switch | `ConnectivityModeRepository.offline: StateFlow<Boolean>` stored as one boolean | `core:data` contract, `core:storage` key `connectivity_offline` |
| R6–R9 offline gate | `SyncEngine` returns `Skipped`; `AutoSyncCoordinator` skips and queues one sync on return online; `SyncUiState.Connected.offline` | `feature:sync` |
| R10 Drive line, Sync screen | line on Data security; disabled "Sync now" with reason | `app`, `feature:sync` androidMain |

## New dependencies

No new dependency — existing key-value storage and coroutines cover it.

## Current state

`MoreFlow.kt` owns `MoreStep` and one `BackHandler`; sync state lives in `SyncController`; no connectivity concept exists.

## Technical challenges

| # | Challenge | Why it is hard here | Requirement |
|---|-----------|---------------------|-------------|
| C1 | Mode must be correct and never flash "Local" | Drive account loads asynchronously | R1–R3 |
| C2 | One master switch must really stop network | sync has several entry points (manual, auto, queued) | R5–R8 |
| C3 | Same status in two entries | banner and row must not drift | R1 |

## Options

| Criterion | A — Derive mode, store only Online flag | B — Store the mode | C — Flag inside sync prefs |
|-----------|----------------------------------------|--------------------|-----------------------------|
| Architecture fit | pure function in `commonMain` | mode can contradict real accounts | couples app UI to `feature:sync` |
| iOS compatibility | commonMain only | same | same |
| Product principles | status never lies | can lie | ok |
| Blast radius | small | larger, needs migration of meaning | medium |
| Risk and reversibility | one boolean, trivial rollback | stale-state bugs | ok |
| Testability | pure function table test | needs sync tests | ok |
| Effort | low | medium | low |

**Recommended:** A — truth stays in the accounts and the flag; no state can disagree. **Rejected:** B (can drift), C (feature coupling, and the flag belongs to the whole app).

## Chosen design

- **Module impact:** `core:data` (contract, mode), `core:storage` (impl, wiring), `feature:sync` (gate, state), `app` (hub, screen, step).
- **Contracts:** `ConnectivityModeRepository { offline: StateFlow<Boolean>; suspend setOffline(Boolean) }`.
- **Data:** key `connectivity_offline`, default online; part of local storage, not exported.
- **Logic:** all gating in commonMain; offline wins → LOCAL; drive+third → HYBRID.
- **UI architecture:** `MoreStep.DataSecurity`, stateless `MoreDataSecurityScreen`, shared banner `ProStatusBanner` extracted to `ui/design` and reused by the row's destination; previews with fake state.
- **Platform seams and iOS:** none; both iOS targets unaffected.
- **Errors:** a failed write of the flag keeps the previous value shown and surfaces the existing snackbar.
- **Security and privacy:** Offline reduces network use; nothing new leaves the device.

### Class relationships

```mermaid
classDiagram
  class ConnectivityModeRepository { <<interface>> +offline StateFlow~Boolean~ +setOffline() }
  class KeyValueConnectivityModeRepository
  class SyncEngine
  class AutoSyncCoordinator
  class SyncController
  class MoreFlow
  class DataSecurityUiState
  ConnectivityModeRepository <|.. KeyValueConnectivityModeRepository
  SyncEngine --> ConnectivityModeRepository
  AutoSyncCoordinator --> ConnectivityModeRepository
  SyncController --> ConnectivityModeRepository
  MoreFlow --> DataSecurityUiState
  DataSecurityUiState ..> resolveDataSecurityMode
```

New: repository, impl, mode, UI state, screen. Changed: engine, coordinator, controller, `SyncUiState.Connected`.

### Database schema

**No schema change:** one key-value boolean in existing preferences storage.

## UX description

- **Goal and entry points:** see and change whether the app may use the network; entries: banner, Settings row.
- **Interaction:**

| Action | Where | What happens | Feedback | Reversible? |
|--------|-------|--------------|----------|-------------|
| Tap banner or row | More hub | opens Data security | page transition | back |
| Toggle Online mode | detail switch | flag saved, mode/pill update at once, sync paused/resumed | switch, pill, live-region announcement | yes, toggle again |
| Open Google Drive Sync | Drive line / More row | existing screen; Sync now disabled while offline | text reason | — |

- **Inert areas:** status card does not react to taps; only the switch row changes data.
- **Touch targets:** switch row ≥ 56dp, banner ≥ 64dp.
- **States and limits:** Local, Drive Cloud, Offline, Loading, light/dark, large text wraps.
- **Non-gesture alternatives:** none needed, only taps.
- **Back and exit:** on-screen and system back return to the More hub; nothing to save.
- **Accidental-action check:** a stray tap on the switch only pauses sync and is one tap to undo; nothing is disconnected or deleted.

## State matrix

| Screen | State | Condition |
|--------|-------|-----------|
| Hub/Detail | Loading | Drive account not settled |
| Hub/Detail | Local | online (or offline) with no cloud |
| Hub/Detail | Drive Cloud | online, Drive connected |
| Hub/Detail | Offline | offline flag set; label shows base mode |

| Screen | Before | Trigger | Allowed while settling | After | Forbidden intermediate | Test |
|--------|--------|---------|------------------------|-------|------------------------|------|
| Detail | Online | toggle Offline | new flag applied immediately | Offline | none | DataSecurityUiStateTest |
| Detail | Offline | toggle Online | stays Offline until flag saved | Online + one sync queued | "Local" while Drive connected | DataSecurityUiStateTest, AutoSyncCoordinator test |
| Hub | Loading | Drive settles | Loading kept | Local or Drive Cloud | "Local" before Drive settles | DataSecurityUiStateTest |

The mode is `null` until the Drive state is settled, and the UI renders Loading for `null`.

## Navigation stack

| Screen | Entered from | On-screen back → | System back → | BackHandler owner · order |
|--------|--------------|------------------|---------------|---------------------------|
| Data security | More hub (banner or row) | More hub | More hub | `MoreFlow`, existing `step != Hub` handler |

Root rule: tab → Home → exit unchanged. PIN lock covers the whole More flow including this screen.

## Shared components

| UI role | Reuse / extract / new | Component | Screens |
|---------|-----------------------|-----------|---------|
| Flat header with back | reuse | existing More header | Data security |
| Switch row | reuse | `proSwitchRow` | Data security |
| Card | reuse | `ProCard` | detail, banner |
| Settings row | reuse | `MoreRow` | hub |
| Status banner | new in `ui/design` (justified: no equivalent) | `ProStatusBanner` | More hub |
| Online/Offline pill | new in `ui/design` | `ProStatePill` | banner, detail |

## Engineering report

| Area | The design | When this changes later |
|------|------------|-------------------------|
| Database schema | none | n/a |
| Code relationships | repository contract between app/sync and storage | a new cloud provider only extends the pure resolver inputs |
| Data storage | one boolean preference, not exported | future per-provider pause is additional keys |
| APIs and contracts | one new interface, one new param in `SyncUiState.Connected` (default false) | stays source compatible |
| Integration | commonMain only, iOS-ready | SwiftUI binds to the same flow |

## Engineering trade-offs

| # | Decision | Options | Recommended | Why |
|---|----------|---------|-------------|-----|
| 1 | Derive vs store mode | derive · store | derive | cannot contradict accounts |
| 2 | Pause vs disconnect | pause · disconnect | pause | reversible, no data loss |

## Impact analysis

| Changed symbol | Callers found | Must not regress | Protected by |
|----------------|---------------|------------------|--------------|
| `SyncEngine`, `AutoSyncCoordinator`, `SyncController` constructors | grep in `SyncModule`, `MoreFlow` tests, fakes | existing sync behaviour online | SyncEngineTest, SyncControllerTest |
| `SyncUiState.Connected` | `MoreSyncScreen`, previews, tests | defaults keep call sites compiling | default param |
| `MoreStep` | `MoreFlow`, back tests | back chain | MoreFlowBackTest |
| `StorageBindings` | DI roots | wiring | compile + storage test |

## Build plan

| # | Step | Files | Verified by |
|---|------|-------|-------------|
| 1 | mode + contract + impl | core:data, core:storage | module tests |
| 2 | offline gate | feature:sync | sync tests |
| 3 | UI + strings | app, feature:sync androidMain | compile, Roborazzi |
| 4 | docs, previews, baselines | spec, REQ | verifyAll |

## Test plan

| Requirement / case | Test type | Location |
|--------------------|-----------|----------|
| R1–R3, C1–C3 | unit | `DataSecurityModeTest`, `DataSecurityUiStateTest` |
| R5, C4 | unit | `KeyValueConnectivityModeRepositoryTest` |
| R6–R9 | unit | `SyncEngineTest`, `SyncControllerTest`, coordinator test |
| R4, R10, C9 | Compose | `MoreDataSecurityFlowTest`, `MoreFlowBackTest` |
| screens | screenshot | `MoreScreenshotTest` |

**Cannot test in-session:** Robolectric/Roborazzi tests are blocked while Maven Central rate-limits one dependency — retried at stage 6, else flagged G1.

## Risks and mitigations

- Offline leaves push enabled — stated in open questions.
- Banner extraction touches shared design — measured-equal and bounds test.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| Online default | REQ-MORE-2 assumptions |
| Third-party cloud is a label only | open core REQ-PRD-1 |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Offline also stop FCM push? | No, not in this change |
| Offline cancel a running sync? | No, it finishes |

## As-built notes *(filled at stage 7)*

- —
