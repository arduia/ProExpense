# Audit — Stage 3: Technical solution and mockup review

> Run: feature/v2-work · Requirement: REQ-UI-2 · Technical design: `docs/technical_designs/app-shell/TD-UI-2.md` · Review: full · Approved design option: A (shared overlay host with push motion; no Design canvas available, storyboards in text)

# Part A — Technical solution (for approval)

## 1. Requirement → solution

REQ-UI-2 R1–R8 across all screens. Solution: a new `ProOverlayHost` in `ui/design` wraps every shell overlay in `ExpenseApp.kt` (enter `forwardScreenEnter`, exit `backwardScreenExit`, touch consumption, no exit animation when the PIN lock is on); a `ProTabHost` cross-fades tabs; `FirstLaunchFlow` and `MoreFlow` align on `stepTransition`; a generic Compose UI test measures every interactive node's hit area, and the sites it reports are fixed through the shared `ui/design` modifiers (switch rows become one `proSwitchRow`). UI-only: no schema, contract, `commonMain` or dependency change.

## 2. Options and recommendation

| Criterion | A — `ProOverlayHost` wrapper at each `ExpenseApp` call site | B — animate inside each Flow/feature | C — migrate to Navigation 3 back stack |
|-----------|-----|-----|-----|
| Architecture fit | one `ui/design` component; features untouched, no `feature:*` coupling | every feature module re-implements the transition | cleanest long-term; replaces state-driven navigation app-wide |
| iOS compatibility | Android-only UI, no `commonMain` change | same | same, large Android-only rewrite |
| Product principles | simple, no new deps | duplicated motion code drifts (what REQ-UI-1 fought) | new dependency, out of scope |
| Blast radius | `ExpenseApp.kt` call sites (≈9) + new host + tests | ≈9 feature modules | whole shell, all back handling |
| Risk and reversibility | low; revert = remove wrapper | medium; scattered | high; touches REQ-NAV-1 back chain |
| Testability | host tested once + per-overlay back/lock tests | per feature | rewrite of existing tests |
| Effort and size | S–M | M | XL |

**Recommended:** Option A — one place owns enter/exit, touch consumption and lock gating; features keep their own `onDismiss`/`onBack`. **Rejected:** B — duplicates the motion code the requirement wants single-sourced; C — a navigation rewrite far beyond a polish requirement that risks the approved back chain.

## 3. Planned technical design

- **Module impact (dependency order):** (1) `shared`: `ProOverlayHost` (new, `ui/design/OverlayHost.kt`), `ProTabHost` helper (new, same file or `TabHost.kt`), `Modifier.proSwitchRow` (new in `Interaction.kt`) if the five switch rows share code; test util `assertHitAreaAtLeast48dp`. (2) `app`: wrap overlays and tab `when` in `ExpenseApp.kt`; align `MoreFlow` step motion; `FirstLaunchFlow` gets `stepTransition`. (3) hit-area/press/semantics fixes at the sites the measuring test reports, in `app`, `feature:*`, `shared`.
- **Contracts:** none public. `ProOverlayHost(visible: Boolean, locked: Boolean, modifier, content)`. The existing `isOverlayVisible(...)` stays the single source for `visible`; `locked = pinConfigured == true && !unlocked`.
- **Data:** none.
- **Logic:** none in `commonMain`.
- **UI architecture:** the host is `AnimatedVisibility(visible, enter = forwardScreenEnter(rm), exit = if (locked) ExitTransition.None else backwardScreenExit(rm))` inside a `Box(fillMaxSize)` that paints `colors.paper` and consumes pointer input for its lifetime (existing scrim idiom, `indication = null`). The below screen is a sibling, so its own slide (−25%, fade) comes from the host's `forwardScreenExit` equivalent applied via `Modifier.graphicsLayer` keyed on the transition progress; the first implementation animates only the entering/exiting overlay and the underlying screen (see trade-off 3). Tab host: `AnimatedContent(selectedTab, transitionSpec = { tabFadeEnter togetherWith tabFadeExit })`. Reduce motion uses `rememberProReduceMotion()` inside the helpers (already supported by the `reduced*` functions).
- **Platform seams and iOS:** Android `androidMain` only; `verifyIosCompat` unaffected.
- **Errors and edge handling:** back during a transition → handler flips the flag; `AnimatedVisibility` reverses/finishes; a re-open mid-exit re-enters. Locking while an overlay is visible → `locked = true` → exit is `None`, overlay disappears in the same frame the lock appears.
- **Security and privacy:** no data, network or permission change. Lock rule preserved by composing the host with the unchanged `isOverlayVisible`; no overlay frame draws above the PIN screen (test C9).

## 4. Class relationships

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

## 5. Database schema

**No schema change:** UI-only requirement; no entity, column or migration touched.

## 5a. Navigation stack and shared components

