# TD-EVT-1 — Closed filter label and add-expense action

> **Service:** `feature:eventbudget` · **Requirements:** REQ-EVT-1 R2, R15, R16 · **Screens:** 07 Event Budget, 08 Event Detail
> **Status:** 📝 Proposed

## Scope

Rename the list filter, rename the add action and hide add actions on closed events. Not covered: the 24h edit window itself, event data, Quick Log.

## Solution per requirement

| Requirement | Solution | Where |
|-------------|----------|-------|
| R2 | Rename enum entry `Past` to `Closed`, string `events_filter_past` to `events_filter_closed` ("Closed" / th / my) | `EventBudgetListScreen.kt`, `res/values*/strings.xml` |
| R15 | `event_add_tagged` becomes `event_add_expense_action` = "Add Expense" (plus icon unchanged) | `EventDetailScreen.kt`, strings |
| R16 | New `canAddExpenseToEvent(status)` in `commonMain`; the entry sets `showAddExpense` from it and the detail screen drops the disabled bottom button | `EventBudgetUseCases.kt`, `EventBudgetFeatureEntry.kt`, `EventDetailScreen.kt` |

## New dependencies

No new dependency.

## Current state

- `EventBudgetListScreen.kt`: `EventListFilter.Past -> events.filter { it.isClosed }` (already closed only).
- `EventBudgetFeatureEntry.kt:292,325`: `showAddTagged = !isReadOnly`, so a closed event inside 24h still shows the action.
- `EventDetailScreen.kt:118-154`: header action when `showAddTagged`; disabled bottom "Add expense" button when `readOnly`.
- `isEventReadOnly` in `commonMain` is unchanged and still governs editing.

## Options

| Criterion | A. Visibility from status (recommended) | B. Keep `isReadOnly`, hide only the bottom button | C. UI-only: hide when `state.isClosed` |
|-----------|----------------------------------------|---------------------------------------------------|----------------------------------------|
| Architecture fit | Rule in `commonMain` | Leaves the grace-window loophole | Rule in the composable |
| iOS compatibility | Shared | n/a | Not shared |
| Product principles | Matches R16 | Violates R16 | Matches R16 |
| Blast radius | Entry + screen + preview data | Small | Small |
| Risk and reversibility | Low, one function | Does not meet the request | Low |
| Testability | Plain unit test | | Needs a UI test |
| Effort and size | Small | Small | Small |

**Recommended:** Option A. **Rejected:** B (does not meet R16), C (business rule in UI, untestable without Compose).

## Chosen design

- **Module impact:** `feature:eventbudget` only (commonMain function, androidMain UI, strings in en/th/my, preview data).
- **Contracts:** none changed. `EventDetailUiState.showAddTagged` is renamed `showAddExpense`; it is internal to the module.
- **Data:** none.
- **Logic:** `fun canAddExpenseToEvent(status: EventStatus): Boolean = status == EventStatus.ACTIVE`. Archived events are not reachable from the list and also get false.
- **UI architecture:** the bottom disabled button is removed; `readOnly` still drives the read-only notice. A closed event with no linked expenses shows a one-line empty note (decision D2).
- **Platform seams and iOS:** pure Kotlin in `commonMain`, no seam; `verifyIosCompat` covers it.
- **Errors and edge handling:** closing or reopening re-derives the state, so the action disappears or returns in the same emission.
- **Security and privacy:** none.

### Class relationships

```mermaid
classDiagram
  class EventBudgetUseCases {
    +canAddExpenseToEvent(status) Boolean
    +isEventReadOnly(status, closedAt, now) Boolean
  }
  class EventBudgetFeatureEntry {
    +toDetailState() EventDetailUiState
  }
  class EventDetailUiState {
    +showAddExpense Boolean
    +readOnly Boolean
  }
  class EventDetailScreen
  class EventBudgetListScreen
  EventBudgetFeatureEntry --> EventBudgetUseCases
  EventBudgetFeatureEntry --> EventDetailUiState
  EventDetailScreen --> EventDetailUiState
  %% new: canAddExpenseToEvent · changed: EventBudgetFeatureEntry, EventDetailUiState (rename), EventDetailScreen, EventBudgetListScreen
```

### Database schema

```mermaid
erDiagram
  EVENT {
    string id PK
    string status
  }
```

**No schema change:** no stored data is touched.

## UX description

- **Goal and entry points:** the user adds an expense to an active event and finds closed events. Entry: Events tab, then a card.
- **Interaction, step by step:**

| Action | Where (control / area) | What happens | Feedback (visual · haptic · announcement) | Reversible? |
|--------|------------------------|--------------|-------------------------------------------|-------------|
| Tap "Closed" chip | List filter row | Lists closed events only | Chip selected | Yes |
| Tap "+ Add Expense" | Linked expenses header (active event) | Opens Add Expense pre-tagged to the event | Ripple, screen transition | Yes, back |
| Close the event | Actions sheet | Add action disappears from the header | none | Reopen restores it |

