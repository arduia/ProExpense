# TD-SHC-2 — Split a bill in two steps

> **Service:** `feature:sharedcost` · **Requirements:** REQ-SHC-1 amendment (P1–P24, PC1–PC36) · **Screens:** 10 Shared Costs (total step, details step, Edit person)
> **Status:** ✅ Implemented

## Scope

The two-step split: people on the total step, and one details step that replaces today's details and
summary steps, for new, voice-started and saved splits. Not covered: History, Archived, the actions
sheet and dialogs, managing friends (names, pictures, contact info), stored data.

## External interactions

| Surface | Change | Existing installs |
|---------|--------|-------------------|
| Database, preferences, files, export/import, network, push, Android system | none | safe — `SaveSharedCostInput` and the repository contract are unchanged |

## New dependencies

No new dependency.

## Current state

- `SharedCostsFlow.kt` owns all state (`SharedCostDraft`, step enum `Loading, History, Archived, Input, Summary`) and one `BackHandler`.
- `SharedCostsInputScreen.kt` is one composable for the total and details, switched by `amountConfirmed`. The keypad edits `draft.rawTotal` directly; `preEditTotal` detects a changed total.
- `SharedCostsSummaryScreen.kt` shows the review and, with `readOnly`, a saved split.
- `viewingId` and `isSummaryReadOnly` are plain `remember`: after process death an edited saved split would be saved as a new one.
- Nothing clamps `payerIndex` / `settledIndices` when the count drops. The save use case falls back to "You" for an out-of-range payer, but the screen shows no payer.
- Friends are linked by name (`PersonKey`) and created on save (`linkFriends`). Edit person searches friends for the text in the field, so "Person 2" matches none; the details screen offers no friends; rows show numbers, not pictures.
- The code starts a new split on Custom; US-SHC-1 says Equal is the default.

## Technical challenges

| # | Challenge | Why it is hard here | Requirement |
|---|-----------|---------------------|-------------|
| C1 | One details screen for new, edited and view-only splits | two composables with overlapping content; deep links and archive flows depend on the summary step | P9, P10, P12 |
| C2 | Never show shares from a half-typed total | the keypad writes into the same draft the shares come from, and the outgoing screen keeps drawing during the slide | P3, P5, P11 |

| C3 | Put several friends into an existing split | typed names, payer, paid-back marks and hand-set shares all refer to positions | P18–P20 |

## Options

| Criterion | C1-A Two screens: total and details | C1-B Keep the input screen, add the summary's sections | C1-C Keep both screens, skip the summary for new splits |
|---|---|---|---|
| Architecture fit | one composable per step | one composable with four modes | two copies of the same role |
| Blast radius | flow, two screens, catalog, tests | flow, one large screen, tests | smallest |
| Risk | medium, covered by flow tests | medium; flags interact | low now, drift later |
| Testability | best | many flag combinations | saved and new differ |
| Size | M | M | S |

**Recommended: C1-A.** One screen per step, and saved and new splits cannot drift apart.
**Rejected:** B — mode flags multiply; C — a saved split would not open on the same screen (P12).

| Criterion | C2-A Entry values separate from the split | C2-B Keep writing into the split, snapshot before edit |
|---|---|---|
| Half-typed total | cannot reach the shares by construction | guarded case by case |
| Cancel an edit | drop the entry values | restore the snapshot |
| State | two extra saveable values | `amountConfirmed` + `preEditTotal` + a count snapshot |

**Recommended: C2-A.** iOS, privacy and offline are equal for every option (Android UI only).

| Criterion | C3-A Fill unnamed people by a pure function | C3-B Rebuild the people list from the ticks |
|---|---|---|
| Typed names, payer, marks | positions stay, so they stay right | must be matched again by name |
| Testability | plain unit tests in `commonMain` | same, more cases |

**Recommended: C3-A.** The link stays by name, as everywhere else in the app: no id column, no migration.

## Chosen design

