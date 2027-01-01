# TD-PRD-3 — Friends: a saved friend record, linked from splits, loans and settlements

> **Service:** product-wide · **Requirement:** [REQ-PRD-3](../../product_requirements/product/REQ-PRD-3.md) R1–R16, C1–C19 · **Screens:** Friends list, Friend detail, New friend sheet, Edit friend, picture picker, Record a loan, New split, Home card · **Status:** 📝 Proposed

## Scope

Build the friend record (name, picture, phone, email, note), link every split participant, loan and
settlement to it, move today's name-based data onto it, add the quick-add sheet (approved option B),
the Edit form, the picture picker and the friend field in loans and splits, rename People to Friends,
and carry friends through export, import and Drive sync (photos excluded from sync). List and detail
keep their layout.

## Current state

| Area | As built (file) |
|------|-----------------|
| Person identity | `PersonKey.of(name)` — lower-cased, trimmed, single-spaced name (`core/domain/.../PersonKey.kt`) |
| Ledger | `PersonLedger.build(splits, debts, settlements, canonicalMap)` groups items by key, one `PersonBalance` per key and currency (`PersonLedger.kt`) |
| Loans | `debt_record.person_name TEXT` (`Debt.sq`); `Debt.personName` (`Debt.kt`) |
| Splits | `shared_cost.participants_json` → `List<Participant(id, name)>` (`SharedCost.sq`, `SharedCostMapper.kt`) |
| Settlements | `settlement.person_key` = name key (`Settlement.sq`) |
| Same person | `person_alias(key_a, key_b, is_same_person)`; `SimilarName`; `ObservePeopleUseCase` (`feature/loan/.../PeopleUseCases.kt`) |
| UI | `PeopleScreen`, `PersonDetailScreen`, `PeopleFeatureEntry` (overlay `ShellRoute.People` in `app/.../ExpenseApp.kt`, opened from Home card, More); `HomePeopleCard`; loan form person field (`DebtFeatureEntry`); split participants (`SharedCostsInputScreen`, `SharedCostsEditPersonSheet`) |
| Avatars | hand-built initials in `PersonRow`, `DebtAvatar` (`DebtListScreen.kt`), `HomePeopleCard`, numbered circles in splits |
| Schema | SQLDelight + SQLCipher, **no `.sqm` migrations** — the v2 schema is pre-launch and edited in place (TD-PRD-1, "Migration") |
| Export / sync | `ImportZipReader.FORMAT_VERSION = 2`, `PeopleCsv.kt`; sync is one file per table with row stamps and tombstones (`SqlDelightSyncDataRepository`, `SyncEngine.FORMAT_VERSION = 2`) |

## Technical challenges

1. **Linking without breaking what reads names.** Ledger, nudges, share text, CSV, sync and the loan form all read the name today.
2. **Moving existing data.** Records, same-person answers and settlements keyed by name must land on one friend each, with balances unchanged — also for old backups and records arriving from an older device through sync.
3. **Storing photos privately.** Photos are other people's faces; the app promises encrypted storage behind the PIN.
4. **Friend logic shared by two features.** Loans (`feature:loan`) and splits (`feature:sharedcost`) both pick friends; a feature may not depend on another.
5. **Turning a picked photo into a small square** without a new image library, off the main thread.

## Options

### Challenge 1 — linking

| Option | Idea | Good | Watch out |
|--------|------|------|-----------|
| **A. Friend table + `friend_id` beside the name** *(recommended)* | New `friend` table; `debt_record.friend_id`, `Participant.friendId` (in the JSON), `settlement.friend_id`; the name stays on the record as written | Rename is one row; old readers still see a name; export/sync stay readable by older formats | Two sources for the display name: the UI reads the friend's name, the stored name is only a fallback |
| B. Friend keyed by today's name key | Keep keys; profile table by key | Smallest change | Rename must rewrite every record and alias; two friends can't share a spelling variant |
| C. Replace names by ids | Drop `person_name`, names only on `friend` | Cleanest model | Breaks every name reader, export compatibility and sync with older phones in one step |

Scores: A fits architecture, iOS and reversibility best (additive columns); B is cheapest but fails R5 (rename) cleanly; C has the largest blast radius. **A.**

### Challenge 2 — moving the data

| Option | Idea | Watch out |
|--------|------|-----------|
| **A. Idempotent linker** *(recommended)* | `FriendLinker.link()` runs at launch, after import and after a sync merge: every record with `friend_id` null gets the friend whose key matches (after same-person answers), creating it if needed — one transaction | Runs often: must be cheap (indexed `friend_id IS NULL` query) |
| B. One-time migration step | A versioned migration | The schema has no migration path (pre-launch); old backups and older-device sync rows would still arrive unlinked |

### Challenge 3 — photos

| Option | Idea | Watch out |
|--------|------|-----------|
| **A. JPEG blob in its own table in the encrypted database** *(recommended)* | `friend_photo(friend_id, jpeg BLOB, updated_at)`; ≤ ~60 KB each | DB grows ~60 KB per photo; read off the main thread |
| B. Files in app-private storage | `files/friends/<id>.jpg` | Not encrypted at rest (breaks "encrypted local storage"); separate cleanup paths |

### Challenge 4 — where friend logic lives

| Option | Idea | Watch out |
|--------|------|-----------|
| **A. Rules in `core:domain`, contract in `core:data`, UI pieces in `shared`** *(recommended)* | `Friend`, `FriendRules`, `FriendMatcher`, `FriendLinker` in `core:domain`; `FriendRepository` in `core:data`; `ProAvatar`, `ProFriendField`, `ProPicturePicker` in `shared/ui/design` | Shared UI must stay feature-agnostic (no repository calls; state in, events out) |
| B. New `feature:friends` module | Own module | Debt and sharedcost can't depend on it; `app` would have to hand lambdas into both |

