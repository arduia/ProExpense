# TD-PRD-1 — Private, fast capture and money with people

> **Service:** product-wide (`core:domain`, `core:data`, `core:storage`, `feature:logging`, `feature:sharedcost`, `feature:loan`, `feature:notifications`, `feature:importexport`, `feature:sync`, `app`) · **Requirements:** REQ-PRD-1 R1–R28 (with R3a, R9a) · **Screens:** Home (03), Journal detail (06), Event detail (08), More (13), new People (18), On-device AI (19), Voice and receipt capture (20), widget (21)
> **Status:** ✅ Approved (stage 3, REQ-PRD-1 pipeline run)  *(→ ✅ Implemented)*

## Scope

REQ-PRD-1 is too large for one pull request: it adds a schedule engine, a person ledger, on-device
speech and text reading with a model download, a widget and local reminders. This design covers all of
it, so the data model and contracts are decided once, and splits delivery into **four phases, one PR
each**, in the order approved at BRN-PRD-1 (capture first, then People):

| Phase | PR content | Requirements |
|-------|------------|--------------|
| **A — Capture core** (this run) | Log again and Edit/Delete by swipe on Home Recent; Repeats (monthly, yearly) with the Due card, Log, Skip with undo, Stop; the budget banner at 80% / 100%; repeat rules in the grouped export (Drive sync and import of them move to phase C, decision D10) | R1, R3, R3a, R4, R5, R21 (banner), R23 (repeat rules), R24 (new cards) |
| B — On-device AI capture | Model download/update/remove screen, Voice and Scan, the drafts, the widget | R2, R6–R10, R9a, R24 (widget), R25–R28 |
| C — Money with people | Payer and settled participants on splits, settlements, person balance, People and Person detail, settle up, same-person check, share, event balances | R11–R17, R19, R20, R23 (people data) |
| D — Reminders | Local Reminders switch, scheduler, old-loan, due-date and budget notifications | R18, R21 (notification), R22 |

Phases B–D run as later pipeline runs from this approved design (each with its own stage 4 detail,
build, verification and manual audit). Their sections below fix the architecture and data model;
low-level choices that need a fresh library check are marked "confirm at phase start".

## Solution per requirement

| Requirement | Solution | Where (module · storage · component) |
|-------------|----------|---------------------------------------|
| R1 | No paywall code exists; a test guards that the new switches and screens have no gating | `app` test |
| R2 | No network client in phases A, C, D; phase B's only call is the user-started model download (Ktor, already in the project for sync) | `feature:logging` phase B |
| R3 | Swipe right on a Home Recent row → **Log again** → QuickLog opened with a draft copied from the record, dated now | `app` Home · `ProSwipeActionsRow` · existing `pendingDraftState` |
| R3a | Swipe left → **Edit** (existing `EditRecord` route) and **Delete** (confirm dialog → `FinanceRecordRepository.delete`); reveal-only anchored drag; TalkBack custom actions | `shared` `ui/design/ProSwipeActionsRow` (new, extracted) |
| R4 | `RepeatRule` per expense (monthly/yearly, anchor day, next due); Repeats in the entry's ⋯ menu (moved from the page by REQ-HIS-2 R13) + sheet; Log / Skip / Undo / Stop use cases | `core:domain` `RepeatRule`, `RepeatSchedule` · `core:data` `RepeatRuleRepository` · `core:storage` `repeat_rule` table · `feature:logging` use cases |
| R5 | Due card from `ObserveDueItemsUseCase`: rules with `next_due ≤ end of today`, oldest first, 3 rows + Show all | `feature:logging` · `app` `HomeDueCard` (on `ProSectionCard`) |
| R6–R8 | Speech → text → `CaptureParser` (rule-based, per language) → draft; receipt image → text → total/date parser → draft | phase B: `feature:logging` commonMain parsers + androidMain engines |
| R9, R9a, R25 | `CaptureAvailability` = model installed ∧ phone supported ∧ language supported; Home shows Voice/Scan, Turn on, or nothing | phase B |
| R10 | `AppWidgetProvider` with RemoteViews (two buttons, no data), shown only when available | phase B `app` |
| R11–R17 | `PersonLedger` (pure, commonMain) folds splits, loans and settlements into balances by person key; settlement table; alias answers | phase C |
| R18, R21, R22 | `ReminderPolicy` (pure) + daily local worker + `NotificationPoster` on a new local channel | phase D |
| R19, R20 | Summary text builder (pure) + Android share sheet; Event balances from `PersonLedger` filtered by event | phase C |
| R23 | Phase A: `repeat_rules.csv` in the grouped export. Phase C: import of the non-record files, the Drive sync of repeat rules and people data, one format version bump (D10) | `core:storage` export; sync payload in phase C |
| R24 | New Home cards, banner and screens render only inside the unlocked shell (existing `ShellGate`); the widget opens the app through the PIN | `app` |
| R26–R28 | Model manager: state machine + download worker + SHA-256 check + remove | phase B |

