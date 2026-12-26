# TD-PRD-4 — Friends list: all friends, kept filter

> **Service:** `feature:loan` · **Requirements:** REQ-PRD-4 · **Screens:** 18 Friends list
> **Status:** ✅ Implemented

## Scope

REQ-PRD-4 R1–R14 (light design). Not covered: sorting, groups, more filters, an iOS screen.

## External interactions

| Surface | Before → after | App | Existing installs and data |
|---------|----------------|-----|----------------------------|
| Shared preferences | new file `friends_prefs`, key `filter` (`all`, `owes_you`, `you_owe`, `settled`) | writes and reads | safe: no value means All |
| Database, files, export and import, network, push, Android system | not touched | – | – |

`allowBackup="false"` and `data_extraction_rules.xml` already keep preferences out of cloud backup and device transfer.

## New dependencies

No new dependency.

## Current state

- `PeopleModel.rows(ledger, tab, …)` in `PeopleUseCases.kt` picks Open or Settled rows; `PeopleOverlay` keeps `openTab` and `query` with `rememberSaveable` and builds `PeopleUiState` in the same composition.
- `PeopleScreen` draws every row in one scrolling `Column`.
- A friend's page shows one currency (`detailBalance`).
- Small local settings already sit behind a contract over preferences: `ReminderStore` / `SharedPrefsReminderStore`, `HomeLayoutStore`.
- Journal's chip (`JournalChip`), row corners (`journalRowShape`) and bring-into-view logic are private to `feature:history`.

## Options

### Challenge 1 — keeping the chosen filter

| Criterion | A. Preference behind a contract | B. Column in `app_meta` | C. `rememberSaveable` only |
|-----------|--------------------------------|--------------------------|-----------------------------|
| Architecture fit | same as reminders | same as theme | as today |
| iOS | contract in `commonMain`, `NSUserDefaults` later | shared | none |
| Product principles | no name or amount stored | encrypted, for a value that is not private | fails R11 |
| Blast radius | one interface, one class, one module | schema, migration, snapshot, every fake | none |
| Risk | unknown value → All | migration of the encrypted database | – |
| Testability | fake store; real store under Robolectric | needs database | – |
| Size | S | M | XS |

**Recommended: A.** It is read before the first frame, so All never shows first (R13). B is read asynchronously and would need a waiting state. C forgets when the app closes.

### Challenge 2 — a longer list

| Criterion | A. `LazyColumn` with row shapes | B. Keep the `Column` |
|-----------|----------------------------------|-----------------------|
| Fit | same as Journal | as today |
| Performance | draws visible rows only, pictures included | draws every friend at once |
| New row in view (R12) | scroll to item | bring-into-view request |
| Size | S | XS |

**Recommended: A.** The list now holds every friend, not only open ones.

## Chosen design

- **`feature:loan` `commonMain`**
  - `enum class FriendFilter(val id: String) { ALL, OWES_YOU, YOU_OWE, SETTLED }` with `fromId`, unknown → `ALL`. Replaces `PeopleTab`.
  - `interface FriendFilterStore { fun load(): FriendFilter; fun save(filter: FriendFilter) }`.
  - `FriendFilterChoice(store)`: `current: StateFlow<FriendFilter>`, `choose(filter)` saves, `showAllForNewFriend()` does not save (R12).
  - `PeopleModel.friends(ledger, friends, now, emptyCurrency)` returns every row once, in R2 order and with R3 collapsing. `PeopleModel.matching(rows, filter)` applies R5, then `filterByName`.
  - `PersonLedger.otherSettled(personKey, currency)` in `core:domain` gives settled items of currencies with nothing open (R14).
- **`feature:loan` `androidMain`**: `SharedPrefsFriendFilterStore`, `loanPlatformModule` (added in `ExpenseApplication` and `WholeAppTest`), `PeopleOverlay`, `PeopleScreen`, `PeopleUiModels`, strings in en, th, my.
- **`shared`**: extract `ProChoiceChips` and `ProSurfaceChip` (Journal's chip) and `proListRowShape` (Journal's row corners). Journal uses the extracted parts with no visual change.
- **UI state:** `PeopleUiState` gets `filter`, `totalInFilter`, `hasFriends`, `showTotals`; `openTab` and `totalInTab` go. `PersonRowUi` gets `tone` (owes you, you owe, neutral), which colours settled and even rows muted (R8).
- **Even balance** (open both ways, same amount): the row says "even" in the muted colour instead of "owes you $0.00".
- **Platform and iOS:** no `expect`/`actual`; both iOS targets compile the contract and logic.
- **Errors:** an unknown stored value reads as All. A failed write keeps the choice for this visit.
- **Security and privacy:** the stored word names no friend and no amount. The PIN lock covers the screen as today.

