# TD-UI-6 — Everyday refinements: Home order, split icon, Loans button, budget editing, report loading

> **Service:** `app`, `core:domain`, `shared`, `feature:loan`, `feature:sharedcost`, `feature:reports` · **Requirements:** REQ-UI-6 · **Screens:** 03, 03a, 09, 10, 12, 13, 27
> **Status:** ✅ Implemented · **Review:** full

## Scope

All of REQ-UI-6, option A. Not covered: the week chart, the main card's content, plan budgets, and the overlay for other dates in an open report.

## External interactions

| Surface | Change | App writes or reads it | Existing installs and data |
|---------|--------|------------------------|----------------------------|
| Database schema | none; the budget stays in the encrypted app metadata, same field | — | — |
| Shared preferences & keys | `quick_access_prefs`: added `section_order_version` (number); `main_card` no longer holds `Automatic` | both | safe: old names are read; the order is moved once in memory and written with the next change |
| Files, export and import, network, push, Android system | none. The Home layout is not in the backup format; the widget does not use the split icon | — | — |

## Solution per requirement

| Requirement | Solution | Where |
|-------------|----------|-------|
| R1 | New path in `ic_feat_split.xml`; every use goes through `ProIconGlyph.FeatSplit` | `shared` |
| R2, R6 | `HomeSection` lists Week before Today; the default layout and Reset follow it | `core:domain` |
| R3, R4 | `HomeMainCardChoice` is MyMonth, CurrentPlan; unknown names, `Automatic` included, become MyMonth | `core:domain`, `app` |
| R5 | `HomeLayout.fromNames` takes `isOldOrder`; a visible order equal to the old standard order is put in the new one | `core:domain`, `HomeLayoutStore` |
| R7 | `ProHeaderAddButton`, taken out of Shared costs and used by both | `shared` |
| R8–R10 | `MoreBudgetScreen` has a step (view, edit); both hosts pass what is known about the budget and stay open after Save | `app` |
| R11 | `ProLoadingMessage` (ring, title, detail) fills the page while the first report is prepared | `shared`, `feature:reports` |
| R12 | The holder starts when the shell says the screen has arrived; it keeps loading for 300 ms from its first frame | `feature:reports`, `app` |
| R13 | The visit keeps the categories' names and colours, so a covered page returns complete | `feature:reports` |

## New dependencies

None. `LocalNavAnimatedContentScope` is in `navigation3-ui` 1.0.1, already used (checked in the published library).

## Current state

- `HomeLayoutStore.save` writes every part on any change, so a saved order does not mean the user chose it.
- `selectedLabel` treats Automatic and CurrentPlan the same.
- `MoreBudgetScreen` holds `budgetEnabled` and `rawAmount` in `remember`; both are lost on recreation. Save closes it in `MoreFlow` and `ExpenseApp`.
- **Found here:** both hosts ignore a failed save and show the new amount anyway.
- **Found here:** both hosts report "no budget" until it has been read. With R10 this would open the keypad over an existing budget.
- `ReportsSession.visit` starts reading while the screen is first composed, so reading and drawing compete with the 280 ms slide.
- **Found here:** `ReportsFeatureEntry` reads the categories again on every return, so the page is null for a moment and the grey shapes show when coming back from an entry.
- **Found here:** when the page is null only because of the categories, `isLoading` is already false and the body is blank.
- **Found here:** Back while loading clears a restored list first instead of leaving Reports.

## Technical challenges

| # | Challenge | Why it is hard here | Requirement |
|---|-----------|---------------------|-------------|
| 1 | Move only untouched Homes to the new order, once | every save stores the full order, so untouched and chosen orders look the same | R5 |
| 2 | Protect a saved budget but let the first one be typed at once | two hosts, both unsure of the budget while it loads | R8–R10 |
| 3 | One loading picture, then a finished page | slide, reading, building and first drawing all start in the same frame | R11–R13 |

## Options

**1 · Home order**

