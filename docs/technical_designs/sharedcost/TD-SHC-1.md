# TD-SHC-1 — Shared costs: archive and restore

> **Service:** `feature:sharedcost` · **Requirements:** REQ-SHC-2 (R1–R12, C1–C12) · **Screens:** 10 Shared Costs (History, Archived, archived Split summary, sheets and dialogs)
> **Status:** 📝 Proposed  *(→ ✅ Approved → ✅ Implemented)*

## Scope

REQ-SHC-2 in full. Not covered: bulk archive, auto-archive, split import/sync (neither exists today), archive for Events or Debt.

## Solution per requirement

| Requirement | Solution | Where |
|-------------|----------|-------|
| R1 archive keeps split and record | existing `archive()` (flag only, linked record untouched) | `core:storage` unchanged |
| R2 Archive in the sheet; origin return | existing sheet entry; archive from a deep-linked split calls `onDeepLinkBack` | `SharedCostsFlow` |
| R3 undo toast 5 s | `ProToastHost` gains an optional action + duration; Undo calls `unarchive` | `shared/ui/design/Toast.kt`, `Motion.kt` |
| R4 top-bar archive icon, no count | `ProHeaderIconButton` (extracted from `ProHeaderMenuButton`) + new `Archive` glyph in History's header | `shared/ui/design`, `SharedCostsHistoryScreen` |
| R5 Archived list | new step `Archived` + `SharedCostsArchivedScreen`, built from the same stream as History | `feature:sharedcost` UI |
| R6 read-only archived summary | `SharedCostUiState.isArchived` switches the More sheet to Restore / Delete forever | `SharedCostsSummaryScreen`, `SharedCostActionsSheet` |
| R7 Restore | `UnarchiveSharedCostUseCase` → `repository.unarchive` (`UPDATE … is_archived = 0`) | `commonMain`, `core:data`, `core:storage` |
| R8 Delete forever | existing `DeleteSharedCostUseCase` (removes split + linked record atomically), new dialog copy | `SharedCostsFlow`, strings |
| R9/R10 empty states | settled-empty states; loading skeleton until first emission | `SharedCostsArchivedScreen`, History |
| R11 export | `getAll()` returns archived too; CSV gets last column `archived` | `SqlDelightSharedCostRepository`, `SqlDelightImportExportRepository` |
| R12 Journal/Home rows | `ExpenseApp` observes `observeAllIncludingArchived()` for titles and deep links | `app/ExpenseApp.kt`, `SharedCostFeatureEntry` |

## New dependencies

No new dependency — SQLDelight, Compose and Koin already cover it.

## Current state

- `SharedCost.sq`: `selectAllSharedCosts` filters `is_archived = 0`; `archiveSharedCost` sets 1; no unarchive, no query for archived rows. `SharedCost.isArchived` exists and `SharedCostMapper` maps it.
- `SharedCostRepository`: `archive`, `observeAll()` (active only), `getAll()` (also active only — through the same query).
- Callers of `observeAll()`: `SharedCostFeatureEntry.kt:75` (History) and `ExpenseApp.kt:208` (Journal/Home link titles, deep-link preload). Caller of `getAll()`: `SqlDelightImportExportRepository.kt:83` (export).
- **Latent defects found by the survey:** (1) an archived split's linked Journal/Home row loses its title (`sharedCostNames` is built from the active-only stream) and tapping it finds no detail — contradicts "stays in Journal and Reports"; (2) export silently omits archived splits and has no archived column; (3) `feature:sync` and import do not touch shared costs.
- UI: `SharedCostsFlow` (steps `History | Input | Summary`, one `BackHandler`), `SharedCostsHistoryScreen` (`ProFlatHeader` + single trailing `ProButton`), `SharedCostActionsSheet` (Edit · Archive · Delete), archive confirm dialog already wired.

## Options

**Decision D1 — how the contract exposes archived rows**

| Criterion | A — one stream with all rows (`observeAllIncludingArchived`) + `unarchive`; UI filters | B — separate `observeArchived()` and `observeAll()` | C — minimum: `unarchive` only, archived list from `getAll()` once |
|-----------|-----------|-----------|-----------|
| Architecture fit | `commonMain` contract, one new method pair | two parallel streams | `getAll` is one-shot, not live |
| iOS compatibility | fine | fine | fine |
| Product principles | simple | simple | stale list, no live update |
| Blast radius | `ExpenseApp` switches stream (fixes R12) | `ExpenseApp` needs both streams | same |
| Risk / reversibility | low; no schema change | **two streams can emit out of step** → a split briefly in neither list (violates the atomicity rule) | list does not refresh after restore |
| Testability | one fake, derive lists | two fakes | cannot test live transitions |
| Effort | small | medium | smallest |

