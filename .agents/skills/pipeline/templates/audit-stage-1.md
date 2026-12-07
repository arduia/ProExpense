# Requirement Audit — Stage 1: Requirement & design sample

## 1. Description

<2–4 sentences in plain words: what the user wants to happen, on which screen, and why it matters
to them — the agent's own reading in the project context, not a copy of the request. Name what is
in scope and, if it helps, what is not.>

**Classification:** new capability / change / removal / behaviour bug / non-behavioural · **Size:** small / wider-new

<sub>*Original request: "<verbatim, or the document path>"*</sub>

## 2. Impact areas

*One row per area; each cell is a bullet list (`<ul><li>…</li></ul>`, one `<li>` per item).*

| Area | Affected |
|------|----------|
| Service / module | <ul><li>{owning `feature:*`}</li><li>{any other module touched}</li></ul> |
| Screens | <ul><li>Changed: {screen}</li><li>Affected without changing: {screen — how}</li></ul> |
| Existing requirements | <ul><li>{ID — what it extends or relates to}</li></ul> |
| Shared components | <ul><li>{`ui/design/` component — reused / changed}</li></ul> |
| Data | <ul><li>{stored data or schema it touches — or "none"}</li></ul> |

## 3. Change summary versus today

| Kind | Behaviour |
|------|-----------|
| Added | |
| Changed | |
| Removed | |
| Unchanged but affected | |

## 4. The requirement

**Requirement:** `<REQ-ID>` · full text: `<path to REQ file>`

<Wider/new change: readable rendering of summary, scope, requirements R1…, cases C1…, **required verification**. Full text: `<path to REQ file>`.>

<Small change: the summary — intent, rules R…, cases C…, required verification — and the amendment made to `<path to REQ file>`.>

## 5. The design sample

*Every screen that will be implemented, main state, realistic sample data, light theme. Remaining
states and dark theme follow in stage 2 on the approved option (reviewed at stage 3); stress
variants, edge cases and annotations in stage 4, after that review.*

**Screens:** created <list> · updated <list> · unchanged but affected <list>
**Navigation:** <entry points, transitions, exits>

### Option A — <one-line idea> *(recommended)*

| <Screen 1> | <Screen 2> | <Screen 3> |
|------------|------------|------------|
| ![](design/a-<screen-1>.png) | ![](design/a-<screen-2>.png) | ![](design/a-<screen-3>.png) |

- **How it works:** <the direction: layout, flow, interaction model>
- **Strengths:** <…>
- **Trade-offs / cost:** <…>

### Option B — <one-line idea>

<same shape>

### Option C — <one-line idea> *(optional)*

<same shape>

<Small change instead of options:>

| Before | After |
|--------|-------|
| ![](design/asis-<screen>.png) | ![](design/a-<screen>.png) |

### Recommendation

<Which option and why — tied to the philosophy (speed, simplicity), the requirement and the cost.>

### Screen map

| Requirement | Option A screen | Option B screen | Option C screen |
|-------------|-----------------|-----------------|-----------------|
| R1 | | | |

## 6. Design-system delta

<New or changed components and tokens with justification, per option, or "none".>

## 7. Assumptions & sources · Open questions

| Assumption | Source |
|------------|--------|

| Question | Proposed default |
|----------|------------------|

## 8. Impact and recommendations

- Screens / modules / other requirements: <…>
- Stages 2 and 4 (mockups and design detail of the chosen option): needed / skip — <reason>
- Stage 3 (technical design): needed / skip — <reason>

## 9. Decision requested

☐ **Approve the requirement and option** ☐ A ☐ B ☐ C  ☐ **Changes requested** — to the requirement, the design, or both; answer open questions inline if you can. Canvas comments count as change requests.
