# Stage 3: Technical solution

> Run: <branch> · Requirement: <REQ-ID> · Technical design: `<path to TD file>` · Review: full / light

*Technical Solution Audit — the technical challenges and how the implementation solves them. Approved
together with the UI/UX Design Audit (`audit-stage-3-design.md`) by one decision, at the end of that
page.*

## 1. Solution per requirement

<One paragraph: the approved requirement IDs and screens, and the solution in short.>

*Wider or new change: one line per requirement — what is done and where it lives. Optional for a small
change.*

| Requirement | Solution | Where (module · storage · component) |
|-------------|----------|---------------------------------------|
| R1 <name> | <e.g. stores the budget state> | <e.g. local storage — SharedPreferences, separate key> |

## 2. New dependencies

*Only when the solution needs a new library or SDK; otherwise one line: "No new dependency — existing
<libraries> cover it."*

| Dependency · version | Why it is needed | Stability | Community support | Security | Market feedback |
|----------------------|------------------|-----------|-------------------|----------|-----------------|
| <group:artifact:x.y.z> | <what no existing dependency does> | <release pace, last release, maintained by> | <adoption, issue activity> | <known CVEs, permissions, data it sends off device> | <who uses it, reviews and reported problems> |

## 3. Options and recommendation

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

## 4. Engineering trade-offs

| # | Decision | Options and their cost | Recommended | Why |
|---|----------|------------------------|-------------|-----|

## 5. Planned technical design

<Module impact · contracts · logic placement · UI architecture and state model (how the forbidden
intermediate states of the UI/UX Design Audit's state table are ruled out) · platform seams and iOS ·
errors and edge handling · security and privacy.>

## 6. Class relationships

```mermaid
classDiagram
  %% classes, interfaces and composables added (new) or changed, with their direct neighbours
```

## 7. Database schema

```mermaid
erDiagram
  %% entities touched
```

| Table | Column | Change | Type · null · default | Index / key |
|-------|--------|--------|-----------------------|-------------|

**Migration:** <version, steps, backfill, compatibility, test> — or **No schema change:** <reason>.

## 8. Shared components

| UI role | Reuse / extract / new | Component | Screens using it |
|---------|-----------------------|-----------|------------------|

## 9. Impact and side effects

| Affected | Evidence (caller search) | Protected by |
|----------|--------------------------|--------------|

## 10. Build plan · Test plan

**Build plan:** <ordered steps and approximate size>

**Test plan** — what will be proven, by area:

- **<Area>** — <scenarios, in a few words> · <unit / Compose UI / Roborazzi / state transition> · <requirement or case IDs>

**⚠️ Cannot test in-session**

- <Area or scenario> — <why (needs a device, haptics, a real account…)> · <manual check proposed>

<"None — everything above is tested in-session" when there is nothing to flag.>

## 11. Risks · Assumptions · Technical open questions

- Risks: <…>
- Assumptions (including those from un-audited earlier stages): <…>

| Question | Proposed default |
|----------|------------------|

*Approving stage 3 approves every proposed default; after approval the agent applies them and any
later decision without asking, and lists them at the manual audit. The decision for stage 3 is at the
end of the UI/UX Design Audit.*
