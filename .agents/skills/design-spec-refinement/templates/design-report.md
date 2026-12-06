# Design report — <feature> (<REQ-ID or source>)

> Raw input: <what was received — spec draft / mockup images / canvas / description>
> Refined canvas: <canvas title> (link given in the Claude session, never committed)
> Screens: <ids> · Rounds: <n> (max 2)

## 1. Summary

<Three to five sentences: what the final design is, how it differs from the raw input, and what the
user must decide.>

## 2. Final design

*Every state, light and dark. Captions name the requirement/case each image shows.*

| State | Light | Dark |
|-------|-------|------|
| <state> (C#) | ![](<screen>-<state>-light.png) | ![](<screen>-<state>-dark.png) |

## 3. Stress variants

| Variant | Image | Result |
|---------|-------|--------|
| compact 360×640 | ![](<screen>-<state>-compact.png) | <holds / what changed to make it hold> |
| expanded 800×1280 | | |
| landscape 844×390 | | |
| font 200% | | |
| long content | | |
| RTL (if relevant) | | |

## 4. Changes from the raw design

| # | What changed | Why (project context, consistency, principle, stress finding) |
|---|--------------|---------------------------------------------------------------|

## 5. Component inventory

| Component | Maps to (`ui/design`, tokens) | Same role on other screens (identical?) | New / extract? (why) |
|-----------|-------------------------------|------------------------------------------|----------------------|

## 5-nav. Navigation map

| Screen | Entered from | On-screen back → | System back → | Stack after | Open sheet / keyboard / dialog | PIN lock |
|--------|--------------|------------------|---------------|-------------|--------------------------------|----------|

Root rule (tab → Home → exit): <…> · Differences from neighbouring flows and why: <…>

## 5a. Annotations — product concerns the design can't show

*Annotated images: each number is a marker on the component it concerns. Full text in the screen
spec's `## Annotations` section. Components with no concern are not listed.*

| State | Annotated image |
|-------|-----------------|
| <state> | ![](<screen>-<state>-annotated.png) |

| # | Component | Concern (behaviour / edge case / state / failure / rule / privacy) | What happens | Requirement |
|---|-----------|--------------------------------------------------------------------|--------------|-------------|

## 6. Concerns

| Concern | Source (stress / auditor / alignment) | Resolution |
|---------|---------------------------------------|------------|
| | | ✅ resolved — <how, re-rendered> · ❓ open — see §7 |

## 7. Open questions for the user

| Question | Proposed default |
|----------|------------------|

## 8. Quality bar

- [ ] Every requirement/case maps to a designed state; all reachable states exist
- [ ] Tokens and components only, or listed proposals
- [ ] Consistent with neighbouring screens
- [ ] Touch targets ≥ 48dp, contrast ≥ AA, no colour-only state, labelled icon controls
- [ ] No stress variant crops, overlaps or hides an action; overflow has an edge affordance
- [ ] Every behaviour/edge case the design can't show is annotated with a marker; nothing annotated that the design already shows
- [ ] Every change explained; every open question has a default
