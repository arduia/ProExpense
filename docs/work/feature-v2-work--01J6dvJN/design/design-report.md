# Design report — REQ-UI-2 (mockup part, stage 2)

Approved option: **A — push motion model** (stage 1), built on **Navigation 3** (stage 3 option C). Canvas: none
available in this session; motion cannot be drawn as static artboards, so the mockups are
**storyboards in text** (start / mid / end) plus the draft spec `design-system-spec/screens/17-motion-and-interaction.md`.
No screen layout, colour or type changes: every resting state equals today's Roborazzi baseline
(light and dark), so no new state images exist. **Deviation from the approved sample: none.**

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

## 2. Hit area and press feedback (specification)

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

## 3. Navigation map (every screen; motion column is the addition)

Root rule for all: tab → Home → exit. System back and the on-screen back control reach the same
target. The PIN lock (`isOverlayVisible`) is never covered: a locked app hides overlays at once,
with no exit animation drawn above the lock.

| Screen / overlay | Entered from | Back target | Stack after open | Motion in / out |
|---|---|---|---|---|
| Home, Journal, Budget, More (tabs) | bottom nav | tab → Home → exit | tab only | fade / fade |
| Add / Edit expense (QuickLog) | Home pill, tab FAB, Journal row | previous tab | tab + overlay | push / pop |
| Reports | Home / More tool | previous tab | tab + overlay | push / pop |
| Debt (list → detail → add sheet) | More tool | detail → list → tab | tab + overlay (+step) | push / pop; add = sheet |
| Split (list → summary) | More tool | summary → list → tab | tab + overlay (+step) | push / pop |
| Categories (list → new sheet) | More | sheet → list → tab | tab + overlay | push / pop; new = sheet |
| Notifications | Home bell | Home | tab + overlay | push / pop |
| Home budget (monthly) | Home card | Home | tab + overlay | push / pop |
| More sub-screens (Language, Theme, Currency, Export, Import, Clear data, Sync, PIN setup/change) | More | More | More + sub-screen | push / pop (existing `AnimatedContent` aligned to the same helpers) |
| PIN lock / PIN entry | app start, resume | none (no back, US-AUTH-4) | covers everything | fade only |
| Onboarding / first launch | first start | previous step; first step exits | steps | step transition |
| Pickers (date, range, currency), bottom sheets, alert dialogs | any | dismiss to caller | caller + sheet | already `forwardScreenEnter` / `sheetEnter` |

Sheets close before screens when both are open (existing rule). Keyboard open: back dismisses the
keyboard first, then navigates.

## 4. Shared-component alignment

| Role | Component | Other screens with the role | Note |
|---|---|---|---|
| Overlay container (animated enter/exit, consumes touches, lock-aware) | **new `ProOverlayHost` in `ui/design/`** (extract) | 8 shell overlays today bare `if (visible)` | built once, used by all |
| Back tile | `ProFlatHeader` back (REQ-NAV-1/UI-1) | all pushed screens | unchanged |
| Icon action, text action, tile, list row, chip, switch row | modifiers above | all | hand-built `clickable` on content → replace |
| Reduce-motion read | `rememberProReduceMotion()` | all transitions | already exists |

## 5. Design-system delta

New component `ProOverlayHost` (no new tokens). Possible new tokens: none — durations/easing/scale
already in `ProMotion`. Switch-row helper (`proSwitchRow`) proposed in stage 3 if the five rows share code.

## 6. `compose-product-auditor` — planning mode verdict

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

## 7. Open questions (proposed defaults)

| Question | Default |
|---|---|
| Should a tab switch keep each tab's scroll position? | Unchanged (not in scope) |
| TalkBack focus target on overlay open | the screen title |
| Overlay below-screen parallax (−25%) on low-end devices | keep; reduce-motion disables |

## 8. Stage 4 — design detail

- **Stress variants:** no canvas, and resting layouts do not change, so stress is checked on the **implemented** screens in stage 6 (`design-spec-refinement` "Stress-rendering an implemented screen"): hit-area walker at font 1.0/1.3/2.0 and the Robolectric sizes 360×640 and 844×390. Decision D7.
- **Edge cases:** 10 settled in spec 17 "Stress and edge behaviour".
- **Annotations:** 7 in spec 17 `## Annotations` (no marker images — no canvas).
- **Auditor (planning, stress):** the edge table adds back-with-sheet-open, rotation/process death and covered-entry state — all now traced to R7/C11. No new concern beyond those resolved by D2.
- **Deviation check:** none.
- **Open questions:** none new.