## New dependencies

**Phase A: no new dependency** — kotlinx-datetime (date maths), SQLDelight (storage), Compose foundation
1.9 from BOM 2025.08.00 (`AnchoredDraggableState`) and Koin already cover it.

Later phases (confirm the exact version at phase start, Step 2.5):

| Dependency · version | Phase | Why it is needed | Stability | Community support | Security | Market feedback |
|----------------------|-------|------------------|-----------|-------------------|----------|-----------------|
| `com.alphacephei:vosk-android` 0.3.4x (Apache-2.0) | B | Offline speech recognition with downloadable ~40–50 MB small models | Mature (since 2020), slow release cadence | Active project, many apps | Native lib; runs fully offline; model files verified by SHA-256 | Widely used for offline voice typing on Android |
| Tesseract OCR binding — `cz.adaptech.tesseract4android` 4.8.0 (JitPack) or a Maven Central build of Tesseract 5.5 (Apache-2.0) | B | Offline text reading of receipts with downloadable language data | Tesseract is very mature | Large community | Prefer the Maven Central artifact to avoid adding JitPack as a repository | Common choice for offline OCR; weaker than cloud OCR on crumpled receipts |
| `androidx.work:work-runtime-ktx` | B, D | Model download that survives process death; the daily reminder check | Stable Jetpack | Google-maintained | No network by itself | Standard |

Rejected for B: ML Kit text recognition — it is free and strong, but its download path runs through
Google Play services and it is not open source (product core 2, 3); the bundled variant adds ~4 MB per
script to the APK instead of a user-chosen download. Android's on-device `SpeechRecognizer` (API 31+)
— not available below Android 12 (minSdk is 24), and its language packs are managed outside the app.

## Current state

- **Storage:** SQLDelight + SQLCipher, one schema with no migration files — the v2 schema is pre-launch
  and tables are edited in place (precedent: commit "Reserve nullable wallet_id …"). Tables in
  `core/storage/src/commonMain/sqldelight/com/arduia/expense/storage/db/`: `finance_record`,
  `shared_cost` (participants as JSON, no payer, no settled state), `debt_record` (`is_settled`,
  `due_epoch_millis`), `event`, `category`, `app_meta`, sync bookkeeping tables.
- **Integrity** *(removed by TD-SYNC-4)***:** `finance_record.integrity_hash` covers the record's fields (`RecordIntegrity`, canonical
  form `v2`); adding a column to `finance_record` bumps it — avoided here.
- **Export:** `SqlDelightImportExportRepository` — grouped CSV export (records, events, debts,
  shared costs); import restores finance records only.
- **Drive sync:** carries the export file set (see TD-SYNC-1); the earlier monthly payload database was removed (TD-SYNC-2).
- **Home:** `HomeUiState` (`app/.../ui/preview/HandoffPreviewData.kt`) is assembled in
  `ExpenseApp.kt` from repository flows (no ViewModel); `HomeScreen.kt` is a `LazyColumn` with a header
  block (greeting, PIN banner, budget ring, week card, active event, quick access) and Recent day groups
  (`buildHomeDayGroups`, `RECENT_HOME_LIMIT = 8`). Rows are `HomeTransactionItem`.
- **Navigation:** Navigation 3 shell (`ShellRoute`: QuickLog, EditRecord, SharedCosts, Debt, …),
  `HomeTabBackHandler`, `ShellGate` (PIN). QuickLog accepts a prefilled draft (`pendingDraftState`).
- **Swipe:** `SwipeToDismissBox` is used once (`SharedCostsHistoryScreen`, swipe-left delete with
  confirm) — it dismisses, it does not reveal-and-hold.
- **Notifications:** `feature:notifications` is FCM-only (`NotificationPoster`, channels, permission).
- **Libraries present:** kotlinx-datetime 0.6.2, Ktor 3.5 (OkHttp engine, sync), Koin 4.1, Compose BOM
  2025.08.00, Navigation 3 1.0.1.

## Options

Decisions that matter: (1) where a repeating bill lives, (2) how the Due list is produced, (3) the swipe
component, (4) the delivery shape.

