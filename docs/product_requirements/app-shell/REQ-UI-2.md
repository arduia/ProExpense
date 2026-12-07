# REQ-UI-2 — Accessible tap targets, press feedback and meaningful screen transitions

> **Service:** `app` (shell) + shared design system · **Screens:** every implemented screen, sheet and overlay · **Priority:** 🔴 Must
> **Status:** ✅ Implemented · amendment A1 (no frame shows the window behind) ✅ Implemented

## Summary

Every tappable element on every implemented screen has a hit area of at least 48dp and gives
visible press feedback (ripple or press scale). Moving between screens uses one consistent,
meaningful motion — forward slides in, back slides out, tabs cross-fade, sheets rise — and honours
the system "reduce motion" setting. Today the shared interaction primitives exist but are not
applied everywhere, and most shell overlays appear with no motion at all.

## Scope

**In scope**
- Hit area (≥48dp) and press feedback of every clickable, selectable and toggleable element in `app`, `feature:*` and `shared` UI.
- Transitions for: main tab switches, shell overlays (Reports, Debt, Split, Categories, Add/Edit expense, Notifications, Home budget), More sub-screens, in-flow steps, sheets and dialogs.
- Reduce-motion behaviour and screen-reader semantics (role, enabled state) of the touched elements.

**Out of scope**
- Colour, type or layout changes — Blue Banking canvas / `tokens.md`; REQ-UI-1 owns insets.
- Back-stack *rules* — REQ-NAV-1 (unchanged; the shell now implements them on a Navigation 3 back stack, TD-UI-2 option C). Predictive-back animation is enabled only where the app already opts in.
- Intentionally rippleless surfaces: PIN/numeric keypads (discrete press fill, `proNoRippleClickable`) and touch-swallowing scrims.

## Current behaviour

Read from code only (not yet measured on rendered screens):
- Interaction primitives exist in `shared/.../ui/design/Interaction.kt` (`proClickable` 53 uses, `proIconClickable` 22, `proRippleClickable` 11, `proCircularRippleClickable` 8, `proSelectable` 2); `touchTargetMin = 48dp`, `pressedScale = 0.97`, `tapDurationMillis = 80` (`Dimensions.kt`, `Motion.kt`).
- Transition helpers (`forwardScreenEnter/Exit`, `backward…`, `tabFade…`, `sheetEnter/Exit`, `stepTransition`) are defined in `ui/theme/NavMotion.kt` but used only by `PickerScreenShell` and `BottomSheet`.
- `ExpenseApp.kt` shows overlays with `if (isOverlayVisible(...)) …` — no enter/exit motion for Reports, Debt, Split, Categories, Add/Edit expense, Notifications, Home budget. `MoreFlow` uses `AnimatedContent`; 9 flows (`ReportsFlow`, `FirstLaunchFlow`, `CategoryListFlow`, `ClearDataFlow`, `ImportDataFlow`, `ExportSettingsFlow`, `CurrencySettingsFlow`, `PinVerifyFlow`, `SyncConnectFlow`) have none of their own.
- Five `Switch` rows (More ×2, PIN setup, Debt add, Split summary) pass `onCheckedChange = null`; whether the whole row is the 48dp target with ripple is unverified.
- Three touch-swallowing scrims use `clickable(indication = null)` (PIN setup/change/entry) — intentional.
- No test measures hit-area size or reduce-motion behaviour.

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | The system shall give every clickable, selectable and toggleable element a hit area of at least `touchTargetMin` (48dp) in both dimensions, without enlarging its visible layout box. |
| R2 | The system shall give every tappable element press feedback through the shared `ui/design` modifiers (bounded ripple, circular ripple for icons, optional 0.97 press scale); hand-built `clickable` on content is replaced, except the keypad press fill and touch-swallowing scrims. |
| R3 | The system shall expose each interactive element to screen readers with a role (`Button`, `Tab`, `Switch`…), its enabled state and a content description when it has no text. |
| R4 | The system shall animate a forward navigation (overlay, flow step, sub-screen) with `forwardScreenEnter/Exit` and a backward one with `backwardScreenEnter/Exit`, both 280ms, standard easing. |
| R5 | The system shall switch main tabs with the `tabFade` cross-fade and open/close sheets and dialogs with `sheetEnter/Exit`. |
| R6 | The system shall replace every transition with a fade of `fadeDurationMillis` when the system animation scale is 0 / reduce-motion is on. |
| R7 | The system shall keep transitions non-blocking: input stays responsive, system back during a transition goes one level up, nothing draws above the PIN lock, and a screen covered by another keeps what the user typed when they come back. |
| R8 | The system shall keep every screen's content, order and behaviour unchanged. |
| R9 *(A1)* | The system shall keep an opaque screen under every moving or fading screen for the whole of a transition — tab switch, push, pop, flow step and the reduce-motion fade — so no frame shows the window background (the blue `windowBackground`) through the app. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Measure every interactive node on every screen (Compose UI test over screen previews) | Each ≥48×48dp | R1 |
| C2 | Press and hold a tile, row, chip, icon, switch row | Ripple/press scale shows, shape-clipped | R2 |
| C3 | TalkBack on a screen | Each control announced with role + state; icon-only has a description | R3 |
| C4 | Home → Reports → back | Reports slides in from the right, Home slides back from the left | R4 |
| C5 | Tap Journal tab then More tab | Cross-fade, no slide | R5 |
| C6 | Open the Add-category sheet | Rises from the bottom; dismiss slides down | R5 |
| C7 | Animation scale 0 | Fades only | R6 |
| C8 | Back during a running Reports transition | Lands on Home; no stuck overlay | R7 |
| C9 | Locked app, deep-link to an overlay | PIN lock shown; overlay not drawn above | R7 |
| C10 | Existing screenshot baselines | Unchanged (motion does not alter rest state) | R8 |
| C11 | Type 12.50 in Add expense, open "add category", go back | 12.50 still entered | R7 |
| C12 *(A1)* | Home → Journal tab, sampled every frame | No frame contains the window blue; Journal fades in over Home | R5, R9 |
| C13 *(A1)* | Home → Reports → back, sampled every frame; same with animations off | No frame contains the window blue; on back the leaving screen stays above the one below | R4, R6, R9 |

