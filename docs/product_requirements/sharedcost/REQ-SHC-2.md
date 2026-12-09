# REQ-SHC-2 — Shared costs: archive and restore splits

> **Service:** `feature:sharedcost` · **Screens:** 10 Shared Costs (History, Split summary, Actions sheet, Archived splits) · **Priority:** 🟡 Should
> **Status:** ✅ Approved (stage 1, Option E: top-bar archive icon, no badge)
> **Builds on:** REQ-SHC-1 (R8 history, R9 actions sheet), US-SHC-5

## Summary

A finished split can be put away without deleting it. Archive hides a split from the History list but
keeps it, its linked Journal record and its Reports numbers; the user can open the archived splits at
any time, read them and restore any of them to History. Today archive works one way only: nothing
shows archived splits and nothing brings one back.

## Scope

**In scope**
- Archive from the split's Actions sheet (exists) and from a History row swipe.
- An **Archived** view listing archived splits; open one read-only; **Restore** to History; **Delete forever** from there.
- Undo after archiving; History empty-state wording when only archived splits remain.

**Out of scope**
- Bulk archive/restore, auto-archive rules, archive for Events or Debt (owned by their own REQs).
- Any change to how an archived split counts in Journal and Reports (unchanged: linked record stays).

## Current behaviour

`ArchiveSharedCostUseCase` sets `is_archived = 1` (`SharedCost.sq: archiveSharedCost`);
`selectAllSharedCosts` returns only `is_archived = 0`. The Actions sheet has Archive with a confirm
dialog (`SharedCostsFlow.kt`). No query returns archived rows, no restore exists, REQ-SHC-1 R9 does not
list Archive, and `design-system-spec/screens/10-shared-costs.md` says "no unarchive UI yet".

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | Archiving a split removes it from History and keeps the split, its linked Journal record and its Reports contribution unchanged. |
| R2 | The Actions sheet lists **Archive** between Edit and Delete split (confirm dialog as today); archiving from a split opened from Home or Journal returns to that origin (REQ-SHC-1 R11). |
| R3 | After archiving, a toast "Archived “<title>”" with **Undo** shows for 5 seconds; Undo restores the split to History at its original date position. |
| R4 | Archive is a main flow: the top bar of History offers an entry to the Archived view beside **New split** as a round archive icon button (accessibility label "Archived splits", 48dp target); the number of archived splits is never shown on the icon or the History screen (no badge, silent), and the entry is available even when none exist (opens "Nothing archived", R9). |
| R5 | The Archived view lists archived splits newest first (title, "N people", per person or "custom", date, total) with the header "Archived", a back control to History, and the note "Archived splits stay in Journal and Reports." |
| R6 | Tapping an archived split opens its read-only summary; its More sheet offers **Restore** and **Delete forever** (confirm; the label differs from the active sheet's "Delete split" because an archived split has no other copy); Edit, Duplicate and Save to Journal are not offered until restored. |
| R7 | **Restore** returns the split to History at its original date position with the toast "Restored “<title>”"; if it was the last archived split the user returns to History. |
| R8 | **Delete forever** on an archived split behaves exactly like deleting an active split today: after a confirm dialog ("“<title>” and its saved expense will be removed. This can’t be undone.") the split and its linked Journal record are removed together. |
| R9 | The Archived view with no archived splits (reached after restoring the last one while open) shows "Nothing archived" and returns to History on back. |
| R10 | When History has no active splits but N ≥ 1 archived, the empty state still offers **New split** and the top-bar Archived entry stays. |
| R11 | All of it works offline, adds no network call and no new permission. The splits export (`shared_costs.csv`) includes archived splits with a new last column `archived` (0 or 1); splits are not imported or synced today and stay that way. |
| R12 | An archived split's linked Journal and Home row keeps showing the split's title, and tapping it opens the archived split's read-only summary (More: Restore, Delete forever); Back returns to where the user came from. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Archive "Dinner at Nobu" with a linked Journal record | Gone from History; Journal and Reports unchanged | R1 |
| C2 | Tap Undo within 5 s | Split back in History at its date position | R3 |
| C3 | One or more archived splits | Entry looks the same as with none; no count or badge anywhere | R4 |
| C4 | No archived splits | Entry opens "Nothing archived" | R4, R9 |
| C5 | Open Archived view with 3 splits | Newest first; note visible | R5 |
| C6 | Open an archived split, More | Only Restore and Delete forever | R6 |
| C7 | Restore the only archived split | Back in History, toast | R4, R7 |
| C8 | Delete an archived split | Confirm; split and its saved expense removed | R8 |
| C9 | All splits archived | History empty state with New split and the top-bar archive icon | R10 |
| C10 | Archive a split, then export | `shared_costs.csv` contains its row with `archived` = 1; active rows have 0 | R11 |
| C12 | Archived split's Journal row | Title still shown; tap opens its read-only summary; Back returns to Journal | R12 |
| C11 | Back from Archived view / archived summary | One step each, to History / Archived list | R5, R6 |

## Non-functional constraints

- Restore and archive are single database updates (atomic); no intermediate state where a split is in neither list.
- Touch targets and text scaling follow the shared design-system rules.

## Required verification

- Unit tests (`commonTest`) for use cases: archive, restore, observe archived; repository tests for the new queries and the export column.
- ViewModel/state transition tests recording every intermediate state: archive → History, restore → History, restore last → History (no empty flash).
- Roborazzi baseline per designed state; `compose-product-auditor` pass; navigation back-stack test.
- `verifyIosCompat` (commonMain contract change), `verifyAll`.

## Impact

- Screens: History (entry + swipe), Actions sheet, Split summary (read-only archived variant), new Archived view.
- Modules: `core:data` (`SharedCostRepository.unarchive`, `observeArchived`), `core:storage` (queries), `feature:sharedcost`.
- Other requirements: REQ-SHC-1 (R9 gains Archive); sync/export REQs carry the flag already.
- Stage 3: **needed** — repository contract and storage queries change.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| `is_archived` is stored and mapped; today's export drops archived rows and has no archived column; splits are not imported or synced | `SqlDelightSharedCostRepository.getAll`, `SqlDelightImportExportRepository.sharedCostsToCsv`, `feature:sync` (stage 3 survey) |
| Archive keeps the linked record | existing comment in `archive()`; `10-shared-costs.md` |
| 5-second undo toast matches existing toasts | `ProToastHost` use in `SharedCostsFlow.kt` |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Swipe on a History row: archive or delete? | Swipe-left keeps delete; archive via the sheet only (no accidental hide) — Option A; Option B adds swipe-right archive |
| Auto-purge of old archived splits? | No — nothing deleted without the user |