| Criterion | A — compare on reading, mark on saving | B — rewrite the saved value at start | C — new order for new installs only |
|---|---|---|---|
| Meets R5 | yes | yes | no |
| Architecture, iOS | pure rule in `commonMain` | rule in Android storage | — |
| Risk and rollback | nothing written until the user changes something | writes at every first start | none |
| Testability | plain unit tests | needs storage | — |
| Size | S | S | XS |

**Recommended: A.** Someone who had chosen exactly the old standard order is moved too; it cannot be told apart, and one drag restores it.

**2 · Budget steps**

| Criterion | A — a step inside the screen | B — a second route in each host | C — keypad in a bottom sheet |
|---|---|---|---|
| Blast radius | one screen, small host changes | two navigation systems changed | one screen |
| Back | one handler, the same in all three entries | each host its own | sheet handler |
| Testability | screen alone | each host | screen alone |
| Size | S | M | S, not the approved design |

**Recommended: A.**

**3 · Opening a report**

| Criterion | A — start when the slide has ended | B — start at once, hold the result | C — fixed 280 ms delay |
|---|---|---|---|
| Work during the slide | none | reading and building | none |
| Reduced motion, slow phone, already open | follows the real transition | same | wrong when the time differs |
| Time to the page | slide + reading; reading is short | shortest | as A |
| Architecture | the shell passes one Boolean; the feature knows no navigation library | none | none |
| Size | S | S | XS |

**Recommended: A.** B can still make the slide stutter with a large history, which is what R12 forbids.

## Chosen design

- **Domain (`core:domain`, commonMain):** `HomeSection { QuickAccess, Bills, Capture, Week, Today }`; names are stored, so moving them is safe. `HomeMainCardChoice { MyMonth, CurrentPlan }`. `fromNames(order, hidden, shortcuts, mainCard, isOldOrder = false)`: when `isOldOrder` and the shown sections equal the old order without the hidden ones, they are sorted into the new order.
- **`HomeLayoutStore`:** `isOldOrder = section_order was saved && section_order_version is missing`; `save` writes version 2.
- **`shared` design:** `ProHeaderAddButton(text, onClick)` holds the 44dp height, `ProButtonSize.Sm`, plus and the 1.5 text-size rule. `ProLoadingRing` and `ProLoadingMessage(title, detail)` come out of `ProLoadingOverlay`, which uses them, so ring and text are one component.
- **Budget (`app`):** `sealed interface BudgetOnScreen { Reading; Known(money: Money?) }`. `MoreBudgetScreen(budget, homeCurrency, onSave: suspend (Money?) -> Boolean, onBack)`. Step and typed text are `rememberSaveable`. The first step is decided once, when the budget is known: none → edit, else → view. While saving, Save ignores further taps. `false` keeps the keypad and shows a Problem toast. Turning off that fails puts the switch back on.
- **Reports holder (commonMain):** `start()` is called by the page once `isArrived` is true and does nothing when already started. `shownJob` for the first page runs from creation, and from Try again. `tellWhenSlow` is used only when a page exists. `ReportsUiState.opening: PreparingDates?` names the dates while there is no page. The state is `isLoading` until page, first use or failure.
- **Reports visit:** the category look is collected in the visit's scope into a `StateFlow`; the page is shown when both are there. The 300 ms and the look are joined in the entry's derived phase, so no blank phase exists.
- **Reports UI:** `ReportsFlowContent` gets an outer `AnimatedContent` on Loading / Ready with `fadeDurationMillis`; the list behind a figure stays inside it, so a restored list appears without a slide. Failure and first use belong to Ready. `ReportLoading` (grey shapes) and its preview are deleted. With no page, Back always leaves.
- **Shell (`app`):** `rememberRouteArrived()` in `ui/shell` reads `LocalNavAnimatedContentScope.current.transition`: arrived when `currentState` and `targetState` are both Visible. It stays true once reached. `ReportsFlow` gets `isArrived`.
- **iOS:** enum, layout rule, holder and state are in `commonMain`; no new platform seam.
- **Security and privacy:** no network, no permission, nothing logged. The budget screen stays under the PIN lock as today. The typed amount kept across recreation stays in Android's saved state, like Quick Log's.

### Class relationships

