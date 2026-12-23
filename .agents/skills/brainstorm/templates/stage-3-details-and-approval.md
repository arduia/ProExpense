# <BRN-ID> <topic> — Stage 3: Option details & final approval

## Part 1 — Option details

### Option <X> — <name>

**1. Detail.** <how it works end to end>

**2. Scope**

| In | Out |
|----|-----|
| | |

**3. Trade-offs.** <what it solves, what it costs, what it leaves unsolved>

**4. Design**
- *<Screen>:* <layout, content, actions and where they lead>
- *States:* <empty / loading / error / overflow>
- *Themes and accessibility:* <light and dark, 48dp targets, font scale, contrast, copy>
<Technical: classes and contracts (mermaid class diagram), data model / schema, main sequence, migration.>

**5. Technical flexibility.** <modules and `commonMain`, module rules, iOS, extension points>

**6. Security considerations.** PIN lock: … · Storage: … · Export/import: … · Network: … ·
Permissions: … · Personal data in logs/notifications: …

### Option <Y> — <name>

<only when several options were approved: same six headings, same depth>

### Alignment with stage 1

| Stage 1 goal / boundary | <X> | <Y> |
|-------------------------|-----|-----|
| G1 — <goal> | ✅ / ⚠️ / ❌ <how> | |
| G2 — <goal> | | |
| Scope boundaries kept | | |

### Side by side

<only when several options were approved: the differences that decide, then
**Recommendation:** <option> — <reason>.>

### Refinement log

| Round | Option | Requester (verbatim) | What changed |
|-------|--------|----------------------|--------------|
| 1 | <X> | <refinement / question / choice> | <headings updated: Scope, Design, Security …> |

**Option to finalize:** <X — chosen in round n / the only option approved at stage 2>; <others kept as future enhancements>

## Part 2 — Final solution package

### 1. Complete document — <REQ-SERVICE-n / TD-SERVICE-n> <title>

<The full requirement (pipeline `templates/requirement.md`) and/or technical design (pipeline
`templates/technical-design.md`), every section filled, status 📝 Proposed; a section whose text is
in Part 1 names that heading instead of repeating it — plus:>

#### Problem statement
<from stage 1>

#### Security considerations
<Part 1, heading 6>

#### Decision history

| Stage | Options | Outcome |
|-------|---------|---------|
| 2 | <A, B, C with totals> | <approved: …> |
| 3 | <…> | <finalized: …; future enhancement: …> |

### 2. Complete designs

| Screen | States | Images |
|--------|--------|--------|
| <screen> | <every state> | ![<screen> — <state> — light](design/final-<screen>-<state>-light.png) ![… dark](design/final-<screen>-<state>-dark.png) |
| Flow | <entry → exit> | ![flow](design/final-flow.png) |

<Technical: the final class, schema and sequence diagrams as mermaid blocks.>

### 3. Final check

| Check | Result |
|-------|--------|
| Every stage 1 goal is met | |
| Every document listed in stage 1 is delivered | |
| Every requirement has a case and a design state | |
| Every screen in the document has its designs | |
| No drift from what was agreed in the rounds | |

**Requester decision:** <verbatim reply> → <solution final; kept artifact: `Brainstorm — Pro Expense · <branch> — <BRN-ID> <topic>`; pipeline: not requested / started at stage 2>
