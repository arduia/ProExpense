# Technical Solution and Design Audit — Stage 3: Technical solution and mockup review

> Run: <branch> · Requirement: <REQ-ID> · Technical design: `<path to TD file>` · Review: full / light · Approved design option: <A/B/C, canvas title — link given in the session, never committed>

# Part A — Technical solution (for approval)

## 1. Requirement → solution

<Approved requirement IDs and screens, and a one-paragraph summary of the solution.>

## 2. Options and recommendation

*Light review: write "single viable approach" and why.*

| Criterion | Option A | Option B | Option C |
|-----------|----------|----------|----------|
| Architecture fit | | | |
| iOS compatibility | | | |
| Product principles | | | |
| Blast radius | | | |
| Risk and reversibility | | | |
| Testability | | | |
| Effort and size | | | |

**Recommended:** Option <X> — <why>. **Rejected:** <option> — <why>.

## 3. Planned technical design

<Module impact · contracts · logic placement · UI architecture · platform seams and iOS · errors and edge handling · security and privacy.>

## 4. Class relationships

```mermaid
classDiagram
  %% classes, interfaces and composables added (new) or changed, with their direct neighbours
```

## 5. Database schema

```mermaid
erDiagram
  %% entities touched
```

| Table | Column | Change | Type · null · default | Index / key |
|-------|--------|--------|-----------------------|-------------|

**Migration:** <version, steps, backfill, compatibility, test> — or **No schema change:** <reason>.

## 5a. Navigation stack and shared components

| Screen | Entered from | On-screen back → | System back → | `BackHandler` owner · order |
|--------|--------------|------------------|---------------|-----------------------------|

| UI role | Reuse / extract / new | Component | Screens using it |
|---------|-----------------------|-----------|------------------|

## 5b. UX description

*Copied from the technical design's "UX description" — the requester approves the interaction here:
goal and entry points; every action (where, what happens, feedback, reversible); inert areas that must
not react; touch targets; states and limits; non-gesture alternatives; back and exit; the
accidental-action check. "No UI/UX impact" when there is none.*

| Action | Where | What happens | Feedback | Reversible? |
|--------|-------|--------------|----------|-------------|

**Inert areas:** <…> · **Accidental-action check:** <…>

## 6. Engineering trade-offs

| # | Decision | Options and their cost | Recommended | Why |
|---|----------|------------------------|-------------|-----|

## 7. Impact and side effects

| Affected | Evidence (caller search) | Protected by |
|----------|--------------------------|--------------|

## 8. Build plan · Test plan

<Ordered steps and approximate size. How each requirement, case and Required-verification item will be proven.>

## 9. Risks · Assumptions · Open questions

- Risks: <…>
- Assumptions (including those from un-audited earlier stages): <…>

| Question | Proposed default |
|----------|------------------|

*Approving this review approves every proposed default; after approval the agent applies them and
any later decision without asking, and lists them at the manual audit.*

# Part B — Mockup design (for approval)

*Stage 2 refined every screen of the approved option in every state, light and dark. Approving here
approves these mockups; stage 4 then adds stress variants, component and content edge cases and
annotations before implementation, so they are not shown here. A change requested here is made in
stage 2 and presented again. "No UI/UX impact" if there is no design.*

## 10. Deviations from the approved sample

| # | Screen | Approved sample | Now | Why | Requirement affected? |
|---|--------|-----------------|-----|-----|-----------------------|

<"None" when the refinement stayed inside the approved direction.>

## 11. Mockups — every screen and state

### <Screen> — <state> (shows case <C#>)

| Light | Dark |
|-------|------|
| ![light](design/<screen>-<state>-light.png) | ![dark](design/<screen>-<state>-dark.png) |

## 12. Design-system delta · Auditor verdict · Design open questions

<New or changed components and tokens, or "none". `compose-product-auditor` (planning) findings on the mockups and what was done, or "clean". Open questions with proposed defaults. Full report: `design/design-report.md`.>

# Decision requested

☐ **Approve the solution and the mockups**  ☐ **Approve a different option:** <…>  ☐ **Changes requested** — to the solution, or to the mockups (Part B)