**Recommended: A.** One stream means archive and restore move a split between the two lists in a single emission — no frame where it is in neither or both, and no empty flash. `observeAll()` stays (active only) so nothing regresses. **Rejected:** B — out-of-step emissions; C — not live.

**Decision D2 — Undo toast:** A extend `ProToastHost` with optional `action` and `durationMillis` *(recommended)* · B a second toast component · C reuse the plain toast and drop Undo. A keeps one toast role; C breaks R3.

**Decision D3 — header icon:** A extract `ProHeaderIconButton(glyph, contentDescription)` and make `ProHeaderMenuButton` call it *(recommended)* · B copy the tile in `feature:sharedcost` (a second hand-built copy of a shared role — rejected by the shared-components rule).

## Chosen design

- **Module impact (dependency order):** `core:domain` none · `core:data` `SharedCostRepository` (+`unarchive`, +`observeAllIncludingArchived`, `getAll` doc) · `core:storage` `SharedCost.sq` (+2 queries), `SqlDelightSharedCostRepository`, `SqlDelightImportExportRepository` · `shared` (`Toast.kt`, `Motion.kt`, `FlatHeader.kt`, `Icons.kt` + `ic_archive.xml`) · `feature:sharedcost` (use case, DI, entry, flow, History, Archived screen, summary, sheet, strings en/th/my) · `app` (`ExpenseApp` stream).
- **Contracts:** `suspend fun unarchive(id): Result<Unit>`; `fun observeAllIncludingArchived(): Flow<List<SharedCost>>`; `getAll()` returns every row. `UnarchiveSharedCostUseCase(id)`.
- **Data:** no schema change; queries `selectEverySharedCost` and `unarchiveSharedCost`; amounts stay ×100. Export CSV header `id,title,total_cents,currency_code,participant_count,recorded_at,archived` (new column last, so older readers keep working).
- **Logic:** all in `commonMain` / SQL; the UI only derives `active = all.filter { !it.isArchived }` and `archived = …filter { isArchived }`, newest first.
- **UI architecture:** `SharedCostsFlow` adds `SharedCostStep.Archived` (saved with `rememberSaveable`) and a `fromArchived` fact derived from the viewed split's `isArchived`; the entry collects one `observeAllIncludingArchived()` (null until first emission = loading) and passes `history`, `archived`, `sharedCostDetails` (all rows). Undo callback holds the id for the toast's lifetime.
- **Platform seams and iOS:** none; `verifyIosCompat` runs (contract change).
- **Errors:** repository `Result.Failure` on archive/unarchive/delete → existing behaviour (no UI crash); the split stays where it is and the toast is not shown.
- **Security and privacy:** no new data, permission or network. Export gains one non-sensitive 0/1 column.

### Class relationships

```mermaid
classDiagram
  class SharedCostRepository {
    <<interface, changed>>
    +archive(id)
    +unarchive(id) NEW
    +observeAll() Flow
    +observeAllIncludingArchived() Flow NEW
    +getAll() all rows, changed
  }
  class SqlDelightSharedCostRepository { <<changed>> }
  class SharedCostQueries { <<generated, changed>> +selectEverySharedCost +unarchiveSharedCost }
  class ArchiveSharedCostUseCase
  class UnarchiveSharedCostUseCase { <<new>> }
  class SharedCostFeatureEntry { <<changed>> }
  class SharedCostsFlow { <<changed>> +Archived step }
  class SharedCostsHistoryScreen { <<changed>> }
  class SharedCostsArchivedScreen { <<new>> }
  class ProHeaderIconButton { <<extracted>> }
  class ProToastHost { <<changed>> +action +durationMillis }
  SqlDelightSharedCostRepository ..|> SharedCostRepository
  SqlDelightSharedCostRepository --> SharedCostQueries
  UnarchiveSharedCostUseCase --> SharedCostRepository
  ArchiveSharedCostUseCase --> SharedCostRepository
  SharedCostFeatureEntry --> SharedCostRepository
  SharedCostFeatureEntry --> UnarchiveSharedCostUseCase
  SharedCostFeatureEntry --> SharedCostsFlow
  SharedCostsFlow --> SharedCostsHistoryScreen
  SharedCostsFlow --> SharedCostsArchivedScreen
  SharedCostsHistoryScreen --> ProHeaderIconButton
  SharedCostsFlow --> ProToastHost
```

### Database schema

No schema change, no migration (`is_archived INTEGER NOT NULL DEFAULT 0` already exists on `shared_cost`).

```mermaid
erDiagram
  shared_cost ||--o| finance_record : "same id when recorded"
  shared_cost { text id PK "plus title, total_cents, currency_code, recorded_at" int is_archived "0 or 1, default 0" }
```

