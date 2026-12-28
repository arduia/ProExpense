# User Story

> **ID:** US-SYNC-2 · **Service:** `feature:sync` · **Screen:** 13 More → Google Drive
> **Priority:** 🔴 Must · **Status:** ✅ Implemented (REQ-SYNC-1) · **Persona:** ✈️ Carlos (Traveler)

## Title

> First sync after connecting

---

## User Story

**As** Carlos ✈️
**I want to** have my existing records uploaded and any records already in my Drive folder pulled
down the first time I connect
**So that** I don't lose history from either side when I start syncing

---

## Description

**Since [REQ-SYNC-3](../../product_requirements/sync/REQ-SYNC-3.md) (replaces older wording on this page where it differs):** The first sync fetches the newest two months first, so they can be used before older ones arrive (R8). A copy with a Drive PIN is opened only after the PIN is entered; the profile comes back without it (R24, R25).

### Background

The first sync after connecting is a merge, not a one-directional copy — a user could be
reconnecting on a second device that already has remote data, or connecting for the first time with
only local data. Every local record starts `dirty = 1` on creation, so "push everything dirty" is
already the correct behavior for a fresh connect with no special-casing.

**Current model (REQ-SYNC-1, supersedes the monthly-file wording below):** First sync is the same merge as every sync: the Drive file set is downloaded, merged per record by id (newest `updated_at` wins, Drive wins ties), the merged result is exported and only changed files are uploaded, `format.json` last. Both sets are kept (REQ-SYNC-1 R3, C1). Tests: `SqlDelightSyncDataRepositoryTest` (first sync keeps both sets, two-phone round trip), `SyncEngineTest.firstSync_uploadsFilesThenFormatJson`.

### Scope

**In Scope**

* On first successful connect, push every local month with data, then pull every remote month not
  yet known locally.

**Out of Scope**

* Ongoing incremental sync after the first run — [US-SYNC-3](US-SYNC-3.md)/[US-SYNC-4](US-SYNC-4.md).
* Conflict resolution when the same record exists both locally and remotely with different content —
  [US-SYNC-5](US-SYNC-5.md).

---

## Acceptance Criteria

### Scenario 1 — Fresh connect, local data only

**Given**

* I have local records and no prior Drive sync history.

**When**

* I connect my Drive account.

**Then**

* Every month containing local records is uploaded as a new month file.

### Scenario 2 — Reconnecting with existing remote data

**Given**

* My Drive `appDataFolder` already has month files from a previous connect (e.g. another device).

**When**

* I connect on this device for the first time.

**Then**

* Every remote month not already known locally is downloaded and merged in, in addition to any
  local-only months being pushed.

---

## Functional Requirements

* [ ] First sync pushes every month with local data.
* [ ] First sync pulls every remote month not yet represented locally.
* [ ] First sync does not require the user to trigger anything beyond the initial connect (or, if
  Phase 1 ships connect without auto-sync, an explicit first "Sync now" — see Notes).

---

## Business Rules

* A record's month bucket is computed **in UTC** from `recorded_at`, so the bucket is deterministic
  regardless of device timezone.

---

## Dependencies

* **Story/Task:** [US-SYNC-1](US-SYNC-1.md), [US-SYNC-3](US-SYNC-3.md), [US-SYNC-4](US-SYNC-4.md).

---

## Definition of Done

* [ ] Acceptance criteria met
* [ ] Code reviewed
* [ ] Unit tests completed
* [ ] Documentation updated
* [ ] Product Owner accepted

---

## Notes

* Not implemented in Phase 1 (this branch) — connect/disconnect only. Tracked as a Phase 2/3
  follow-up alongside push/pull sync.
