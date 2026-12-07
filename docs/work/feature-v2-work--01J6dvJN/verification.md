# Verification — feature/v2-work · REQ-UI-2 amendment A1

## Requirement matrix

| Requirement / case | Test or manual check | Result |
|--------------------|----------------------|--------|
| R9 tab switch | `ShellNavDisplayTest.c5_tabSwitch_neverShowsTheWindowBehind` (every frame, 8×8 grid, blue window behind black screens) | ✅ — fails on the old fade-out code |
| R9 push and pop (shell) | `c4_pushAndPop_neverShowTheWindowBehind` | ✅ — fails on the old code |
| R9 reduce motion | `c13_reduceMotion_fadeOver_neverShowsTheWindowBehind` (flow step forward and back) | ✅ |
| R9 backstop | `c12_entryWithoutABackground_stillHidesTheWindow` | ✅ — fails without the paper wrapper |
| C12 Home → Journal, Journal fades in over Home | `c5_tabSwitch_neverShowsTheWindowBehind`, `c5_tabSwitch_crossFadesInPlace_withoutSliding` | ✅ |
| C13 back keeps the leaving screen on top | `c4_pop_theLeavingScreenSlidesOffAboveTheOneBelow` (Nav3 shell), `c13_flowStepBack_theLeavingStepSlidesOffAboveTheOneBelow` (flows) | ✅ — the flow test fails with `targetContentZIndex = 1` |
| R4–R8, C4–C11 (must not regress) | the rest of `ShellNavDisplayTest`, `ShellBackStackTest`, `ShellGateTest`, Roborazzi rest states | ✅ in `verifyAll` |

## Required verification

| Item (from the requirement) | How proven | Result |
|-----------------------------|------------|--------|
| *(A1)* Frame-by-frame pixel test of tab, push, pop and reduce-motion transitions over a coloured window (R9, C12–C13) | the five tests above, each mutation-checked | ✅ |
| Full gate | `./gradlew verifyAll` (1st) | ❌ RC=1 — `:app:detekt` `MaxLineLength` ×2 |
| `./gradlew verifyAll --continue` (2nd) | ❌ RC=1 — `:app:lintDevDebug` `UnusedContentLambdaTargetStateParameter` ×2 in the new tests (everything else green) |
| `./gradlew verifyAll --continue` (3rd) | ✅ RC=0 — BUILD SUCCESSFUL (style, Android lint, app tests incl. Roborazzi verify, release, module tests, iOS klibs) |

## Navigation matrix

No route, back handler or stack rule changed in A1; only the motion and the backdrop. The REQ-UI-2 matrix (stage 6 of the first run) still holds: `c4_systemBack_popsToTheScreenBelow`, `c8_backDuringPush_landsOnTheScreenBelow`, `nestedBackHandler_insideAnEntry_winsOverThePop`, `atTheRoot_backIsLeftToTheRootEntry`, `c11_coveredEntry_keepsItsSaveableState` green. PIN lock: `ShellNavDisplay` (and its paper backdrop) is composed only in `ShellGate.Shell`.

## Shared components

| Role | Shared component | Screens using it | Measured | Hand-built copies | Result |
|------|------------------|------------------|----------|-------------------|--------|
| Screen transition | `NavMotion.kt` push/pop/tab/step | shell routes, 4 tabs, 10 flows, `PickerScreenShell` | one implementation | none (grep for `slideInHorizontally`/`fadeOut(` outside `NavMotion.kt` and sheets) | ✅ |
| Opaque step root | `background(colors.paper)` on every step screen | Debt, Events, Journal, PIN setup/change/lock/verify, Quick Log amount/details, Shared Costs, Onboarding, Profile, More hub | checked in code | — | ✅ (Quick Log draft prompt is a scrim step, D2) |

## Commands

| Command | Outcome |
|---------|---------|
| `./gradlew :app:testDevDebugUnitTest --tests '…ShellNavDisplayTest'` | 15/15 ✅ |
| same, with pop `targetContentZIndex = 1` (mutant) | ❌ `c13_flowStepBack…` — "was Color(1.0, 0.0, 0.0)" (expected) |
| `…c12*` without the `ShellNavDisplay` paper wrapper (mutant) | ❌ (expected) |
| `./gradlew verifyAll` (1st) | ❌ RC=1 — `:app:detekt` `MaxLineLength` ×2 |
| `./gradlew verifyAll --continue` (2nd) | ❌ RC=1 — `:app:lintDevDebug` `UnusedContentLambdaTargetStateParameter` ×2 in the new tests (everything else green) |
| `./gradlew verifyAll --continue` (3rd) | ✅ RC=0 — BUILD SUCCESSFUL (style, Android lint, app tests incl. Roborazzi verify, release, module tests, iOS klibs) |

## UI audits

- `compose-product-auditor` (post-implementation): clean — 0 blocker/high/medium; 1 low (Quick Log draft prompt backdrop now dimmed paper, accepted as D2); 1 nit (rapid re-switch holds two tabs ≤200ms, no change).
- Design conformance: the stage 2 frames (`design/a-*.png`) were rendered from the same `NavMotion` code that shipped; rest states unchanged (Roborazzi verify green, no baseline re-recorded). No Blue Banking canvas counterpart for transitions — canvas compare ⏭️ (motion only).

## Rounds (5 ⇄ 6)

| Round | Findings returned | Fix commit | Re-verification | Count per failure (max 5) |
|-------|-------------------|------------|-----------------|---------------------------|
| 1 | Pop z-order test not discriminating (sampled at ¾ width, frames not drawn so the animation did not advance) | in 7838f508 | mutant now fails | 1 |
| 2 | `verifyAll` RC=1: detekt `MaxLineLength` in `ShellNavDisplay.kt` KDoc and a test call | 0e367c47 | `verifyAll` re-run | 1 (lint-retrospective row added) |
| 3 | `verifyAll` RC=1: Android lint `UnusedContentLambdaTargetStateParameter` in two test `AnimatedContent` bodies | lint fix commit | `verifyAll` re-run | 1 (lint-retrospective row added) |

## Escalations

none

## Deviations from the technical design

- `NavDisplay` overrides `targetContentZIndex` with its own push/pop order (z ± 1, predictive back included); the `NavMotion` z-index governs only `AnimatedContent` users. Recorded in TD-UI-2 "As built (A1)" (D1).
