# TD-UI-5 — One clear toast message

> **Service:** shared design system + 14 callers in 8 modules · **Requirements:** REQ-UI-5 · **Screens:** 03, 04, 05, 06, 10, 13, 18, 19, 22–25, sync, export
> **Status:** ✅ Implemented · **Review:** full (shared component)

## Scope

All of REQ-UI-5, option A. Not covered: new toasts, new actions on existing toasts, dialogs, inline errors, notifications.

## Solution per requirement

| Requirement | Solution | Where |
|-------------|----------|-------|
| R1 one form | `ProToast` draws one bar; the `bar` parameter is deleted, so a caller cannot choose | `shared` androidMain |
| R2, R3 kinds | `ProToastKind { Done, Removed, Archived, Problem, Note }`; required when a toast is created, no default | `shared` commonMain |
| R4 saved text | hand-off carries currency and type; app builds text and detail | `feature:logging`, `app` |
| R5 wrapping | text takes the free width and wraps; the action moves below when the text beside it would need more than two lines | `ProToast` layout |
| R6 time | `toastMillis(kind, hasAction)`; then the phone's recommended time; a press stops the clock and keeps what is left | commonMain rule, androidMain timer |
| R7 one at a time | `ProToastCoordinator`, one per app: a host that gets a toast takes the turn, the previous host is dismissed at once | `shared` androidMain |
| R7 same text twice | `ProToastData` compares by identity, so a new event is always new | androidMain |
| R8 movement | the last toast stays drawn until its leave movement ends; reduced motion fades | `ProToastHost` |
| R9 swipe | drag down or sideways past a third, or a fling; also a screen-reader dismiss action | `ProToastHost` |
| R10 position | bottom bars mark themselves; the host sits 16dp above the bar, keyboard or edge | `Modifier.proToastFloor()` |
| R11 lock | the general host moves inside the lock gate; a host that leaves the screen ends its toast, so locking clears it | `ExpenseApp.kt` |
| R12 speech | polite live region, assertive with "Problem" for a Problem; the action stays its own button | `ProToast` |
| R13 contrast | six toast colours per theme | `Color.kt` |

## New dependencies

None. `AccessibilityManager.calculateRecommendedTimeoutMillis` is in Compose UI, already used.

## Current state

- `ProToastHost(message: String?, …, bottomBarInset, action, bar)` in `Toast.kt`; 14 calls (list under Impact). Each caller owns its message state.
- `ExpenseApp.kt` stacks three hosts. The general one is outside `gate.allowsHomeOverlays()`.
- **Found here:** the toast covers the pinned button on plan detail (`PinnedBar`), friend detail ("Settle up"), export and Drive connect, because those callers pass no inset.
- **Found here:** in dark theme the action is 4.42:1 (`primary` on `onSurface`), under the 4.5:1 minimum.
- **Found here:** a failed save shows `SaveExpenseOutcome.Failed.message`, a raw technical text ("Record not found"), in English only.
- **Found here:** saving income also says "Expense saved" (`QuickLogFlow` serves both types).

## Technical challenges

| # | Challenge | Why it is hard here | Requirement |
|---|-----------|---------------------|-------------|
| 1 | One toast in the app | 14 independent hosts in 8 modules that cannot know each other; some own an Undo window | R7 |
| 2 | Right height on every screen | tab bar, four kinds of pinned bar, keyboard, none; the caller often does not know | R10 |
| 3 | Time, hold, replace and leave without an empty or stale frame | today the text is the state, so the same text is no event and clearing it empties the bar | R6–R9 |

## Options

**1 · One toast**

| Criterion | A — callers keep their state, a shared coordinator gives turns | B — one app-wide host, callers send events | C — restyle only |
|---|---|---|---|
| Meets R7 | yes | yes | no, toasts still overlap |
| Architecture, iOS | rules in `commonMain`; modules stay apart | same | same |
| Blast radius | each call changes by a line or two | state, Undo windows and tests of 14 callers rewritten | smallest |
| Risk | a covered host must be told; one place, tested | an Undo window ends elsewhere than where it began | none new |
| Testability | hosts still work alone in tests and previews | every test needs the app host | — |
| Size | M | L | S |

