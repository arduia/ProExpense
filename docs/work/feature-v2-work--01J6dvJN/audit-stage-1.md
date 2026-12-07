# Audit — Stage 1: Requirement & design sample

> Run: feature/v2-work · Requirement: REQ-UI-2 amendment A1 · Size: small · Canvas: none (motion; samples are frames rendered from the built screens) · Audit setting: default (all)

## 1. Request → interpretation

- **Original request:** "pls check why there is a blue blink/a glitch in navigation such as (home to journel)" — "using the /pipeline"
- **Understood as:** a transition shows a blue flash. Find the cause, fix it on every transition that has it, and guard it with a test.
- **Classification:** behaviour bug — it contradicts REQ-UI-2 R4/R5 (a meaningful, non-distracting motion) as shipped in PR #192.

## 2. Where it lives

Service `app` (shell) + shared motion helpers (`shared/.../ui/theme/NavMotion.kt`). Requirement REQ-UI-2 (R4–R7), technical design TD-UI-2. Screens: every tab (Home, Events, Journal, More), every pushed shell screen (Reports, Debt, Split, Categories, Add expense …) and every flow step that uses `stepTransition`.

**Root cause (verified in code and by a failing pixel test):**

- The app theme's window background is blue: `android:windowBackground = @color/blue_light_500` (`app/src/main/res/values/theme.xml`). It sits behind every Compose screen.
- REQ-UI-2's transitions fade the **outgoing** screen out at the same time as the incoming one fades in: `tabFadeEnter` + `tabFadeExit`, and the slides also carry `fadeIn` / `fadeOut`. For several frames neither screen is opaque, so the window shows through. Peak: about 25% window blue on the tab switch and more on a push (the outgoing screen fades while sliding away).
- Before PR #192 tabs switched instantly and overlays slid over an opaque Home, so the window was never seen.
- Frame test against black screens (`ShellNavDisplayTest`): tab switch frames 3–12 and push frames 3+ contain the window blue.

## 3. Change summary versus today

| Kind | Behaviour |
|------|-----------|
| Added | R9: every transition keeps an opaque screen underneath, so the window never shows |
| Changed | Tab switch: the new tab fades in **over** the old one (the old one stays opaque, then leaves). Push/pop: pure slides; the new screen slides over the old one, and on back the leaving screen slides off above the one below. Reduce motion: the new screen fades in over the old one |
| Removed | The fade-out of the outgoing screen in tab, push, pop and step transitions; the fade on the sliding screens |
| Unchanged but affected | Sheets and dialogs (they rise over an opaque screen); durations (280ms slide, 200ms fade); the window background colour itself |

## 4. The requirement

Amendment A1 to `docs/product_requirements/app-shell/REQ-UI-2.md` (made in place, 📝 Proposed):

- **R9** — The system shall keep an opaque screen under every moving or fading screen for the whole of a transition — tab switch, push, pop, flow step and the reduce-motion fade — so no frame shows the window background through the app.
- **C12** — Home → Journal tab, sampled every frame → no frame contains the window blue; Journal fades in over Home. (R5, R9)
- **C13** — Home → Reports → back, sampled every frame, and the same with animations off → no frame contains the window blue; on back the leaving screen stays above the one below. (R4, R6, R9)
- **Required verification (added):** frame-by-frame pixel test of the tab, push, pop and reduce-motion transitions over a coloured window (R9, C12–C13); the existing transition, back and Roborazzi checks stay green; device check of the feel at the manual audit.

## 5. The design sample

*Frames rendered from the real screens at the same moment of the transition (light theme), window blue behind as on a device.*

**Screens:** updated — none at rest (no layout change) · motion of every tab, pushed screen and flow step
**Navigation:** unchanged — only how the frames between two screens are drawn

### Home → Journal (tab switch, frame 5 ≈ 80ms)

| Before (shipped in #192) | After (option A) |
|--------------------------|------------------|
| ![](design/asis-home-to-journal.png) | ![](design/a-home-to-journal.png) |

### Home → Reports (push, frame 7 ≈ 110ms)

| Before (shipped in #192) | After (option A) |
|--------------------------|------------------|
| ![](design/asis-home-to-reports.png) | ![](design/a-home-to-reports.png) |

### Option A — keep the screen below opaque *(recommended)*

- **How it works:** tabs — the new tab fades in on top, the old one stays fully drawn underneath and leaves when the fade ends. Push — the new screen slides in over the old one, which shifts back by a quarter (no fade). Pop — the top screen slides off above the one below, which shifts back into place. Reduce motion — fade-over, as for tabs.
- **Strengths:** removes the cause on every transition; no colour change anywhere; the bottom bar, identical on every tab, stays steady through a tab switch; the same motion model shipped in #192.
- **Trade-offs / cost:** small — `NavMotion.kt` push/pop/tab helpers only. The screen below no longer dims while it shifts (it never visibly did; the dim was the window showing through).

### Option B — paint the shell paper-coloured behind the screens

- **How it works:** keep the cross-fades as they are and put an opaque `paper` background behind the shell, so the fade dips to near-white instead of blue.
- **Trade-offs:** the blink becomes a white/grey dip — still a flash on Home's blue header and in dark mode; flows outside the shell (PIN, onboarding) need it too.

### Option C — change the window background to paper

- **How it works:** set `windowBackground` to the paper colour.
- **Trade-offs:** the same dip as B, plus it changes the launch/splash colour and the system's cold-start preview — a product change outside this fix.

### Recommendation

**A** — it fixes the cause instead of recolouring the flash, keeps every transition steady (speed and calm over effect, philosophy belief #2), and touches one file.

### Screen map

| Requirement | Option A | Option B | Option C |
|-------------|----------|----------|----------|
| R9 / C12 tab | Home → Journal fade-over | Home → paper dip → Journal | same as B |
| R9 / C13 push, pop, reduce motion | Home ⇄ Reports slide-over | slide + paper dip | same as B |

## 6. Design-system delta

None. `pushTransition`, `popTransition` and `tabTransition` change behaviour; no new token or component.

## 7. Assumptions & sources · Open questions

| Assumption | Source |
|------------|--------|
| The blue in the blink is the window background, not a screen colour | `theme.xml` `windowBackground`; pixel test over a blue window behind black screens reproduces it |
| Keeping the window colour is wanted (splash / cold start) | `theme.xml`, launch behaviour unchanged by REQ-UI-2 |
| Durations stay 280ms slide / 200ms fade | `Motion.kt`, REQ-UI-2 R4 |

| Question | Proposed default |
|----------|------------------|
| Should the screen below dim while a new one slides over it? | No — not today either; a dim would need a scrim, a separate change |

## 8. Impact and recommendations

- Screens / modules / other requirements: `shared` motion helpers → every tab, shell route and flow step; REQ-UI-2 R4–R6 (same motion, without the bleed); open PR #192 gets the fix.
- Stages 2 and 4: needed but light — the remaining frames (pop, reduce motion, dark theme) and the edge cases (back mid-transition, predictive back) of the approved option.
- Stage 3 (technical design): light review — the change is one shared file, but it is behaviour shared by every screen, so TD-UI-2 gets an amendment with the z-order and exit rules.

## 9. Decision requested

☐ **Approve the requirement and option** ☐ A ☐ B ☐ C  ☐ **Changes requested**

*Reply `approved` (or `approve`) to start stage 2. Nothing proceeds without that keyword.*