### Challenge 5 — image processing

| Option | Idea | Watch out |
|--------|------|-----------|
| **A. Platform `PhotoProcessor` seam** *(recommended)* | `expect`-free interface in `core:domain` (`suspend fun squareJpeg(bytes): PhotoResult`); Android impl with `BitmapFactory` (`inSampleSize`, EXIF rotation via `androidx.exifinterface`) + centre crop + `compress(JPEG, 85)` on `Dispatchers.Default`; iOS stub | One new androidx dependency (exifinterface) — already common, no network |
| B. Coil / Glide | Library | New dependency with network code paths; overkill |

## Chosen design

### Module impact

| Module | Change |
|--------|--------|
| `core:domain` | `Friend`, `FriendId`, `FriendPicture`, `FriendRules` (validation R2), `FriendMatcher` (suggestions R7, exact match), `FriendLinker` (pure planning of links R9), `PhotoSizing` (crop rect, scale R10), `PhotoProcessor` interface; `Debt.friendId`, `Participant.friendId`, `Settlement.friendId`; `PersonLedger` groups by friend id (falls back to key when null) |
| `core:data` | `FriendRepository` (observe, get, create, update, delete, photo get/set/remove, `linkAll()`) |
| `core:storage` | `Friend.sq` (`friend`, `friend_photo`, tombstone + stamps), `friend_id` columns, `SqlDelightFriendRepository`, linker transaction, CSV `friends.csv`, sync tables `friends`, clear-data |
| `feature:loan` | Friends list `+` and toast, New friend sheet, Edit friend screen, delete, Info card, picture picker host, loan friend field; strings renamed |
| `feature:sharedcost` | Participant friend field and pictures |
| `feature:importexport` | `friends.csv` + `photos/<id>.jpg` in ZIP; `FORMAT_VERSION` 3; linker after import |
| `feature:sync` | `friends` table file; `FORMAT_VERSION` 3; photos never included; linker after merge |
| `shared` | `ProAvatar`, `ProFriendField` (field + suggestion list), `ProPicturePicker` sheet content, `AndroidPhotoProcessor` |
| `app` | DI wiring, linker at start-up, Home card pictures, More row text |

### Class relationships

```mermaid
classDiagram
  class Friend { <<new>> +FriendId id +String name +FriendPicture picture +String? phone +String? email +String? note }
  class FriendPicture { <<new, sealed>> None / Avatar(index) / Photo(version) }
  class FriendRules { <<new>> +validate(draft, others) FriendErrors }
  class FriendMatcher { <<new>> +suggest(text, friends) Suggestions }
  class FriendLinker { <<new>> +plan(unlinked, friends, aliases) LinkPlan }
  class PhotoProcessor { <<new, interface>> +squareJpeg(bytes) PhotoResult }
  class FriendRepository { <<new, interface>> +observe() +create() +update() +delete() +setPhoto() +linkAll() }
  class SqlDelightFriendRepository { <<new>> }
  class PersonLedger { <<changed>> groups by friendId }
  class Debt { <<changed>> +FriendId? friendId }
  class Participant { <<changed>> +FriendId? friendId }
  class Settlement { <<changed>> +FriendId? friendId }
  class ObservePeopleUseCase { <<changed>> adds friends flow }
  class FriendFormViewModel { <<new>> }
  class ProAvatar { <<new, ui/design>> }
  class ProFriendField { <<new, ui/design>> }
  class ProPicturePicker { <<new, ui/design>> }
  class AndroidPhotoProcessor { <<new>> }
  FriendRepository <|.. SqlDelightFriendRepository
  PhotoProcessor <|.. AndroidPhotoProcessor
  SqlDelightFriendRepository --> FriendLinker
  FriendFormViewModel --> FriendRepository
  FriendFormViewModel --> FriendRules
  FriendFormViewModel --> PhotoProcessor
  ObservePeopleUseCase --> FriendRepository
  ObservePeopleUseCase --> PersonLedger
  PersonLedger --> Debt
  PersonLedger --> Participant
  PersonLedger --> Settlement
  Friend --> FriendPicture
  ProFriendField --> ProAvatar
  ProPicturePicker --> ProAvatar
```

### Database schema

```mermaid
erDiagram
  friend ||--o| friend_photo : "has"
  friend ||--o{ debt_record : "linked by friend_id"
  friend ||--o{ settlement : "linked by friend_id"
  friend ||--o{ shared_cost : "participants_json[].friendId"
```

| Table · column | Type | Null | Default / key | Note |
|----------------|------|------|---------------|------|
| `friend.id` | TEXT | no | PK | UUID |
| `friend.name` | TEXT | no | | 1–30 chars trimmed |
| `friend.name_key` | TEXT | no | UNIQUE index | `PersonKey.of(name)` — enforces R2 uniqueness |
| `friend.avatar_index` | INTEGER | yes | NULL | 0–23; NULL = none or photo |
| `friend.has_photo` | INTEGER | no | 0 | photo row exists |
| `friend.phone` / `email` / `note` | TEXT | yes | NULL | validated in `FriendRules` |
| `friend.created_at`, `updated_at` | INTEGER | no | stamp triggers | sync R14 |
| `friend_photo.friend_id` | TEXT | no | PK, FK → friend ON DELETE CASCADE | |
| `friend_photo.jpeg` | BLOB | no | | ≤ 512 px, quality 85 |
| `friend_photo.updated_at` | INTEGER | no | stamp | local only, never synced |
| `debt_record.friend_id` | TEXT | yes | NULL, index | NULL = not yet linked |
| `settlement.friend_id` | TEXT | yes | NULL, index | |
| `shared_cost.participants_json` | TEXT | — | — | each participant gains optional `"friendId"` |
| `friend_tombstone` | (`id`, `deleted_at`) | | PK id | sync deletions (REQ-SYNC-1 R5) |

