# REQ-MORE-2 — Data security: see where my data lives and switch every cloud feature online or offline

> **Service:** `app` (More) · **Screens:** 13 More (hub row) · Data security (new) · Google Drive (affected) · **Priority:** 🔴 Must
> **Status:** ✅ Approved — option B with the Settings row kept (stage 1, 2026-12-17)
> **To change with [REQ-SYNC-3](../sync/REQ-SYNC-3.md) R37, R38 (approval pending):** the banner, the Data security row and its screen go (R1–R4, R10, R12). The Online mode switch and the Online / Offline status move to More → Cloud sync; what the switch does stays (R5–R9, R11).
> **Builds on:** REQ-MORE-1, US-SYNC-1…7 (Google Drive sync), REQ-PRD-1 (open core: no network, on-device only for outside code)

## Summary

More gets a **Data security** setting. Its row shows the current storage mode — **Local**, **Hybrid**,
**Drive Cloud** or **Third-party Cloud**. Its screen shows that mode with a clear **Online / Offline**
status and holds one **master switch** that turns every cloud feature on or off. Offline means nothing
leaves the phone; it pauses clouds, it never disconnects an account or deletes data.

## Scope

**In scope**
- A "Data security" row in More → Settings with the mode label as its value.
- A Data security screen: mode, Online / Offline status, the master switch, and where the data lives (this device, Google Drive).
- The master switch stops Google Drive sync (manual and automatic) while Offline.
- Mode labels for all four modes, so a later third-party cloud needs no UI change.

**Out of scope**
- Connecting a third-party cloud: no provider exists in the public app (open core, REQ-PRD-1); the label stays ready.
- Pausing push notifications (Firebase Messaging) with the switch — open question below.

## Current behaviour

- More → Settings has a "Google Drive" row (value "Not connected" / "Connected as {email}") opening the connect or status flow (`MoreFlow.kt`, `MoreSyncScreen.kt`).
- Sync runs on "Sync now" and, when "Sync automatically" is on, after local changes (`SyncEngine`, `AutoSyncCoordinator`). Nothing syncs until the user connects Drive.
- There is no single place that says where data lives and no master switch for cloud features.

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | The system shall show a "Data security" row in More → Settings, before Data export, whose value is the mode label, **and** a status banner at the top of the More hub (title = mode label, one-line description, Online / Offline pill, chevron); both open the Data security screen. |
| R2 | The mode shall be derived, not stored: **Local** when no cloud is connected or the master switch is Offline; **Drive Cloud** when only Google Drive is connected; **Third-party Cloud** when only a third-party cloud is connected; **Hybrid** when both are connected. |
| R3 | The row shall show no mode value, and the banner the title "Data security" with the description "Checking your clouds…", until the Drive account has been read, so Local never appears first for a connected user; the Online / Offline pill is known at once. |
| R4 | The Data security screen shall show the master switch first, then a status card with the mode label, a one-line description and an **Online** or **Offline** pill (icon + word, never colour alone), announced to screen readers when it changes. |
| R5 | The screen shall hold one switch, "Online mode", **on by default**; the whole row toggles it; its sub-line states the current effect. |
| R6 | Turning the switch Offline shall at once set the status to Offline and the mode to Local, show the row as "Offline · Local", and show Google Drive as "Paused while offline · {email}" while it stays connected. |
| R7 | While Offline, "Sync now" and automatic sync shall not run, shall make no Drive call and shall not record a failure; the Google Drive screen shows "Sync now" disabled as "Paused · offline mode is on". |
| R8 | Turning the switch back Online shall restore the mode, enable "Sync now" and queue one automatic sync when automatic sync is on. |
| R9 | The switch shall persist across restarts and be readable by the background sync worker. |
| R10 | Under the status card the screen shall say where Google Drive stands in one line (Not connected / Connected as {email} / Paused while offline · {email}) and point to More → Google Drive for connecting. *Changed by [REQ-SYNC-2](../sync/REQ-SYNC-2.md) R12, R13: "Drive Cloud" means that records are on, and without Google the Drive line is not shown.* |
| R11 | Online shall never connect anything; connecting a cloud still needs its explicit consent flow. |
| R12 | Back from the screen shall return to the More hub; the screen sits above the PIN lock like every More sub-screen. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Fresh install, open More | Row reads "Local"; screen shows Local + Online, switch on | R1, R2, R5 |
| C2 | Drive connected, Online | Row reads "Drive Cloud"; Drive shows "Connected as {email}" | R2, R10 |
| C3 | Drive connected, switch turned Offline | Pill Offline, mode Local, row "Offline · Local", Drive "Paused while offline", still connected | R6 |
| C4 | Offline, tap "Sync now" on the Drive screen / local change with auto sync on | Button disabled; no Drive call, no failure recorded | R7 |
| C5 | Offline, switch turned Online, auto sync on | Mode returns, "Sync now" enabled, one auto sync queued | R8 |
| C6 | Restart while Offline | Still Offline | R9 |
| C7 | Open More while the Drive account is still loading | Row has no mode value; no flash of "Local" | R3 |
| C8 | System back from the screen | Returns to the More hub | R12 |
| C9 | Tap the banner or the row | Opens the Data security screen from either | R1 |

## Non-functional constraints

- Privacy: Offline makes no network call from sync; no data is added to logs or storage beyond one boolean.
- Accessibility: whole-row switch target (role Switch), 48dp minimum, status not colour-only, readable at 130% and 200% text.
- iOS: the mode logic and the stored switch live in `commonMain` of `core:data` / `core:storage` and compile for both iOS targets.

## Required verification

- Unit tests for R2, R3 (mode derivation incl. loading), R7, R8 (sync engine and controller) and R9 (stored switch).
- Roborazzi baseline per designed state (Local, Drive Cloud, Offline, Offline dark, loading) and the changed More hub.
- State matrix: Drive-account loading → settled, and Online ⇄ Offline, recorded by a transition test with no forbidden intermediate state (no "Local" before the account settles).
- Navigation: back and system back reach the More hub (interaction test).
- `verifyIosCompat` for the `commonMain` changes; `compose-product-auditor` pass; canvas render-and-compare.

## Impact

- **Screens:** More hub (new banner and row), Data security (new), Google Drive (Sync now state).
- **Modules:** `core:data`, `core:storage`, `feature:sync`, `app`.
- **Other requirements:** REQ-MORE-1 (hub rows), US-SYNC-1…7, REQ-PRD-1 (open core).
- **Design (stage 1 sample + stage 2 mockups + stage 4 detail):** needed · approved option: **B with the Settings row kept** (the B detail screen as drawn: switch first, status card, Drive line). Design canvas: local artboards (no Design canvas tool in this environment).
- **Stage 3 (technical design):** needed — new repository contract with other callers (sync engine, coordinator, controller), stored setting, `commonMain` change.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| The mode is derived from what is connected, not picked (Options A/B); Option C lets the user pick instead | request wording "label of selected mode" is ambiguous |
| Hybrid = two clouds at once (Drive + third party); Local is the default and the source of truth | `AGENTS.md` product constraints; PRD local-first |
| Online mode is on by default so nothing changes for existing users; nothing syncs until the user connects | `AGENTS.md` ("nothing syncs until the user connects") |
| The third-party cloud has no provider yet; only its label is built | REQ-PRD-1 open core |
| The switch is stored in the platform key-value store, like the sync switches, so the background worker can read it | `KeyValueSyncStatusRepository` |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Should Offline also stop push notifications (Firebase Messaging)? | Not in this change; offer it as a follow-up once the product decides |
| Does Offline cancel a sync that is already running? | No: it lets the running sync finish and blocks the next one |
