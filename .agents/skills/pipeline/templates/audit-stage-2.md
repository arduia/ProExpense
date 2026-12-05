# Audit — Stage 2: Design refinement

> Run: <branch> · Requirement: <REQ-ID> · Approved option: <A/B/C> · Canvas: <Design canvas title — link given in the session, never committed> · Paused because: `audit: design` / deviation from the approved sample

## 1. Deviations from the approved sample

*Only when refinement changed what stage 1 approved; otherwise write "none".*

| # | Screen | Approved sample | Now | Why | Requirement affected? |
|---|--------|-----------------|-----|-----|-----------------------|
| 1 | | ![](design/a-<screen>.png) | ![](design/<screen>-<state>-light.png) | | no / R# → loop back to stage 1 |

## 2. Requirement → states

| Requirement / case | Screen | State |
|--------------------|--------|-------|

## 3. The final states

*Every state, both themes.*

### <Screen> — <state> (shows case <C#>)

| Light | Dark |
|-------|------|
| ![light](design/<screen>-<state>-light.png) | ![dark](design/<screen>-<state>-dark.png) |

## 4. Stress variants

| Variant | Image | Result |
|---------|-------|--------|
| compact 360×640 | ![](design/<screen>-<state>-compact.png) | <holds / what changed> |
| expanded 800×1280 | | |
| landscape 844×390 | | |
| font 200% | | |
| long content | | |
| RTL (if relevant) | | |

## 5. Refinement — changes and concerns

| # | Change or concern | Why / source | Resolution (✅ resolved and re-rendered · ❓ open, see §8) |
|---|-------------------|--------------|------------------------------------------------------------|

## 6. Annotations — product concerns the design can't show

![annotated](design/<screen>-<state>-annotated.png)

| # | Component | Concern | What happens | Requirement |
|---|-----------|---------|--------------|-------------|

<Only components with a concern are listed. Full text in the screen spec's `## Annotations` section; the full design report is `design/design-report.md`.>

## 7. Design-system delta · Auditor verdict

<New or changed components and tokens with justification, or "none". `compose-product-auditor` (planning mode, inside `design-spec-refinement`): findings and what was done, or "clean".>

## 8. Assumptions & sources · Open questions

| Assumption | Source |
|------------|--------|

| Question | Proposed default |
|----------|------------------|

## 9. Implementation notes for stage 3

<Anything the design forces technically: reusable component, animation, adaptive layout, data the screen needs.>

## 10. Decision requested

☐ **Approve**  ☐ **Changes requested**