**Migration:** the pre-launch schema is edited in place, as every v2 table so far (TD-PRD-1). Existing
rows are linked by `FriendLinker` (below), not by SQL. If v2 ships before this merges, a `1.sqm` adds the
columns and table — decided at stage 5 and logged. `person_alias` stays for old backups; the linker
reads it once and new answers no longer write it (R8). Amounts and currencies are untouched.

### Where each rule lives

| Rule | Where |
|------|-------|
| Name 1–30, phone, email, note, duplicate name (R2, R5) | `FriendRules` (`core:domain`), shown by the form ViewModel |
| Delete only without records (R6) | `FriendRepository.delete` checks counts in one transaction; `FriendRules.canDelete(counts)` |
| Suggestions, exact match first, Add row hidden on exact match (R7, audit fix) | `FriendMatcher` |
| Same person → link to that friend (R8) | loan/split save path: `FriendMatcher.exact` + `SimilarName` |
| Linking existing and incoming data (R9, R13, R14) | `FriendLinker.plan` (pure) + `SqlDelightFriendRepository.linkAll()` (one transaction), called at start-up, after import, after sync merge |
| Crop/scale (R10) | `PhotoSizing` (pure) + `PhotoProcessor` |
| No info in notifications/widget/locked (R15) | unchanged notification texts (no names); overlay rules in `ExpenseApp` |

**Linker algorithm.** For each record with `friend_id` NULL: key = `PersonKey.of(name)`, mapped through the
same-person canonical map; find friend by `name_key`; if none, create one named with the most recent
spelling for that key; set `friend_id`. Records sharing a key always land on one friend. Idempotent: a
second run finds nothing to do.

### Navigation stack

| Screen | Entry | On-screen back | System back | Handler owner / order |
|--------|-------|----------------|-------------|-----------------------|
| Friends list | Home card **See all**, More row | Home | Home | `PeopleFeatureEntry` (existing) |
| New friend sheet | Friends `+` | swipe down / scrim → list | closes sheet → list | sheet `BackHandler`, composed after list |
| Picture picker (over sheet or Edit) | picture slot | closes picker only | closes picker only | picker `BackHandler`, composed last (wins) |
| Friend detail | list row, Home card row | list (or Home when opened from Home, as today) | same | existing |
| Edit friend | detail Edit | detail | detail | Edit `BackHandler`, inside `PeopleFeatureEntry` after detail |
| Delete dialog | Edit → Delete friend | Cancel → Edit | Edit | dialog |
| After delete | — | Friends list (detail skipped) | — | Edit pops detail too |
| Loan / split friend field | existing forms | unchanged | unchanged; suggestion list closes first | field |

PIN lock covers all of them (they live in the `ShellRoute.People` overlay and the forms, already under
the lock). Root rule unchanged: Friends → Home → exit.

### Shared components

| Role | Component | Status | Used on |
|------|-----------|--------|---------|
| Picture (initial / avatar / photo) | `ProAvatar(size: Small 28 · List 36 · Row 44 · Hero 96)` | **extract** — replaces `PersonRow` initials, `DebtAvatar`, Home card circles, split numbered circles | list, detail header, Home card, suggestions, participants, sheet, Edit |
| Picture slot with camera badge | `ProAvatarEditSlot` | new | New friend sheet, Edit |
| Friend field + suggestions | `ProFriendField` | new | loan form, split participants |
| Picture picker sheet content | `ProPicturePicker` in `ProBottomSheetHost` | new | sheet, Edit |
| Text fields, counters, errors | `Fields.kt` | reuse | sheet, Edit |
| Header with trailing actions | `FlatHeader` | reuse (adds `+`, Edit) | list, detail |
| Confirm delete | `AlertDialog.kt` | reuse | Edit |
| Toast "Ken added" | `Toast.kt` | reuse | list |
| Info rows | `ListRows` row, 48 dp | reuse | detail |

### State matrix

| Screen | State | Condition |
|--------|-------|-----------|
| Friends list | loading | `peopleData == null` (friends, splits, loans, settlements not all loaded) |
| | content | settled, tab has rows |
| | empty (Open) | settled, no open rows |
| | settled with no-records friend | friend has no items → Settled tab row "No splits or loans yet" |
| | after add | Save succeeded → tab = tab holding the new friend; toast |
| New friend sheet | empty · filled · expanded · name error · email/phone error · photo processing · saving | form state; `saving` disables Save |
| Edit friend | unchanged (Save disabled) · changed · errors · deletable · not deletable · delete dialog | form state vs stored friend; record counts |
| Picker | none · avatar · photo · refused | current picture; last processing result |
| Detail | with Info · without Info | any of phone/email/note set |
| Friend field | idle · suggestions · exact match · no match · selected | text, matcher result, selected friend |

