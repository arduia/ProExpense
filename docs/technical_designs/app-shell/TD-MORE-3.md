# TD-MORE-3 — Your profile: name and picture from the corner of More

> **Service:** `app`, `core:data`, `core:storage`, `core:domain`, `feature:loan` (photo helper only) · **Requirements:** REQ-MORE-3 · **Screens:** 13 More (hub corner, Your profile, picture sheet)
> **Status:** ✅ Implemented

## Scope

REQ-MORE-3 R1–R10, C1–C14, option B. Not covered: the picture on Home, the profile in export, import or Drive sync, currency editing, first-launch Profile Setup.

## Solution per requirement

| Requirement | Solution | Where |
|-------------|----------|-------|
| R1 | corner becomes a 48 dp button with a spoken label | `MoreHubScreen` |
| R2, R3 | stateless screen; input capped at 30; counter and greeting come from the draft | `MoreProfileScreen`, `ProfileEditor` |
| R4, R5 | one `saveProfile(name, picture)` in one database transaction; screens elsewhere change only after success | `ProfileRepository`, `AppMetaProfileRepository` |
| R6 | the sheet's own back handler, then the header's; hub scroll state hoisted | `MoreFlow` |
| R7 | `ProPicturePicker`, system photo picker, the friends' photo rules | `app`, helper in `feature:loan` |
| R8 | picture observed once at the app root, decoded off the main thread, last image kept | `rememberProfilePicture` in `app` |
| R9 | one-row table in the encrypted database; removed by `clearAll()` | `core:storage` |
| R10 | drawn only inside the unlocked shell; no network code | `ExpenseApp` |

## New dependencies

No new dependency — Compose, SQLDelight, Koin and the activity photo picker already in the app cover it.

## Current state

- `MoreHubScreen.MoreAvatar` draws a 44 dp circle with no action. `MoreFlow` owns `MoreStep`, one `BackHandler`, and its own copy of the name.
- `ExpenseApp` holds `userName` (Home greeting) and the lock gate. When the gate shows the PIN lock, the shell and everything remembered inside it leave composition.
- `AppMetaProfileRepository` writes the name to the key-value store **before** the database, so a failed save can still change the name.
- Friends' photos are JPEG blobs in the encrypted database (`friend_photo`), at most 512 px. `AndroidPhotoProcessor` (public) and `readCapped` (private) live in `feature:loan`.
- Database version is 2, with one migration (`1.sqm`). `clearAll()` leaves `app_meta`, so the name survives it.

## Technical challenges

| # | Challenge | Why it is hard here | Requirement |
|---|-----------|---------------------|-------------|
| T1 | Keep the edits while a photo is chosen | the system picker sends the app to the background; with a PIN the lock then removes More, its draft and its picker callback | R7, R10, C13 |
| T2 | Store the picture privately | existing installs need an upgrade; photo must go with Delete all data | R8, R9 |
| T3 | Name and picture save together or not at all | the name lives in two stores, written in the wrong order for this | R4, R5 |
| T4 | Reuse the friends' photo rules | features may not depend on each other | R7 |

## Options

**T1 — where the draft lives**

| Criterion | A — holder in `ExpenseApp`, above the lock gate | B — inside `MoreFlow` | C — do not lock while picking |
|---|---|---|---|
| Architecture fit | same pattern as Journal and Home capture state | same as other More pages | changes the auth rule |
| iOS | Android UI only | same | shared rule changes |
| Product principles | lock unchanged, nothing lost | loses the edits with a PIN | weakens the lock |
| Blast radius | `ExpenseApp`, `MoreFlow` | `MoreFlow` | every screen |
| Risk | low | known failure | privacy |
| Testability | plain class, unit tests | Compose only | hard |
| Size | S–M | S | M |

**Recommended:** A. **Rejected:** B — fails C13; C — security must not bend for a picture.

**T2 — where the picture lives**