**Recommended:** A. **Rejected:** B, much more change for the same result; C fails the requirement. Material's snackbar host is a form of B that also queues instead of replacing.

**2 · Position.** A — bars mark themselves, the toast measures (**recommended**: a new pinned bar is right by default). B — each caller passes a number (today's way, wrong on four screens). C — move each host into its screen's layout: right, but flows show one toast over several screens.

**3 · Time and movement.** A — a small state holder in our host (**recommended**). B — Material `SnackbarHostState`: no hold, no kinds, queues.

## Chosen design

- **Module impact** (order): `shared` (rules, colours, component, floor on `HomeBottomNav`) → `feature:logging`, `history`, `debt`, `plan`, `sharedcost`, `sync`, `importexport` → `app`.
- **Contracts:**
  - `class ProToastData(kind, text, amount: String? = null, detail: String? = null, action: ProToastAction? = null)` — identity equality; the action lives in the toast, so an old action can never sit under a new text.
  - `ProToastHost(toast: ProToastData?, onDismiss: () -> Unit, modifier)` — `bottomBarInset`, `action`, `bar` removed.
  - `LocalProToastCoordinator` — provided by `ProExpenseTheme`, so previews and tests get one too; a nested theme keeps the outer one.
  - `Modifier.proToastFloor()` — on `HomeBottomNav`, `PinnedBar`, `DetailBar`, the pinned buttons of friend detail, friend form, plan form, export and Drive connect, and the keypads of Add expense and Shared costs. Read while placing, so it never lags the keyboard. The last bar shown counts; it is removed when it leaves.
  - `LoggedExpenseHandoff` gains `currencyCode` and `type`; `CaptureCallbacks.onSaved` passes the same hand-off.
- **Data:** no change. The amount text comes from `AmountInput` and `currencySymbol`, as typed; ×100 storage is untouched.
- **Logic:** kinds, times and the swipe threshold are pure functions in `commonMain`.
- **UI:** `ProToastHost` holds shown toast, remaining time and offset. A toast from another host swaps in place, without a second bar.
- **Colours:** `toastDisc`, `toastDetail`, `toastAction`, `toastDone`, `toastInfo` (Removed, Archived, Note), `toastProblem` in light and dark; bar and text keep `onSurface` / `paper`.
- **iOS:** kinds and times compile for both targets; no `expect`/`actual`.
- **Security and privacy:** nothing stored, logged or sent. The amount is on screen for 3 s, on Home, which already shows it; it is never over the lock.

### Class relationships

```mermaid
classDiagram
  class ProToastKind { <<new, commonMain>> Done Removed Archived Problem Note }
  class ToastRules { <<new, commonMain>> +toastMillis(kind, hasAction) }
  class ProToastData { <<new>> +kind +text +amount +detail +action }
  class ProToastCoordinator { <<new>> +take(host) +release(host) +hasTurn(host) +floorTop }
  class ProToastHost { <<changed composable>> +toast +onDismiss }
  class ProToast { <<changed composable>> }
  class ExpenseApp { <<changed>> }
  class FeatureFlows { <<changed, 9 callers in 7 features>> }
  class HomeBottomNav { <<changed>> +proToastFloor }
  class LoggedExpenseHandoff { <<changed, commonMain>> +currencyCode +type }
  ProToastData --> ProToastKind
  ProToastHost --> ProToastData
  ProToastHost --> ToastRules
  ProToastHost --> ProToastCoordinator
  ProToastHost --> ProToast
  HomeBottomNav --> ProToastCoordinator
  ExpenseApp --> ProToastCoordinator
  ExpenseApp --> ProToastHost
  ExpenseApp --> LoggedExpenseHandoff
  FeatureFlows --> ProToastHost
```

### Database schema

**No schema change:** a toast is never stored.

### Kind of every message

| Kind | Messages |
|------|----------|
| Done | expense or income saved, split saved, restored, profile saved, PIN changed / set, copied, friend added · View, paid from the fund · Change, bill skipped · Undo |
| Removed | entry deleted, entry deleted · Undo |
| Archived (Removed with the archive icon) | split archived · Undo |
| Problem | delete, undo, skip and bill failures, save failed, entries not opened · Try again, sync, export and update-check failures |
| Note | notifications blocked, reminders blocked, up to 4 shortcuts, "You have the latest version" |

## UX description

| Action | Where | What happens | Feedback | Reversible |
|--------|-------|--------------|----------|------------|
| Read | bar | nothing to do; leaves after 3 or 5 s | icon, text, spoken once | — |
| Tap the action | right end | runs once, the toast leaves | ripple | depends on the action |
| Touch and hold | bar | time stops; goes on with what is left on release | the bar stays | yes |
| Swipe down or sideways | bar | leaves with the finger | bar follows, fades | no: same as time running out |
| Short drag | bar | springs back | movement | yes |

- **Inert:** a tap on text or icon does nothing and does not reach the screen below. **Target:** action 48dp, at the end near the thumb.
- **Without a gesture:** waiting, or the screen-reader dismiss action. **Back** ignores the toast.
- **Accidental check:** the worst a stray swipe does is end an Undo early; it needs a third of the way or a fling.

## State matrix

| State | Condition |
|-------|-----------|
| Hidden | host has no toast, or another host has the turn |
| Shown | toast set, host has the turn, time left |
| Held | shown and pressed |
| Dragged | shown and offset ≠ 0 |
| Leaving | toast cleared, last content still drawn |

| Before | Trigger | Allowed while settling | After | Forbidden | Test |
|--------|---------|------------------------|-------|-----------|------|
| Hidden | save | entering with its text | Shown | an empty bar | `ProToastHostTest` |
| Shown | time ends | Leaving with the same text and icon | Hidden | an empty bar, another icon | same |
| Shown A | B in the same host | — | Shown B, full time | A's action under B, two bars | same |
| Shown A | same text again | — | Shown, full time | leaving at A's time | same |
| Shown in host 1 | toast in host 2 | — | Shown in host 2; host 1 dismissed | two bars | `ProToastHostTest` |
| Shown | hold 10 s, release | Held | Shown for what was left | leaving while held | `ProToastHostTest` |
| Shown | swipe past a third | Dragged, Leaving | Hidden, dismissed once | action run | same |
| Shown | app locks | — | Hidden, also after unlock | a bar over the lock | `ToastLockTest` |
| Shown | keyboard opens | moves with it | 16dp above it | a bar behind the keyboard | `ToastPositionTest` |

## Navigation stack

No screen, route or back handler changes. Toasts register no back handler. A toast follows from Add expense to Home as today; a feature's toast leaves with its screen.

## Shared components

| UI role | Reuse / extract / new | Component | Screens |
|---------|-----------------------|-----------|---------|
| Toast | changed, one form | `ProToast`, `ProToastHost` | all 14 |
| Action | reuse | `ProTextAction` | 5 |
| Icon | reuse | `ProIcon` (Check, Trash, Archive, Warning, InfoOutline — `Info` draws filled) | all |
| Bottom clearance | new | `Modifier.proToastFloor()` | tab screens, 5 pinned bars |

## Engineering report

| Area | The design | When this changes later |
|------|------------|-------------------------|
| Database schema | no change | — |
| Code relationships | features depend on `shared` only | a new screen adds one host and gets turns, time and look |
| Data storage | none | — |
| APIs and contracts | kind is required | a new kind is one enum entry; the compiler lists what to complete |
| Integration | iOS reuses kinds and times | — |

## Engineering trade-offs

| # | Decision | Options and cost | Recommended | Why |
|---|----------|------------------|-------------|-----|
| 1 | Who owns the toast | callers + coordinator · one app host (large rewrite) | callers | Undo windows stay where they are |
| 2 | Default kind | none, 14 edits · Done | none | a default is how failures got a tick |
| 3 | Dark theme | light bar as today · dark bar | light bar | a dark bar disappears on a dark screen |
| 4 | Action text in dark | new colour · keep | new colour | today it fails contrast |

## Impact analysis

| Changed | Callers found (grep) | Must not regress | Protected by |
|---------|----------------------|------------------|--------------|
| `ProToastHost`, `ProToast` | `ExpenseApp.kt` ×2, `HomeDeleteRecordDialog.kt`, `QuickAccessScreen.kt`, `MoreFlow.kt`, `PeopleFeatureEntry.kt`, `JournalFlow.kt`, `JournalDetailScreen.kt`, `EventsFlow.kt`, `QuickLogFlow.kt`, `OnDeviceAiRoute.kt`, `SharedCostsFlow.kt`, `SyncConnectFlow.kt`, `ExportSettingsFlow.kt` | every message still shows; Undo windows | host list test, existing flow tests |
| `LoggedExpenseHandoff` | `LoggingFeatureEntry.kt`, `ExpenseApp.kt` | due bill settling after save | existing tests + saved-text test |
| `CaptureCallbacks.onSaved` | `CaptureHost.kt`, `ExpenseApp.kt` | voice and receipt save | capture tests |
| `HomeBottomNav` | Home, Plans, Journal, More | its look | baselines unchanged |
| `toastDurationMillis` | `Toast.kt` | — | timing test |

## Build plan

| # | Step | Verified by |
|---|------|-------------|
| 1 | Kinds, times, colours; tests first | `:shared` tests, contrast test, `verifyIosCompat` |
| 2 | `ProToast`, host, coordinator, floor, previews | host, coordinator tests |
| 3 | Callers in features, then `app`; saved text; lock gate | compile, flow tests |
| 4 | Screenshots, position and lock tests | `verifyRoborazziDevDebug` |
| 5 | Stories (US-LOG-1, US-HOME-7 → 5 s), REQ-PRD-1 Q5, `toast.md`, screen spec | `design-compare.py --check` |

## Test plan

| Requirement | Test |
|-------------|------|
| R2, R3, R6 | `ToastRulesTest` (commonTest); message → kind table test per caller |
| R4 | saved text: expense, income, foreign currency, maximum amount, custom category |
| R5, R13 | screenshots at 200% text; contrast test over the colour pairs |
| R6–R9 | `ProToastHostTest` with a stepped clock, every frame recorded |
| R1, R7 | a test that no other toast exists in the source; `OneToastTest`, `ProToastHostTest` |
| R10 | bounds test on tab screen, each pinned bar, keyboard |
| R11 | `ToastLockTest` |
| R12 | semantics: live region, "Problem", 48dp action |
| Device | swipe, hold, TalkBack: manual |

## Risks and mitigations

| Risk | Mitigation |
|------|------------|
| Many baselines change at once | only screenshots with a toast may change; any other change fails the review |
| A covered screen's bar still counts | the last bar shown wins; worst case the toast sits higher, never on a button |
| Swipe fights a list below | the bar takes the touch; nothing reaches the list |

## Assumptions & sources

| Read | What it changed |
|------|-----------------|
| `Toast.kt` and all 14 callers | option A over B: three callers tie Undo to dismiss |
| `PlanDetailScreen.kt`, `PersonDetailScreen.kt`, `MoreExportScreen.kt`, `MoreSyncScreen.kt` | the covered buttons; measured position |
| `SaveExpenseUseCases.kt`, `LoggingViewModel.kt` | raw failure text |
| Compose `AccessibilityManager` reference | the phone's action time needs no new code of ours |
| Not confirmed | swipe feel and TalkBack wording on a real phone |

## Open questions

| Question | Default |
|----------|---------|
| Say "Income saved" for income? | Yes; new text in English, Thai, Burmese, native review flagged |
| Replace the raw failure text with "Couldn't save. Try again."? | Yes, the text exists in the three languages |
| Dark theme: light bar as today? | Yes |