| Transition | Before → trigger → after | Allowed while settling | Forbidden | Test |
|------------|-------------------------|------------------------|-----------|------|
| Save new friend | sheet filled → Save → list with friend | sheet stays with Save disabled | list without the friend after the sheet closes; empty state | `FriendFormViewModelTest.save_emitsSavingThenSaved`, `FriendsListTransitionTest.afterAdd` |
| Choose photo | slot → photo picked → slot shows photo | progress ring on slot, Save disabled | blank or previous picture shown as final; Save enabled mid-processing | `FriendFormViewModelTest.photo_processing` |
| Rename | Edit → Save → detail with new name | Edit stays until saved | old name on detail after return | `FriendFormViewModelTest.rename` |
| Delete | dialog Delete → list | dialog closes, Edit closes | detail of a deleted friend | `FriendDeleteNavigationTest` |
| Type in friend field | idle → text → suggestions | previous suggestions kept | "Add as a friend" row before friends loaded | `FriendFieldStateTest` |
| App start after update | splash → list | loading | empty list before the linker and ledger settle | `ObservePeopleUseCaseTest.waitsForFriends` |

The state model keeps `peopleData` null until every source including friends has emitted; the form
holds `saving`/`processing` flags so no intermediate frame is "done".

### UX description

| Action | Where | What happens | Feedback | Reversible |
|--------|-------|--------------|----------|------------|
| Add friend | `+` in list header | New friend sheet, name focused, keyboard up | sheet slides up | cancel by swipe/back |
| + Add phone, email or note | sheet | three fields appear in the sheet, sheet scrolls | expand motion | collapse not needed; empty fields ignored |
| Save friend | sheet | creates, closes, switches tab, toast with **View** | toast | delete from Edit |
| Picture slot | sheet / Edit | picker sheet | sheet | Remove picture |
| Photo tile | picker | system photo picker; result processed | ring on slot | choose again / remove |
| Avatar tile | picker | selects, closes picker | slot updates | choose again |
| Edit | detail header | Edit screen | screen push | back |
| Save changes | Edit | updates everywhere, back to detail | — | edit again |
| Delete friend | Edit (only without records) | confirm dialog → delete → list | dialog | **not reversible** (confirmed) |
| Phone / email | Info card | dialer / mail app opens; long-press copies | system UI / "Copied" toast | — |
| Suggestion | friend field | selects friend; chip with picture and ✕ | chip | ✕ clears |
| Add "X" as a friend | friend field | marks new; created when the loan/split is saved | helper line | not created if the form is discarded |

**Inert areas:** the detail header picture and the Info card background do nothing; only the rows act.
**Accidental-action check:** a stray tap on an avatar tile only changes the unsaved picture in Edit (Save
still needed); in the quick sheet the change is unsaved until Save. Delete needs a confirm.
**Non-gesture alternative:** every sheet closes with back; no swipe-only action.

### Platform seams and iOS

`PhotoProcessor` is an interface in `core:domain`; Android implementation in `shared/androidMain`
(`BitmapFactory`, `ExifInterface`); iOS gets a stub returning `PhotoResult.Unsupported`. Picker uses
`ActivityResultContracts.PickVisualMedia` (activity 1.10.1 in the catalog; Android's photo picker, no
permission; backported through Google Play services on older Android). Dialer/mail: `ACTION_DIAL` and
`ACTION_SENDTO` (`mailto:`), no permission.

### Errors and edge handling

Processing failures map to `PhotoResult.Refused` → "Couldn't use that photo. Try another." Over 25 MB is
refused before decoding (size from the content resolver). Missing photo row → initial. Linker failure
rolls back and retries next launch; screens wait (loading), never empty.

### Security and privacy

Photos, phone, email and note stay in the SQLCipher database behind the PIN; photos never enter the
sync payload (`friend_photo` is not a sync table); export includes them only on the user's export. No
logging of friend fields. No new permission; the only new dependency is `androidx.exifinterface`.

## Engineering trade-offs

| Decision | Options | Cost | Recommendation |
|----------|---------|------|----------------|
| Display name source | friend name everywhere / stored record name | friend name needs a join in the ledger | friend name; record name only as fallback when unlinked |
| Keep `person_name` on records | keep / drop | a few bytes per row | keep (old formats, sync with older phones) |
| Photo storage | DB blob / file | DB size | blob (encrypted) |
| Linker timing | start-up + import + sync / one-time | a cheap indexed query each launch | start-up + import + sync |
| Photo cache in UI | in-memory LRU of `ImageBitmap` (16 entries) / decode each time | memory ~4 MB | LRU |
| `person_alias` | keep read-only / drop | small table kept | keep read-only for old backups |

## Impact analysis

Caller search (`grep personName|person_name|personKey|PersonKey|participants_json|DebtAvatar|PersonRow`):
`PersonLedger`, `LoanNudge`, `RecordKind`, `DebtUseCases`, `PeopleUseCases`, `SharedCostSplitLogic`,
`SqlDelightDebtRepository`, `SqlDelightSyncDataRepository`, `PeopleCsv`, `DebtMapper`, `SharedCostMapper`,
`ObserveTagOptionsUseCase`, `HistoryFeatureEntry`, `ExpenseApp`, `SharedCostsFlow`, `SharedCostsSummaryScreen`,
`ListRows`, `DebtListScreen`, `DebtDetailScreen`, `HomePeopleCard`.

| Must not regress | Protection |
|------------------|------------|
| Balances, open/settled items, nudges | ledger tests run on linked and unlinked data; C1 test compares before/after |
| Journal / history names of loans and splits | still read the stored name (unchanged) |
| Export/import of v2 backups | v2 import path kept, linker after import (C16) |
| Sync with a phone on the older app | older format still has names; newer phone links on merge; `FORMAT_VERSION` 3 refuses only newer → older |
| Debt tracker screens (`DebtListScreen`) | switch to `ProAvatar`; Roborazzi baselines updated |
| Strings in th/my | renamed keys keep translations; new strings get English fallback + translation |