```mermaid
classDiagram
  class HomeLayout { +fromNames(isOldOrder) }
  class HomeLayoutStore { +load() +save() }
  class HomeHost
  class MoreBudgetScreen
  class BudgetOnScreen { <<sealed>> }
  class BudgetRepository { <<interface>> }
  class ReportsSession
  class ReportsVisit { +holder +look }
  class ReportsStateHolder { +start() +retry() }
  class ReportsFlow
  class RouteArrived
  class ProLoadingMessage
  class ProLoadingOverlay
  class ProHeaderAddButton
  HomeHost --> HomeLayoutStore
  HomeLayoutStore --> HomeLayout
  MoreFlow --> MoreBudgetScreen
  ExpenseApp --> MoreBudgetScreen
  MoreBudgetScreen --> BudgetOnScreen
  MoreFlow --> BudgetRepository
  ExpenseApp --> BudgetRepository
  ExpenseApp --> RouteArrived
  ExpenseApp --> ReportsFlow
  ReportsFlow --> ReportsSession
  ReportsSession --> ReportsVisit
  ReportsVisit --> ReportsStateHolder
  ReportsFlow --> ProLoadingMessage
  ProLoadingOverlay --> ProLoadingMessage
  LoanListScreen --> ProHeaderAddButton
  SharedCostsHistoryScreen --> ProHeaderAddButton
```

New: `BudgetOnScreen`, `RouteArrived`, `ProLoadingMessage`, `ProHeaderAddButton`. Changed: all others except `HomeHost` and `BudgetRepository`.

### Database schema

**No schema change:** the budget keeps its field and its ×100 whole number; the Home layout is a preference.

## UX description

- **Goal and entry points:** Reports from Home and More, or the month-ready reminder; the budget from More, Home's card and Reports' Money tab; Loans from Home and More.

| Action | Where | What happens | Feedback | Reversible? |
|--------|-------|--------------|----------|-------------|
| Edit budget | budget, saved | keypad with the current amount | slides in as a step | Back |
| Save | keypad | stored; first step with the new amount | slides back; amount read aloud | Edit budget |
| Switch off | budget, saved | budget removed at once | switch moves, amount goes | switch on, type again |
| New loan | Loans header | the form, a step of `LoanFlow` (REQ-LOAN-1 R12) | ripple | back to the list |
| Open Reports | Home, More | ring, then the page | ring turns; "Loading your report" read once | Back |
| Main card opens on | Customize Home | Home's card changes at once | chip filled | tap the other |

- **Inert areas:** the budget amount and its card do not react to taps; only Edit budget does.
- **Touch targets:** New loan 44dp high, Edit budget 48dp, back 44dp tile.
- **Back and exit:** on-screen and system back are the same everywhere; see Navigation stack.
- **Accidental-action check:** a stray tap on the budget screen can at most open the keypad or move the switch. The switch still removes at once, as today.

## State matrix

| Screen | State | Condition |
|--------|-------|-----------|
| Budget | reading | `Reading`: header only |
| Budget | saved | `Known(money)`, step view |
| Budget | off | `Known(null)`, step view (after switching off or Back from switching on) |
| Budget | set a budget | `Known(null)`, step edit |
| Budget | edit budget | `Known(money)`, step edit; Save disabled at zero |
| Reports | loading | no page, no failure |
| Reports | page, first use, error | as REQ-REP-2 |
| Home | card on My month / on the plan | tapped label, else `mainCard` |