| Criterion | Option A — `repeat_rule` table + derived Due list (recommended) | Option B — repeat columns on `finance_record` + generated future records | Option C — minimum: Due list from "same note last month" heuristics |
|-----------|-------------------|-------------------|-----------------------------------------|
| Architecture fit | New contract in `core:data`, logic in `commonMain` | Touches the most shared table and its integrity hash | Logic only, no data |
| iOS compatibility | Pure Kotlin + SQLDelight | Same | Same |
| Product principles | Nothing added without the user (R4) | Generated records break "nothing added without the user" | Guesses; wrong bills appear |
| Blast radius | One new table; `finance_record` untouched | Every record reader, integrity v3, export, sync | None |
| Risk and reversibility | Drop the table to remove | Hard to undo generated rows | Low risk, low value |
| Testability | Pure schedule maths + repository round trip | Harder (generated rows) | Fuzzy |
| Effort and size | Medium | Large | Small, fails R4 |

**Recommended:** Option A — keeps `finance_record` and its integrity checksum unchanged and keeps every
entry a user action.
**Rejected:** B — writes money rows the user did not confirm; C — does not meet R4.

Swipe component: **extract `ProSwipeActionsRow`** on `AnchoredDraggableState` (anchors: start-revealed,
closed, end-revealed) instead of `SwipeToDismissBox`, which only dismisses. Delivery: **four PRs**
(above) instead of one, so each can be reviewed and audited on its own.

## Chosen design

- **Module impact** (dependency order, phase A): `core:domain` (`RepeatRule`, `RepeatFrequency`,
  `RepeatSchedule`, `DueItem`, `BudgetAlert`) → `core:data` (`RepeatRuleRepository`) → `core:storage`
  (`RepeatRule.sq`, `SqlDelightRepeatRuleRepository`, export, sync payload) → `feature:logging`
  (`SetRepeatUseCase`, `ObserveDueItemsUseCase`, `SkipDueUseCase`, `UndoSkipUseCase`,
  `MarkDueLoggedUseCase`, `StopRepeatUseCase`, Koin module) → `shared` `ui/design`
  (`ProSectionCard`, `ProSwipeActionsRow`) → `app` (Home Due card, budget banner, Recent swipe, delete
  dialog, Journal detail Repeats row and sheet, wiring in `ExpenseApp.kt`).
- **Contracts:**
  ```kotlin
  interface RepeatRuleRepository {
      fun observeActive(): Flow<List<RepeatRule>>
      suspend fun getForRecord(recordId: RecordId): Result<RepeatRule?>
      suspend fun upsert(rule: RepeatRule): Result<Unit>
      suspend fun setNextDue(id: RepeatRuleId, nextDueEpochDay: Long): Result<Unit>
      suspend fun stop(id: RepeatRuleId): Result<Unit>
  }
  ```