## Build plan

1. `core:domain`: Friend model, rules, matcher, linker plan, photo sizing; ledger by friend id — tests first.
2. `core:data`: `FriendRepository`.
3. `core:storage`: `Friend.sq`, columns, repository, linker transaction, CSV, sync table, clear-data — storage tests.
4. `shared`: `ProAvatar`, `ProAvatarEditSlot`, `ProFriendField`, `ProPicturePicker`, `AndroidPhotoProcessor` + previews.
5. `feature:loan`: rename strings, list `+`/toast/Settled row, New friend sheet, Edit + delete, Info card, loan field; ViewModels.
6. `feature:sharedcost`: participant field and pictures.
7. `feature:importexport`, `feature:sync`: formats v3, photos in ZIP, linker hooks.
8. `app`: DI, start-up linker, Home card, More row.
9. Roborazzi baselines, state-transition tests, `verifyAll`.

## Test plan

| Requirement / case | Test | Type |
|--------------------|------|------|
| R1 rename (en/th/my) | `FriendsStringsTest` — no "People"/"Person" in user strings | JVM |
| R2, C3, C4 | `FriendRulesTest` | KMP |
| R3, R4, R5, C2, C8 | `FriendFormViewModelTest`, Roborazzi `FriendsScreenshotTest` | JVM + screenshot |
| R6, C9, C10 | `SqlDelightFriendRepositoryTest.delete_*`, `FriendDeleteNavigationTest` | storage + Compose UI |
| R7, R8, C5–C7 | `FriendMatcherTest`, `DebtFriendFieldTest`, `SharedCostFriendFieldTest` | KMP + JVM |
| R9, C1, C16 | `FriendLinkerTest` (plan), `SqlDelightFriendRepositoryTest.linkAll_*` (balances equal, idempotent, rollback) | KMP + storage |
| R10, C11, C12 | `PhotoSizingTest`, `AndroidPhotoProcessorTest` (Robolectric) | KMP + JVM |
| R11, C13 | `ProAvatarScreenshotTest`, `ProAvatarBoundsTest` (same size per role) | screenshot + Compose UI |
| R12, C14 | `FriendInfoIntentTest` | JVM |
| R13, C15 | `ExportImportZipRoundTripTest.friends_*` | JVM |
| R14, C17 | `SqlDelightSyncDataRepositoryTest.friends_*`, `SyncFormatCompatibilityTest` | storage |
| R15, C18 | notification text tests (unchanged), `FriendPhotoNotSyncedTest` | storage |
| R16, C19 | stress screenshots (stage 4), content-description assertions | screenshot |
| State matrix | transition tests listed in the matrix | JVM / Compose UI |
| Navigation table | one test per row (`FriendsNavigationTest`) | Compose UI |
| Shared roles | `ProAvatarBoundsTest` measures avatar sizes across list, Home card, suggestions | Compose UI |
| iOS | `verifyIosCompat` | build |

## Risks and mitigations

| Risk | Mitigation |
|------|-----------|
| Linker merges two different people with the same spelling | same as today's ledger (one row per key); Edit lets the user rename one later — no data lost |
| Large photo memory spike | `inSampleSize` decode to ≤ 1024 px first; 25 MB refusal |
| DB growth | ≤ ~60 KB per photo; documented |
| v2 ships before merge | add `1.sqm` at stage 5 (logged) |
| Older phone syncing | format v3 refused on older app with its "update the app" message (existing) |

## Assumptions & sources

| Source opened | What it showed | Effect on the design |
|---------------|----------------|----------------------|
| `core/domain/.../PersonKey.kt`, `PersonLedger.kt`, `Participant.kt`, `Debt.kt` | identity is a name key; participants and loans carry names | friend id beside the name (option A) |
| `core/storage/.../*.sq`, `DatabaseDriverFactory.android.kt` | no `.sqm`; SQLCipher | in-place schema; blobs encrypted |
| `TD-PRD-1.md` "Migration" | pre-launch schema edited in place | same approach, fallback noted |
| `SqlDelightSyncDataRepository.kt`, `SyncEngine.kt` | per-table files, stamps, tombstones, format v2 | `friends` table file; v3; photos excluded |
| `ImportZipReader.kt`, `PeopleCsv.kt` | ZIP format v2, CSV per feature | `friends.csv`, `photos/`, v3 |
| `app/.../ExpenseApp.kt`, `PeopleFeatureEntry.kt` | People is the `ShellRoute.People` overlay; detail chosen by key | screens stay inside the overlay; detail chosen by friend id |
| `gradle/libs.versions.toml` | activity 1.10.1, no image library | `PickVisualMedia`; add only exifinterface |
| design mockups and planning audit (stage 2) | four fixes | state matrix rows "after add", "processing", exact match; Info card below balance |
| Not confirmed in-session | photo picker backport behaviour on Android < 11 devices | device check at stage 6 |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Photo blob vs file | blob in the encrypted database |
| Keep record names | keep as fallback and for older formats |
| `androidx.exifinterface` dependency | add (rotation of phone photos is otherwise wrong) |
| If v2 ships before merge | add `1.sqm` at stage 5 and log it |

---

## Amendment 2 — Friend detail is money only; contact info behind an Info button

*Light review: small UI change on top of the shipped Friends work; no data, contract or module change.*

**What changes (REQ-PRD-3 R4, R12, R17–R21):**