| Criterion | A — new one-row table | B — columns in `app_meta` | C — private file |
|---|---|---|---|
| Architecture fit | mirrors `friend_photo` | photo read on every settings read | new file handling |
| iOS | `commonMain` | same | needs `expect`/`actual` |
| Privacy | encrypted | encrypted | plain file |
| Blast radius | additive migration | every `app_meta` insert | backup rules, cleanup |
| Risk and reversibility | additive | touches PIN and lock row | orphan files |
| Testability | in-memory database | same | file system |
| Size | S | M | M |

**Recommended:** A. **Rejected:** B — couples a photo to the PIN row; C — weaker privacy, more code.

**T4 — photo reading**

| Criterion | A — public helper in `feature:loan`, called by `app` | B — move to a shared module | C — copy |
|---|---|---|---|
| Architecture fit | allowed: `app` may use every feature | cleanest long term | duplicate rules |
| Blast radius | one function made public | new Android source and dependency in a core module | two copies |
| Risk | low | low | drift |
| Size | S | M | S |

**Recommended:** A; move it when a third user appears. **Rejected:** C.

T3 has one viable solution: one transaction, then the key-value copy. Two separate saves cannot meet R5.

## Chosen design

- **Module impact:** `core:domain` (`ProfilePicture`) → `core:data` (contract) → `core:storage` (table, migration, repository, clear) → `feature:loan` (`readPickedPhoto`) → `app` (editor, screen, hub, wiring, strings).
- **Contracts** (`ProfileRepository`, two additions):

```kotlin
sealed interface ProfilePicture {
    data object None : ProfilePicture
    data class Avatar(val index: Int) : ProfilePicture
    class Photo(val jpeg: ByteArray) : ProfilePicture
}

fun observePicture(): Flow<ProfilePicture>
suspend fun saveProfile(name: String, picture: ProfilePicture? = null): Result<Unit> // null keeps the picture
```

- **Data:** see schema. An avatar index outside 0–23 reads as `None`.
- **Logic:** trimming, the 30-character cap, "has it changed" and state changes live in `ProfileEditor`; storage rules in `commonMain`.
- **Save order:** `AppMetaLocalStore` gains an update that runs a second write in the same transaction, under its existing lock. After the commit the key-value copy of the name is written. A database failure changes neither store.
- **UI architecture:** `ProfileEditor` is a plain state holder created by `rememberProfileEditor()` in `ExpenseApp`, above the gate, together with the photo-picker launcher. It exposes `isOpen` and an immutable `ProfileFormUi`. `MoreFlow` shows `MoreStep.Profile` when `isOpen`, so there is one source for "is the page open". `MoreProfileScreen` is stateless with previews per state. Open flag, name and avatar choice are saveable; photo bytes are not put in saved state (size limit).
- **Platform seams and iOS:** none new. Storage and contract are `commonMain`, so both iOS targets keep compiling.
- **Errors:** unreadable, non-image or over 25 MB → refused in the sheet, picture unchanged. Save error → inline message. Undecodable stored photo → initial.
- **Security and privacy:** no permission, no network, no logging of name or picture. The photo exists only in the encrypted database and in memory.

### Class relationships

```mermaid
classDiagram
  class ProfileRepository {
    <<interface, changed>>
    +observePicture() Flow~ProfilePicture~
    +saveProfile(name, picture) Result
  }
  class ProfilePicture { <<new>> }
  class AppMetaProfileRepository { <<changed>> }
  class AppMetaLocalStore { <<changed>> }
  class ProfilePictureQueries { <<new>> }
  class SqlDelightClearDataRepository { <<changed>> }
  class ProfileEditor {
    <<new>>
    +isOpen
    +form: StateFlow~ProfileFormUi~
  }
  class ExpenseApp { <<changed>> }
  class MoreFlow { <<changed>> }
  class MoreHubScreen { <<changed>> }
  class MoreProfileScreen { <<new>> }
  class ProPicturePicker { <<existing>> }
  class PhotoReader {
    <<extracted, feature debt>>
    +readPickedPhoto(uri) PhotoResult
  }
  ProfileRepository <|.. AppMetaProfileRepository
  ProfileRepository --> ProfilePicture
  AppMetaProfileRepository --> AppMetaLocalStore
  AppMetaProfileRepository --> ProfilePictureQueries
  SqlDelightClearDataRepository --> ProfilePictureQueries
  ExpenseApp --> ProfileEditor
  ExpenseApp --> MoreFlow
  ExpenseApp --> PhotoReader
  ProfileEditor --> ProfileRepository
  MoreFlow --> MoreHubScreen
  MoreFlow --> MoreProfileScreen
  MoreFlow --> ProPicturePicker
```