| # | Screen | Before | Trigger | Allowed while settling | After | Forbidden in between | Test |
|---|--------|--------|---------|------------------------|-------|----------------------|------|
| T1 | Budget | reading | budget arrives | reading | saved, or set a budget | keypad or off switch before a saved budget | `BudgetScreenTest` |
| T2 | Budget | edit | Save | edit with the typed amount | saved, new amount | old amount on the first step, off, closed screen | same |
| T3 | Budget | edit | Save fails | edit | edit, message | new amount on the first step | same |
| T4 | Budget | edit | Back | — | saved, old amount | typed amount | same |
| T5 | Budget | saved | switch off / on | — | off / set a budget | old amount in the keypad | same |
| T6 | Reports | Home | open | loading | page | shapes, chips, overlay, blank, page of zeros, first use | `ReportsTransitionsTest`, `ReportsOpeningTest` |
| T7 | Reports | loading | slide running | loading, nothing read | loading, reading | any read before arrival | `ReportsTransitionsTest` |
| T8 | Reports | error | Try again | loading | page or error | overlay, first use | same |
| T9 | Reports | entry on top | Back | — | page as left | loading, blank | `ReportsOpeningTest` |
| T10 | Reports | page | other dates | old page, then overlay | new page | full-page loading | `ReportsTransitionsTest` (kept) |
| T11 | Home | saved old order | first start after the update | — | new order | old order first | `HomeLayoutTest`, `HomeLayoutStoreTest` |

**How the state model rules them out:** "budget not known" and "no budget" are different values. The first step shows only the saved amount, never the typed one. Reports has one derived phase, so loading ends only with a page, first use or a failure.

## Navigation stack

| Screen | Entered from | On-screen back → | System back → | Owner |
|--------|--------------|------------------|---------------|-------|
| Budget, first step | More, Home, Reports | the opener | same | `ProFlatHeader` |
| Budget, edit a saved one | Edit budget | first step | same | `ProFlatHeader` of the step |
| Budget, set (opened without one) | the opener | the opener | same | same |
| Budget, set (switch turned on) | first step, off | first step, off | same | same |
| Reports, loading | Home, More, reminder | the opener | same | `ReportsFlow` |
| Loans, Shared costs, Customize Home | unchanged | unchanged | unchanged | unchanged |

Root rule: tab → Home → exit, unchanged. PIN lock covers all of them, unchanged. Predictive back from the edit step goes to the first step, not to the opener.

## Shared components

| UI role | Reuse / extract / new | Component | Screens |
|---------|-----------------------|-----------|---------|
| Header add button with words | extract | `ProHeaderAddButton` | Loans, Shared costs |
| Loading ring and words | extract | `ProLoadingRing`, `ProLoadingMessage` | Reports, `ProLoadingOverlay` (Reports, download) |
| Header, switch row, amount, keypad, card, button | reuse | `ProFlatHeader`, `proSwitchRow`, `AmountDisplay`, `NumericKeypad`, `ProCard`, `ProButton` SecondaryAccent | Budget |

Friends keeps its framed plus tile: it stands beside no words there and is outside the request.

## Engineering report

| Area | The design | When this changes later |
|------|------------|-------------------------|
| Data storage | one new preference number | the next order change raises the number and adds one old order to compare |
| Code relationships | pure rules in `commonMain`, screens get plain values | a section or card choice is one enum entry |
| APIs and contracts | `ReportsFlow` gets `isArrived`; `BudgetRepository` unchanged | other heavy screens can use `rememberRouteArrived` |
| Integration | shell passes one Boolean; features stay independent | iOS passes its own |

## Engineering trade-offs

| # | Decision | Options and their cost | Recommended | Why |
|---|----------|------------------------|-------------|-----|
| 1 | Who moves the old order | A: rule on reading · B: rewrite at start | A | no write without a change |
| 2 | When reading starts | A: after the slide, a little later · B: at once, may stutter | A | R12 |
| 3 | First drawing of the page | A: in one frame under the fade · B: in pieces | A | B is the flicker the request complains about; a dropped frame is hidden behind a still ring. Measured on a device |
| 4 | After Save | A: stay · B: close | A | the new amount is seen (approved) |

## Impact analysis

