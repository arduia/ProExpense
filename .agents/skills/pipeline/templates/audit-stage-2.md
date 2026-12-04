# Audit — Stage 2: Screen design

> Run: <branch> · Requirement: <REQ-ID> · Canvas: <Design canvas title — link given in the session, never committed>

## 1. Requirement → screens

| Requirement / case | Screen | State |
|--------------------|--------|-------|

## 2. Change summary

| Screen | Created / Updated / Affected | Before → after |
|--------|------------------------------|----------------|

## 3. The screen designs

*Every relevant state, both themes. As-is image beside the new one for updated screens.*

### <Screen> — <state> (shows case <C#>)

| Light | Dark |
|-------|------|
| ![light](design/<screen>-<state>-light.png) | ![dark](design/<screen>-<state>-dark.png) |

**Navigation:** <entry points, transitions, exits>

## 4. Canvas

<Title of the live Design canvas; its link is in the agent's message at this gate. Comments there count as change requests.>

## 4a. Stress variants

| Variant | Image | Result |
|---------|-------|--------|
| compact 360×640 | ![](design/<screen>-<state>-compact.png) | <holds / what changed> |
| expanded 800×1280 | | |
| landscape 844×390 | | |
| font 200% | | |
| long content | | |
| RTL (if relevant) | | |

## 4b. Refinement — changes from the raw design and concerns

| # | Change or concern | Why / source | Resolution (✅ resolved and re-rendered · ❓ open, see §7) |
|---|-------------------|--------------|------------------------------------------------------------|

## 4c. Annotations — product concerns the design can't show

![annotated](design/<screen>-<state>-annotated.png)

| # | Component | Concern | What happens | Requirement |
|---|-----------|---------|--------------|-------------|

<Only components with a concern are listed. Full text in the screen spec's `## Annotations` section; the full design report is `design/design-report.md`.>

## 5. Design-system delta

<New or changed components and tokens with justification, or "none".>

## 6. Auditor verdict (`compose-product-auditor`, planning mode, run inside `design-spec-refinement`)

<Findings and what was done about each, or "clean".>

## 7. Assumptions & sources · Open questions

| Assumption | Source |
|------------|--------|

| Question | Proposed default |
|----------|------------------|

## 8. Implementation notes for stage 3

<Anything the design forces technically: reusable component, animation, adaptive layout, data the screen needs.>

## 9. Decision requested

☐ **Approve**  ☐ **Changes requested**
