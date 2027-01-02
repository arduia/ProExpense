# TD-SHC-4 — Who is in a split, and a face for new friends

> **Service:** `feature:sharedcost`, `feature:loan` · **Requirements:** REQ-SHC-4, REQ-PRD-3 R27 · **Screens:** 10, 18
> **Status:** ✅ Implemented

## Scope

REQ-SHC-4 R1–R10 and REQ-PRD-3 R27. Not covered: the title of an unnamed split outside the Shared Costs list.

## External interactions

| Surface | Before → after | Direction | Existing installs and data |
|---------|----------------|-----------|----------------------------|
| Database schema | none (version 11); `person.avatar_index` is filled for new friends | both | safe |
| Shared preferences & keys | none | — | safe |
| Files on the device | none | — | safe |
| Export & import format | none; a friend's avatar is already in it | — | safe |
| Network API (Drive files) | none; a friend's avatar is already in it | — | safe |
| Push messages | none | — | safe |
| Android system & other apps | none | — | safe |
| Libraries, SDKs & build plugins | none | — | safe |

## Solution per requirement

| Requirement | To build | General solution | Built with | Where |
|-------------|----------|------------------|------------|-------|
| R1–R3 | Row of faces | Shared component: overlapping avatars, then a count | Compose (existing) | `ui/design/AvatarStack.kt` |
| R4–R7 | Title of a split | Pure rule that returns name, people or count | Kotlin (own code) | `SplitListTitle`, `commonMain` |
| R2, R8 | Right face for each person | Join each split with the friends already observed | coroutines Flow (existing) | `SharedCostFeatureEntry` |
| R10 | Swipe to archive | The existing swipe opens the existing archive question; confirming it shows the Undo message | Compose (existing) | `SharedCostsHistoryScreen`, `SharedCostsFlow` |
| R9 | One spoken row | Semantics on title and faces | Compose (existing) | `SharedCostHistoryRow` |
| PRD-3 R27 | Random avatar | One rule picks an unused avatar; form, one-tap add and `ensure` call it | `kotlin.random` (built in) | `FriendAvatars` in `core:domain` |

No new dependency and no version change.

## Current state

- `SharedCostFeatureEntry.toHistoryItemUi` builds the rows from `SharedCost`; `friends` is observed beside it and is null until loaded.
- `SharedCostHistoryRow` draws icon, title, meta and total in Recent splits and Archived. Both screens compose every row in a scrolling `Column`.
- `SharedCostsFlow` stores the localized `shared_split_default_title` when no name is given. Its wording never changed in any release.
- `SharedCostsFlow` uses the title of the row in the delete and archive questions and in the archive and restore messages.
- `UnnamedPerson.matches` recognises "Person 3"; the wording is the same in every language.
- New friends are stored by `createFriend` (form, one-tap add) and by `FriendRepository.ensure` (loan with a new name, plan).
- `FriendFormSession` lives as long as the app and holds the open form under the PIN lock.

## Technical challenges

| # | Challenge | Why it is hard here | Requirement |
|---|-----------|---------------------|-------------|
| C1 | Know that a split has no name | The default title is stored as text, in the language of that day | R5, R7 |
| C2 | An unused avatar at the first frame | The friends are read from the database after the sheet opens | PRD-3 R27 |
| C3 | A long list of pictures | Every row is composed at once, now with up to five faces each | R1, constraints |

## Options

**C1**

| Criterion | A — compare with the three known defaults | B — store "no name" in a new column | C — read the default of every language at run time |
|-----------|------------------------------|---------------------|----------------------|
| Architecture fit | Pure rule in `commonMain` | Schema, backup and Drive format | Android resources only |
| iOS compatibility | Works | Works | Needs another way |
| Product principles | Good | Good | Good |
| Blast radius | One file | Storage, backup, sync, every title | One file |
| Risk and reversibility | None | Migration; older splits need A anyway | None |
| Testability | A test compares it with the resources | Migration tests | Needs Android |
| Effort | Small | Large | Small |

**Recommended:** A. **Rejected:** B, older splits would need A as well; C, ties a shared rule to Android.

**C2**

| Criterion | A — the form session already knows the friends | B — pick any, change it when the friends arrive | C — wait for the friends |
|-----------|------------------------------|---------------------|----------------------|
| Product principles | Right at once | The picture changes before the eyes | An empty circle |
| Blast radius | `FriendFormSession` | Controller | Form |
| Testability | Good | Good | Good |
| Effort | Small | Small | Small |

**Recommended:** A. When the friends are still unknown, any avatar is taken and stays. **Rejected:** B and C break "never flashes".

**C3**

| Criterion | A — lazy list | B — keep the column |
|-----------|---------------|---------------------|
| Product principles | Smooth at any length | Opens slower with each split |
| Risk | Scroll tests need the list node | None |
| Effort | Small | None |

