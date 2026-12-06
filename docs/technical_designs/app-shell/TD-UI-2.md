# TD-UI-2 — Shared overlay host, tab fade and hit-area/press-feedback sweep

> **Service:** `app` (shell) + `shared` design system · **Requirements:** REQ-UI-2 (R1–R8) · **Screens:** all
> **Status:** 📝 Proposed  *(→ ✅ Approved → ✅ Implemented)*

## Scope

Covers REQ-UI-2: one animated host for every shell overlay, tab cross-fade, aligned step motion,
48dp hit areas, shared press feedback, semantics, reduce motion. Not covered: layout/colour/type
(REQ-UI-1), back-stack rules (REQ-NAV-1, must not regress), predictive back, any data, storage or
domain change. **Schema: no change. No `commonMain` change, no new dependency, no new permission.**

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

- **Module impact (dependency order):** (1) `shared`: `ProOverlayHost` (new, `ui/design/OverlayHost.kt`), `ProTabHost` helper (new, same file or `TabHost.kt`), `Modifier.proSwitchRow` (new in `Interaction.kt`) if the five switch rows share code; test util `assertHitAreaAtLeast48dp`. (2) `app`: wrap overlays and tab `when` in `ExpenseApp.kt`; align `MoreFlow` step motion; `FirstLaunchFlow` gets `stepTransition`. (3) hit-area/press/semantics fixes at the sites the measuring test reports, in `app`, `feature:*`, `shared`.
- **Contracts:** none public. `ProOverlayHost(visible: Boolean, locked: Boolean, modifier, content)`. The existing `isOverlayVisible(...)` stays the single source for `visible`; `locked = pinConfigured == true && !unlocked`.
- **Data:** none.
- **Logic:** none in `commonMain`.
- **UI architecture:** the host is `AnimatedVisibility(visible, enter = forwardScreenEnter(rm), exit = if (locked) ExitTransition.None else backwardScreenExit(rm))` inside a `Box(fillMaxSize)` that paints `colors.paper` and consumes pointer input for its lifetime (existing scrim idiom, `indication = null`). The below screen is a sibling, so its own slide (−25%, fade) comes from the host's `forwardScreenExit` equivalent applied via `Modifier.graphicsLayer` keyed on the transition progress; the first implementation animates only the entering/exiting overlay and the underlying screen (see trade-off 3). Tab host: `AnimatedContent(selectedTab, transitionSpec = { tabFadeEnter togetherWith tabFadeExit })`. Reduce motion uses `rememberProReduceMotion()` inside the helpers (already supported by the `reduced*` functions).
- **Platform seams and iOS:** Android `androidMain` only; `verifyIosCompat` unaffected.
- **Errors and edge handling:** back during a transition → handler flips the flag; `AnimatedVisibility` reverses/finishes; a re-open mid-exit re-enters. Locking while an overlay is visible → `locked = true` → exit is `None`, overlay disappears in the same frame the lock appears.
- **Security and privacy:** no data, network or permission change. Lock rule preserved by composing the host with the unchanged `isOverlayVisible`; no overlay frame draws above the PIN screen (test C9).

### Class relationships

