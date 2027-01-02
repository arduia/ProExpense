# User Story

> **ID:** US-SHC-5 · **Service:** `feature:sharedcost` · **Screen:** 10 Shared Costs
> **Priority:** 🟡 Should · **Status:** ✅ Implemented · **Persona:** 👫 Aiko (Cost Sharer)

## Title

> Review and remove past splits

---

## User Story

**As** Aiko 👫
**I want to** see a history of past splits and delete the ones I don't need
**So that** I can keep my Shared Costs list tidy

---

## Description

### Background

Past splits are reference records: they open view only, and can be edited, archived or deleted from
the More menu (with confirmation where something is hidden or removed).

### Scope

**In Scope**

* Shared Costs history list.
* Tap to view full split detail.
* Swipe-left to archive, with the same question as in the More sheet, and Undo (REQ-SHC-4 R10).
* Small pictures of the people on every row (REQ-SHC-4).
* Edit a saved split from its More sheet (Scenario 2).

**Archive (REQ-SHC-2)**

* Archive from the split's More sheet, with an Undo toast; the Archived list behind a header icon
  beside "New split"; read-only archived summary with Restore and Delete forever.

---

## Acceptance Criteria

### Scenario 1 — View and archive from history

**Given**

* Shared Costs history.

**When**

* I tap a row.

**Then**

* I view the full split; when I swipe-left instead, I am asked whether to archive it; only after I confirm it is archived, and I can undo it.

### Scenario 2 — Edit a saved split in place (REQ-SHC-1 P12)

**Given**

* A saved split open from History, Journal or Home, view only.

**When**

* I choose Edit from More.

**Then**

* The same screen becomes editable. Save updates that split, also after the app was restarted by the system; Back shows the stored values again.

### Scenario 3 — Archive a split and undo it (REQ-SHC-2 R1–R3)

**Given**

* A saved split open from History.

**When**

* I choose Archive and confirm, then tap Undo on the toast.

**Then**

* The split leaves History in one step (never missing from both lists) and returns with Undo.

### Scenario 4 — Open the Archived list (REQ-SHC-2 R4–R5, R9)

**Given**

* Shared Costs history.

**When**

* I tap the Archived icon beside "New split".

**Then**

* I see my archived splits (no count shown anywhere); with none I see "Nothing archived"; back returns to History.

### Scenario 5 — Restore an archived split (REQ-SHC-2 R7)

**Given**

* An archived split's read-only summary.

**When**

* I choose Restore from More.

**Then**

* It returns to History and I land on the Archived list, or on History if it was the last archived split.

### Scenario 6 — Delete forever (REQ-SHC-2 R8)

**Given**

* An archived split's read-only summary.

**When**

* I choose Delete forever and confirm.

**Then**

* The split and its saved expense are removed; I cannot undo it.

### Scenario 7 — Archived splits stay in export and Journal (REQ-SHC-2 R11–R12)

**Given**

* An archived split.

**When**

* I export my data or open its Journal/Home row.

**Then**

* Export includes it with an `archived` flag; its Journal row keeps its title and opens the read-only summary.

---

## Functional Requirements

* [ ] Tapping a history row opens the full split detail (read-only).
* [x] Swipe-left asks, then archives the split and offers Undo; deleting is in the More menu, with confirmation (REQ-SHC-4 R10).
* [x] Every row shows who is in the split; a split without a name is called by its people (REQ-SHC-4 R1–R9).
* [ ] No edit entry point exists for a saved split.
* [x] Archive shows an Undo toast; Undo restores the split (REQ-SHC-2 R2–R3).
* [x] An Archived list is reachable from a header icon, silent (no badge/count), read-only rows (R4–R5, R9).
* [x] Restore and Delete forever on the archived summary; Delete forever confirms first (R7–R8).
* [x] Export includes archived splits with an `archived` column; Journal/Home rows keep the title (R11–R12).

---

## Non-Functional Requirements

* [ ] **Reliability** — delete is atomic and removes both the split metadata and (per [US-SHC-4](US-SHC-4.md)) its underlying `FinanceRecord`.

---

## Business Rules

* Saved splits are immutable except for deletion.

---

## UI / UX Notes

* **Design / Mockup:** [`10-shared-costs.md`](../../../design-system-spec/screens/10-shared-costs.md) → "History".

---

## Dependencies

* **Story/Task:** [US-SHC-4](US-SHC-4.md).

---

## Definition of Done

* [ ] Acceptance criteria met
* [ ] Code reviewed
* [ ] Unit tests completed
* [x] The swipe, Undo and every frame between them are tested (`SharedCostArchiveFlowTest`)
* [ ] Documentation updated
* [ ] Product Owner accepted

---

## Notes

* **Gap fix (2026-07):** swipe-to-delete had no implementation at all — `DeleteSharedCostUseCase`
  existed, was DI-registered, and injected in `SharedCostFeatureEntry.kt`, but nothing called it and
  `SharedCostsHistoryScreen` had no delete affordance. Added a `SwipeToDismissBox`-based
  `SwipeToDeleteRow` (Material3, first use of this primitive in the codebase) per the design spec
  (`10-shared-costs.md`: "swipe-left to delete (confirm)"); swiping never auto-dismisses the row —
  it only opens a `ProAlertDialog` confirmation (mirroring the Loan/Category/Journal delete-confirm
  pattern), and only on confirm does `onDeleteSplit` fire. Deletion is atomic with its linked
  `FinanceRecord` — see [US-SHC-4](US-SHC-4.md)'s note for the storage-layer half of that.

* **Gap fix (2026-07):** `SharedCostsHistoryScreen` had no empty-state branch — a first-time user
  (or anyone after deleting all splits) saw the "Recent splits" header over a blank area with no
  guidance, unlike Journal/EventBudget which both have a dedicated first-run empty state. Added an
  `EmptyStateContent` branch (title/body/"New split" action) when `items` is empty.