| Area | Change |
|------|--------|
| `PersonDetailScreen` (`feature:loan`) | Header trailing = **Edit**, **Info** (in that order). `onShare` becomes optional (`null` = no button). The Info card leaves the body. New params `onInfo: (() -> Unit)?`; Edit/Info are `null` (hidden) when there is no saved friend yet, as Edit is today. |
| `ContactInfoSheet` (new, `feature:loan`, same file group) | `ProBottomSheetHost(visible)` showing avatar + name, the rows from today's `FriendInfoCard` (phone, email, note; tap = dial/mail, long-press = copy), the hint, and **Edit friend**; empty state with **Add contact info**. `FriendInfoCard` is refactored into the sheet's row list (no `ProCard` wrapper), not duplicated. |
| `PeopleFeatureEntry` | `var infoOpen by rememberSaveable`; Info → `infoOpen = true`; Edit friend / Add contact info → `infoOpen = false; editing = true`. Share: the `shareText`/`ShareSummarySheet` code stays; `onShare` is no longer passed, so it is unreachable (R20). |
| `ProIconGlyph` (`shared`) | New `Info` glyph + `ic_info.xml` (outlined circle, i). |
| Strings (`feature:loan`, en/th/my) | New: `friends_info_cd`, `friends_info_title`, `friends_info_hint`, `friends_info_empty`, `friends_info_add`, `friends_info_edit`. Changed (wording rule): `friends_delete*` → "Delete info" family (see the audit's wording table). |
| Tests/baselines | `FriendsScreenshotTest` detail states, new Contact info states, edit/delete states re-recorded; `FriendsInteractionTest` header order and avatar bounds; wording guard extended (no "delete friend", no "remove friend" in the Friends keys). |

**Class relationships (changed only):**

```mermaid
classDiagram
  class PeopleFeatureEntry { infoOpen: Boolean; editing: Boolean }
  class PersonDetailScreen { onEdit?; onInfo?; onShare? }
  class ContactInfoSheet { visible; phone; email; note; onPhone; onEmail; onCopy; onEdit }
  PeopleFeatureEntry --> PersonDetailScreen : passes onEdit, onInfo (no onShare)
  PeopleFeatureEntry --> ContactInfoSheet : infoOpen
  ContactInfoSheet ..> ProBottomSheetHost : reuses
```

**Database schema:** no change. **Storage, sync, export:** no change.

**Navigation stack:**

| Screen | Entered from | On-screen back | System back | `BackHandler` |
|--------|--------------|----------------|-------------|---------------|
| Friend detail | Friends row | Friends | Friends | existing overlay handler |
| Contact info sheet | Info | closes to detail | closes to detail | `ProBottomSheetHost` (`enabled = visible`), composed after the detail so it wins |
| Edit friend | detail Edit, sheet Edit friend / Add contact info | detail | detail | existing edit handler; the sheet is closed first, so back never returns to a sheet |

PIN lock: the detail, the sheet and the dialog live inside the existing Friends overlay, so the lock covers them.

**Shared components:** header (`ProFlatHeader`, `ProHeaderIconButton` — reused, Edit and Info measure like the old Edit/Share pair), `ProBottomSheetHost` (reused), `ProAvatar` (reused, 44 dp `Row`), the contact rows (extracted once from `FriendInfoCard`; used only by the sheet). New: `Info` glyph.

**State matrix (Friend detail + sheet):**

| State | Condition |
|-------|-----------|
| Detail, items | `detailBalance != null` |
| Detail, buttons hidden | `selectedFriend == null` (a name with records but no saved friend row yet) |
| Contact info, values | `infoOpen && (phone ∨ email ∨ note)` |
| Contact info, empty | `infoOpen && none set` — shown only after `selectedFriend` has loaded |

| Transition | Before → after | Allowed while settling | Forbidden intermediate | Proof |
|------------|----------------|------------------------|------------------------|-------|
| Tap Info | detail → sheet | detail stays | "Nothing added yet" before the friend has loaded; Info card on the detail | `FriendsInteractionTest` (Info hidden while `selectedFriend == null`) + detail never contains phone/email/note |
| Edit friend from the sheet | sheet → edit | sheet closes, then edit | sheet and edit both visible | state-record test on `infoOpen`/`editing` |
| Back in Edit | edit → detail | — | sheet reopening | back-stack test |

**Engineering trade-offs:** (1) sheet vs. popup menu — the app has no popup-menu component; a sheet reuses `ProBottomSheetHost` (chosen). (2) Remove the share code vs. hide it — hidden, as requested; the cost is a dormant code path to keep compiling (accepted). (3) Extract rows vs. copy — extract (one pattern, one place).

**Impact analysis:** callers of `PersonDetailScreen` (entry, previews, `PeopleScreenshotTest`, `FriendsScreenshotTest`) — `onShare` default `null` keeps them compiling; baselines `people.PeopleScreenshotTest.personDetail_*` re-record (header loses Share, gains Info). `friends_delete*` keys are used only by the Edit screen and the wording guard. No other module depends on these.

**Build plan:** domain/data none → `shared` Info glyph → `feature:loan` (sheet, header, entry, strings en/th/my) → tests and baselines → docs (US-PPL-5 scenario for contact info, spec 18-people.md).

**Test plan:** `FriendsWordingTest` (keys, th/my parity, banned words), `FriendsInteractionTest` (header order Edit→Info, no Share, avatar bounds, sheet back, Edit-from-sheet), Roborazzi (detail ×2 themes, Contact info values/one row/empty ×2 themes, Edit deletable/has-records, delete dialog ×2 themes), `verifyAll`.

**Risks:** contact info is one tap deeper (accepted, requested); Thai/Burmese wording unreviewed by a native speaker (flagged). **Open questions:** none beyond the stage 1 defaults.

---

## Amendment 3 — Edit and Info for everyone listed (REQ-PRD-3 R22)

A split saved with the filled-in name "Person 2" lists that person, but no friend is stored, so Edit and Info were hidden until the next app start linked them. `PeopleData.unsavedFriend(key)` now gives the page a friend that is not stored yet, and `FriendFormController(saved = false)` calls `ensure` and then `update` on Save changes. Storing "Person 2" together with the split was not chosen: naming that person in the split later would leave an unused "Person 2" in Friends.

## Amendment 4 — A friend's photo is cropped by hand (REQ-PRD-3 R23–R26)

> **Status:** ✅ Implemented · **Cases:** C26–C32 · **Screens:** 18 Friends (New friend, Edit info, picture sheet, crop page), 10 New split

### Scope

Friends use the crop page of Your profile, see and remove a saved photo in the picture sheet, and keep an open form through the PIN lock. Not covered: cropping a saved photo again (the original is not kept), restoring a form after Android has closed the app.

### External interactions

Nothing outside the app changes. Checked: `friend_photo` still holds one square JPEG of at most 512 px, written by the same `PhotoChange`; no preference, file, backup field, network call, push message, permission or library is added. The system photo picker is already used.

### Solution per requirement

| Requirement | To build | General solution | Built with | Where |
|---|---|---|---|---|
| R23 | Crop page for friends | the page of Your profile over the form; the chosen square is cut from the original bytes | `ProPictureCropHost` (existing), `openPickedPhoto` (existing) | `FriendFormSession`, `FriendFormHost` |
| R23 | Late or overtaken photo | one photo job per form, cancelled by an avatar, Remove, or a new opening | Coroutines (existing) | `FriendFormSession` |
| R24 | Saved photo in the sheet | the tile loads it by friend id, `hasPicture` comes from the form state | `LocalFriendPhotoLoader` (existing) | `ProPicturePicker`, `FriendPictureSheet` |
| R25 | Form survives the PIN | form sessions and the friend pages' saved state are held above the lock | `rememberSaveableStateHolder` (built in) | `ExpenseApp`, `PeopleOverlay` |
| R26 | Neutral title and spoken text | a wording parameter, Your profile's as the default | own code | `PictureCrop.kt`, strings en/th/my |

### Current state

- `rememberFriendPhotoPicker` calls `readPickedPhoto`, which cuts the middle at once. `readPickedPhoto` has no other caller.
- `FriendPicturePicker` hands the sheet only `newPhoto`; `hasPicture` ignores a stored photo.
- `FriendFormController.chooseAvatar` does not stop a photo still being read, so the photo can replace the avatar chosen later.
- `PeopleOverlay` creates its session and edit controller inside the shell. `ShellGate.PinLock` removes the shell, and with it the form, the open friend and the picker's answer. The split's form is already held above the lock (`splitFriendForm`, `splitState`).

### Options

**T1 — who holds the photo being cropped**

| Criterion | A — the friend form's session | B — one shared cropper, also used by `ProfileEditor` |
|---|---|---|
| Architecture fit | session already lives above the lock | cleaner once, but the profile's crop is part of one atomic state |
| iOS | Android UI only | same |
| Blast radius | `feature:loan` | profile, first-launch setup and friends |
| Risk | about 40 similar lines | regressions in finished, tested flows |
| Testability | plain class | plain class, and the profile tests rewritten |
| Size | S | M |

**Recommended:** A. Page, crop rules and cutting stay shared; only the small state holder is separate.

**T2 — keeping the form through the lock**

| Criterion | A — hold the session and the page state above the lock | B — `rememberSaveable` inside the page | C — do not lock while picking |
|---|---|---|---|
| Fit | same as New split | the lock discards it too | changes the auth rule |
| Privacy | memory only | contact details in saved state | weakens the lock |
| Size | S–M | S | M |

**Recommended:** A. **Rejected:** B does not survive the shell leaving composition; C bends security for a picture.

### Chosen design

- **`shared`** — `PictureCropWording(title, spoken)` with `Own` (default) and `Friend`; `ProPictureCropHost/Screen(wording = …)`. `ProPicturePicker(photoFriendId: String? = null)`: with an id and no new photo, the tile is marked chosen and draws `ProAvatar(photoFriendId)`.
- **`feature:loan` `commonMain`** — `FriendFormController.photoOpened()` ends `processing` without a picture. `chooseAvatar` and `removePicture` also end `processing`.
- **`feature:loan` `androidMain`** — `FriendFormSession` gains a `CoroutineScope`, `crop: StateFlow<PictureCropUi?>`, `pictureOpen: StateFlow<Boolean>`, and `photoPicked(read)`, `cropChanged`, `useCrop`, `closeCrop`, `pickAvatar`, `removePicture`, `clear()`. `useCrop` stores the part in the form **before** the crop page closes. A refusal reopens the sheet with its message. `controllerFor` takes a key, so the session serves New friend or Edit info. `readPickedPhoto` is removed.
- **One host** — `FriendPictureHost(session)` draws the sheet and then the crop page, last in the tree, for both forms. The sheet becomes `ProPicturePickerSheet`, so Remove picture is not hidden on a small phone.
- **Keyboard** — New friend focuses the name only when neither the sheet nor the crop page is open; otherwise the keyboard would cover the crop page after the PIN.
- **`app`** — `FriendPages` (`ui/people/FriendPages.kt`), remembered above the gate, holds the form session and a `SaveableStateHolder`. The People route and each Person route are drawn in `FriendPages.Keep(route)`. When a route leaves the stack its state is removed and the session cleared.
- **A form never returns stale** — the session is cleared when Edit info or New friend is opened, not when it closes, so a closing sheet keeps its content. Closing only drops a photo still on its way (`leave()`), so nothing opens over the page underneath.
- **First frame after the PIN** — Edit info is drawn from the held form (`held(key)`, `friend`) before the friends are read again, so the list never shows in between.
- **Security** — photo, preview and typed text stay in memory. All of it is drawn inside the unlocked shell, so nothing shows above the lock.

```mermaid
classDiagram
  class ExpenseApp
  class FriendPages { session, Keep(route) }
  class FriendFormSession { crop, pictureOpen, photoPicked(), useCrop(), clear() }
  class FriendFormController { photoOpened(), photoReady(), photoRefused() }
  class FriendPictureHost
  class ProPictureCropHost { wording }
  class ProPicturePicker { photoFriendId }
  class PickedPhoto { preview, cut() }
  class FriendRepository { <<interface>> }
  ExpenseApp --> FriendPages : holds above the lock
  FriendPages --> FriendFormSession
  ExpenseApp --> PeopleOverlay : session
  PeopleOverlay --> FriendPictureHost
  NewFriendFormHost --> FriendPictureHost
  FriendPictureHost --> ProPicturePicker
  FriendPictureHost --> ProPictureCropHost
  FriendPictureHost --> FriendFormSession
  FriendFormSession --> FriendFormController
  FriendFormSession --> PickedPhoto
  FriendFormController --> FriendRepository
```

Changed: all but `PickedPhoto` and `FriendRepository`. New: `FriendPictureHost`, `FriendPages`, `PictureCropWording`.

**No schema change:** the stored photo has the same size, format and table.

### State matrix

| Screen | State | Condition |
|---|---|---|
| Form | resting | `!processing`, no crop |
| Form | photo opening | `processing`: ring on the picture, Save off |
| Form | new part / removed | `newPhoto != null` / `photoRemoved` and no avatar |
| Sheet | saved photo chosen | stored photo, not removed, no new photo, no avatar |
| Sheet | refused | `photoRefused` |
| Crop | open / preparing | `crop != null` / `crop.busy` |

| Before | Trigger | While settling | After | Never | Test |
|---|---|---|---|---|---|
| sheet | photo picked | sheet, ring behind | crop page | new photo as the picture | `FriendPhotoSessionTest` |
| crop | Use this picture | Preparing… | form with the part | initial, old picture, empty form | `FriendPhotoSessionTest`, `FriendPhotoFlowTest` |
| crop | back | – | sheet, picture unchanged | form without the sheet | `FriendPhotoFlowTest` |
| opening | photo unreadable | ring | sheet with the message | crop page | `FriendPhotoSessionTest` |
| opening | avatar chosen | – | the avatar | the late photo | `FriendPhotoSessionTest` |
| any of these | PIN lock, unlock | lock only | same form, sheet or crop | Friends list, empty form, anything above the lock | `FriendPhotoFlowTest` |
| sheet, saved photo | sheet opens | tile marked, initial while it loads | the photo | camera tile | `FriendPhotoFlowTest` |

### Navigation

| Surface | Entered from | Back, on-screen and system | Handler |
|---|---|---|---|
| Crop picture | a picked photo | picture sheet; ignored while preparing | header of the crop page, composed last |
| Picture sheet | camera on the form | form | sheet host |
| Edit info | friend page, Contact info | friend page | header |
| New friend | Friends, New split | Friends or Choose friends | sheet host |

Root rule unchanged: tab → Home → exit. The PIN lock covers all of it.

### Impact

| Changed | Callers found | Must not regress | Protected by |
|---|---|---|---|
| `ProPictureCropHost/Screen` | `MoreProfileScreen`, `ProfileSetupScreen`, `PictureCropGestureTest` | wording and look of the profile | default wording, existing baselines |
| `ProPicturePicker` | profile, profile setup, friends | the profile's sheet | default `null`, existing baselines |
| `FriendFormSession` | `ExpenseApp` (split), `PeopleOverlay` | New friend from a split | `SplitNewFriendTest` |
| `PeopleOverlay` | two routes in `ExpenseApp` | list, filter, rename while saving | `FriendsInteractionTest`, whole-app tests |

After the PIN the friend page that was open is there again, where the Friends list was shown before. This is part of keeping the form.

### Build plan

1. Controller and session with tests. 2. `shared` wording and tile, strings. 3. `FriendPictureHost`, both forms. 4. `ExpenseApp`. 5. Previews, baselines, gestures and flow tests. 6. Stories, spec, TD-MORE-3 line on the middle crop. 7. `verifyAll`.

### Test plan

| Case | Test |
|---|---|
| C26 | `PhotoCuttingTest` (turned photo), `FriendPhotoFlowTest` (saved bytes are the chosen part) |
| C27, C28, C32 | `FriendPhotoFlowTest`, `SplitNewFriendTest` |
| C29 | `FriendPhotoSessionTest`, `FriendFormControllerTest` |
| C30 | `FriendFormControllerTest`, `FriendPhotoFlowTest` |
| C31 | `FriendPhotoFlowTest`, `SplitNewFriendTest` |
| R26 | wording test for the friend's title, spoken text and languages |
| every designed state | `FriendsScreenshotTest`, light and dark |

**Cannot test in-session:** a real photo from a phone's gallery with a PIN set, and a native reading of the Thai and Burmese title.

### Open questions

| Question | Proposed default |
|---|---|
| Android closes the app while a photo is being chosen | The form is lost, as today; typed contact details are not written to saved state |
| Merge the crop state of profile and friends later | Not now |
