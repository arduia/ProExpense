# Audit — Stage 7: Working feature (manual audit)

> Run: feature/v2-work · Requirement: REQ-UI-2 amendment A1 (no blue flash between screens) · Branch pushed at: `origin/feature/v2-work` @ `9c03b30a` (verified code; tracker commits follow)

## 1. Requirements delivered

| Requirement | Status | Evidence |
|-------------|--------|----------|
| R9 — an opaque screen stays under every moving or fading screen | ✅ | pixel tests over a blue window, every frame (verification.md) |
| C12 — Home → Journal: no window blue; Journal fades in over Home | ✅ | `c5_tabSwitch_neverShowsTheWindowBehind`, `c12_entryWithoutABackground_stillHidesTheWindow` |
| C13 — Home → Reports → back, also with animations off: no blue; the leaving screen stays on top | ✅ | `c4_pushAndPop_neverShowTheWindowBehind`, `c4_pop_…`, `c13_flowStepBack_…`, `c13_reduceMotion_…` |

## 2. What changed

- **`shared/.../ui/theme/NavMotion.kt`** — outgoing screens never fade (held, then dropped once covered); push slides over (z +1), pop slides off on top (z −1), tab and reduce-motion fade in over the held screen. Every flow, the shell and `PickerScreenShell` use it.
- **`app/.../ui/shell/ShellNavDisplay.kt`, `ExpenseApp.kt`** — a `paper` backdrop under every shell entry and every tab (backstop; no pixel changes at rest).
- **Tests** — 5 new pixel tests in `ShellNavDisplayTest`, each shown to fail against the old code or a wrong order.
- **Screens** — no screenshot baseline changed. Mid-transition frames, before and after:

| Before (as-is) | After |
|----------------|-------|
| ![](design/asis-home-to-journal.png) | ![](design/a-home-to-journal.png) |
| ![](design/asis-home-to-reports.png) | ![](design/a-home-to-reports.png) |
| ![](design/asis-reports-back-to-home.png) | ![](design/a-reports-back-to-home.png) |

Animations off and dark: ![](design/a-home-to-reports-reduce-motion.png) ![](design/a-home-to-journal-dark.png)

## 3. Design detail (stage 4)

*Motion-only amendment: no new screen, so no stress variants or annotations were drawn (layout at rest is unchanged).*

| # | Component | Edge case | What happens | Requirement | Test |
|---|-----------|-----------|--------------|-------------|------|
| 1 | Shell back | Back during a push | lands on the screen below, no flash | R4, R9 | `c8_backDuringPush_landsOnTheScreenBelow` |
| 2 | Shell back | Predictive back swipe | Navigation 3 keeps the leaving screen on top (same rule as pop) | R9, C13 | `c4_pop_…` (pop path); predictive gesture itself: device check below |
| 3 | Tabs | Re-switch mid-fade | the newest tab fades in over the held ones; nothing transparent | R9 | — (audit nit) |
| 4 | Flow steps | A step screen with no background | would show the previous step mid-slide; every current step paints `paper` | R9 | code check (verification.md) |
| 5 | Quick Log draft prompt | translucent scrim step | now dims `paper` instead of the window blue (D2) | R9 | — |

## 4. Verification evidence

- Full gate: `./gradlew verifyAll` → ✅ RC=0 (3rd run; runs 1–2 failed on detekt and Android lint in the new code, fixed)
- Required verification: 2/2 proven
- UI audit (`compose-product-auditor`, post-implementation): clean — 1 low (D2, accepted), 1 nit
- Design conformance: frames rendered from the shipped code; no canvas counterpart for motion
- 5 ⇄ 6 rounds: 3 (pop order test made discriminating; 2 lint fixes)

| Required verification item | How proven | Result |
|----------------------------|------------|--------|
| Frame-by-frame pixel test of tab, push, pop and reduce-motion over a coloured window | 5 tests, mutation-checked | ✅ |
| Full gate | `verifyAll` | ✅ RC=0 |

## 5. Deviations from the approved designs

- Navigation 3's `NavDisplay` sets its own z-order for push and pop (predictive back included), so the `NavMotion` z-index applies to tabs and flows only. Same visible result; folded into TD-UI-2 "As built (A1)".

## 6. Decisions taken by the agent

| # | Question | Chosen | Why | Cost to change |
|---|----------|--------|-----|----------------|
| D1 | How to prove the pop order when `NavDisplay` overrides the z-index | keep the shell test as a Navigation 3 guard and add a flow-step test (mutation-proven) | both owners of the order are guarded | one test |
| D2 | Quick Log draft prompt rests on a translucent scrim — now over `paper`, not the window blue | accept | R9: no frame shows the window; matches every other screen | ~3 lines to exempt the route |

### Escalated or waived items

none

## 7. How to review

- **PR review report:** `PR review — #192 feature/v2-work` — tabs Code changes, Changed screens, Test cases (link in the session message, never here).
- **On a device (only a human can check):** switch Home → Journal → Budget → More quickly, open Reports and swipe back slowly (predictive back), and repeat with *Remove animations* on — no blue should appear at any point.

## 8. Navigation and shared components

- Navigation matrix: unchanged by A1; the REQ-UI-2 rows stay green (`ShellNavDisplayTest`, `ShellBackStackTest`).
- Shared roles: one transition implementation (`NavMotion.kt`); no hand-built copies.

## 9. Decision requested

☐ **Approve — working feature**  ☐ **Changes requested / overrule decision(s):** <D#, …>

*Reply `approved` (or `approve`) to continue. After it the agent removes the tracker folder, pushes, updates PR #192 and republishes its review report.*