| Screen | Entered from | On-screen back → | System back → | `BackHandler` owner · order |
|--------|--------------|------------------|---------------|-----------------------------|
| Tabs Home/Journal/Budget/More | bottom nav | Home → exit | same | `HomeTabBackHandler` in `ExpenseApp`, composed first |
| QuickLog / Edit | pill, FAB, row | previous tab | same | `QuickLogFlow`, composed after tabs |
| Categories, Split, Debt, Reports | More / Home tools | step → list → tab | same | each Flow, composed in `ExpenseApp` order |
| Home budget, Notifications | Home card / bell | Home | same | `MoreBudgetScreen` / `NotificationsScreen`, last composed |
| More sub-screens | More hub | hub | same | `MoreFlow` |
| PIN lock | start/resume | none | none | `PinLockFlow`; overlays hidden by `isOverlayVisible` |

The host adds **no `BackHandler`**; handler ownership and order stay exactly as today (TD-NAV-1). Root rule: tab → Home → exit. PIN lock: covers everything; overlays never draw above it.

| UI role | Reuse / extract / new | Component | Screens using it |
|---------|-----------------------|-----------|------------------|
| Animated overlay container | **new** (extract of the PickerScreenShell/scrim idiom) | `ProOverlayHost` | 8 shell overlays; `PickerScreenShell` migrates to it |
| Tab content switch | **new** | `ProTabHost` | the 4 tabs |
| Switch row | **extract** (5 hand-built rows) | `proSwitchRow` | More ×2, PIN setup, Debt add, Split summary |
| Icon / text / tile / row / chip press | reuse | `proIconClickable`, `ProTextAction`, `proClickable`, `proSelectable` | all |

## 5b. UX description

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

## 6. Engineering trade-offs

| # | Decision | Options and their cost | Recommended | Why |
|---|----------|------------------------|-------------|-----|
| 1 | Where motion lives | A host / per-feature / Nav 3 — see Options | host | single source, small blast radius |
| 2 | Exit when locking | animate / skip | skip (`ExitTransition.None`) | nothing may draw above the PIN screen |
| 3 | Animate the screen below (parallax) | full (graphicsLayer on below content, needs tab host to expose a layer) / overlay-only slide+fade | overlay-only slide + fade over a paper background, below screen fades by scrim | cheaper, no recomposition of the tab, same perceived push; revisit if the auditor flags it at stage 6 |
| 4 | Hit-area fix mechanism | enlarge visual / pad the hit area only | hit area only (`minimumInteractiveComponentSize` at top-level targets; padding-free `clip + ripple` for micro-targets) | REQ-UI-2 R1, AGENTS.md G5 |
| 5 | Switch rows | keep per-screen code / `proSwitchRow` | `proSwitchRow` | R2/R3 one behaviour, one semantics |
| 6 | Measuring hit areas | per-screen tests / one generic walker over the semantics tree | generic walker + one test per screen preview set | C1 for every screen without bespoke code |

## 7. Impact and side effects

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

## 8. Build plan · Test plan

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

## 9. Risks · Assumptions · Open questions

- Host wrapping changes z-order or leaves an overlay composed during exit → `locked` skip + tests C8/C9.
- 48dp floors inflate compact parents → only top-level targets use `proSelectable`/`proIconClickable`; sibling-size bounds tests.
- Mid-transition frames reveal an unpainted background → host paints `paper`; checked on a recorded mid-frame.
- Merge conflicts in `ExpenseApp.kt` with TD-HOME-3 → edits kept at call-site boundaries.
- Rollback: remove the wrapper; no data or contract change.

Assumptions: see TD "Assumptions & sources". Stage 1 and 2 were audited and approved (option A); the stage 2 mockups carry no canvas because none was available.

| Question | Proposed default |
|----------|------------------|
| Also honour the system "Remove animations" via `ACCESSIBILITY` setting? | No — animator scale 0 is what the system maps it to |
| Tab switch animation for a re-selected current tab | none |

*Approving this review approves every proposed default; after approval the agent applies them and any later decision without asking, and lists them at the manual audit.*

# Part B — Mockup design (for approval)

## 10. Deviations from the approved sample

None. No resting layout, colour or type changes: every state equals today's Roborazzi baseline (light and dark). **No images exist** — motion cannot be drawn as static artboards and no Design canvas was available; the mockups are the text storyboards and tables below and in `design/design-report.md`.

## 11. Mockups — every screen and state

 ## 1. Motion storyboards (light and dark identical; 390×844)