| Changed | Callers found (search) | Must not regress | Protected by |
|---------|------------------------|------------------|--------------|
| `HomeSection` order | `HomeScreen`, `CustomizeHomeScreen`, store, tests | saved names, hidden sections | `HomeLayoutTest` |
| `HomeMainCardChoice.Automatic` | `CustomizeHomeScreen`, `HomeModel`, six languages' strings | tapped label wins until restart | `HomeModelTest` |
| `ic_feat_split` | 6 uses in `shared`, `app`, `feature:sharedcost` | Friends icon | screenshots |
| `MoreBudgetScreen` | `MoreFlow`, `ExpenseApp`, `MoreScreenshotTest` | Home and Reports refresh after a change | wiring tests |
| Reports holder and session | `ReportsFeatureEntry`, `ExpenseApp`, tests | other dates, live changes, saved place, month-ready reminder | `ReportsTransitionsTest` |
| `ProLoadingOverlay` | Reports, download | look and Cancel | existing screenshots unchanged |

## Build plan

| # | Step | Files | Verified by |
|---|------|-------|-------------|
| 1 | Home order and card choice, tests first | `HomeLayout`, `HomeLayoutStore`, `HomeModel`, `CustomizeHomeScreen`, strings | `:core:domain` tests, `HomeLayoutStoreTest`, `HomeModelTest` |
| 2 | Icon, header button, loading message | `shared` design, Loans, Shared costs | bounds test, screenshots |
| 3 | Budget steps | `MoreBudgetScreen`, `MoreFlow`, `ExpenseApp`, strings | `BudgetScreenTest`, screenshots |
| 4 | Reports opening | holder, session, entry, flow, shell helper | transition tests, screenshots |
| 5 | Specs, baselines, documents | `design-system-spec`, requirements | `design-compare.py`, `verifyAll` |

## Test plan

| Requirement / case | Test type | Location |
|--------------------|-----------|----------|
| R2–R6 / C2, C4–C10 | unit | `HomeLayoutTest`, `HomeLayoutStoreTest`, `CustomizeHomeTest` |
| R3 / C3, C5 | unit | `HomeModelTest` |
| R1 / C1 | screenshot | Home, Shared costs, icon captures |
| R7 / C11 | bounds, 200% screenshot | new `HeaderAddButtonTest`, `LoanScreenshotTest` |
| R8–R10 / C12–C16, C22–C24 | Compose, state sequence, back from each entry | new `BudgetScreenTest`, `BudgetScreenshotTest`; `MoreFlowBackTest`, `ShellNavDisplayTest` for the openers |
| R11–R12 / C17–C20 | state sequence with a controlled source and clock | `ReportsTransitionsTest`, new `ReportsOpeningTest` |
| R13 / C21 | Compose | `ReportsOpeningTest` |
| Wording | unit | `EverydayWordingTest` |
| iOS | compile | `verifyIosCompat` |

**Cannot test in-session:** smoothness of opening Reports with 10,000 entries — needs a phone; manual check with a large history.

## As built

Option A was built for all three questions. Differences from the text above, none of them visible against the mockups:

- The holder takes `firstPageNeeds`, a suspend step the first page waits for; the session passes "the categories are known". The 300 ms and the look are joined there instead of in the entry.
- `ProButton` got one variant, `SecondaryAccent`: outlined with a blue label, as Edit budget is drawn.
- `AmountDisplay` lets the digits shrink further when text is enlarged, and its currency sign shrinks with them. The largest budget was cut off at 200% text. Add expense and Split use the same component and gain the same fix.
- The budget's switch row is 48dp high; it was 40dp and listed as too small.
- Saves run on the opener's scope and are awaited, so leaving the screen never stops one half-way.
- `MoreFlow` reads the budget again when its screen opens if the first read failed, so a budget that
  exists is never shown as empty or off (`MoreFlowBackTest`).

## Risks and mitigations

- An arrival signal that never comes would keep the ring forever — a test opens Reports through the real `ShellNavDisplay`, with and without reduced motion, and with a replaced route.
- Most Home screenshots change — reviewed state by state against the mockups.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| The first budget is typed directly; a saved one takes two steps | requester's stage 1 approval |
| The slide lasts 280 ms, the fade 200 ms | `Motion.kt` |
| Reading 10,000 entries is short enough after the slide | TD-REP-1 target of 300 ms; to be measured |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Opened without a budget: keypad at once, or the switch first? | Keypad at once, from Home, More and Reports |
| Saving fails | Stay on the keypad with the amount and say so |
| Implementation model | the current one, unless another is named |
