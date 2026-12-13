# Stage 1: Requirement & design sample

## 1. What and why

- **What:** <what the user wants to happen, on which screen — the agent's own reading in the project context, not a copy of the request>
- **Why:** <why it matters to the user; tie it to the philosophy where it helps>
- **In scope:** <…> · **Not in scope:** <…>
- **Added:** <behaviour>
- **Changed:** <behaviour>
- **Removed:** <behaviour>
- **Unchanged but affected:** <behaviour>

**Classification:** new capability / change / removal / behaviour bug / non-behavioural · **Size:** small / wider-new

<sub>*Original request: "<verbatim, or the document path>"*</sub>

## 2. The requirement

**Requirement:** `<REQ-ID>` · full text: `<path to REQ file>`

<Wider/new change: readable rendering of summary, scope, requirements R1…, cases C1…, **required verification**. Full text: `<path to REQ file>`.>

<Small change: the summary — intent, rules R…, cases C…, required verification — and the amendment made to `<path to REQ file>`.>

## 3. Design options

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

## 4. Navigation & states

*Stage 1 states the intent only; stages 2 and 3 draw and prove it.*

- **Back stack:** <entry → screen → on-screen back → system back; root rule; with a sheet, keyboard or dialog open; PIN lock>
- **States per screen:** <content, empty, loading, error, selected, partial — the condition for each>
- **Transitions with a forbidden intermediate state:** <the user actions that change the data on screen, and what must never flash in between (an empty or error state before the new data settles)>

## 5. Impacted services and areas

*One row per area; each cell is a bullet list (`<ul><li>…</li></ul>`, one `<li>` per item).*

| Area | Affected |
|------|----------|
| Service / module | <ul><li>{owning `feature:*`}</li><li>{any other module touched}</li></ul> |
| Screens | <ul><li>Changed: {screen}</li><li>Affected without changing: {screen — how}</li></ul> |
| Existing requirements | <ul><li>{ID — what it extends or relates to}</li></ul> |
| Shared components | <ul><li>{`ui/design/` component — reused / changed}</li></ul> |
| Data | <ul><li>{stored data or schema it touches — or "none"}</li></ul> |

## 6. Security & privacy

*Answer every line: **untouched**, **ok** (touched, with why it is safe) or **risk** (what is at risk). The same checklist
becomes the PR review report's security checklist, so a `risk` here is already known at review.*

| Item | Status | Note |
|------|--------|------|
| PIN / lock | | |
| Data export and import | | |
| Local storage | | |
| Network and third parties | | |
| Permissions | | |
| Secrets and config | | |
| Personal data in logs | | |
| Dependencies | | |

## 7. Out of scope · Risks

*What this change deliberately does not do, and what could go wrong. One bullet each; a risk names
its mitigation or says it is accepted.*

| Out of scope | Why / where it goes instead |
|--------------|------------------------------|
| | |

| Risk | Likelihood · impact | Mitigation or "accepted" |
|------|---------------------|--------------------------|
| | | |

## 8. Test approach

| Requirement / case | How it will be proven | Kind |
|--------------------|-----------------------|------|
| R1 / C1 | | unit · UI · screenshot · device |

*Anything that can only be checked on a device or with an outside account is listed here, so it reaches the manual audit as a known gap.*

## 9. Cost & effort

| Option | Size (S/M/L) | Touches | Main cost |
|--------|--------------|---------|-----------|
| A | | | |

## 10. Design-system delta

<New or changed components and tokens with justification, per option, or "none".>

## 11. Assumptions & sources · Open questions

| Assumption | Source |
|------------|--------|

| Question | Proposed default |
|----------|------------------|

## 12. Impact and recommendations

- Screens / modules / other requirements: <…>
- Stages 2 and 4 (mockups and design detail of the chosen option): needed / skip — <reason>
- Stage 3 (technical design): needed / skip — <reason>

## 13. Decision requested

☐ **Approve the requirement and option** ☐ A ☐ B ☐ C  ☐ **Changes requested** — to the requirement, the design, or both; answer open questions inline if you can. Canvas comments count as change requests.
