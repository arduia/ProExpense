# PR Report — Stage 7: Working feature (manual audit)

> Run: <branch> · Requirement: <REQ-ID> · Branch pushed at: `origin/<branch>` @ `<sha>`

## 1. Requirements delivered

| Requirement | Status | Evidence |
|-------------|--------|----------|

## 2. What changed

- **Modules / files:** <summary>
- **Screens:** <final screen images, light and dark>

## 3. Design detail (stage 4)

*Done after the mockups were approved at stage 3; first shown here.*

- Stress variants: <n> drawn — <holds / what changed>
- Component and content edge cases: <settled in design / spec, or open with default>
- Annotations: <n> — each built and tested in stage 5 (see the requirement matrix)

![annotated](design/<screen>-<state>-annotated.png)

| # | Component | Edge case / concern | What happens | Requirement | Test |
|---|-----------|---------------------|--------------|-------------|------|

## 4. Verification evidence

- Full gate: `<command>` → <outcome>
- Required verification: <n>/<n> proven (see below)
- UI audit (`compose-product-auditor`, post-implementation): <verdict>
- Design conformance (canvas render-and-compare, screenshots vs approved images): <result>
- 5 ⇄ 6 rounds: <n>

| Required verification item | How proven | Result |
|----------------------------|------------|--------|

## 5. Deviations from the approved designs

<List with reasons, or "none". Folded into the technical design.>

## 6. Decisions taken by the agent

*From stage 3 approval to here the agent did not pause; each choice below is the agent's
recommendation, applied everywhere it touches. Overrule any row under §9 and it is changed as one
coherent edit.*

| # | Question | Chosen | Why | Cost to change |
|---|----------|--------|-----|----------------|

<Or "none".>

### Escalated or waived items

<Items that hit the 5-round limit, with the fallback the agent applied and the decision it needs, or "none".>

## 7. How to review

- **PR review report:** `PR Report: <branch> (no PR yet)` — tabs Code changes, Changed screens, Test cases (link in the session message, never here)
- <Branch, what to run or open, where to look.>

## 8. Navigation and shared components

- Navigation matrix: <n>/<n> rows proven (on-screen and system back reach the same target; root rule)
- Shared roles: <n> measured equal across screens; hand-built copies found: <none / fixed>
- State matrix: <s> states and <t> transitions proven; transient empty/error states found: <none / fixed>

## 9. Decision requested

☐ **Approve — working feature**  ☐ **Changes requested / overrule decision(s):** <D#, …>

*Reply `approved` (or `approve`) to continue. Nothing proceeds without that keyword. After it the agent runs the close-out, deletes the pipeline review artifact and the local tracker folder with its audit documents (the first deletion of the run; with more than one PR, after the last is merged), pushes, opens the PR and publishes the report.*
