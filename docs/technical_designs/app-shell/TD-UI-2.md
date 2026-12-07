# TD-UI-2 — Navigation 3 shell back stack, tab fade and hit-area/press-feedback sweep

> **Service:** `app` (shell) + `shared` design system · **Requirements:** REQ-UI-2 (R1–R8) · **Screens:** all
> **Status:** ✅ Implemented — option C (Navigation 3), approved at the stage 3 review · amendment A1 (no window bleed) ✅ Implemented

## Scope

Covers REQ-UI-2: the shell's overlays move onto a Jetpack **Navigation 3** back stack (`NavDisplay`)
whose transitions give every push/pop one motion; tab cross-fade; aligned step motion; 48dp hit
areas, shared press feedback, semantics, reduce motion. Not covered: layout/colour/type (REQ-UI-1);
feature-internal steps (Debt list → detail, More hub → sub-screen…) stay on their existing
`AnimatedContent` + `stepTransition` (decision D1); back-stack *rules* of REQ-NAV-1 must not regress.
**Schema: no change. No `commonMain` change. New dependency: `androidx.navigation3:navigation3-runtime`
+ `navigation3-ui` 1.0.1 in `:app` only (decision D3).**

## Current state

- `app/.../ui/ExpenseApp.kt` (1091 lines): overlays are `if (isOverlayVisible(flag, pinConfigured, unlocked)) Flow(...)` for QuickLog, Edit, Categories, SharedCosts, Debt, Reports; `isNotificationsOverlayVisible` for Home budget and Notifications. Order of composition = z-order; `PinLockFlow` composes before the overlays. `when (selectedTab)` switches tabs with no motion. `HomeTabBackHandler` is composed before overlays so an overlay's handler wins.
- `shared/.../ui/theme/NavMotion.kt`: `forwardScreenEnter/Exit`, `backwardScreenEnter/Exit`, `tabFadeEnter/Exit`, `sheetEnter/Exit`, `stepTransition`, `reduced*`. Used by `PickerScreenShell` (AnimatedVisibility) and `BottomSheet` only.
- `shared/.../ui/theme/MotionAccessibility.kt`: `rememberProReduceMotion()` (animator scale == 0).
- In-flow steps already animate in `MoreFlow` (`AnimatedContent` + `stepTransition`), `PinLockFlow`, `PinSetupFlow`, `PinChangeFlow`, `QuickLogFlow`, `JournalFlow`, `DebtFlow`, `EventsFlow`, `SharedCostsFlow`. Not animated: `FirstLaunchFlow` (`when (step)`), `ReportsFlow`, `CategoryListFlow`, `ClearDataFlow`, `ImportDataFlow`, `ExportSettingsFlow`, `CurrencySettingsFlow`, `PinVerifyFlow`, `SyncConnectFlow` — of these, all but `FirstLaunchFlow` are single-screen or reached through `MoreFlow`'s animated step, so the host/step they sit in animates them.
- Interaction primitives in `ui/design/Interaction.kt`; hand-built `clickable` remains only for three scrims (PIN setup/change/entry), `PickerScreenShell`, `AlertDialog`, `BottomSheet` scrims — all intentional.
- No test measures hit areas or reduce-motion. Existing: `OverlayVisibilityTest`, `NotificationsOverlayVisibilityTest` (lock gate).

## Options

| Criterion | A — `ProOverlayHost` wrapper at each `ExpenseApp` call site | B — animate inside each Flow/feature | C — migrate to Navigation 3 back stack |
|-----------|-----|-----|-----|
| Architecture fit | one `ui/design` component; features untouched, no `feature:*` coupling | every feature module re-implements the transition | cleanest long-term; replaces state-driven navigation app-wide |
| iOS compatibility | Android-only UI, no `commonMain` change | same | same, large Android-only rewrite |
| Product principles | simple, no new deps | duplicated motion code drifts (what REQ-UI-1 fought) | new dependency, out of scope |
| Blast radius | `ExpenseApp.kt` call sites (≈9) + new host + tests | ≈9 feature modules | whole shell, all back handling |
| Risk and reversibility | low; revert = remove wrapper | medium; scattered | high; touches REQ-NAV-1 back chain |
| Testability | host tested once + per-overlay back/lock tests | per feature | rewrite of existing tests |
| Effort and size | S–M | M | XL |

