# Audit — Stage 3: Technical solution review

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

# Part B — Final design report (optional check)

*Stage 2 refined the approved option without a separate approval. Check it here if you want; a
design change requested here goes back to stage 2. "No UI/UX impact" if there is no design.*

## 10. Deviations from the approved sample

| # | Screen | Approved sample | Now | Why | Requirement affected? |
|---|--------|-----------------|-----|-----|-----------------------|

<"None" when the refinement stayed inside the approved direction.>

## 11. Final states

### <Screen> — <state> (shows case <C#>)

| Light | Dark |
|-------|------|
| ![light](design/<screen>-<state>-light.png) | ![dark](design/<screen>-<state>-dark.png) |

## 12. Edge cases and stress results

| Variant | Image | Result |
|---------|-------|--------|
| compact 360×640 | ![](design/<screen>-<state>-compact.png) | <holds / what changed> |
| font 200% | | |
| long content | | |

![annotated](design/<screen>-<state>-annotated.png)

| # | Component | Edge case / concern | What happens | Requirement |
|---|-----------|---------------------|--------------|-------------|

## 13. Design-system delta · Auditor verdict · Design open questions

<New or changed components and tokens, or "none". `compose-product-auditor` findings and what was done, or "clean". Open questions with proposed defaults. Full report: `design/design-report.md`.>

# Decision requested

☐ **Approve the recommended option**  ☐ **Approve a different option:** <…>  ☐ **Changes requested** — to the solution, or to the design (Part B)