```mermaid
classDiagram
  class ExpenseApp {
    <<changed>>
  }
  class ProOverlayHost {
    <<new>>
    +visible: Boolean
    +locked: Boolean
  }
  class ProTabHost {
    <<new>>
  }
  class ProMotion {
    <<existing: NavMotion.kt>>
  }
  class OverlayVisibility {
    <<existing: isOverlayVisible>>
  }
  class MoreFlow {
    <<changed: align step motion>>
  }
  class FirstLaunchFlow {
    <<changed: stepTransition>>
  }
  class Interaction {
    <<changed: proSwitchRow, fixes>>
  }
  ExpenseApp --> ProOverlayHost
  ExpenseApp --> ProTabHost
  ExpenseApp --> OverlayVisibility
  ProOverlayHost --> ProMotion
  ProTabHost --> ProMotion
  MoreFlow --> ProMotion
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
- **Accidental-action check:** a stray tap on a launcher during a transition cannot open a second overlay (state flag is boolean; host consumes touches); a stray tap on the underlying screen is swallowed.

## Navigation stack

| Screen | Entered from | On-screen back → | System back → | `BackHandler` owner · order |
|--------|--------------|------------------|---------------|-----------------------------|
| Tabs Home/Journal/Budget/More | bottom nav | Home → exit | same | `HomeTabBackHandler` in `ExpenseApp`, composed first |
| QuickLog / Edit | pill, FAB, row | previous tab | same | `QuickLogFlow`, composed after tabs |
| Categories, Split, Debt, Reports | More / Home tools | step → list → tab | same | each Flow, composed in `ExpenseApp` order |
| Home budget, Notifications | Home card / bell | Home | same | `MoreBudgetScreen` / `NotificationsScreen`, last composed |
| More sub-screens | More hub | hub | same | `MoreFlow` |
| PIN lock | start/resume | none | none | `PinLockFlow`; overlays hidden by `isOverlayVisible` |

The host adds **no `BackHandler`**; handler ownership and order stay exactly as today (TD-NAV-1). Root rule: tab → Home → exit. PIN lock: covers everything; overlays never draw above it.

## Shared components

| UI role | Reuse / extract / new | Component | Screens using it |
|---------|-----------------------|-----------|------------------|
| Animated overlay container | **new** (extract of the PickerScreenShell/scrim idiom) | `ProOverlayHost` | 8 shell overlays; `PickerScreenShell` migrates to it |
| Tab content switch | **new** | `ProTabHost` | the 4 tabs |
| Switch row | **extract** (5 hand-built rows) | `proSwitchRow` | More ×2, PIN setup, Debt add, Split summary |
| Icon / text / tile / row / chip press | reuse | `proIconClickable`, `ProTextAction`, `proClickable`, `proSelectable` | all |

## Engineering trade-offs

| # | Decision | Options and their cost | Recommended | Why |
|---|----------|------------------------|-------------|-----|
| 1 | Where motion lives | A host / per-feature / Nav 3 — see Options | host | single source, small blast radius |
| 2 | Exit when locking | animate / skip | skip (`ExitTransition.None`) | nothing may draw above the PIN screen |
| 3 | Animate the screen below (parallax) | full (graphicsLayer on below content, needs tab host to expose a layer) / overlay-only slide+fade | overlay-only slide + fade over a paper background, below screen fades by scrim | cheaper, no recomposition of the tab, same perceived push; revisit if the auditor flags it at stage 6 |
| 4 | Hit-area fix mechanism | enlarge visual / pad the hit area only | hit area only (`minimumInteractiveComponentSize` at top-level targets; padding-free `clip + ripple` for micro-targets) | REQ-UI-2 R1, AGENTS.md G5 |
| 5 | Switch rows | keep per-screen code / `proSwitchRow` | `proSwitchRow` | R2/R3 one behaviour, one semantics |
| 6 | Measuring hit areas | per-screen tests / one generic walker over the semantics tree | generic walker + one test per screen preview set | C1 for every screen without bespoke code |

## Impact analysis

| Changed symbol / contract / resource | Callers and consumers found (search used) | Must not regress | Protected by |
|--------------------------------------|-------------------------------------------|------------------|--------------|
| `if (isOverlayVisible…)` call sites → host | `grep isOverlayVisible app/src/main`: 7 in `ExpenseApp.kt`; `isNotificationsOverlayVisible`: 2 | lock gate, back order, deep-link flags kept while locked | `OverlayVisibilityTest`, `NotificationsOverlayVisibilityTest` + new host test C8/C9 |
| `when (selectedTab)` → `ProTabHost` | `ExpenseApp.kt` only; `HomeTabBackHandler` | tab back → Home → exit; tab state saved | existing `HomeTabBackHandler` tests + C5 |
| `PickerScreenShell` → host | `grep PickerScreenShell`: date pickers, range picker, currency | slide-in unchanged | existing Roborazzi baselines |
| `MoreFlow` step motion | `MoreFlow.kt` only | step order, hub state | existing tests |
| `Interaction.kt` modifiers | ≈110 call sites across `app`, `feature:*`, `shared` | no visual size change; baselines identical | full `verifyRoborazziDevDebug` (C10) |
| Roborazzi baselines | `app/src/test/screenshots/` | rest states identical | motion not captured in stills; test idles animations |
| `iOS` | no `commonMain` change | — | `verifyIosCompat` (no-op expected) |
| Other open work | REQ-NAV-1/TD-NAV-1 (✅ approved back chain), TD-HOME-3 (Home week card interactions, 📝) — shares `ExpenseApp.kt` | merge conflicts only | keep edits at call-site boundaries |

## Build plan

| # | Step (dependency order) | Files | Verified by |
|---|-------------------------|-------|-------------|
| 1 | Hit-area test utility + failing measurement tests per screen | `app/src/test/.../testing/HitArea.kt`, per-screen tests | tests red where sub-48dp exists |
| 2 | `ProOverlayHost`, `ProTabHost`, reduce-motion paths + unit/UI tests | `shared/.../ui/design/OverlayHost.kt` | host tests C4–C8 |
| 3 | Wire host/tab host into `ExpenseApp`; migrate `PickerScreenShell` | `ExpenseApp.kt`, `PickerScreenShell.kt` | back-stack + lock tests C8, C9 |
| 4 | Align `MoreFlow`, add `FirstLaunchFlow` step motion | `MoreFlow.kt`, `FirstLaunchFlow.kt` | step tests |
| 5 | `proSwitchRow` + semantics, replace hand-built clickables | `Interaction.kt`, 5 switch screens | C2, C3 |
| 6 | Fix every site step 1 reported | per report | step 1 tests green |
| 7 | Previews for new composables; Roborazzi verify; auditor; canvas compare | — | `verifyAll` |

Size: ≈25–40 files, mostly small edits; 3 new shared files; ≈12 new tests.

## Test plan

| Requirement / case / Required-verification item | Test type | Location |
|--------------------------------------------------|-----------|----------|
| R1, C1 hit area ≥48dp on every screen | Compose UI test (`@Category(ComposeUiTests)`) walking nodes with click actions | `app/src/test/.../ui/HitAreaTest.kt` |
| R2, C2 press feedback via shared modifiers | UI test: press → state / grep guard test for raw `clickable` | `.../InteractionFeedbackTest.kt` |
| R3, C3 semantics role/state/description | UI test on semantics (`SemanticsProperties.Role`) | same |
| R4, C4 forward/back motion | UI test with a manual clock | `.../OverlayHostTest.kt` |
| R5, C5, C6 tab fade, sheet rise | UI test | `.../OverlayHostTest.kt`, existing sheet tests |
| R6, C7 reduce motion → fade | UI test with animator scale 0 | `.../OverlayHostTest.kt` |
| R7, C8, C9 back mid-transition, lock | host + `ExpenseApp` host test; existing visibility tests | `.../OverlayHostTest.kt`, `OverlayVisibilityTest` |
| R8, C10 baselines unchanged | Roborazzi | `:app:verifyRoborazziDevDebug` |
| Navigation table, one test per row | UI back-stack test | `.../NavigationStackTest.kt` |
| Shared role measured equal | bounds test | `.../InteractionFeedbackTest.kt` |
| TalkBack walk, transition feel | manual audit | stage 7 |

## Risks and mitigations

- Host wrapping changes z-order or leaves an overlay composed during exit → `locked` skip + tests C8/C9.
- 48dp floors inflate compact parents → only top-level targets use `proSelectable`/`proIconClickable`; sibling-size bounds tests.
- Mid-transition frames reveal an unpainted background → host paints `paper`; checked on a recorded mid-frame.
- Merge conflicts in `ExpenseApp.kt` with TD-HOME-3 → edits kept at call-site boundaries.
- Rollback: remove the wrapper; no data or contract change.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| Animate overlay only, parallax of the lower screen is faded not shifted (trade-off 3) | cost vs benefit; `NavMotion.kt` helpers |
| No Navigation 3 migration | scope of REQ-UI-2; TD-NAV-1 owns back chain |
| Reduce motion = animator scale 0 | `MotionAccessibility.kt` |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Also honour the system "Remove animations" via `ACCESSIBILITY` setting? | No — animator scale 0 is what the system maps it to |
| Tab switch animation for a re-selected current tab | none |
