# User Story

> **ID:** US-SYNC-3 · **Service:** `feature:sync` · **Screen:** 13 More → Google Drive
> **Priority:** 🔴 Must · **Status:** ✅ Implemented (REQ-SYNC-1) · **Persona:** 👫 Aiko (Cost Sharer)

## Title

> My edits push to Drive

---

## User Story

**As** Aiko 👫
**I want to** have my logged/edited/deleted records uploaded to Drive when I sync
**So that** my other devices can see the same history

---

## Description

**Since [REQ-SYNC-3](../../product_requirements/sync/REQ-SYNC-3.md) (replaces older wording on this page where it differs):** Only the months with a change are sent, as encrypted files of this phone (R1, R2, R9). Categories, plans and repeating bills are included (R7).

### Background

Bandwidth is reduced by batching at the calendar-month level: every edit within a month marks that
month "dirty," and a sync uploads one file per dirty month (built fresh from all of that month's
records, including tombstoned deletes) rather than one API call per record. Months with no changes
are never re-uploaded.

**Current model (REQ-SYNC-1, supersedes the monthly-file wording below):** Replaces the monthly dirty-file model. Every synced table carries `updated_at` (stamped by SQLite triggers on any write) and deletions leave a tombstone; a sync uploads only the export files whose text changed, so an unchanged file is never re-uploaded (REQ-SYNC-1 R1, R2). Tests: `SyncEngineTest.changedFile_isTheOnlyUpload`, `repeatSync_uploadsNothing`, `SqlDelightSyncDataRepositoryTest` (repeat sync is a no-op, delete propagates).

### Scope

**In Scope**

* Building a SQLite file (via the `sync_record` payload schema) per dirty month and uploading it
  (`files.create` the first time for that month, `files.update` afterward).
* Marking a record's tombstone (soft-delete) as part of its month's payload instead of hard-deleting
  it locally, so a later pull elsewhere doesn't resurrect it.
* Editing a record's `recorded_at` (backdating) marks **both** its old and new month dirty.

**Out of Scope**

* Pulling remote changes — [US-SYNC-4](US-SYNC-4.md).

---

## Acceptance Criteria

### Scenario 1 — Editing within one month

**Given**

* I add or edit three records that all fall in the same month.

**When**

* I trigger a sync.

**Then**

* Exactly one Drive file upload happens for that month, containing all three records.

### Scenario 2 — Deleting a record

**Given**

* I delete a previously-synced record.

**When**

* I trigger a sync.

**Then**

* The record is not hard-deleted locally before syncing — a tombstone is recorded — and the next
  sync's month payload includes it marked `deleted = 1`, so other devices apply the deletion instead
  of keeping a stale copy.

### Scenario 3 — Backdating a record across months

**Given**

* I edit a record's date so it moves from month A to month B.

**When**

* I trigger a sync.

**Then**

* Both month A's and month B's files are re-uploaded (A no longer contains the record, B now does).

### Scenario 4 — Partial failure

**Given**

* I have two dirty months and Drive's API fails while uploading the first.

**When**

* The sync completes.

**Then**

* The failed month stays dirty and is retried on the next sync; the second month's successful
  upload is not rolled back or blocked by the first month's failure.

---

## Functional Requirements

* [ ] Push builds one SQLite payload per dirty month from that month's full local record set
  (including tombstones), not just the changed subset.
* [ ] A record's `delete()` writes a tombstone (with its `year_month`) instead of a hard delete.
* [ ] Editing `recorded_at` marks both the source and destination month dirty.
* [ ] One month's push failure does not block or roll back another month's push in the same sync.
* [ ] A successfully pushed month clears the `dirty` flag on every record/tombstone it covered.

---

## Business Rules

* The remote artifact is one SQLite database file per calendar month (UTC-bucketed), not one file
  per record and not a single all-time file.

---

## Dependencies

* **Story/Task:** [US-SYNC-1](US-SYNC-1.md), [US-SYNC-2](US-SYNC-2.md).

---

## Definition of Done

* [ ] Acceptance criteria met
* [ ] Code reviewed
* [ ] Unit tests completed
* [ ] Documentation updated
* [ ] Product Owner accepted

---

## Notes

* Historical note: the monthly bookkeeping this story first described (`finance_record_month_sync`, the
  `dirty` flag) was replaced by the per-record merge in REQ-SYNC-1 and removed (TD-SYNC-2).