### Database schema

```mermaid
erDiagram
  APP_META {
    int id PK
    string display_name
  }
  PROFILE_PICTURE {
    int id PK
    int avatar_index
    blob jpeg
  }
```

| Table | Column | Change | Type · null · default | Index / key |
|-------|--------|--------|-----------------------|-------------|
| `profile_picture` | `id` | added | INTEGER · not null · always 1 (`CHECK (id = 1)`) | primary key |
| `profile_picture` | `avatar_index` | added | INTEGER · null | — |
| `profile_picture` | `jpeg` | added | BLOB · null | — |

No row means no picture. A row holds an avatar or a photo, never both; choosing one replaces the row.

**Migration:** version 2 → 3 (`2.sqm`), one `CREATE TABLE`, no backfill, no existing row touched. An older app build cannot open a version 3 database, as with every earlier version. Tests: 1 → 3 and 2 → 3 with data kept; the version assertion in `JournalQueriesTest` moves from 2 to 3.

## UX description

- **Goal and entry points:** see and change how the app knows me; one entry, the corner of More.

| Action | Where | What happens | Feedback | Reversible? |
|--------|-------|--------------|----------|-------------|
| Open | corner of More | Your profile opens | ripple; page slides in | back |
| Type a name | name field | greeting, initial and counter follow; stops at 30 | counter | edit again |
| Change picture | the 96 dp picture | picture sheet opens | ripple; sheet slides up | close |
| Pick an avatar | sheet | sheet closes, picture previews | ring on the current one | pick again |
| Choose a photo | sheet | system picker; sheet closes when the photo is ready | ring on the picture | pick again |
| Remove picture | sheet | sheet closes, initial previews | — | not saved until Save |
| Save | pinned button | returns to More | toast, announced | edit again |
| Back | tile or system | returns to More, edits dropped | page slides out | — |

- **Inert areas:** greeting, currency line, helper text and empty space.
- **Touch targets:** corner 48, picture 96, avatars 48, back tile 44 as on every page, Save 52 dp.
- **States and limits:** mockups; 30 characters; 25 MB input; text at 200 % scrolls with Save pinned.
- **Non-gesture alternatives:** everything is a tap; every control has a spoken label.
- **Back and exit:** nothing is saved without Save.
- **Accidental-action check:** the worst stray tap drops an unsaved edit; stored data changes only through Save.

## State matrix

| Screen | State | Condition |
|--------|-------|-----------|
| Hub corner | initial | picture `None`, or a photo not decoded; name not blank |
| Hub corner | person icon | same, name blank |
| Hub corner | avatar / photo | saved avatar / decoded image |
| Profile | opened | draft equals saved |
| Profile | editing | draft differs, not processing, not saving |
| Profile | preparing photo | `processing` |
| Profile | saving / failed | `saving` / `saveFailed` |
| Sheet | none / avatar / photo | draft picture |
| Sheet | refused | `photoRefused` |