| Transition | Start (0ms) | Mid (140ms) | End (280ms) | Helper |
|---|---|---|---|---|
| Overlay open (Reports, Debt, Split, Categories, Notifications, Home budget, Add/Edit expense, More sub-screen) | New screen fully right of the viewport, alpha 0; below screen at rest | New screen ~50% in, alpha ~0.5; below screen shifted left ~12%, fading | New screen at rest; below screen at −25% width, alpha 0 (removed from composition after) | `forwardScreenEnter` / `forwardScreenExit` |
| Overlay close / back | Overlay at rest | Overlay ~50% out to the right, fading; below screen sliding back | Below screen at rest, overlay gone | `backwardScreenEnter` / `backwardScreenExit` |
| Tab switch (Home / Journal / Budget / More) | Old tab alpha 1 | cross-fade | New tab alpha 1, no movement | `tabFadeEnter` / `tabFadeExit` (fade duration) |
| Sheet / dialog | Sheet below the viewport, scrim 0 | rising, scrim ~50% | Sheet at rest, scrim full | `sheetEnter` / `sheetExit` (already used) |
| In-flow step (PIN setup, first launch, import/export, currency) | previous step at rest | slide/fade | next step at rest | `stepTransition` (forward when index grows) |
| Reduce motion (animation scale 0) | — | — | Fade only, `fadeDurationMillis`, no offsets | `reduced*` helpers |
| RTL | same, horizontal direction mirrored | | | offsets flip sign |

Add/Edit expense uses the push model too (Option A; the logging path stays one tap + 280ms, input is
live from frame 0).

### Hit area and press feedback (specification)

| Role | Shared modifier / component | Hit area | Feedback |
|---|---|---|---|
| Icon-only action (back, bell, close, trailing) | `proIconClickable` | ≥48×48dp | circular ripple + 0.97 scale; `Role.Button` + contentDescription |
| Text action | `ProTextAction` | ≥48dp both ways, ripple hugs label | rounded-pill ripple + scale |
| Tile / card / list row | `proClickable(shape)` | row min height ≥48dp | bounded ripple (+ scale on tiles, not rows) |
| Chip / segmented / tab | `proSelectable` (top-level only) | ≥48dp | bounded ripple, `Role.Tab`/`RadioButton`, selected state |
| Switch row | row `toggleable(role = Role.Switch)` | whole row ≥48dp | bounded ripple; the `Switch` itself is not a second target |
| Keypad key | `proNoRippleClickable` + `proPressBackground` | ≥48dp | discrete press fill (intentional, no ripple) |
| Touch-swallowing scrim | `clickable(indication = null)` | n/a | none (intentional) |

A secondary micro-target inside an already-tappable compact component uses `clip(CircleShape)` +
`proCircularRippleClickable`, never `proIconClickable` (AGENTS.md G5).


Navigation map (every screen): see the Navigation stack table above and `design/design-report.md` §3.

## 12. Design-system delta · Auditor verdict · Design open questions



New component `ProOverlayHost` (no new tokens). Possible new tokens: none — durations/easing/scale
already in `ProMotion`. Switch-row helper (`proSwitchRow`) proposed in stage 3 if the five rows share code.

**`compose-product-auditor` (planning mode) verdict**

Walked all ten dimensions on the plan. Advisory flags, all handled in the spec or sent to stage 3:

1. **PIN lock (security UI):** an overlay exit must not animate above the lock. Gate with `isOverlayVisible` and skip the exit when locking. → stage 3 technical design + test C9.
2. **Touch bleed (functional wiring):** the screen underneath must not receive taps during a transition. The host consumes touches for its whole lifetime. → stage 3.
3. **Rapid repeated taps:** a double tap on a launcher must open one overlay and push one stack entry (state flag already boolean; confirm). → stage 6 test.
4. **Transient-state audit:** the below-screen shift of 25% must not reveal an unpainted background; the host paints the surface colour. → verify in stage 6 on a recorded mid-frame.
5. **Accessibility:** the 48dp floor must not inflate compact parents (use `proCircularRippleClickable` for micro-targets); switch rows need `Role.Switch` + merged semantics; TalkBack focus moves to the new screen's title on open. → stage 4 annotations.
6. **Large text / short windows:** hit areas are minimums, not fixed heights; stress at 130%/200%, 360×640, landscape in stage 4. Overlays are scrollable where content can outgrow the height (existing).
7. **i18n/RTL:** slide offsets mirror under RTL. → stage 4 `rtl` variant.
8. **Performance:** transitions animate `graphicsLayer` offset/alpha only (no relayout per frame); keep the below screen composed only during the transition.
9. **Consistency:** hand-built clickables get replaced by the shared modifiers; keypad and scrims remain exceptions.
10. **Reduce motion:** `rememberProReduceMotion()` reads the animator scale only; also follows the system "remove animations" setting.

No blocker. Concerns under control are fixed in this spec; the rest are stage 3/4 items above.

**Open questions (proposed defaults)**

| Question | Default |
|---|---|
| Should a tab switch keep each tab's scroll position? | Unchanged (not in scope) |
| TalkBack focus target on overlay open | the screen title |
| Overlay below-screen parallax (−25%) on low-end devices | keep; reduce-motion disables |


# Decision requested

Also pick the **model for implementation** (no answer = the current model, Sonnet 5.5, continues).

☐ **Approve the solution and the mockups**  ☐ **Approve a different option:** <…>  ☐ **Changes requested** — to the solution, or to the mockups (Part B)

Reply `approved` to start stage 4 and then run implementation to the manual audit without further questions.