**Recommended:** Option A — one place owns enter/exit, touch consumption and lock gating; features keep their own `onDismiss`/`onBack`. **Rejected:** B — duplicates the motion code the requirement wants single-sourced; C — a navigation rewrite far beyond a polish requirement and risks the approved back chain.

## Chosen design

- **Module impact (dependency order):** (1) `gradle/libs.versions.toml` + `app/build.gradle.kts`: `navigation3-runtime`, `navigation3-ui` 1.0.1 (D3). (2) `app/.../ui/shell/`: `ShellRoute` (sealed route keys), `ShellBackStack` (open/close/pop rules + `Saver`), `ShellNavDisplay` (thin wrapper over `NavDisplay` with the project transitions), `ProTabHost` usage for tabs. (3) `ExpenseApp.kt`: the `if (isOverlayVisible(...))` overlays become entries of one `NavDisplay`; the tab `when` becomes the root entry, cross-faded. (4) `feature:logging`: `QuickLogFlow` entry state becomes `rememberSaveable` (D2). (5) `MoreFlow`: `step` becomes `rememberSaveable` (D2). (6) `FirstLaunchFlow`: `stepTransition`. (7) hit-area/press/semantics fixes the measuring test reports (`app`, `feature:*`, `shared`).
- **Contracts:** none public. `ShellRoute` is app-internal: `Tabs` (root), `QuickLog`, `EditRecord(id)`, `Categories`, `SharedCosts`, `Debt`, `PinSetup`, `Reports`, `HomeBudget`, `Notifications`. Overlay parameters (deep-link origins, linked event, start-at-new-split) stay in their existing `rememberSaveable` vars.
- **Back-stack rules (`ShellBackStack`, pure Kotlin, unit-tested):** root is always `Tabs`; `open(r)` is a no-op when `r` is already on top (rapid double tap → one entry), moves `r` to the top when it is deeper; `close(r)` removes `r` wherever it is (keeps today's `showX = false` semantics, e.g. Reports → "Log first expense" closes Reports and opens QuickLog); `pop()` never removes the root; saved/restored as a list of route ids (no kotlinx-serialization needed).
- **Data:** none.
- **Logic:** none in `commonMain`.
- **UI architecture:** `NavDisplay(backStack, onBack = pop, entryProvider, transitionSpec = forwardScreenEnter togetherWith forwardScreenExit, popTransitionSpec = backwardScreenEnter togetherWith backwardScreenExit, predictivePopTransitionSpec = same as pop)`, all from `NavMotion.kt` with `rememberProReduceMotion()`. Default entry decorators keep each entry's `rememberSaveable` state while it is covered. Root entry: `HomeTabBackHandler` + `AnimatedContent(selectedTab)` with `tabFadeEnter togetherWith tabFadeExit`. `NavDisplay` is composed only in the unlocked branch, beside `PinLockFlow`/`FirstLaunchFlow`/splash/draft-restore (Nav3 "conditional navigation" pattern); the back stack is hoisted above, so it survives a lock exactly as the old `showX` flags did.
- **Platform seams and iOS:** Android `:app` only; `verifyIosCompat` unaffected.
- **Errors and edge handling:** back during a transition → `NavDisplay` pops; a re-open is deduplicated by `open`. Locking → the `NavDisplay` leaves composition in the same frame `PinLockFlow` appears; no exit animation is drawn above the lock. Process death → the stack restores from its saver; `EditRecord(id)` restores with its id.
- **Security and privacy:** no data, network or permission change; the PIN gate is structural (the `NavDisplay` is not composed while locked). Tests C9.

### Class relationships

```mermaid
classDiagram
  class ExpenseApp {
    <<changed>>
  }
  class ShellRoute {
    <<new, sealed>>
  }
  class ShellBackStack {
    <<new>>
    +open(route)
    +close(route)
    +pop() Boolean
    +Saver
  }
  class ShellNavDisplay {
    <<new>>
  }
  class NavDisplay {
    <<library: navigation3-ui 1.0.1>>
  }
  class ProMotion {
    <<existing: NavMotion.kt>>
  }
  class HomeTabBackHandler {
    <<existing, root entry>>
  }
  class QuickLogFlow {
    <<changed: rememberSaveable state>>
  }
  class MoreFlow {
    <<changed: rememberSaveable step>>
  }
  class FirstLaunchFlow {
    <<changed: stepTransition>>
  }
  ExpenseApp --> ShellBackStack
  ExpenseApp --> ShellNavDisplay
  ShellBackStack --> ShellRoute
  ShellNavDisplay --> NavDisplay
  ShellNavDisplay --> ProMotion
  ExpenseApp --> HomeTabBackHandler
  ExpenseApp --> QuickLogFlow
  ExpenseApp --> MoreFlow
  FirstLaunchFlow --> ProMotion
```

### Database schema

**No schema change:** UI-only requirement; no entity, column, migration or amount handling touched.

## UX description

- **Goal and entry points:** the app should feel directional and respond to every touch. Entry points are unchanged (REQ-NAV-1 map in the design report §3).
- **Interaction, step by step:**

| Action | Where | What happens | Feedback | Reversible? |
|--------|-------|--------------|----------|-------------|
| Open an overlay (Reports, Debt, Split, Categories, Notifications, Home budget, Add/Edit expense) | launcher tile / bell / pill | screen slides in from the right (280ms), screen below slides left and fades | motion; TalkBack announces the new screen title | yes, back |
| Back (on-screen or system) | back tile / gesture | overlay slides out right, screen below slides back | motion | n/a |
| Switch tab | bottom nav | cross-fade (fade duration), no slide | motion; selected tab state announced | yes |
| Open/close sheet or dialog | existing triggers | rises / falls with scrim | unchanged | yes |
| Press any tappable | everywhere | ripple (bounded or circular), 0.97 scale on tiles/chips/icons | visual | n/a |
| Toggle a switch row | More, PIN setup, Debt add, Split summary | whole row toggles; row ripple | state announced "on/off" | yes |

- **Inert areas:** the screen beneath an open or animating overlay ignores all touches; scrims stay inert; no new gesture is added (no swipe-to-go-back drag in this change).
- **Touch targets:** every interactive element ≥48dp; adjacent targets keep their existing spacing; targets never grow the visible layout.
- **States and limits:** font 130%/200%, short windows, dark theme, RTL (slide mirrors) covered in stage 4; reduce motion → fade only.
- **Non-gesture alternatives:** all actions remain single taps with TalkBack labels.
- **Back and exit:** unchanged targets (REQ-NAV-1); back mid-transition lands one level up.
- **Accidental-action check:** a stray tap on a launcher during a transition cannot open a second overlay (`ShellBackStack.open` is a no-op when the route is already on top); the covered screen is not composed (single-pane `NavDisplay`), so it cannot be tapped.

## Navigation stack

| Screen | Entered from | On-screen back → | System back → | `BackHandler` owner · order |
|--------|--------------|------------------|---------------|-----------------------------|
| Tabs Home/Journal/Budget/More (root entry `Tabs`) | bottom nav | Home → exit | same | `HomeTabBackHandler` in the root entry; `NavDisplay` handler disabled at root |
| QuickLog / EditRecord | pill, FAB, row | previous entry | same | `NavDisplay.onBack` → `pop()`; the flow's own handlers (keyboard, sheets) are composed inside the entry and win while enabled |
| Categories | More, QuickLog/Edit "add category" | previous entry (QuickLog keeps its typed state, D2) | same | `NavDisplay` |
| SharedCosts, Debt, Reports | Home tiles / More / Journal deep link | step → list → previous entry; deep-link back → origin | same | inner steps: the flow's `BackHandler` (composed later, wins); last step: `NavDisplay` |
| PinSetup | More security | More | same | `NavDisplay` |
| HomeBudget, Notifications | Home card / bell / push | Home | same | `NavDisplay` |
| More sub-screens | More hub | hub | same | `MoreFlow` (inside root entry) |
| PIN lock, onboarding, splash, draft restore | app state | none / step back | same | outside `NavDisplay` (not composed together) |

Root rule: tab → Home → exit. PIN lock: `NavDisplay` is not composed while locked; the back stack is kept and shown again after unlock.

## Shared components

| UI role | Reuse / extract / new | Component | Screens using it |
|---------|-----------------------|-----------|------------------|
| Screen push/pop motion | **reuse** `NavMotion.kt` via `NavDisplay` specs | `ShellNavDisplay` (app) | 9 shell routes |
| Tab content switch | reuse `tabFadeEnter/Exit` | `AnimatedContent` in the root entry | the 4 tabs |
| Switch row | **extract** (5 hand-built rows) | `proSwitchRow` | More ×2, PIN setup, Debt add, Split summary |
| Icon / text / tile / row / chip press | reuse | `proIconClickable`, `ProTextAction`, `proClickable`, `proSelectable` | all |

## Engineering trade-offs

| # | Decision | Options and their cost | Recommended | Why |
|---|----------|------------------------|-------------|-----|
| 1 | Navigation model | A host / B per-feature / C Nav3 | **C (requester)** | approved at stage 3 |
| 2 | How far Nav3 reaches (D1) | shell only / also every feature's inner steps (features would depend on nav3; KMP `androidMain` only) | shell only | inner steps already animate with `stepTransition`; keeps `feature:*` free of the dependency; smaller blast radius |
| 3 | State of a covered entry (D2) | custom overlay scene keeping entries composed (unsupported territory in 1.0) / `rememberSaveable` for state that must survive | `rememberSaveable` | supported Nav3 path; also fixes losing a typed amount on rotation today |
| 4 | Version (D3) | 1.0.1 (Compose 1.9.5) / 1.1.x–1.2.x (Compose 1.10, BOM bump) | 1.0.1 | smallest transitive bump; screenshots stay on Compose 1.9 |
| 5 | Back-stack keys | `NavKey` + kotlinx-serialization (new plugin) / own sealed class + `Saver` of ids | own `Saver` | no serialization plugin; ids are trivial |
| 6 | Tabs | Nav3 multiple back stacks / root entry + `AnimatedContent` fade | root entry | REQ-NAV-1 tab → Home → exit stays as approved |
| 7 | Predictive back | off / `predictivePopTransitionSpec` = pop spec | set it | free with Nav3; only active if the manifest opts in (unchanged) |
| 8 | Hit-area fix mechanism | enlarge visual / hit area only | hit area only | REQ-UI-2 R1, AGENTS.md G5 |
| 9 | Measuring hit areas | per-screen tests / one generic walker | generic walker | C1 on every screen |

## Impact analysis

| Changed symbol / contract / resource | Callers and consumers found (search used) | Must not regress | Protected by |
|--------------------------------------|-------------------------------------------|------------------|--------------|
| `if (isOverlayVisible…)` call sites → `NavDisplay` entries | `grep isOverlayVisible app/src/main`: 7 in `ExpenseApp.kt`; `isNotificationsOverlayVisible`: 2 | lock gate, back order, deep-link origins, notification routing (`applyNotificationRoute.closeOverlays`) | `OverlayVisibilityTest`, `NotificationsNavigationTest`, new `ShellBackStackTest`, `ShellNavDisplayTest` |
| `when (selectedTab)` → root entry with fade | `ExpenseApp.kt`; `HomeTabBackHandler` | tab back → Home → exit | `TabBackNavigationTest` + C5 |
| `QuickLogFlow` state saveable | `QuickLogFlow` callers: `ExpenseApp` (2), `EditExpenseFlow` | entry behaviour, draft restore | existing logging tests + new restore test |
| Dependencies | `:app` only; transitive activity 1.12 / lifecycle 2.10 / Compose 1.9.5 | `BackHandler` order, Robolectric, screenshots | full `verifyAll` |
| `MoreFlow` step motion | `MoreFlow.kt` only | step order, hub state | existing tests |
| `Interaction.kt` modifiers | ≈110 call sites across `app`, `feature:*`, `shared` | no visual size change; baselines identical | full `verifyRoborazziDevDebug` (C10) |
| Roborazzi baselines | `app/src/test/screenshots/` | rest states identical | motion not captured in stills; test idles animations |
| `iOS` | no `commonMain` change | — | `verifyIosCompat` (no-op expected) |
| Other open work | REQ-NAV-1/TD-NAV-1 (✅ approved back chain), TD-HOME-3 (Home week card interactions, 📝) — shares `ExpenseApp.kt` | merge conflicts only | keep edits at call-site boundaries |

## Build plan

| # | Step (dependency order) | Files | Verified by |
|---|-------------------------|-------|-------------|
| 1 | Add Nav3 1.0.1 to the catalog and `:app` | `libs.versions.toml`, `app/build.gradle.kts` | `:app:compileDevDebugKotlin` |
| 2 | `ShellRoute`, `ShellBackStack` + unit tests first | `app/.../ui/shell/` | `ShellBackStackTest` |
| 3 | `ShellNavDisplay` + UI tests (push/pop motion, reduce motion, nested handler wins) | `app/.../ui/shell/` | `ShellNavDisplayTest` |
| 4 | Rewire `ExpenseApp`: root entry (tabs + fade), overlay entries, notification routing | `ExpenseApp.kt` | existing nav tests |
| 5 | `QuickLogFlow` + `MoreFlow` saveable state; `FirstLaunchFlow` step motion | 3 files | restore tests |
| 6 | Hit-area walker + per-screen tests, then fix every reported site; `proSwitchRow` | tests + call sites | `HitAreaTest` green |
| 7 | Previews, Roborazzi, auditor, canvas compare, `verifyAll` | — | `verifyAll` |

## Test plan

| Requirement / case / Required-verification item | Test type | Location |
|--------------------------------------------------|-----------|----------|
| R1, C1 hit area ≥48dp on every screen | Compose UI test (`@Category(ComposeUiTests)`) walking nodes with click actions | `app/src/test/.../ui/HitAreaTest.kt` |
| R2, C2 press feedback via shared modifiers | UI test: press → state / grep guard test for raw `clickable` | `.../InteractionFeedbackTest.kt` |
| R3, C3 semantics role/state/description | UI test on semantics (`SemanticsProperties.Role`) | same |
| R4, C4 forward/back motion | UI test with a manual clock | `.../shell/ShellNavDisplayTest.kt` |
| R5, C5, C6 tab fade, sheet rise | UI test | `.../shell/ShellNavDisplayTest.kt`, existing sheet tests |
| R6, C7 reduce motion → fade | unit test on the spec choice | `.../shell/ShellNavDisplayTest.kt` |
| R7, C8, C9 back mid-transition, lock | `ShellBackStackTest` (dedupe, close, root) + `ShellNavDisplayTest`; existing visibility tests | `.../shell/`, `OverlayVisibilityTest` |
| R8, C10 baselines unchanged | Roborazzi | `:app:verifyRoborazziDevDebug` |
| Navigation table, one test per row | UI back-stack test | `.../NavigationStackTest.kt` |
| Shared role measured equal | bounds test | `.../InteractionFeedbackTest.kt` |
| TalkBack walk, transition feel | manual audit | stage 7 |

## Risks and mitigations

- A covered entry loses `remember` state (Nav3 disposes it) → D2 makes the state that matters saveable; tests restore a typed amount after Categories → back.
- `BackHandler` order changes with activity 1.12 (bridged to NavigationEvent) → nested-handler-wins test; full nav test suite.
- Transitive bumps change rendering → Compose stays 1.9.x; full Roborazzi verify.
- Root entry recomposes after a pop (Home `LaunchedEffect`s re-run) → data flows are hoisted above `NavDisplay`; checked in the auditor pass.
- 48dp floors inflate compact parents → top-level targets only; sibling-size bounds tests.
- Merge conflicts in `ExpenseApp.kt` with TD-HOME-3 → edits kept to the overlay/tab section.
- Rollback: revert the shell commit and the dependency; no data or contract change.

## As built

What changed from the plan while building it (each was an agent decision, flagged at the final review):

- **Hit-area measure.** The walker (`HitAreaTest`) measures Compose touch bounds, since Compose already extends a small clickable to 48dp; it also fails any interactive node without a label, and skips targets cut off at the viewport edge (they scroll into full view). It runs at 100 %, 130 %, 200 % text and on a 360×640 phone.
- **Switch rows.** Extracted as `proSwitchRow` + `ProSwitch` in `shared/.../ui/design/ProSwitch.kt` and used by six rows (More toggles, monthly budget, PIN setup, debt add, split summary). The three rows without inner padding keep their layout, so their ripple runs to the text edge.
- **Category tiles.** Icon and colour tiles read "<Name> icon" / "<Name> color" from the catalogue id, with `selected` state; translated names are a follow-up.
- **Journal rows** use the shared bounded ripple across the full row.
- **`PickerScreenShell`** pops with the backward exit (RTL-mirrored), like every other screen.

## Amendment A1 — no frame shows the window (REQ-UI-2 R9)

**Cause.** The window background is blue (`theme.xml` `windowBackground = blue_light_500`). The original transitions faded the outgoing screen out while the incoming one faded in (tabs), or faded both while sliding (push, pop, flow steps, reduce motion). For a few frames neither screen was opaque and the window showed through — the "blue blink".

**Rule.** At every frame of a transition one screen is fully opaque and covers the whole viewport; the other moves or fades **on top of it**. The outgoing screen never fades.

| Transition | Incoming | Outgoing | Drawn on top |
|------------|----------|----------|--------------|
| Tab switch (`tabTransition`) | fades in 200ms | held opaque, removed when the fade ends (`fadeOut(snap(delay = 200ms))`) | incoming (`targetContentZIndex = 1`) |
| Push / forward step (`pushTransition`) | slides in from the end edge, 280ms, no fade | shifts back ¼ width, no fade | incoming (`1`) |
| Pop / back step / predictive back (`popTransition`) | shifts in from ¼ width, no fade | slides off to the end edge, no fade | **outgoing** (`targetContentZIndex = -1`) |
| Reduce motion (push and pop) | fades in 200ms | held opaque, then removed | incoming (`1`) |

`ExitTransition.KeepUntilTransitionsFinished` would express "held" directly but is internal in Compose 1.9, hence the delayed `snap`.

**Backstop.** Every tab child of the root `AnimatedContent` and every `NavEntry` body in `ShellNavDisplay` is wrapped in an opaque `paper` background, so a future screen with a transparent root cannot reintroduce the bleed. Today all four tab roots and the shell routes already paint `paper`; the wrapper changes no pixel at rest.

**Files.** `shared/.../ui/theme/NavMotion.kt` (push, pop, tab, reduce-motion transforms; the slide helpers lose their fades); `app/.../ui/shell/ShellNavDisplay.kt` and `ExpenseApp.kt` (paper backstop). Flows keep calling `stepTransition`, which delegates to push/pop — no flow file changes.

**Tests (written first).** `ShellNavDisplayTest`: tab, push, pop and reduce-motion sampled every frame over a blue window behind black screens (C12, C13); pop draw order sampled early, proven to fail with the wrong z-order; existing C4–C8, C11 and nav tests stay green; Roborazzi unchanged (rest states).

**As built (A1).** `NavDisplay` (Navigation 3 1.0.1) replaces the `targetContentZIndex` of the specs it is given with its own: the incoming scene gets the outgoing scene's z + 1 on push and z − 1 on pop **and predictive back** (read from the library bytecode). So inside the shell the leaving screen is always on top on back, whatever `NavMotion` says, and the `NavMotion` z-index governs the plain `AnimatedContent` users — the tab switch and the flows' `stepTransition`. The pop order is therefore proven twice: `c4_pop_theLeavingScreenSlidesOffAboveTheOneBelow` guards Navigation 3's order in the shell, and `c13_flowStepBack_theLeavingStepSlidesOffAboveTheOneBelow` guards `NavMotion`'s (it fails with `targetContentZIndex = 1`). `c12_entryWithoutABackground_stillHidesTheWindow` proves the backstop (it fails without the wrapper).

**Risks.** Removing the fades makes the screen below no dimmer during a push; it was never visibly dimmed (the "dim" was the window). A future Navigation 3 release could stop overriding z-order; the shell pop test would catch it.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| Option C chosen by the requester | stage 3 approval message |
| Nav3 1.0.1 pulls Compose 1.9.5, activity 1.12.0, lifecycle 2.10.0 | Google Maven POMs, checked 2026-12-06 |
| Reduce motion = animator scale 0 | `MotionAccessibility.kt` |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Also honour the system "Remove animations" via `ACCESSIBILITY` setting? | No — animator scale 0 is what the system maps it to |
| Tab switch animation for a re-selected current tab | none |