**Recommended:** A, in both lists.

## Chosen design

- **Module impact** (dependency order): `core:domain` `FriendAvatars` (new) → `core:storage` `ensure` (changed) → `shared` `ProAvatarStack` (new) → `feature:loan` `FriendFormController`, `FriendFormSession`, `AddFriendController` (changed) → `feature:sharedcost` `SplitListTitle` (new), entry, row, both lists (changed).
- **Contracts:** no repository interface changes.
- **Data:** no schema change. `avatar_index` is written for a new friend instead of null.
- **Logic:**
  - `FriendAvatars.pick(friends: List<Friend>, random: Random): Int` — one of the unused, else any of `FRIEND_AVATAR_COUNT`.
  - `SplitListTitle.of(title: String, others: List<String>)` returns `Named(text)`, `People(names, more)` (at most three names) or `Others(count)`.
  - `ensure` picks inside its transaction, only for a person who was not a friend. A person who is one keeps the picture.
  - The form picks at opening. An empty avatar in the draft still means "the initial", so **Remove picture** works as before.
- **UI architecture:** `SharedCostHistoryItemUi` gains `more`, `isNamed` and `faces`; `fullTitle` is the one text used in questions and messages. The list counts as loading until splits and friends are both there.
- **Platform seams and iOS:** rules in `commonMain`, no seam.
- **Errors and edge handling:** a friend without a loadable photo shows the initial (existing `ProAvatar`).
- **Security and privacy:** nothing new is stored or sent; faces show behind the PIN.

### Class relationships

```mermaid
classDiagram
  class FriendAvatars { <<new>> +pick(friends, random) Int }
  class SplitListTitle { <<new>> +of(title, others) }
  class ProAvatarStack { <<new>> }
  class FriendFormSession { <<changed>> }
  class FriendFormController { <<changed>> }
  class AddFriendController { <<changed>> }
  class SqlDelightFriendRepository { <<changed>> +ensure(name) }
  class SharedCostFeatureEntryImpl { <<changed>> }
  class SharedCostHistoryRow { <<changed>> }
  class ProAvatar { <<existing>> }
  FriendFormSession --> FriendFormController
  FriendFormSession --> FriendAvatars
  AddFriendController --> FriendAvatars
  SqlDelightFriendRepository --> FriendAvatars
  SharedCostFeatureEntryImpl --> SplitListTitle
  SharedCostFeatureEntryImpl --> SharedCostHistoryRow
  SharedCostHistoryRow --> ProAvatarStack
  ProAvatarStack --> ProAvatar
```

### Database schema

**No schema change:** the avatar column exists, and the title is a display rule.

## UX description

- **Goal and entry points:** recognise a split by its people. The list opens after Save split, as today.

| Action | Where | What happens | Feedback | Reversible? |
|--------|-------|--------------|----------|-------------|
| Tap a row | Whole card, faces included | Opens the split | Ripple on the card | Back |
| Swipe left | Recent splits | Asks whether to archive the split | Blue background with the archive icon, then the question, then the message | Cancel, back; Undo |
| Open New friend | As today | A random avatar is there | — | Change or remove it |

- **Inert areas:** the faces have no tap of their own.
- **Touch targets:** the card only.
- **States and limits:** one face to five, then a count; three names at most.
- **Non-gesture alternatives:** delete is also in the split's More menu.
- **Back and exit:** unchanged.
- **Accidental-action check:** a swipe by accident only opens the question; after confirming, Undo is in the message, and Archived keeps the split.

## State matrix

| Screen | State | Condition |
|--------|-------|-----------|
| Shared Costs, Archived | Loading | splits or friends not loaded yet |
| | Empty | both loaded, no split in this list |
| | Rows | both loaded, one or more |
| New friend | Random avatar | opened |
| | Other avatar, photo | chosen |
| | Initial | Remove picture |

| Screen | Before | Trigger | Allowed while settling | After | Forbidden | Test |
|--------|--------|---------|------------------------|-------|-----------|------|
| Shared Costs | closed | open | header only | rows with faces | Empty; an initial where an avatar belongs; "Shared split" | `SharedCostListStateTest` |
| Shared Costs | rows | a friend's picture or name changes | old row | new row | Empty, Loading | same |
| Shared Costs | rows | swipe | the row springs back under the question; it leaves after Archive | without the row, message with Undo (Cancel, back: as before) | the row gone before Archive; a question without the name; Empty while rows remain; a coloured gap after Undo | `SharedCostArchiveFlowTest` |
| Shared Costs | rows | archive, restore, delete | old list | new list | Empty while rows remain | `SharedCostArchiveFlowTest` |
| New friend | closed | open | — | random avatar | the initial | `NewFriendAvatarTest` |
| New friend | random avatar | type, friends change, PIN lock and unlock | same avatar | same avatar | another avatar | same |