| Before | Trigger | Allowed while settling | After | Forbidden | Test |
|--------|---------|------------------------|-------|-----------|------|
| editing | Save succeeds | saving, then hub | hub with new name and picture, toast | old name or old picture on the hub; toast before success | `MoreProfileFlowTest.save_neverShowsTheOldProfileOnMore`, `ProfileEditorTest.c2_…` |
| editing | Save fails | saving | failed, draft kept | hub; new name anywhere else | `ProfileEditorTest.c6_failedSave_…` |
| failed | edit or Save | — | editing or saving, message gone | message beside a success | `ProfileEditorTest.c6_failedSave_…` |
| any picture | photo accepted | previous picture with ring | photo | blank circle | `ProfileEditorTest.theOldPictureStays_…` |
| any picture | photo refused | previous picture with ring | sheet with message, same picture | picture cleared | `ProfileEditorTest.c9_aRefusedPhoto_…` |
| preparing | another pick, avatar or remove | — | the last choice | a late photo replacing a newer choice | `ProfileEditorTest.aLatePhoto_…` |
| profile open | lock, then unlock | lock screen only | profile with draft | profile under or over the lock; empty hub | `MoreProfileFlowTest.c13_…` |
| app start | photo read | initial or person icon | photo | blank circle | `MoreProfileFlowTest.c10_…` |

The state model rules these out: the editor closes only on success, the root sets the new name and picture in the same step, the shown picture changes only when a new one is ready, and each photo job carries a number so an old result is ignored.

## Navigation stack

| Screen | Entered from | On-screen back → | System back → | `BackHandler` owner · order |
|--------|--------------|------------------|---------------|-----------------------------|
| Your profile | corner of More | More | More | `ProFlatHeader` on the page |
| Picture sheet | the picture | Your profile (close) | Your profile | `ProBottomSheetHost`, composed after the page so it wins |
| More | tab | — | Home | `HomeTabBackHandler` (unchanged) |

Root rule: tab → Home → exit. PIN lock: replaces the whole shell; the page and sheet are not composed while locked.

## Shared components

| UI role | Decision | Component | Screens using it |
|---------|----------|-----------|------------------|
| Page header | reuse | `ProFlatHeader` | all More pages |
| Picture with camera badge | reuse | `ProAvatarEditSlot`, `ProAvatarBadge` | Edit friend, Your profile |
| Picture sheet | reuse | `ProPicturePicker`, `ProBottomSheetHost` | Friends, Your profile |
| Name field | reuse, fix | `ProfileNameField` — border and padding move inside `decorationBox` so the whole box is tappable; clears its touch-target baseline line | Profile Setup, Your profile |
| Picture or fallback | new, small | `ProfileAvatar` in `app`: `ProAvatar` for a picture, initial or person icon otherwise | hub corner, Your profile |
| Save, toast | reuse | `ProButton`, `ProToastHost` with nav bar inset on the hub | — |

## Engineering report

| Area | The design | When this changes later |
|------|------------|-------------------------|
| Database schema | one additive one-row table | more profile fields: a nullable column and a migration |
| Code relationships | UI → `ProfileEditor` → `ProfileRepository` → storage | storage can change without touching the UI |
| Data storage | encrypted database; name also in the key-value store as today | export or sync can read the repository; format version rises then |
| APIs and contracts | two functions added, none removed | new fields become optional parameters |
| Integration | `app` only | Home can show the picture from the same root state |

## Engineering trade-offs

| # | Decision | Options and their cost | Recommended | Why |
|---|----------|------------------------|-------------|-----|
| D1 | Draft owner | A: above the lock, `ExpenseApp` grows · B: `MoreFlow`, loses edits | A | C13 |
| D2 | Picture storage | A: table · B: `app_meta` · C: file | A | private, additive |
| D3 | Contract | A: extend `ProfileRepository`, two fakes change · B: second repository, no shared save | A | R5 needs one save |
| D4 | Photo helper | A: reuse from `feature:loan` · B: move now | A | smallest safe step |
| D5 | Photo draft after process death | A: photo lost, name kept · B: temporary file | A | rare; no plain copy of a photo on disk |

## Impact analysis