| Query | Statement |
|-------|-----------|
| `selectAllSharedCosts` (unchanged) | `… WHERE is_archived = 0 ORDER BY recorded_at DESC` |
| `selectEverySharedCost` (new) | `SELECT * FROM shared_cost ORDER BY recorded_at DESC` |
| `unarchiveSharedCost` (new) | `UPDATE shared_cost SET is_archived = 0 WHERE id = ?` |

## UX description

Goal: put a finished split away without losing it, and get it back in one or two taps. Entry: archive icon tile beside **New split**.

| Action | Where | What happens | Feedback | Reversible |
|--------|-------|--------------|----------|------------|
| Archive | split → More → Archive → confirm | split leaves History, linked record stays; returns to History (or the Journal/Home origin) | toast "Archived “title”" + Undo, 5 s | yes (Undo, or Restore later) |
| Open Archived | History header icon | Archived list | normal push motion | — |
| Open an archived split | Archived list row, or its Journal/Home row | read-only summary | — | — |
| Restore | archived summary → More → Restore | split returns to History at its date; back on the Archived list (History if it was the last archived) | toast "Restored “title”" | yes (archive again) |
| Delete forever | archived summary → More → Delete forever → confirm | split and its saved expense removed | list updates | **no** |

**Inert areas:** list rows only open the split (no swipe actions on the Archived list, so nothing is changed by a stray drag); the archive icon only navigates. **Accidental-action check:** a stray tap on Archive is confirmed by a dialog and undoable for 5 s; Delete forever is confirmed and says it cannot be undone. **Non-gesture alternative:** every action is a tap on a labelled control. Touch targets 48dp; the icon has the label "Archived splits".

## State matrix

| Screen | State | Condition |
|--------|-------|-----------|
| History | loading | stream has not emitted (`all == null`) |
| History | content | `active.isNotEmpty()` |
| History | empty | emitted and `active.isEmpty()` (existing copy; no archive hint, count stays silent) |
| Archived | loading | `all == null` |
| Archived | content | `archived.isNotEmpty()` |
| Archived | empty | emitted and `archived.isEmpty()` — "Nothing archived" |
| Archived summary | read-only | viewed split `isArchived` — More = Restore / Delete forever |
| Dialogs/toasts | confirm archive · confirm delete forever · undo toast · restored toast | user action |

| Transition | Before → trigger → after | Allowed while settling | Forbidden intermediate | Proving test |
|------------|--------------------------|------------------------|------------------------|--------------|
| T1 Archive | History/summary → confirm → History | previous list until the single emission; toast | split visible in neither list; **empty History while others are active** | `archive_movesSplitFromHistoryToArchived_noGap` |
| T2 Undo | History + toast → Undo → History | toast stays until dismissed | split in neither list | `undo_returnsSplit_atOriginalPosition` |
| T3 Open Archived | History → icon → Archived | loading skeleton | **"Nothing archived" before first emission** | `openArchived_showsLoadingThenContent` |
| T4 Restore | archived summary → Restore → Archived/History | summary kept until nav | **"Nothing archived" flash while other archived splits exist**; split in neither list | `restore_notLast_staysOnArchived`, `restore_last_returnsToHistory` |
| T5 Delete forever | summary → confirm → Archived | — | deleted split still listed after toast | `deleteForever_removesRowAndRecord` |
| T6 Deep link to archived | Journal row → summary | — | **blank summary** (detail missing) | `journalRowOfArchivedSplit_opensReadOnlySummary` |

**How the state model rules these out:** one `Flow` (`observeAllIncludingArchived`) is the single source; both lists are derived from the same emission, so archive/restore is one atomic list update. "Empty" is derived from an emitted list (`all != null`), never from the `null`/empty loading value (the existing pattern at `SharedCostFeatureEntry.kt:73`).

## Navigation stack

| Screen | Entered from | On-screen back | System back | `BackHandler` owner / order |
|--------|--------------|----------------|-------------|------------------------------|
| History | More → Shared Costs; Home tile (Split → New split) | More (existing) | same | `SharedCostsFlow` |
| Archived | History archive icon | History | History | `SharedCostsFlow` (step `Archived`) |
| Archived summary | Archived row | Archived | Archived | `SharedCostsFlow` |
| Archived summary (deep link) | Journal/Home row | origin (`onDeepLinkBack`) | origin | `SharedCostsFlow` |
| Sheets / dialogs | any | close the sheet/dialog first | same | the one `BackHandler`: sheet → dialog → step |

Root rule unchanged (tab → Home → exit). The flow lives in the overlay that the PIN lock already covers; nothing new draws above the lock.

## Shared components