## Non-functional constraints

- Offline, no new permissions. One new dependency (Navigation 3, `:app` only) — chosen at the stage 3 review.
- Text at font scale 1.3 must not shrink a hit area below 48dp.
- Transitions add no jank on a mid-range device (no layout-heavy work per frame).

## Required verification

- Compose UI test (`@Category(ComposeUiTests::class)`) that measures hit-area bounds for every screen's interactive nodes (R1, C1).
- Compose UI tests for transitions: overlay enter/exit, tab fade, reduce-motion fallback (R4–R6, C4–C8).
- Back-stack tests for the touched overlays incl. PIN lock (R7, C8–C9).
- `./gradlew :app:verifyRoborazziDevDebug` green, baselines unchanged (R8, C10); `compose-product-auditor` pass; canvas render-and-compare of one changed screen.
- iOS compile (`verifyIosCompat`) if `commonMain` changes — none expected.
- Device check (manual audit): TalkBack walk of Home/More/Reports and feel of the transitions.
- *(A1)* Frame-by-frame pixel test of tab, push, pop and reduce-motion transitions over a coloured window (R9, C12–C13).

## Impact

- **Screens:** all (`app/ui/*`, `feature/*/ui`, `shared/ui/design`) · **Modules:** `app`, `shared`, every `feature:*` UI · **Other requirements:** REQ-NAV-1 (back), REQ-UI-1 (insets)
- **Design (stage 1 sample + stage 2 mockups + stage 4 detail):** needed — motion model and press feedback are user-visible · approved option: **A** (stage 1, push motion model) — implemented with **Navigation 3** (stage 3 technical option C, requester choice)
- **Stage 3 (technical design):** done — TD-UI-2, option C (Navigation 3) approved

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| 48dp hit area, 0.97 press scale, 280ms/80ms durations are the project values | `Dimensions.kt`, `Motion.kt` |
| Forward = slide from right + fade; back = reverse; tabs = fade; sheets = rise | `NavMotion.kt`, `compose-motion-polish` skill |
| Keypads and scrims stay rippleless | `Interaction.kt` comments, `AGENTS.md` G5 |
| "All implemented screens" = every screen reachable in the current build, incl. design gallery excluded | request; gallery is dev-only |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Predictive-back progress animation included? | No — REQ-NAV-1 out of scope list keeps it a later pass |
| Press scale on list rows? | Ripple only on rows; scale on tiles, chips, icons (as today) |