| Changed | Callers and consumers found (search) | Must not regress | Protected by |
|---------|--------------------------------------|------------------|--------------|
| `ProfileRepository` | `OnboardingUseCases` (two classes), `MoreFlow`, `ProExpenseStorage`; two fakes | onboarding saves the name | `OnboardingUseCasesTest` |
| `AppMetaLocalStore` | budget, lockout, security, profile repositories | PIN and lockout writes | existing functions unchanged; `AppMetaRepositoriesTest` |
| Database version | Android and iOS driver factories; `JournalQueriesTest` | existing data | migration tests |
| `clearAll()` | Clear data; PIN reset | same data removed as today, plus the picture | `SqlDelightClearDataRepositoryTest` |
| `MoreHubScreen` | `MoreFlow`, `UiCatalogContent`, three test files | hub layout | default parameter; hub baselines unchanged |
| `ProfileNameField` | Profile Setup | same look | its baselines unchanged |
| `readCapped` | `PeopleFeatureEntry` | friend photos | same code moved; friend tests |

PIN reset also calls `clearAll()`, so it removes the picture too. That matches what it does to other data.

**Found, not changed here:** by reading the code, choosing a *friend's* photo with a PIN set should lose the unsaved form for the reason in T1. Not reproduced; proposed as separate work.

## Build plan

| # | Step | Files | Verified by |
|---|------|-------|-------------|
| 1 | `ProfilePicture`, contract | `core:domain`, `core:data` | compile, iOS klibs |
| 2 | Table, migration, repository, clear | `ProfilePicture.sq`, `2.sqm`, storage repositories | storage tests |
| 3 | `readPickedPhoto` | `feature:loan` | friend tests |
| 4 | `ProfileEditor` | `app` | `ProfileEditorTest` |
| 5 | Name field fix, avatar, screen, hub corner, strings ×3 | `shared`, `app` | previews, screenshots, touch targets |
| 6 | Wiring in `MoreFlow`, `ExpenseApp`, catalog | `app` | flow, back and lock tests |
| 7 | Baselines, spec, comparison | `app/src/test`, `design-system-spec` | `verifyAll`, `design-compare.py` |

Early option A code kept outside the branch is reused where it fits, after review; it was never compiled.

## Test plan

| Item | Test type | Location |
|------|-----------|----------|
| C1, C2, C4, C7, C12; back stack | Compose | `MoreProfileFlowTest`, `MoreFlowBackTest` |
| C3, C5, C6, C9, state transitions | unit | `ProfileEditorTest` |
| C8, C11, restart, atomic save | storage | `ProfilePictureStorageTest` |
| C14 | storage | `SqlDelightClearDataRepositoryTest` |
| Migration | storage | `ProfilePictureStorageTest`, `JournalQueriesTest` |
| C13, nothing above the lock | Compose | `MoreProfileFlowTest.c13_…` |
| States, light and dark, long name, 200 % font, 360×640 | screenshot | `MoreProfileScreenshotTest` |
| Same role, same size | bounds | `ProfileSharedPartsTest` |
| Wording in six languages | unit | `MoreProfileWordingTest` |
| iOS | build | `verifyIosCompat` |

**Cannot test in-session:** the real system photo picker with a real photo, with and without a PIN — manual check on a phone.

## Risks and mitigations

- `ExpenseApp` is already large — all logic sits in `ProfileEditor`; the app adds only creation and wiring.
- Migration on a real encrypted database — additive only; tested from versions 1 and 2.
- Phone-to-phone transfer: `allowBackup="false"` stops cloud backup, but some Android 12+ transfers may ignore it; the database is encrypted, and friends' photos are in the same position. Checked in stage 5; if a rule file is needed it covers both.
- Gradle downloads have failed in this environment — solved before any code is pushed; without a green `verifyAll` nothing ships.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| The app locks when the system picker opens | `ExpenseApp.kt` (`ON_STOP`), `SessionLock.kt` |
| State remembered inside the shell is lost on lock | `ExpenseApp.kt` gate; no saveable state holder found by search |
| Photos belong in the database | `Friend.sq`, `SqlDelightFriendRepository` |
| The app is excluded from Android backup | `AndroidManifest.xml` `allowBackup="false"` |
| Portrait only | `AndroidManifest.xml` |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Delete all data: also clear the name? | No — the name stays as today; only the picture goes |
| Ask before dropping unsaved edits on back? | No — same as the other More pages |

