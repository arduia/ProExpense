# 17 — Motion and interaction (cross-screen)

> From REQ-UI-2 (stages 2 and 4); technical design TD-UI-2 (Navigation 3 shell). Applies to every screen; no layout, colour or type change.
> No state images: resting states equal the existing baselines. Storyboards: the pipeline design report.
> `## Annotations` is added in stage 4.

## Behaviour

- **Hit area:** every clickable/selectable/toggleable element is ≥48dp in both dimensions (`touchTargetMin`), without enlarging its visible box (R1).
- **Feedback:** bounded ripple for tiles, rows, chips; circular ripple for icon actions; 0.97 press scale on tiles, chips and icons (not list rows); discrete press fill on keypads; none on scrims (R2).
- **Semantics:** role, enabled state, content description for icon-only controls; switch rows are one target with `Role.Switch` (R3).
- **Motion (Option A):** shell routes push/pop through `NavDisplay` — `forwardScreenEnter/Exit` forward, `backwardScreenEnter/Exit` back (also predictive back), 280ms standard easing; tabs cross-fade; sheets rise; in-flow steps `stepTransition` (R4, R5).
- **Reduce motion:** fade only when the animation scale is 0 (R6).
- **Robustness:** touches blocked on the underlying screen during a transition; system back lands one level up mid-transition; nothing draws above the PIN lock (R7).

## Components

`NavDisplay` (Navigation 3) through `ShellNavDisplay` (app shell), `proIconClickable`, `ProTextAction`, `proClickable`, `proSelectable`, `proNoRippleClickable`, `proPressBackground`, `ProMotion` helpers in `NavMotion.kt`.

## Tokens

`dimensions.touchTargetMin` 48dp · `motion.pressedScale` 0.97 · `motion.tapDurationMillis` 80 · `motion.screenDurationMillis` 280 · `motion.sheetDurationMillis` · `motion.fadeDurationMillis` · `motion.standardEasing`.

## Edge / error states

Locked app: overlay hidden at once. Reduce motion: fades. RTL: horizontal offsets mirror. Rapid double tap: one overlay.

## Stress and edge behaviour (stage 4)

| Case | Behaviour | Source |
|---|---|---|
| Font 130% / 200% | Hit areas are minimums; rows grow with text, never clip a target below 48dp | R1, NFR |
| Compact 360×640, landscape 844×390 | Motion uses full width offsets; no fixed-size transition containers | R4 |
| RTL | Horizontal offsets mirror (`slideInHorizontally` follows layout direction via `LocalLayoutDirection` in `NavMotion.kt`) | R4 |
| Reduce motion (animator scale 0) | Every push/pop/tab/step/sheet is a fade only | R6 |
| Back while a sheet/keyboard/dialog is open | Closes the sheet/keyboard/dialog first, then the screen | REQ-NAV-1 |
| Back mid-transition | Lands one level up, no half-drawn screen left | R7, C8 |
| Rapid double tap on a launcher | One screen pushed | R7 |
| Lock (screen off / Lock now) while on a pushed screen | PIN screen appears at once; after unlock the same screen is back | R7, C9 |
| Rotation / process death on a pushed screen | Same stack restored; typed amount kept | R7, C11 |
| Covered screen (Add expense under Categories) | Keeps what was typed | R7, C11 |

## Annotations

1. **Shell push/pop (every pushed screen)** — *behaviour*. When a screen is opened → it slides in from the end edge while the previous one shifts 25% toward the start and fades; when it is closed (on-screen back, system back, predictive back) → the reverse. Source: R4. Why not shown: motion.
2. **Tab bar** — *state change*. When a different tab is selected → content cross-fades in place, no slide; re-selecting the current tab does nothing. Source: R5, TD trade-off 6.
3. **PIN lock over a pushed screen** — *privacy*. When the app locks → the pushed screen is removed from view in the same frame (no exit animation over the lock); after unlock → the same stack is shown again. Source: R7, C9.
4. **Add expense → add category → back** — *edge case*. When the user leaves Add expense for Categories and returns → amount, note, category and date are as left. Source: R7, C11, D2.
5. **Switch rows** — *rule*. When any part of the row is tapped → the switch toggles; TalkBack reads one control with role Switch and its on/off state. Source: R2, R3.
6. **Icon-only actions** — *accessibility*. Each announces a label and role Button; its touch area is ≥48dp even when the glyph is 20–24dp. Source: R1, R3.
7. **Reduce motion** — *rule*. When the system animation scale is 0 → every transition above is a short fade. Source: R6.

No annotated images: motion and touch areas cannot be marked on a still without a canvas; markers map to the components named in each annotation.
