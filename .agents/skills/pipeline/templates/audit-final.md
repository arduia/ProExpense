# Audit — Stage 7: Working feature (manual audit)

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

## 6. Escalated or waived items

<Items that hit the 5-round limit or were waived by the requester, or "none".>

## 7. How to review

- **PR review report:** `PR review — <branch> (no PR yet)` — tabs Code changes, Changed screens, Test cases (link in the session message, never here)
- <Branch, what to run or open, where to look.>

## 8. Decision requested

☐ **Approve — working feature**  ☐ **Changes requested:** <…>

*After approval the agent runs the close-out, deletes the tracker folder and pushes.*
