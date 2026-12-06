# 17 — Motion and interaction (cross-screen)

> Draft from REQ-UI-2 (stage 2). Applies to every screen; no layout, colour or type change.
> No state images: resting states equal the existing baselines. Storyboards: the pipeline design report.
> `## Annotations` is added in stage 4.

## Behaviour

- **Hit area:** every clickable/selectable/toggleable element is ≥48dp in both dimensions (`touchTargetMin`), without enlarging its visible box (R1).
- **Feedback:** bounded ripple for tiles, rows, chips; circular ripple for icon actions; 0.97 press scale on tiles, chips and icons (not list rows); discrete press fill on keypads; none on scrims (R2).
- **Semantics:** role, enabled state, content description for icon-only controls; switch rows are one target with `Role.Switch` (R3).
- **Motion (Option A):** overlays and sub-screens push — enter `forwardScreenEnter`, exit `backwardScreenExit`, 280ms standard easing; tabs cross-fade; sheets rise; in-flow steps `stepTransition` (R4, R5).
- **Reduce motion:** fade only when the animation scale is 0 (R6).
- **Robustness:** touches blocked on the underlying screen during a transition; system back lands one level up mid-transition; nothing draws above the PIN lock (R7).

## Components

`ProOverlayHost` (new, `ui/design/`), `proIconClickable`, `ProTextAction`, `proClickable`, `proSelectable`, `proNoRippleClickable`, `proPressBackground`, `ProMotion` helpers in `NavMotion.kt`.

## Tokens

`dimensions.touchTargetMin` 48dp · `motion.pressedScale` 0.97 · `motion.tapDurationMillis` 80 · `motion.screenDurationMillis` 280 · `motion.sheetDurationMillis` · `motion.fadeDurationMillis` · `motion.standardEasing`.

## Edge / error states

Locked app: overlay hidden at once. Reduce motion: fades. RTL: horizontal offsets mirror. Rapid double tap: one overlay.