- **Data:** see Database schema. Amounts ×100 with the currency code, as `finance_record`.
- **Logic** (all `commonMain`, pure):
  - `RepeatSchedule.next(frequency, anchorDay, anchorMonth, after: LocalDate)` — monthly: same day, or
    the month's last day when shorter (Jan 31 → Feb 28/29 → Mar 31); yearly: same month/day, Feb 29 →
    Feb 28 in non-leap years.
  - `DueItems.from(rules, today)` — one item per active rule whose `nextDue ≤ today`, sorted by
    `nextDue` then rule id; `overdue = nextDue < today`.
  - Log: QuickLog prefilled with the rule's amount, currency, category, note and `recordedAt` = due date;
    on save the handoff carries the rule id → `MarkDueLoggedUseCase` advances `nextDue` from the logged
    due date (not from today), so a bill two months late shows its next missed date.
  - Skip: advance `nextDue` the same way; Undo restores the previous value (kept by the caller for the
    snackbar's lifetime).
  - `BudgetAlert.from(percentUsed)`: `< 80` none, `80–99` warning, `≥ 100` used up (R21).
- **UI architecture:** keep the current pattern — `ExpenseApp.kt` collects flows and builds
  `HomeUiState`; new fields `dueItems: List<HomeDueItem>?` (null = not loaded), `dueTotalCount`,
  `budgetAlert`. Content composables stay stateless with previews per state. Home placement as the
  design report (V3): banner → ring → capture row (phase B) → Due card → week → active event → People
  card (phase C) → quick access → Recent.
- **Platform seams and iOS:** none new in phase A (pure Kotlin + SQLDelight); phase B adds
  `expect`/`actual` seams for the speech and OCR engines (iOS actuals `TODO()` per the iOS plan).
- **Errors and edge handling:** repository failures keep the previous Due list and log a non-personal
  error; deleting the source record stops its rule in the same transaction (stage 4 decision D9; the delete dialog says so); amount
  limit 999,999,999.99 enforced by `Money`; Delete failure shows the existing error toast and keeps the
  row.
- **Security and privacy:** no network, no new permission in phase A; repeat rules live in the
  encrypted database; nothing new is logged; new cards hidden while locked.

### UX description (phase A)

Goal: put the money in within seconds and never lose a bill. Entry points: Home Recent rows, the Due
card, Journal detail.

| Action | Where | What happens | Feedback | Reversible |
|--------|-------|--------------|----------|------------|
| Swipe right | Home Recent row | reveals **Log again** (112dp) | row slides; haptic tick at the threshold | release before threshold → snaps back |
| Tap Log again | revealed action | QuickLog with a copy dated now | sheet opens | Cancel discards |
| Swipe left | Home Recent row | reveals **Edit** and **Delete** (2 × 88dp) | row slides | snaps back |
| Tap Delete | revealed action | confirm dialog | dialog | Cancel; after confirm, no undo (as Shared costs) |
| Tap row | Home Recent row | opens detail (unchanged) | ripple | back |
| Log | Due row | QuickLog prefilled with the due date | sheet | Cancel adds nothing |
| Swipe left → **Skip this time** | Due row (same `ProSwipeActionsRow`) | row removed | snackbar "… skipped for <date>" + **Undo** (5 s) | Undo |
| Repeats | Journal detail | sheet Off / Monthly / Yearly, next date, **Stop repeating** | check mark | choose Off |

Inert areas: the Due card body and the banner do not react to drags; only the named controls change
data. Accidental-action check: a stray swipe only reveals actions; a stray tap on Delete only opens the
dialog; Log and Log again only open a draft. Non-gesture alternative: TalkBack custom actions "Log
again", "Edit", "Delete" on each Recent row. One row open at a time; scrolling or tapping elsewhere
closes it; back closes it before leaving Home.

### Class relationships

```mermaid
classDiagram
  class RepeatRule {
    <<new · core:domain>>
    +id: RepeatRuleId
    +sourceRecordId: RecordId?
    +money: Money
    +categoryId: CategoryId
    +note: String?
    +frequency: RepeatFrequency
    +anchorDay: Int
    +anchorMonth: Int?
    +nextDueEpochDay: Long
    +isActive: Boolean
  }
  class RepeatSchedule {
    <<new · core:domain · pure>>
    +next(frequency, anchorDay, anchorMonth, after) LocalDate
  }
  class DueItem {
    <<new · core:domain>>
    +rule: RepeatRule
    +dueDate: LocalDate
    +overdue: Boolean
  }
  class RepeatRuleRepository {
    <<interface · new · core:data>>
  }
  class SqlDelightRepeatRuleRepository {
    <<new · core:storage>>
  }
  class ObserveDueItemsUseCase { <<new · feature:logging>> }
  class SetRepeatUseCase { <<new · feature:logging>> }
  class SkipDueUseCase { <<new · feature:logging>> }
  class MarkDueLoggedUseCase { <<new · feature:logging>> }
  class StopRepeatUseCase { <<new · feature:logging>> }
  class FinanceRecordRepository { <<interface · existing>> }
  class HomeUiState { <<changed · app>> +dueItems +dueTotalCount +budgetAlert }
  class ExpenseApp { <<changed · app>> }
  class HomeDueCard { <<new · app>> }
  class ProSectionCard { <<new · shared ui/design (extracted)>> }
  class ProSwipeActionsRow { <<new · shared ui/design (extracted)>> }
  class LoggedExpenseHandoff { <<changed · feature:logging>> +repeatRuleId }

  RepeatRuleRepository <|.. SqlDelightRepeatRuleRepository
  ObserveDueItemsUseCase --> RepeatRuleRepository
  ObserveDueItemsUseCase --> RepeatSchedule
  SetRepeatUseCase --> RepeatRuleRepository
  SetRepeatUseCase --> FinanceRecordRepository
  SkipDueUseCase --> RepeatRuleRepository
  MarkDueLoggedUseCase --> RepeatRuleRepository
  StopRepeatUseCase --> RepeatRuleRepository
  DueItem --> RepeatRule
  ExpenseApp --> ObserveDueItemsUseCase
  ExpenseApp --> HomeUiState
  HomeDueCard --> ProSectionCard
  ExpenseApp --> LoggedExpenseHandoff
```

### Database schema

```mermaid
erDiagram
  finance_record ||--o| repeat_rule : "source of (optional)"
  category ||--o{ repeat_rule : "category"
  repeat_rule {
    TEXT id PK
    TEXT source_record_id "nullable"
    INTEGER amount_cents
    TEXT currency_code
    TEXT category_id
    TEXT note
    INTEGER frequency
    INTEGER anchor_day
    INTEGER anchor_month "nullable"
    INTEGER next_due_epoch_day
    INTEGER is_active
    INTEGER updated_at
    INTEGER dirty
    INTEGER last_synced_at "nullable"
  }
```

| Table · column | Type | Null | Default | Key / index | Note |
|----------------|------|------|---------|-------------|------|
| `repeat_rule.id` | TEXT | no | — | PK | UUID |
| `source_record_id` | TEXT | yes | — | index | The expense Repeats was set on; no FK (record may be deleted) |
| `amount_cents` | INTEGER | no | — | | ×100, ≤ 99,999,999,999 |
| `currency_code` | TEXT | no | — | | ISO 4217 |
| `category_id` | TEXT | no | — | | |
| `note` | TEXT | yes | — | | ≤ 500 (as records) |
| `frequency` | INTEGER | no | — | | explicit codes MONTHLY=1, YEARLY=2 (never `.ordinal`) |
| `anchor_day` | INTEGER | no | — | | 1–31 |
| `anchor_month` | INTEGER | yes | — | | 1–12, yearly only |
| `next_due_epoch_day` | INTEGER | no | — | index (active, next_due) | local date as epoch day |
| `is_active` | INTEGER | no | 1 | | Stop → 0 |
| `updated_at` | INTEGER | no | — | | |
| `dirty` / `last_synced_at` | INTEGER | no / yes | 1 / — | | Drive sync bookkeeping, same rule as `finance_record` |

**Migration:** none — the v2 schema is pre-launch and has no migration files; the table is added to the
schema (`RepeatRule.sq`). If v2 has shipped by the time phase A merges, a `1.sqm` migration creating the
table is added instead (decision recorded at stage 5). `finance_record` and its integrity hash are
unchanged. Export: grouped export gains `repeat_rules.csv`; the sync payload gains a `sync_repeat_rule`
table and its format version is bumped in phase C (D10: the sync payload is one file per calendar month of finance records, and repeat rules belong to no month, so they need their own sync file and conflict rule, designed with the people data); an older payload without it imports with no rules.

**Phases B–D (fixed here, detailed in their runs):** B adds `ai_model` state (installed version,
SHA-256, size, path) in `app_meta`-style storage; C adds `shared_cost.payer_participant_id TEXT NULL`
(null = the user), `shared_cost.settled_participant_ids_json TEXT NOT NULL DEFAULT '[]'`, a `settlement`
table (id, person_key, amount_cents, currency_code, recorded_at, note) with allocations computed by
`PersonLedger`, and a `person_alias` table for same-person answers; D stores the Reminders switch and
the last-sent markers in `app_meta`.

### Navigation stack

| Screen | Entry | On-screen back | System back | `BackHandler` owner (order) | PIN |
|--------|-------|----------------|-------------|------------------------------|-----|
| Home with a row revealed | swipe | — | closes the row | `ProSwipeActionsRow` (composed inside Home, after `HomeTabBackHandler`, enabled only while open) | under `ShellGate` |
| Recent delete dialog | Delete | Cancel → Home | dismisses dialog | dialog | under `ShellGate` |
| QuickLog (Log again / Log due) | swipe action, Due Log | → Home | → Home | existing QuickLog route | under `ShellGate` |
| Journal detail → Repeats sheet | Repeats in the ⋯ menu | sheet → detail | sheet first, then detail | `ProBottomSheetHost` | under `ShellGate` |
| Home | tab | — | exits (tab → Home → exit, unchanged) | `HomeTabBackHandler` | under `ShellGate` |

### Shared components

| Role | Component | Decision | Used by |
|------|-----------|----------|---------|
| Section card with eyebrow + trailing count/action | `ProSectionCard` | **extract** from Home card code | Home Due (A), Home People (C), People totals (C) |
| Row with reveal-on-swipe actions | `ProSwipeActionsRow` | **new** in `ui/design` (anchored drag, start/end actions, no auto-dismiss, a11y actions) | Home Recent and Due rows (A); Shared costs history may adopt later |
| Transaction / due row | `ProTransactionRow` family | reuse | Due, Recent |
| Banner | `ProAlertBanner` (warning, danger tones; new, D12 — `NoticeBanner` has no tones) | new in `ui/design` | budget banner |
| Snackbar with action | existing action toast | reuse | Skip undo |
| Bottom sheet | `ProBottomSheetHost(visible = …)` | reuse | Repeats sheet |
| Confirm dialog | existing delete-confirm dialog pattern | reuse | Recent delete |

### State matrix (phase A)

| Screen | State | Condition |
|--------|-------|-----------|
| Home | no Due card | `dueItems != null && dueItems.isEmpty()` |
| Home | Due card ≤ 3 | `dueItems.size in 1..3` |
| Home | Due collapsed | `dueTotalCount > 3` → 3 rows + Show all (n) |
| Home | Due loading | `dueItems == null` → card not drawn, nothing else shifts |
| Home | banner warning / used up / none | `budgetAlert` from `percentUsed` (only when `budgetLoaded`) |
| Home | row revealed start / end / closed | `ProSwipeActionsRow` anchor |
| Home | delete dialog | `pendingDeleteId != null` |
| Journal detail | Repeats Off / Monthly / Yearly | rule for the record, `isActive` |

| Transition | Before | Allowed while settling | After | Forbidden | Test |
|------------|--------|------------------------|-------|-----------|------|
| Skip due item | n items | item hidden locally at once, others kept | n−1 items (card gone only if 0) | card hidden then re-shown; full list re-loading flash | `HomeDueTransitionsTest.skip` (records every emission) |
| Undo skip | n−1 | — | n, item in date order | duplicate row | `HomeDueTransitionsTest.undo` |
| Log due → Save | n | QuickLog on top | item gone, record in Recent | item in Due and Recent together | `HomeDueTransitionsTest.logged` |
| Delete confirmed | rows | row kept until delete settles | row removed | "no entries" while others exist | `HomeRecentDeleteTest` |
| Set Repeats Monthly | Off | sheet closing | Monthly + next date | Off shown after choosing | `RepeatsSheetTest` |
| Budget crosses 80% | none | — | warning banner | banner before `budgetLoaded` | `BudgetAlertTest` |

The model rules them out because `dueItems` is null while loading (never `emptyList()`), the Due list is
derived from the repository's settled emission plus a local "hidden ids" set for optimistic skip, and
Recent removal waits for the delete result.

### Engineering trade-offs

| Decision | Options | Cost | Recommendation |
|----------|---------|------|----------------|
| Where a repeat lives | separate table / columns on `finance_record` | table: one more contract; columns: integrity v3 and every reader | separate table |
| Due on missed months | one item per rule (oldest date) / one item per missed date | per rule is simpler, advances one step per Log/Skip | one item per rule; next missed date appears after |
| Home state owner | keep `ExpenseApp` assembly / introduce `HomeViewModel` now | VM is a large refactor of an 1,126-line file | keep the pattern for phase A; flag the refactor separately |
| Swipe implementation | `SwipeToDismissBox` / `AnchoredDraggableState` | dismiss-only vs reveal-and-hold | `AnchoredDraggableState` in a shared component |
| Skip undo storage | remember previous `nextDue` in UI / skip log table | table adds data for a 5 s window | UI-held previous value |
| Schema change | edit in place (pre-launch) / migration file | migration needs a version bump | edit in place; migration only if v2 has shipped |
| Delivery | one PR / four PRs | one PR is unreviewable | four PRs |
| Phase B OCR | Tesseract (open) / ML Kit (Play services) | ML Kit better accuracy, not open, Play-dependent | Tesseract, confirm at phase B |
| Phase B speech | Vosk / platform on-device recognizer | platform needs API 31+ and system packs | Vosk |
| Phase B widget | RemoteViews / Glance | Glance adds a dependency for two buttons | RemoteViews |

## As built — phase B (on-device AI capture)

Branch `feature/prd-1-phase-b-ai-capture`, stacked on phase A. Engines and data flow:

| Part | As built | Where |
|------|----------|-------|
| Rules (pure, iOS-ready) | `VoiceCaptureParser`, `ReceiptTextParser`, `CategoryKeywords`, `CaptureSession` (heard/read text → `CaptureStep`), `AiModelStatus` + `aiModelStatus()` + `captureAvailability()` | `feature:logging` commonMain `capture/` |
| Model catalog | `ai-model-catalog.json` asset (version, files, size, SHA-256, update manifest URL); shipped **unconfigured** until the maintainer runs `scripts/ai-model/build-model-release.sh` — an unconfigured catalog reads as "not available", so Voice/Scan stay hidden (D19) | `feature:logging` androidMain assets |
| Download | `ModelDownloadWorker` (WorkManager, unique work, Wi-Fi only by default) → `ModelDownloader` streams each file into `<version>.part/`, checks SHA-256 while streaming, unzips with a zip-slip guard, renames the folder only when every file matches; any failure or cancel deletes the part and keeps the installed version | androidMain `capture/android/` |
| State | `ModelStore` (SharedPreferences `ai_model`: installed version/size, Wi-Fi only) + files in `noBackupFilesDir/ai-model/<version>`; `AiModelManager` combines it with the work status; the update check is a user action only | androidMain |
| Speech | Vosk 0.3.75 (`vosk-android`, Maven Central), 16 kHz, ends on Stop / final result / 8 s silence; audio and text stay in memory | `VoskSpeechCapture` |
| OCR | Tesseract4Android 4.9.0 (JitPack, `exclusiveContent` to its group only, D18), photo decoded ≤ 2400 px with EXIF rotation | `TesseractReceiptReader` |
| Capture UI | `CaptureHost` (permission, camera `TakePicture` into `cache/capture/`, engines, save via `LogExpenseUseCase`, Edit → Quick log prefill, Split → shared-cost `SplitPrefill`), `CaptureSheetContent` (Listening, Reading, Not caught, Mic off, Unreadable, Draft) | androidMain `capture/ui/` |
| On-device AI screen | `OnDeviceAiScreen` (stateless) + `OnDeviceAiRoute` (manager wiring); More row and shell route `on-device-ai` | androidMain + `app` |
| Home | `HomeCaptureRow` between the budget card and Due: Voice + Scan, **Turn on Voice & Scan · size**, or nothing; nothing until the status is known | `app` |
| Widget | `CaptureWidget` (RemoteViews, two buttons, no amounts); provider disabled in the manifest and enabled once the model is ready, never disabled again; taps open `MainActivity` with an extra, handled only after unlock (R24); no model → On-device AI (D28) | `app` |
| Permissions | `INTERNET`, `ACCESS_NETWORK_STATE`, `RECORD_AUDIO` (feature:logging manifest); no camera or storage permission (camera via intent, Keep photo via MediaStore on Android 10+) | |
| Dependencies | `vosk-android` 0.3.75 (+ JNA), `tesseract4android` 4.9.0, `androidx.work:work-runtime-ktx` 2.11.2; native libraries add about 26 MB of AARs before ABI splits | `gradle/libs.versions.toml` |

Navigation: the capture sheet sits over Home (back closes it); On-device AI is a More sub-screen
(back → More hub) and a shell route from Home/widget (back → Home). Shared components: `ProAlertBanner`
gained `ProAlertTone.Info` and a null action; new glyphs Mic, Camera, Download, People.

## As built — phase C (money with people)

- **Ledger in `core:domain`** (`PersonKey`, `Settlement`, `PersonAlias`, `SimilarName`, `PersonLedger`): pure, shared with iOS. Payer unset = the user; archived splits and settled loans are closed at read time, so no data migration is needed for R12's defaults.
- **Storage:** `shared_cost` gained `payer_participant_id`, `settled_participant_ids_json`, `event_id`; new tables `settlement` and `person_alias` (pre-launch schema edited in place). Clear shared data also clears settlements and aliases.
- **Use cases in `feature:loan`:** `ObservePeopleUseCase` (combines four flows; emits only when all have loaded), `RecordSettlementUseCase`, `AnswerSamePersonUseCase`, `PersonSummary`.
- **UI:** People list and Person detail (settle, same-person and share sheets) in `feature:loan`; the app wires the Home People card, the More row and the `People` shell route, and feeds event balances into `feature:eventbudget` (features still do not depend on each other).
- **Splits:** the split form picks the payer and who has paid back; editing keeps participant ids by position.
- **Export/import:** four extra files in the zip; the importer restores them (`ImportPeopleDataUseCase`).
- **Decisions and gaps (flagged at the audit):** short-name edit-distance limit 1; same-person prompt on People, not the loan form; settlements dated now; **Drive sync does not carry people data** (the sync engine moves finance records only); no format version bump; choosing an event inside the split form is not built (the field and the Event balances exist).

## As built — phase D (local reminders)

- **Pure policy in `feature:notifications` commonMain:** `ReminderPolicy.due` (loan 30-day and due-today triggers, budget 80%/100% per month) and `RemindersController` (switch, scheduler and sent markers behind interfaces). Sent markers are what keeps "one per trigger".
- **Android:** `SharedPrefsReminderStore` (switch and markers in app-private preferences, readable without DI), `ReminderWorker` and `WorkManagerReminderScheduler` in the app (daily `PeriodicWorkRequest`), notifications posted through the existing `NotificationPoster` on the reminders and budget channels with fixed text only.
- **More:** a Reminders switch next to Notifications; on Android 13+ it asks for the notification permission and returns to off with an explanation if denied.
- **Decisions and gaps (flagged at the audit):** the switch and markers live in SharedPreferences, not `app_meta`, so the worker can read them without the database being open; the check runs once a day at a system-chosen time (WorkManager), not at a fixed hour; the due-today nudge is a notification only, the People card shows loan age only.

## Impact analysis

| Changed | Callers / consumers | Must not regress | Protection |
|---------|---------------------|------------------|------------|
| `HomeUiState` (+3 fields with defaults) | `HomeScreen`, `HomeShell`, previews, Roborazzi Home tests | every existing Home baseline | defaults keep old previews identical; baselines re-recorded only where the new card shows |
| Home Recent rows wrapped in `ProSwipeActionsRow` | `HomeScreen` Recent, Home tests | row tap opens detail; vertical scroll | test: tap and vertical drag do not reveal |
| `LoggedExpenseHandoff` (+`repeatRuleId: String? = null`) | `QuickLogFlow`, `ExpenseApp.onExpenseSaved` | normal saves | default null |
| Grouped export (+`repeat_rules.csv`) | export screen, `SqlDelightImportExportRepositoryTest` | existing CSV files | file added, others unchanged |
| Sync payload (+table, version bump) — phase C (D10) | `feature:sync` push/pull | existing records sync | older payload without the table still imports |
| `ProSectionCard` extraction | Home cards that currently hand-build the header | their baselines | pixel-identical extraction checked by Roborazzi |
| Product docs | PRD, philosophy (product core) | — | updated in phase A's PR as REQ-PRD-1 lists |

## Build plan (phase A)

1. `core:domain`: `RepeatRule`, `RepeatFrequency`, `RepeatSchedule`, `DueItems`, `BudgetAlert` + tests.
2. `core:data`: `RepeatRuleRepository`.
3. `core:storage`: `RepeatRule.sq`, repository, export + round-trip tests (sync payload in phase C, D10).
4. `feature:logging`: use cases + Koin + tests (fake repository with controllable delay).
5. `shared` `ui/design`: `ProSectionCard`, `ProSwipeActionsRow` + previews + bounds tests.
6. `app`: Due card, banner, Recent swipe + delete dialog, Journal detail Repeats, wiring, strings
   (en + existing locales fallback), previews, Roborazzi baselines, transition tests.
7. Docs: PRD and philosophy product-core updates, user stories touched (US-LOG, US-HOME).

## Test plan

| Item | Test | Type · location |
|------|------|-----------------|
| R3, C10 | Log again copies amount/category/note, dates now, original unchanged | app JVM + Compose UI test |
| R3a, C10a, C10b | reveal-only swipe, snap-back below threshold, delete confirm, TalkBack actions | `ProSwipeActionsRowTest` (bounds, semantics) + Home test |
| R4 | month-end rule (Jan 31 → Feb 28/29), yearly Feb 29, Log advances from due date, Skip/Undo, Stop | `RepeatScheduleTest`, use-case tests (commonTest) |
| R5 | ≤ 3 rows + Show all (n); oldest first; overdue label | `DueItemsTest` + Roborazzi |
| R21 (banner) | <80 none, 80–99 warning, ≥100 used up, nothing before `budgetLoaded` | `BudgetAlertTest` + Roborazzi |
| R23 (rules) | export CSV columns (phase A); sync payload round trip and older payload import (phase C) | storage tests |
| R24 | new cards absent while locked | shell test |
| State matrix | every transition row above records every emission | `HomeDueTransitionsTest`, `HomeRecentDeleteTest`, `RepeatsSheetTest` |
| Navigation | back closes revealed row, then exits per root rule; sheet before detail | Compose UI tests |
| Shared roles | Due card header vs existing card header; Recent row height with and without swipe wrapper | bounds tests |
| Required verification | `./gradlew verifyAll`, Roborazzi per state light/dark + 200% font for Home | CI groups |

## Risks and mitigations

| Risk | Mitigation |
|------|------------|
| v2 ships before phase A merges (schema in place no longer allowed) | add a `1.sqm` migration at stage 5; decided then and logged |
| Swipe conflicts with vertical scroll | anchored drag only on horizontal axis with a touch-slop threshold; tested |
| Home grows long | Due ≤ 3 rows, People ≤ 3 rows; Home is lazy |
| Phase B models misread receipts | always a draft the user confirms (R8) |
| Phase B model hosting | public, versioned release assets with SHA-256 pinned in the app; no own server |

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| v2 schema is pre-launch; tables edited in place | `core/storage` has no `.sqm` files; commit d4e77d5b message |
| Home state stays assembled in `ExpenseApp.kt` | current code; no Home ViewModel exists |
| Compose foundation 1.9 has stable `AnchoredDraggableState` | Compose BOM 2025.08.00 in `gradle/libs.versions.toml` |
| Vosk and Tesseract are Apache-2.0 and work offline | project sites and Maven/JitPack listings (Step 2.5 web check) |
| Model size example 48 MB | REQ-PRD-1 open question; Vosk small model ~40–50 MB + Tesseract language data |

## Open questions (defaults are the recommendation)

| Question | Default |
|----------|---------|
| Q1 Deliver in four PRs, this run building phase A only? | Yes — phases B, C, D follow as their own runs from this TD |
| Q2 Missed months: one Due item per rule or per missed date? | One per rule; the next missed date appears after Log or Skip |
| Q3 Home ViewModel refactor now? | No — keep the current assembly; suggest a separate task |
| Q4 Where does **Skip this time** sit on a Due row? | Swipe left reveals it, like the Recent rows (the requester chose swipe over menus); **Log** stays the one visible action; TalkBack action "Skip this time" |
| Q5 Undo window | 5 seconds, the existing toast duration |
| Q6 Model hosting (phase B) | The project's public GitHub release assets, SHA-256 pinned in the app |
| Q7 OCR engine (phase B) | Tesseract from Maven Central; confirm at phase B start |