- **Module impact:** `feature:sharedcost` (UI + `SharedCostSplitLogic`), `app` catalog and tests, strings en/th/my.
- **Steps:** enum becomes `Loading, History, Archived, Total, Details`.
- **State:** `entryTotal`, `entryCount`, `changingTotal` are `rememberSaveable` in the flow. Next commits them: a changed total or count → `withEvenParticipants`, otherwise `withParticipants`. `amountConfirmed` and `preEditTotal` go away. `viewingId` and `detailsReadOnly` become `rememberSaveable`.
- **Logic (`commonMain`):** `SharedCostSplitLogic.clampPayer(index, count)` → 0 when out of range; `clampSettled(set, payer, count)`. Applied on every count change.
- **Friends:** `SharedCostFriendSlots.apply(names, ticked, unticked)` in `commonMain` returns names, count and cleared positions. `ChooseFriendsSheet` holds its own ticks (`rememberSaveable`) and reports them only on Done. A null friend list means loading. Edit person passes an empty query while the name is still a placeholder. Friends already in the split are left out, as today. The shares card shows the same picture row (`SharedCostFriendSlots.add` for one tap); when no friend can be added it shows the Choose friends link.
- **Default mode:** `SharedSplitMode.Equal` for new and voice splits. Saved splits keep their own mode.
- **Errors:** Next disabled at total 0. Save guards on `canSave`.
- **Security and privacy:** unchanged; behind the PIN lock as today.

### Class relationships

```mermaid
classDiagram
  class SharedCostsFlow { <<changed>> steps, draft, entry values, BackHandler }
  class SharedCostsTotalScreen { <<new, from SharedCostsInputScreen>> }
  class SharedCostsDetailsScreen { <<new, replaces SharedCostsSummaryScreen>> readOnly }
  class SharedCostPeopleCard { <<changed>> 96dp }
  class SharedCostSharesCard { <<changed, was SharedCostPerPersonCard>> }
  class SharedCostPeopleSection { <<existing>> }
  class SharedCostSplitLogic { <<changed>> clampPayer clampSettled }
  class ChooseFriendsSheet { <<new>> }
  class ProFriendAvatarRow { <<new, shared ui/design>> }
  class SharedCostFriendSlots { <<new, commonMain>> apply }
  class FriendMatcher { <<existing, core:domain>> }
  SharedCostsFlow --> ChooseFriendsSheet
  SharedCostsFlow --> SharedCostFriendSlots
  SharedCostsFlow --> FriendMatcher
  SharedCostsFlow --> SharedCostsTotalScreen
  SharedCostsFlow --> SharedCostsDetailsScreen
  SharedCostsTotalScreen --> SharedCostPeopleCard
  SharedCostsDetailsScreen --> SharedCostPeopleCard
  SharedCostsDetailsScreen --> SharedCostSharesCard
  SharedCostsDetailsScreen --> SharedCostPeopleSection
  SharedCostsFlow --> SharedCostSplitLogic
```

### Database schema

**No schema change:** every value on the details step is already stored.

## UX description

| Action | Where | What happens | Feedback | Reversible |
|--------|-------|--------------|----------|------------|
| Type total, set people | total step | only the figures change | key and button ripple; count announced | yes |
| Next | total step | shares worked out, details opens | step slide | Back |
| Tap total or pencil | details | total step with current values | step slide | Back returns unchanged |
| Tap title | details | keyboard opens; its Done closes it | caret | yes |
| − / + | details | count changes, split evenly again | count announced | yes, but hand-set shares are replaced |
| Even / Custom | details | mode changes, shares kept | pill moves | yes |
| Tap a person | details | Edit person for that person | row ripple, sheet | yes |
| Choose friends | details | sheet with ticks; Done applies | ticks, count and share update in the sheet | closing the sheet changes nothing |
| Tap a friend's picture | details | fills the next unnamed person, or adds one and splits evenly | picture and name appear in the list | Choose friends, untick |
| Tap a friend's picture | Edit person | names this person | picture and name appear | type or pick another |
| Paid by, paid back, group cost, record | details | value changes | chip, row or switch | yes |
| Save split | details | stored; History (or origin) with toast | toast | edit or delete later |

- **Inert areas:** card backgrounds, headings, the shares header; the whole view-only screen except Back and More.
- **Touch targets:** 48dp buttons, 56dp rows, 36dp chips.
- **Accidental action:** a stray − or + can replace hand-set shares, as today; Save can be corrected with Edit.

## State matrix

| Screen | State | Condition |
|--------|-------|-----------|
| Total | zero / typed / 2 people / 20 people | `canSave(entryTotal)` false / true / `entryCount` = 2 / = 20 |
| Details | even / custom matches / custom differs | `mode`; share sum = or ≠ total |
| Details | 2 people / 20 people | `peopleCount` |
| Details | view only / editing | `detailsReadOnly` |
| Details | friends row / Choose friends link | a friend can be added / none can, or friends still loading |