| UI role | Component | Used on |
|---------|-----------|---------|
| Header (back tile, eyebrow, title, trailing) | `ProFlatHeader` (reuse) | History, Archived, archived summary |
| Header icon action | **`ProHeaderIconButton`** (extract from `ProHeaderMenuButton`; the menu button wraps it) | History (archive); More menu callers unchanged |
| List row | `SharedCostHistoryRow` (reuse) | History, Archived |
| Empty state | `EmptyStateContent` (reuse) | History, Archived |
| Primary button | `ProButton` Sm (reuse) | History header, empty states |
| Bottom sheet / dialog | `ProBottomSheetHost`, confirm dialog (reuse) | actions sheet, archive, delete forever |
| Toast with action | `ProToastHost` + optional action (extend) | Undo, Restored |

## Engineering trade-offs

| Decision | Options | Recommendation |
|----------|---------|----------------|
| Contract shape (D1) | all-rows stream · two streams · one-shot | all-rows stream — atomic list moves |
| Toast (D2) | extend · new component · drop Undo | extend; new token `undoToastDurationMillis = 5000` (default keeps 2.4 s) |
| Header icon (D3) | extract · copy | extract |
| `getAll()` meaning | all rows · keep active + new `getEvery()` | all rows: its only caller is export, which should contain everything |
| Export column | append last · insert | append last — compatible with positional readers |

## Impact analysis

| Changed symbol | Callers / consumers found | Effect · protection |
|----------------|---------------------------|---------------------|
| `SharedCostRepository.getAll` | `SqlDelightImportExportRepository:83` only | export now includes archived rows + column → repository/export test |
| `observeAllIncludingArchived` | new: `ExpenseApp:208`, `SharedCostFeatureEntry:75` | Journal/Home titles and deep links work for archived splits (R12) |
| `observeAll()` | none after the switch (kept, active only) | no regression |
| `ProHeaderMenuButton` | More-menu and other header callers | delegates to the new button; bounds test: same 44dp tile |
| `ProToastHost` | all screens | new params default to today's behaviour; existing baselines unchanged |
| History header | `SharedCostsHistoryScreen` baselines | History baselines change (icon tile) — re-recorded |
| Strings | `values`, `values-th`, `values-my` | new keys in all three |
| `feature:sync`, import | do not handle shared costs | none |
| iOS | `core:data`, `core:storage` commonMain | `verifyIosCompat` |

## Build plan

1. `core:data` contract + `core:storage` queries and repository (+ fakes/tests) → 2. export column → 3. `UnarchiveSharedCostUseCase` + DI → 4. `shared`: archive glyph, `ProHeaderIconButton`, toast action/duration → 5. strings en/th/my → 6. `SharedCostsArchivedScreen`, History header, summary/sheet variants, flow step + back handling → 7. entry and `ExpenseApp` stream → 8. previews, Roborazzi, state/nav tests → 9. `verifyAll`.

## Test plan

| Item | Test | Location |
|------|------|----------|
| R1/R7, C1, C2, C7 | use-case and repository tests: archive keeps record; unarchive; `observeAllIncludingArchived` moves a split between derived lists | `feature/sharedcost/commonTest`, `core/storage/androidUnitTest` |
| R11, C10 | export contains archived row with `archived=1` | `SqlDelightImportExportRepositoryTest` |
| T1–T6 | transition tests recording every emission; controllable-delay fake | `app/src/test` (state), flow tests |
| R4–R6, R9, R10, C3–C6, C9 | Roborazzi baselines, 11 states × light/dark | `app/src/test/screenshots` |
| Navigation rows | one back test per row (Archived, archived summary, deep link, sheet/dialog order) | `app/src/test` |
| Shared roles | bounds test: header icon tile = back tile (44dp); toast action | `app/src/test` |
| R12, C12 | Journal row of an archived split keeps title and opens summary | `app/src/test` |
| iOS | `verifyIosCompat` | gradle |

Cannot be tested in-session: real TalkBack, real device haptics, a device back-gesture.

## Risks and mitigations

| Risk | Mitigation |
|------|------------|
| `getAll()` meaning change surprises a future caller | KDoc on the contract; test |
| Header crowding at 200% font / 320dp (back tile + title + icon tile + New split) | stage 4 stress variants; trailing never shrinks, title wraps to 2 lines |
| Undo duration differs from other toasts | default unchanged; only archive passes 5 s |

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| Delete removes the linked record today | `SqlDelightSharedCostRepository.delete`, `shared_delete_body` |
| Splits are not imported or synced | grep of `feature:sync`, `SqlDelightImportExportRepository` |

## Open questions

| Question | Default |
|----------|---------|
| Restore reachable only from the archived summary (3 taps from History)? | Yes — as approved (Option E); a one-tap row action is a later enhancement |
| Archive confirm dialog stays? | Yes (existing, plus Undo) |

## As-built notes *(filled at stage 7)*
