# <BRN-ID> <topic> — Stage 4: Final approval

> **Brainstorm:** <BRN-SERVICE-n> · <topic> · **Type:** <type>  
> **Stage:** 4 of 4 · **Approved at stage 3:** <option(s)> · **Gate:** manual — "approved" (+ "/pipeline" to build)

## Final solution package

### 1. Complete document — <REQ-SERVICE-n / TD-SERVICE-n> <title>

<The full requirement (pipeline `templates/requirement.md`) and/or technical design
(pipeline `templates/technical-design.md`), every section filled, status 📝 Proposed — plus:>

#### Problem statement
<from stage 1>

#### Security considerations
<from stage 3, for the final option>

#### Decision history
| Stage | Options | Outcome |
|-------|---------|---------|
| 2 | <A, B, C> | <approved: …> |
| 3 | <…> | <finalized: …; future enhancement: …> |

### 2. Complete designs

| Screen | States | Images |
|--------|--------|--------|
| <screen> | <every state> | ![<screen> — <state> — light](design/final-<screen>-<state>-light.png) ![… dark](design/final-<screen>-<state>-dark.png) |
| Flow | <entry → exit> | ![flow](design/final-flow.png) |

<Technical type: the final class, schema and sequence diagrams as mermaid blocks.>

### 3. Final check

| Check | Result |
|-------|--------|
| Every stage 1 "must be true afterwards" point is met | |
| Every requirement has a case and a design state | |
| Every screen in the document has its designs | |
| No drift from the stage 3 approval | |

**Requester decision:** <verbatim reply> → <solution final; kept artifact: `Brainstorm — Pro Expense · <branch> — <BRN-ID> <topic>`; pipeline: not requested / started at stage 2>