### Class relationships

```mermaid
classDiagram
  class PeopleOverlay
  class FriendFilterChoice {
    +current: StateFlow~FriendFilter~
    +choose(filter)
    +showAllForNewFriend()
  }
  class FriendFilterStore {
    <<interface>>
    +load() FriendFilter
    +save(filter)
  }
  class SharedPrefsFriendFilterStore
  class PeopleModel {
    +friends()
    +matching()
    +filterByName()
  }
  class ObservePeopleUseCase
  class PeopleScreen
  PeopleOverlay --> FriendFilterChoice
  FriendFilterChoice --> FriendFilterStore
  FriendFilterStore <|.. SharedPrefsFriendFilterStore
  PeopleOverlay --> ObservePeopleUseCase
  PeopleOverlay --> PeopleModel
  PeopleOverlay --> PeopleScreen
  PeopleScreen --> ProChoiceChips
```

New: `FriendFilterChoice`, `FriendFilterStore`, `SharedPrefsFriendFilterStore`, `ProChoiceChips`. Changed: `PeopleOverlay`, `PeopleModel`, `PeopleScreen`. Unchanged: `ObservePeopleUseCase`.

### Database schema

**No schema change:** the filter is a setting of this phone, not part of the notebook.

## UX description

- **Goal and entry points:** find a friend or see who owes. Opened from Home's shortcut, Reports and links to Friends.

| Action | Where | What happens | Feedback | Reversible |
|--------|-------|--------------|----------|------------|
| Choose a filter | chip row | list changes in the same frame, back to its top; choice kept | chip fills, "selected" announced | choose another |
| Type a name | search, above 10 friends | list narrows within the filter | "2 of 12 friends" | clear |
| Show all friends / Search all friends | empty message | chooses All; search keeps the text | list appears | choose another |
| Open a friend | row | friend's page | ripple | back, same filter |
| Add friend | `+` | sheet; after saving All, new row tinted and scrolled into view above the toast | toast with **View** | – |

- **Inert areas:** totals card, card gaps, message text.
- **Touch targets:** chips 36dp high as in Journal; buttons and links 48dp; rows 68dp.
- **Non-gesture alternatives:** none needed; the sideways chip row also scrolls the chosen chip into view.
- **Back and exit:** friend's page → list; list → the screen that opened it. The filter is already kept.
- **Accidental-action check:** a stray tap changes only the view; the chosen chip stays visible.

## State matrix

| State | Condition |
|-------|-----------|
| Loading | data is `null` → header only |
| Content | data loaded, rows not empty |
| Everyone settled | no open item anywhere → totals hidden |
| Filter with no match | friends exist, query blank, no row in the filter |
| Search with no match | query not blank, no row |
| No friends yet | loaded, no friend and no ledger person → filter, totals and search hidden |

| Before | Trigger | While settling | After | Forbidden | Test |
|--------|---------|----------------|-------|-----------|------|
| – | open with Settled kept | header only | Settled list | All chosen, any message | `FriendsFilterTest` |
| any filter | choose a chip | nothing between | new list | message, old rows under the new chip | `FriendsFilterTest` |
| content | type or clear | nothing between | narrowed or full | filter message while typing | `FriendsFilterTest` |
| filter empty | Show all friends | nothing between | All | "No friends yet" | `FriendsFilterTest` |
| search empty | Search all friends | nothing between | matches under All | filter message | `FriendsFilterTest` |
| any filter | Save friend | previous list until saved | All, new row in view | "No friends yet", row missing | `FriendsAddTest` |
| friend's page | back | – | same filter | All | `FriendsFilterTest` |
| Owes you | settle on friend's page, back | previous balance until saved | friend gone from Owes you | – | `FriendsFilterTest` |

Rows and messages come from the same data, filter and query in one composition, so chip and list cannot disagree. Every message needs loaded data.

## Navigation stack

| Screen | Entered from | On-screen back → | System back → | Owner |
|--------|--------------|------------------|---------------|-------|
| Friends list | Home, Reports, links | opener | opener | `ProFlatHeader` system back |
| Friend's page | row, toast **View** | Friends list, or the opener when opened directly | same | `ProFlatHeader` system back |
| New friend sheet | `+` | – | Friends list | `ProBottomSheetHost` |

No route changes. Root rule and PIN lock as today.

## Shared components