## As-built notes

- Built as option recommended above; no change to the data model or the contract.
- `ProAvatarEditSlot` (shared): the round press area now lies on top of the picture instead of clipping it, because it cut the camera badge at the edge — also fixed on Edit friend and New friend.
- `data_extraction_rules.xml` opts the whole app out of Android 12+ device-to-device transfer, which ignores `allowBackup="false"` (R9). A transferred database could not be opened: its key stays in the old phone's Keystore.
- The picture sheet may grow to full height, so "Remove picture" is in sight on a small phone.
- The greeting has no two-line cap: at 200% font the longest name needs three lines, and the page scrolls.
- Leaving the More tab with the page open (a tapped notification) drops the edits, as back does (`ProfileInTheWholeAppTest`, on the real app shell).
- The state tests sit in `ProfileEditorTest` and `MoreProfileFlowTest`; storage in `ProfilePictureStorageTest`. The lock and unreadable-photo cases are part of `MoreProfileFlowTest`, not separate files.

## Second review: locked name and picture crop

| Part | How |
|------|-----|
| Locked name | `ProfileEditorState.isNameLocked(signedIn)`: signed in, a name is there, and it was neither typed nor opened. `ProfileNameField(locked, onUnlock)` draws both forms in the same box, so nothing moves |
| Rules of the square | `CropFrame` and `CropSquare` in `shared` (`commonMain`): moves, resizes and scales in photo widths; inside, square, at least 25% of the width |
| Crop page | `ProPictureCropHost` in `ui/design`, placed last on both screens so back reaches it first; the corners opt out of the system back swipe |
| Opening a photo | `AndroidPhotoProcessor.openPickedPhoto` reads the file once, turns it the right way up and gives a preview (`PickedPhoto`) |
| Cutting | from the original, not the preview, by one matrix (rotation, cut, scale to at most 512 px); never enlarged; at most 16 megapixels are decoded |
| Lock and rotation | the crop is part of `ProfileEditor`, above the PIN gate. It is not written to disk: after Android ends the app the photo is chosen again, as before |

| Before | Trigger | While settling | After | Never shown |
|--------|---------|----------------|-------|-------------|
| Picture sheet | photo chosen | old picture, ring | crop page | the new photo as the picture |
| Crop page | Use this picture | preparing | page with the new picture | the old picture without a ring; the sheet |
| Crop page | back | — | picture sheet, old picture | the photo as the picture |
| Name locked | pencil | — | field open, cursor at the end | an empty field |

Proven by `CropFrameTest`, `PhotoCuttingTest`, `PictureCropGestureTest`, `ProfileEditorTest`, `MoreProfileFlowTest` and `MoreProfileScreenshotTest`. Friends use the same crop page since REQ-PRD-3 R23 (TD-PRD-3, Amendment 4).

## Third review: part of Your account

The page "Your profile" is gone; where the sections above name `MoreProfileScreen` or `MoreStep.Profile`, this holds instead.

| Part | How |
|------|-----|
| One page | `YourAccountScreen` takes the editor's state; `AccountHero` draws picture, name and the open name. `AccountPages.isOpen` alone says whether the page is open |
| Name | `ProfileEditor.startNaming`, `stopNaming`, `saveName`. `ProfileNameField(startsEditing, onDone)` opens with the keyboard up; the lock while signed in stays for the first start only |
| Picture | with `isAccount` every choice is stored at once by `keepPicture`; the first start still keeps its draft until the end |
| Confirmation | `ProfileNotice` says once what was saved, or that the picture was not; it also carries what changed to the profile copy |
| Friends' view | `AccountPageUi.isFriendsView`, switched by `ProHeaderIconToggle`; saved with the page, above the PIN lock |
| Back | the header and `ProScrollPage`'s back handler share one order; sheets and crop page are placed after it, so they answer first |
