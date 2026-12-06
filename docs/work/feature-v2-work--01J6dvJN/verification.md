# Verification — feature/v2-work · REQ-UI-2

## Requirement matrix

| Requirement / case | Test or manual check | Result |
|--------------------|----------------------|--------|
| R1 / C1 hit area ≥48dp | `HitAreaTest` — every interactive node of all 65 catalog states, at 100 %, 130 %, 200 % text and 360×640 | ✅ |
| R2 / C2 press feedback via shared modifiers | sweep: no bare `clickable` left except PIN / sheet / dialog / picker scrims (allowed); Journal row moved to `proBoundedRipple`; switch rows on `proSwitchRow`; `SwitchRowTest` | ✅ |
| R3 / C3 role, state, label | `HitAreaTest` label check (every interactive node announced); `SwitchRowTest` (`Role.Switch`, one stop, state); category tiles labelled + `selected` | ✅ (TalkBack walk on device: manual audit) |
| R4 / C4 push / pop motion | `ShellNavDisplayTest.c4_*` (slide-in, RTL mirror, system back pops) | ✅ |
| R5 / C5 tab cross-fade | `ShellNavDisplayTest.c5_tabSwitch_crossFadesInPlace_withoutSliding` | ✅ |
| R5 / C6 sheets rise / fall | unchanged `ProBottomSheetHost` (existing sheet tests) | ✅ |
| R6 / C7 reduce motion | `ShellNavDisplayTest.c7_reduceMotion_fadesWithoutSliding` | ✅ |
| R7 / C8 back during transition | `ShellNavDisplayTest.c8_backDuringPush_landsOnTheScreenBelow` | ✅ |
| R7 / C9 nothing above PIN lock | `ShellGateTest` (lock wins over any open route; draft before lock); `NavDisplay` composed only in `ShellGate.Shell` | ✅ |
| R7 / C11 covered screen keeps input | `ShellNavDisplayTest.c11_coveredEntry_keepsItsSaveableState`, `QuickLogStateRestoreTest` | ✅ |
| R8 / C10 baselines unchanged | `verifyRoborazziDevDebug` inside `verifyAll`; `git diff` of `app/src/test/screenshots` empty | ✅ |

## Required verification

| Item (from the requirement) | How proven | Result |
|-----------------------------|------------|--------|
| Compose UI hit-area test for every screen | `HitAreaTest` (5 tests incl. negative control) | ✅ |
| Transition UI tests (overlay, tab fade, reduce motion) | `ShellNavDisplayTest` (9 tests) | ✅ |
| Back-stack tests incl. PIN lock | `ShellBackStackTest` (15), `ShellGateTest` (7), existing nav tests | ✅ |
| Roborazzi green, baselines unchanged; auditor pass; canvas compare | `verifyAll` RC=0; no baseline diff; auditor clean (2 Low, 1 Nit deferred); canvas: no motion counterpart → ⚠️ flagged | ✅ / ⚠️ canvas n/a |
| iOS compile | `verifyIosCompat` in `verifyAll` | ✅ |
| Device TalkBack walk + transition feel | cannot run in the container | ⏭️ manual audit |

## Navigation matrix

| Screen | Entered from | On-screen back → | System back → | Same? | Proof |
|--------|--------------|------------------|---------------|-------|-------|
| Tabs (root) | launch | Home → exit | same | ✅ | `TabBackNavigationTest`, `atTheRoot_backIsLeftToTheRootEntry` |
| QuickLog / EditRecord | pill, FAB, row | previous entry | same | ✅ | `c4_systemBack_popsToTheScreenBelow`, nested-handler test |
| Categories (from QuickLog) | add category | QuickLog, amount kept | same | ✅ | `c11_*`, `QuickLogStateRestoreTest` |
| SharedCosts / Debt / Reports | tiles, More, Journal | inner step → list → origin | same | ✅ | `nestedBackHandler_insideAnEntry_winsOverThePop`, existing flow back tests |
| PinSetup, HomeBudget, Notifications | More, Home | previous entry | same | ✅ | `ShellBackStackTest`, `NotificationsNavigationTest` |
| More sub-screens | hub | hub | same | ✅ | `MoreFlowBackTest` |
| PIN lock / onboarding / draft | app state | — | — | ✅ | `ShellGateTest` |

Root rule (tab → Home → exit): `TabBackNavigationTest` + `atTheRoot_backIsLeftToTheRootEntry`.

## Shared components

| Role | Shared component | Screens using it | Measured | Hand-built copies | Result |
|------|------------------|------------------|----------|-------------------|--------|
| Screen push/pop | `ShellNavDisplay` + `NavMotion` | 9 shell routes | offsets in tests | none | ✅ |
| Tab switch | `tabTransition()` | 4 tabs | offset 0 mid-fade | none | ✅ |
| Switch row | `proSwitchRow` + `ProSwitch` | More ×2, PIN setup, Debt add, Split summary, Monthly budget | one toggle node each (`HitAreaTest`/`SwitchRowTest`) | none (`grep "Switch("` → only `ProSwitch`) | ✅ |
| Press feedback | `Interaction.kt` modifiers | all | ≥48dp touch (walker) | only allowed scrims | ✅ |

## Commands

| Command | Outcome |
|---------|---------|
| `./gradlew verifyAll --continue` @ 58747d3d | RC=1 — detekt only (long lines, composable naming) |
| `./gradlew :app:testDevDebugUnitTest --tests ui.shell.* ui.a11y.*` | RC=0 |
| detekt baselines regenerated (`:shared` ×2, `:app` ×5) | only `FunctionNaming` / preview `UnusedPrivateMember` entries |
| `./gradlew verifyAll --continue` @ ea3ab349 | **RC=0** |

## UI audits

- `compose-product-auditor` (post-implementation): no Blocker/High/Medium; 2 Low (D12 switch-row ripple flush, D10 English tile labels) + 1 Nit (disabled PIN switch silent, pre-existing) — deferred, flagged at the manual audit.
- Design conformance: rest states identical to baselines; motion has no Blue Banking canvas counterpart, so the canvas render-and-compare does not apply (⚠️ flagged).

## Rounds (5 ⇄ 6)

| Round | Findings returned | Fix commit | Re-verification | Count per failure (max 5) |
|-------|-------------------|------------|-----------------|---------------------------|
| 1 | unlabelled switches and category tiles; walker gaps | 58747d3d | `HitAreaTest` green | 1 |
| 2 | detekt (long lines, naming); Journal bare `combinedClickable`; C5 untested | ea3ab349 | `verifyAll` RC=0 | 1 |

## Escalations

none

## Deviations from the technical design

- `PickerScreenShell` exit uses the backward exit (D11).
- Hit-area walker measures Compose touch bounds and skips viewport-cut targets (D8).
- Category tile labels derived from catalogue ids (D10).