| # | Before | Trigger | While settling | After | Never | Test |
|---|--------|---------|----------------|-------|-------|------|
| T1 | total $120, 4 | Next | total slides out | $30 each | share of $1 or $12, old count | `SplitTwoStepFlowTest.next_neverShowsPartialShares` |
| T2 | details | Back (new split) | details unchanged | total with the same values | $0, 2 people | `back_keepsEverything` |
| T3 | details | pencil, type, Back | old total on details | unchanged details | half-typed total | `cancelTotalChange_restoresDetails` |
| T4 | custom $70/$50 | pencil, Next, no change | – | $70/$50 | even shares | `unchangedTotal_keepsShares` |
| T5 | view only | Edit | same screen | editable, Save shown | History, empty split | `edit_unlocksInPlace` |
| T6 | editing | Back | same screen | stored values, view only | unsaved values, Save | `backFromEdit_showsStored` |
| T7 | details | Save | details unchanged | History with the split | empty split | `save_neverFlashesEmpty` |
| T8 | payer is person 4 | − | – | payer You | no payer selected | `removingPayer_fallsBackToYou` |
| T9 | details, unnamed | tick friends, Done | sheet closes over old rows | friends named, pictures | duplicate friend, empty rows | `chooseFriends_fillsUnnamed` |
| T10 | sheet opening | friends load | list area blank | friends | "No friends yet" | `friendsLoading_neverShowsEmpty` |
| T12 | details, unnamed | tap a friend | – | person 2 named, friend leaves the row | friend in both places, share of the old count | `tapFriend_fillsNextPlace` |
| T11 | search with matches | type further | previous rows | matches or Add | "No friends yet" | `search_neverFlashesEmpty` |

## Navigation stack

| Screen | Entered from | On-screen back = system back |
|--------|--------------|------------------------------|
| Total (new) | History, Home tile | where it was opened |
| Total (changing) | pencil on details | details, unchanged |
| Details (new) | Next | total, everything kept |
| Details (voice) | voice capture | leaves, as today |
| Details (view only) | History, Archived, Journal, Home | that origin |
| Details (editing) | Edit | view only |
| Choose friends, Edit person, group cost | details | closes the sheet |

One `BackHandler` in `SharedCostsFlow`; both back paths call the same function. The PIN lock covers everything, as today.

## Shared components

| Role | Reuse / extract / new | Component |
|------|-----------------------|-----------|
| Header, back, More | reuse | `ProFlatHeader`, `ProHeaderMenuButton` |
| Total | reuse; 40sp size option | `AmountDisplay` |
| Keypad | reuse, `fitHeight` on short screens | `NumericKeypad` |
| People card | reuse, one size | `SharedCostPeopleCard` (total, details) |
| Title | reuse | `SharedCostNoteField` |
| Friend row with tick | reuse | `ProSelectableCard` + `ProAvatar`, as in Plan's friend picker |
| Friend search | reuse | `SearchField` |
| Row of friend pictures | new, shared | `ProFriendAvatarRow` with a fading edge (details, Edit person) |
| Friend picture in a row | reuse | `ProAvatar` |
| Switch, mode, save | reuse | `ProSwitch`, `SegmentedToggle`, `ProButton` |

## Engineering trade-offs

| # | Decision | Options and cost | Recommended | Why |
|---|----------|------------------|-------------|-----|
| 1 | Where flow state lives | A: stays in the flow · B: new ViewModel (larger change) | A | matches today; no stored-data logic moves |
| 2 | Edit a saved split | A: unlock in place · B: a second step | A | no extra step, no slide between twins |

## Impact analysis

| Changed | Callers found (grep) | Must not regress | Protected by |
|---------|----------------------|------------------|--------------|
| `SharedCostsInputScreen`, `SharedCostsSummaryScreen` | flow, `UiCatalogContent`, 3 test classes | catalog, currency symbol | updated tests, screenshots |
| `SharedCostsFlow` | `SharedCostFeatureEntry` → `ExpenseApp` | Journal/Home deep links, voice, Home tile | signature unchanged; `SharedCostsDeepLinkAndNewSplitTest`, `SharedCostArchiveFlowTest` |
| Strings `shared_review`, `shared_summary_*`, `shared_split_sum`, `shared_uneven_split_prompt`, `shared_switch_to_custom` | sheet, summary, lint baseline | no unused or untranslated strings | Android lint |