The list is null until both sources have answered, so "empty" can only come from a loaded list.

## Navigation stack

No route, back target or `BackHandler` changes. PIN lock covers both screens as today.

## Shared components

| UI role | Reuse / extract / new | Component | Screens |
|---------|-----------------------|-----------|---------|
| One face | reuse | `ProAvatar` Small, 28dp | all |
| Row of faces | new: none overlaps avatars today | `ProAvatarStack` | Recent splits, Archived |
| Row | changed | `SharedCostHistoryRow` | Recent splits, Archived |

## Engineering report

| Area | The design | When this changes later |
|------|------------|-------------------------|
| Database schema | No change | A "no name" column can be added later; the rule stays for older splits |
| Code relationships | One rule each for avatar and title | A new way to add a friend calls `FriendAvatars.pick` |
| Data storage | Existing avatar column, already in backup and Drive | More avatars: raise the count |
| APIs and contracts | No interface changes | — |
| Integration | `ProAvatarStack` knows nothing of splits | Plans or Journal can use it |

## Engineering trade-offs

| # | Decision | Options and their cost | Recommended | Why |
|---|----------|------------------------|-------------|-----|
| 1 | Where the avatar is picked | In storage for everybody: cannot tell "removed" from "not chosen" · At each entry: three calls | Each entry | Remove picture keeps working |
| 2 | Waiting for friends | Rows at once with initials that turn into faces · Wait for both | Wait for both | Nothing flashes; both are local reads |
| 4 | Swipe acts at once or shows a button first | Button first, as on Home: one more tap · At once, as this list does today | ~~At once~~ Asks first, changed by the requester after trying it | A shortcut to Archive in the More menu, with the same question |
| 3 | Avatar on two phones | Same one possible when both add offline | Accept | Harmless; the user can change it |

## Impact analysis

| Changed symbol | Callers found | Must not regress | Protected by |
|----------------|---------------|------------------|--------------|
| `SharedCostHistoryRow`, `SharedCostHistoryItemUi` | both lists, previews, `SharedCostsFlow`, 5 tests | tap, swipe, archive and delete messages | existing flow tests |
| `FriendRepository.ensure` | `LoanFeatureEntry` ×2, `PlansFeatureEntry`, `FriendFormController`, tests | existing friends keep their picture | `SqlDelightFriendRepositoryTest` |
| `FriendFormController` | `FriendFormSession` ×2, `FriendFormHost` | Edit info, photo, Remove picture | `FriendFormControllerTest` |
| `AddFriendController` | split and Friends screens | questions about names | `AddFriendControllerTest` |

## Build plan

| # | Step | Verified by |
|---|------|-------------|
| 1 | `FriendAvatars`, `SplitListTitle` with tests | module unit tests |
| 2 | `ensure`, one-tap add, form and session | storage and loan tests |
| 3 | `ProAvatarStack`, row, both lazy lists, strings in en, th, my | compile, previews |
| 4 | Entry wiring and loading rule | state tests |
| 5 | Baselines, specs, `verifyAll` | Roborazzi, `design-compare.py` |

## Test plan

| Requirement / case | Test type | Location |
|--------------------|-----------|----------|
| REQ-SHC-4 R4–R7, C2–C5, C7, C9 | unit | `SplitListTitleTest` (`commonTest`) |
| R7 defaults equal the resources | Robolectric, en, th, my | `SplitWordingTest` |
| R1–R3, C1, C6, C10 | Compose UI, bounds | `SharedCostListRowTest` |
| R8, C8, state matrix | Compose UI with delayed fakes | `SharedCostListStateTest` |
| R9, C13 | Compose semantics | `SharedCostListRowTest` |
| C11, C12 and designed states | Roborazzi | `SharedCostsScreenshotTest` |
| PRD-3 R27, C33, C34, C36 | unit, Compose UI | `FriendFormControllerTest`, `NewFriendAvatarTest` |
| C37 | unit | `FriendAvatarsTest` |
| C35, C38 | storage, unit | `SqlDelightFriendRepositoryTest`, `AddFriendControllerTest` |

**Cannot test in-session:** TalkBack on a phone; manual check proposed.

## Risks and mitigations

- A split the user names exactly "Shared split" shows its people — accepted, the name is not lost.
- Random pictures make tests unstable — the random source is passed in; tests fix it.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| The default title never changed | `git log -G shared_split_default_title` on the string files |
| "Person 3" is the same in every language | only `values/strings.xml` has it; `UnnamedPerson` |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Should the delete and archive questions use the title of the row? | Yes: "Ben, Dee, Mia" instead of "Shared split" |
