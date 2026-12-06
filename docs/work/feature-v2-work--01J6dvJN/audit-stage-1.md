# Audit — Stage 1: Requirement & design sample

> Run: feature/v2-work · Requirement: REQ-UI-2 · Size: wider · Canvas: none (see §5) · Audit setting: default (all gates)

## 1. Request → interpretation

- **Original request:** "let's check accessibility (clickable area, ripple effect) and navigation ux (meaningful animation) in all implemented screens."
- **Understood as:** audit every implemented screen for 48dp hit areas and press feedback, and give screen navigation one consistent, meaningful motion; fix what the audit finds.
- **Classification:** change to existing behaviour (non-functional / UX polish; no business rule changes).

## 2. Where it lives

Service `app` shell + shared design system. Extends REQ-NAV-1 (back control and stack) and REQ-UI-1 (insets); neither is reopened. Screens: all, including Home, Journal, More and sub-screens, Reports, Debt, Split, Categories, Add/Edit expense, Notifications, PIN flows, onboarding, sheets.

## 3. Change summary versus today

| Kind | Behaviour |
|------|-----------|
| Added | Hit-area and reduce-motion tests; a shared overlay motion host; roles/state semantics where missing |
| Changed | Shell overlays and flows animate (today most appear instantly); hand-built clickables move to `ui/design` modifiers; tab switch cross-fades |
| Removed | Nothing user-visible |
| Unchanged but affected | Back order and PIN-lock gating (REQ-NAV-1) must not regress; keypads and scrims stay rippleless |

## 4. The requirement

Full text: `docs/product_requirements/app-shell/REQ-UI-2.md` (R1–R8, C1–C10, required verification).

Key as-is facts from code:
- The primitives are good and tokenized (`proClickable` ×53, `proIconClickable` ×22, 48dp `touchTargetMin`, `pressedScale 0.97`, 80ms tap, 280ms screen).
- The transition helpers in `NavMotion.kt` are used only by `PickerScreenShell` and `BottomSheet`. `ExpenseApp.kt` opens Reports, Debt, Split, Categories, Add/Edit, Notifications and Home budget with a bare `if (visible)`, so they pop in with no motion. Nine flows have no motion of their own.
- Five `Switch` rows pass `onCheckedChange = null`; whether the full row is the 48dp target is unverified.
- No test measures hit areas or reduce-motion. **Where the code scan found no sub-48dp site, that is not proof — the measuring test (C1) is the real audit and runs in stage 6.**

## 5. The design sample

**No Design canvas exists in this session**, and motion cannot be shown in static artboards, so there are no images. Each option is a motion model; stage 2 turns the approved one into a storyboard per screen (start / mid / end frames) once a canvas is available, or as annotated specs otherwise. Light theme only; no colour or layout change in any option.

**Screens:** updated all · created none · unchanged but affected: PIN lock, onboarding
**Navigation:** tab → overlay → sub-screen → sheet, as in the current stack (REQ-NAV-1).

### Option A — One shared overlay host with push motion *(recommended)*

- **How it works:** a single `ProOverlayHost` in `ui/design` wraps every shell overlay. Opening = `forwardScreenEnter` (slide in from right + fade, 280ms); closing = `backwardScreenExit`; the screen below shifts left 25% and fades, exactly as `NavMotion.kt` already defines. Tabs cross-fade; sheets rise. Reduce-motion: fade only. Hit-area fixes through existing modifiers.
- **Strengths:** matches the native mental model (deeper = right, back = left); one component, so the same role animates identically everywhere; reuses existing helpers and tokens; cheapest to keep consistent.
- **Trade-offs / cost:** touches `ExpenseApp.kt` (1091 lines) back-handler order and PIN gating, so it needs a technical design; ~18 call sites.

### Option B — Vertical rise for task overlays, push for browsing

- **How it works:** "do something" overlays (Add/Edit expense, Add category, Debt add) rise from the bottom like sheets; "browse" overlays (Reports, Debt, Split, Notifications) push from the right.
- **Strengths:** motion signals intent (compose vs. browse); fewer horizontal slides in the fast-logging path.
- **Trade-offs / cost:** two models to learn and keep consistent; each overlay must be classified; back direction differs per type.

### Option C — Fade-only everywhere

- **How it works:** every overlay and tab uses the 150ms fade; no slides.
- **Strengths:** lowest risk and jank; trivially reduce-motion safe.
- **Trade-offs / cost:** no direction cue, so it fails "meaningful"; wastes the existing slide helpers.

### Recommendation

**Option A.** It satisfies the request ("meaningful animation") with the project's own helpers and tokens, keeps one motion language (philosophy: simplicity), and the logging speed is unaffected (280ms, input stays live — R7). Option B is the fallback if you want the add-expense path to feel like a sheet.

### Screen map

| Requirement | Option A | Option B | Option C |
|-------------|----------|----------|----------|
| R1–R3 hit area, ripple, semantics | all screens | same | same |
| R4 forward/back | every overlay, sub-screen, flow step | browse overlays only | fade |
| R5 tabs, sheets | fade / rise | fade / rise | fade |
| R6 reduce motion | fade | fade | unchanged |

## 6. Design-system delta

Option A: one new component `ProOverlayHost` (and a reduce-motion read in `NavMotion.kt`); no new tokens. B adds a second host. C none.

## 7. Assumptions & sources · Open questions

| Assumption | Source |
|------------|--------|
| 48dp, 0.97, 80/280ms are the project values | `Dimensions.kt`, `Motion.kt` |
| Keypads and scrims stay rippleless | `Interaction.kt`, `AGENTS.md` G5 |
| Predictive-back animation stays out | REQ-NAV-1 out of scope |
| Session branch `feature/v2-work` (created off `refactor/v2-migration`), PR later targets `refactor/v2-migration` | `AGENTS.md` |

| Question | Proposed default |
|----------|------------------|
| Option A or B for Add/Edit expense? | A |
| Press scale on list rows? | Ripple only (as today) |

## 8. Impact and recommendations

- Screens / modules / other requirements: all UI modules; REQ-NAV-1, REQ-UI-1 must not regress.
- Stages 2 and 4: needed — motion and press feedback are user-visible (storyboards, stress cases: font scale 1.3, reduce-motion, RTL slide direction).
- Stage 3: needed — shared host changes the overlay back-handler order and PIN-lock gating; caller search shows `isOverlayVisible` used by every overlay.

## 9. Decision requested

☐ **Approve the requirement and option** ☐ A ☐ B ☐ C  ☐ **Changes requested**

Reply `approved` (and name an option if not A) to start stage 2.