| Role | Reuse / extract | Component | Screens |
|------|-----------------|-----------|---------|
| Header, add button | reuse | `ProFlatHeader`, `ProHeaderIconButton` | many |
| Filter chips | extract | `ProChoiceChips`, `ProSurfaceChip` | Friends, Journal |
| Lazy card rows | extract | `proListRowShape` | Friends, Journal |
| Search | reuse | `SearchField` | Friends, Journal |
| Messages | reuse | `ProMessageState` (replaces two hand-built ones) | Friends, Journal |
| Toast | reuse | `ProToastHost` | many |

## Engineering report

| Area | The design | When this changes later |
|------|------------|-------------------------|
| Database schema | no change | – |
| Code relationships | screen → choice → store contract | another store or an iOS one plugs in behind the contract |
| Data storage | one word in app preferences | a new filter is a new id; older apps read it as All |
| Contracts | `FriendFilterStore` new, `PeopleTab` removed (used in `feature:loan` only) | – |
| Integration | one more Koin module in the app and in `WholeAppTest` | – |

## Impact analysis

| Changed | Consumers (searched) | Must not regress | Protected by |
|---------|----------------------|------------------|--------------|
| `PeopleTab`, `PeopleModel.rows` | `PeopleFeatureEntry`, `PeopleUseCasesTest` | per-currency balances | rewritten unit tests |
| `PeopleScreen` parameters | `PeopleOverlay`, `PeopleScreenshotTest`, `FriendsScreenshotTest` | late badge, same-friend question | baselines |
| `JournalChip`, `journalRowShape` | Journal list and search | Journal pixels | Journal baselines unchanged |
| Friend's page items | `PeopleOverlay` | net and settle up count one currency only | unit and interaction tests |
| Strings `people_tab_*`, `people_empty_*` | `PeopleScreen` only | wording rules | `FriendsWordingTest` |

Detekt baselines of `feature:loan` name the changed signatures and are regenerated.

## Build plan

| # | Step | Verified by |
|---|------|-------------|
| 1 | Update US-PPL-1 and US-PPL-5; amend REQ-PRD-1 R14 and REQ-PRD-3 R3 | story audit |
| 2 | Filter, store contract, model, `otherSettled`, with tests first | `:feature:loan` and `:core:domain` tests |
| 3 | Preference store and Koin module | store test |
| 4 | Extract shared chips and row shape; Journal uses them | Journal baselines |
| 5 | Screen, messages, strings, previews | Roborazzi |
| 6 | Overlay wiring, new row in view, R14 | interaction tests |
| 7 | Baselines, design compare, audit | `verifyAll` |

## Test plan

| Item | Test | Location |
|------|------|----------|
| R2–R5, R7, C1–C8 | unit | `FriendsListModelTest` |
| R11, R12 rules | unit with fake store | `FriendFilterChoiceTest` |
| R11 restart, unknown value | Robolectric | `SharedPrefsFriendFilterStoreTest` |
| R4, R7, R9–R13, C9–C14, state matrix | whole-app interaction | `FriendsFilterTest`, `FriendsAddTest` |
| R14, C15 | unit and interaction | `PersonLedgerTest`, `FriendsFilterTest` |
| Navigation rows | interaction | `FriendsFilterTest` |
| Same chip and row on Friends and Journal | bounds | `FriendsFilterTest` |
| R6, R8, every state | Roborazzi light, dark, 200% font, 360 dp | `FriendsListScreenshotTest` |

**Cannot test in-session:** TalkBack on a real device. Manual check: chips announce "selected".

## Risks and mitigations

- A kept filter can make friends seem missing → the chosen chip is always visible, and every empty message offers all friends.
- Extracting Journal's chip could shift Journal → its baselines must stay identical.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| Preferences never leave the phone | `AndroidManifest.xml`, `data_extraction_rules.xml` |
| **Clear all data** leaves preferences such as Home's layout alone | `SqlDelightClearDataRepository` |
| A friend's page shows a single currency today | `PeopleOverlay`, `toDetailUi` |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Does adding a friend replace the kept filter? | No; only the user's own choice is kept |
| Does **Clear all data** reset the filter? | No, as with Home's layout |
| What does a balance that cancels out say? | "even", in the muted colour |

## As-built notes

- List tests and baselines have their own classes, `FriendsListModelTest` and `FriendsListScreenshotTest`; `PeopleScreenshotTest` keeps the friend's page.
- The end of the list leaves room for the toast, so the last friend can be scrolled clear of it.
- When the amount does not fit beside the name it moves under it; a long subtitle takes the full width instead of being squeezed.
- A friend's page opened without a currency (toast **View**, links) opens on an open balance first.
- A balance that cancels out says "even" on the friend's page too.
- The app's test process has 2 GB of memory; the longer suite ran out of Gradle's default 512 MB.
- The list keeps its position when a friend is closed, and starts at the top after a filter change.