## Build plan

| # | Step | Verified by |
|---|------|-------------|
| 1 | Story updates: US-SHC-1, 2, 3, 5 (friends included) | Step 4.5 audit |
| 2 | `clampPayer` / `clampSettled` with tests | module tests |
| 2b | `SharedCostFriendSlots` with tests | module tests |
| 3 | Compact people card, shares card, title field | screenshots |
| 4 | Total and details screens, Edit person last button | previews, screenshots |
| 4b | Choose friends sheet, friend pictures in Edit person and rows | previews, screenshots |
| 5 | Flow: steps, entry values, back, edit in place | flow tests T1–T8 |
| 6 | Strings en/th/my, catalog, remove the summary screen | lint |
| 7 | Spec, touch-target baseline lines cleared | `design-compare.py`, `verifyAll` |

## Test plan

| Item | Type | Location |
|------|------|----------|
| P2, P3, P5, P9–P17 and their cases | Compose flow test | `app/.../sharedcost/SplitTwoStepFlowTest` |
| P19, P20, P22 slot rules | KMP unit | `feature/sharedcost/src/commonTest` |
| P18, P21, P23 | Compose test and Roborazzi | `SplitFriendsTest`, `SplitTwoStepScreenshotTest` |
| Payer and paid-back clamping | KMP unit | `feature/sharedcost/src/commonTest` |
| P1, P4, P6, P7, states | Roborazzi, light and dark; card height and 360×640 / 200% bounds | `SplitTwoStepScreenshotTest` |
| P8, P13, P15 | Compose test | `SharedCostNameEditingTest` |
| Every row of the navigation table | Compose test | `SplitTwoStepFlowTest`, `SharedCostsDeepLinkAndNewSplitTest` |

**Cannot test in-session:** the feel of the slide and keyboard on a real phone — manual check.

## Risks and mitigations

- Deep-link and archive flows depend on the summary step — their existing tests are kept, only names change.
- Short phones — keypad keys shrink with `fitHeight`; checked at 360×640dp and 200% text.

## Open questions

| Question | Proposed default |
|----------|------------------|
| Start a new split on Even instead of Custom? | Yes: the story and the approved design say so |
| Open the keyboard for the title on arrival, as today? | No: it would hide the shares and choices |
| Last person in Edit person | One **Done** button instead of Done and Review |
| More friends ticked than people | The count grows and the bill is split evenly again |
| Payer removed by lowering the count | Payer becomes You |
| Where friends are chosen on the details step | Approved: picture row in the shares card (option 2) |

## As built

- Sheets use the app's shared sheet header: a smaller title and a close button the mockups did not draw.
- The disabled plus at 20 people uses the component's faded blue, not grey.
- In Edit person the list shows the name while it is typed. The keyboard stays closed whenever friends are offered.
- With no friend to offer, the picture row becomes a "Choose friends" link, so a new name can still be typed.
- A name typed twice is refused with a message; a typed name that is unticked stays listed until the sheet closes.
- Shares are written from whole cents; large ones used to be written as "1.0E7".
- Save acts only while the details step is current, so a second tap cannot store the split twice.
- Leaving an edit with Back drops the changes without asking (state matrix).
- Open: native check of the new Thai and Burmese wording; eight older sentences are still English there.

## Amendment — New friend form in Choose friends (REQ-SHC-1 P25)

- **One form.** `PeopleFeatureEntry.NewFriendForm` holds the sheet, the picture sheet and the photo picker; Friends and
  the split both use it. `feature:sharedcost` does not depend on `feature:loan`: it describes what it needs in
  `NewFriendRequest`, and `ExpenseApp` hands the form in through `SharedCostsOverlay(newFriendForm = …)`.
- **Ticks** moved from the sheet into `ChooseFriendsState`, one per opening, so a saved friend can be ticked from outside.
- **States between:** the saved friend is held in that state until the friends list reports them, so "No friends yet"
  never shows after a save and nobody is listed twice.
- **Back** closes the picture sheet, the form, Choose friends, then the details step.
- **PIN lock:** the photo picker sends the app to the background, which locks it and removes the shell. `FriendFormSession`
  (what is typed, the photo, the picker) and the split's saved state are therefore remembered above the lock, as Your
  profile does. The split's state is dropped as soon as the split leaves the back stack. Nothing shows while locked.
- A friend saved in the form stays saved when Choose friends is closed without Done.