- **Inert areas:** a closed event's header and list never start an add; expense rows still open the Journal detail.
- **Touch targets:** the action stays a bounded `ProTextAction`, same as today.
- **States and limits:** see the state matrix; large text and th/my are stress-rendered in stage 4.
- **Non-gesture alternatives:** no gestures involved.
- **Back and exit:** unchanged.
- **Accidental-action check:** the worst a stray tap does is open Add Expense, which is cancellable.

## State matrix

| Screen | State | Condition (from the UI state model) |
|--------|-------|-------------------------------------|
| List | Content (Active / Closed / All) | the selected filter has events |
| List | Filter empty | the selected filter has no events once data has settled |
| Detail | Active with add action | status ACTIVE |
| Detail | Closed, add hidden | status CLOSED, any age |
| Detail | Closed, no linked expenses | CLOSED and zero linked expenses: empty note |

| Screen | Before | Trigger | Allowed while settling | After | Forbidden intermediate states | Test |
|--------|--------|---------|------------------------|-------|-------------------------------|------|
| Detail | Active | Close event | previous content | Closed, add hidden | add action on a closed state | `canAddExpenseToEvent` unit test + entry state test |
| Detail | Closed | Reopen | previous content | Active, add shown | add action missing on an active state | same |
| List | Active filter | Tap Closed | previous cards | closed cards | "no events" before data settled | filter baseline |

How the state model rules out the forbidden states: the action's visibility is one value derived from `status` in the same state emission as the rest of the screen, so no separate flag can disagree.

## Navigation stack

| Screen | Entered from | On-screen back → | System back → | `BackHandler` owner · order |
|--------|--------------|------------------|---------------|-----------------------------|
| Events list | Events tab | Home | Home | unchanged |
| Event detail | List card | List | List | unchanged |

Root rule: tab → Home → exit. PIN lock: covers everything, unchanged.

## Shared components

| UI role | Reuse / extract / new | Component (`ui/design/`) | Screens using it |
|---------|-----------------------|--------------------------|------------------|
| Section header action | reuse | `ProSectionHeader` + `ProTextAction` | Event detail |
| Filter chips | reuse | existing chip row | Events list |

## Engineering trade-offs

| # | Decision | Options and their cost | Recommended | Why |
|---|----------|------------------------|-------------|-----|
| 1 | Where the rule lives | commonMain function vs composable | commonMain | testable, shared with iOS |
| 2 | Rename resource keys or keep them | rename touches 3 locale files and 2 callers; keep leaves stale names | rename | key matches meaning, small blast radius |

## Impact analysis

| Changed symbol / contract / resource | Callers and consumers found (search used) | Must not regress | Protected by |
|--------------------------------------|-------------------------------------------|------------------|--------------|
| `EventDetailUiState.showAddTagged` | `EventDetailScreen`, `EventsFlow:317`, `EventBudgetPreviewData:135,181`, `EventBudgetFeatureEntry:325` (grep) | active event still shows the action | baselines + unit test |
| `event_add_tagged`, `events_filter_past` | `EventDetailScreen`, `EventBudgetListScreen`, en/th/my strings; nothing outside the module (grep) | other strings | build + lint |
| `EventListFilter.Past` | private enum in `EventBudgetListScreen` | Active and All filtering | baselines |
| bottom `ProButton` in closed detail | `edge_event_closed` baseline only | read-only notice | updated baseline |

## Build plan

| # | Step (dependency order) | Files | Verified by |
|---|-------------------------|-------|-------------|
| 1 | Tests first: `canAddExpenseToEvent` cases | `EventBudgetUseCasesTest.kt` | fails, then passes |
| 2 | Function + entry wiring | `EventBudgetUseCases.kt`, `EventBudgetFeatureEntry.kt` | module tests |
| 3 | Screen, filter, strings (en, th, my), preview data | UI files, strings | compile |
| 4 | Baselines, US-EVT-5 S3 wording | screenshots, story | `verifyAll` |

## Test plan

| Requirement / case / Required-verification item | Test type | Location |
|--------------------------------------------------|-----------|----------|
| R16, C13, C14 | unit | `feature/eventbudget/src/commonTest/.../EventBudgetUseCasesTest.kt` |
| R2, R15, C11, C12, C13 | Roborazzi | `app/src/test/.../EventBudgetScreenshotTest.kt` |
| Chip and action label stress | stress render | `TabScreensStressScreenshotTest` |

**Cannot test in-session:** none.

## Risks and mitigations

- Thai and Burmese wording needs a native check at the manual audit.
- Baseline churn on the closed and list screens: re-recorded and reviewed in the PR report.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| Archived events never show the add action | `visibleBudgetListEvents` hides them |
| The 24h window keeps allowing edits | `isEventReadOnly` unchanged |
