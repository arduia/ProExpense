# Stage 1 — Requirement & design sample

**Goal:** turn a requirement change request — a short summary in chat or a document — into a clear
**business requirement** aligned with the project, **and** a refined **design sample** of every screen
it will produce, so the requester approves *what* is built and *how it looks* together, before any
detailed design or code. Written for agents: plain statements of business behaviour and rules, no
personas and no "As a… I want…".

| | |
|---|---|
| **IN** | Requirement change request (prompt, summary or document) + the audit configuration |
| **OUT** | Business requirement — a new or extended `REQ-<SERVICE>-<n>` + the service's `index.md` entry (wider/new change), or a requirement summary + an in-place amendment of the owning `REQ-` (small change); **design sample** on the feature's Design canvas with **alternative options** (when there is UI/UX impact); `audit-stage-1.md` when gated |
| **Gate** | audit → approval of requirement **and** design together, unless bypassed. Never skipped (the design sample is skipped when there is no UI/UX impact). |
| **Default gates attached** | Step 1 (scope, branch, tracker); Step 3 Product UX lens (applied to the sample) |

## Size the change first

| Size | When | Requirement output | Design sample |
|------|------|--------------------|---------------|
| **Small** | One existing screen or flow; a few rules; no new screen | A **requirement summary** (intent, rules `R…`, cases `C…`, required verification) in the audit document, and the owning `REQ-` **amended in place** | **One** sample, shown **before → after** |
| **Wider / new** | A new screen, several screens or flows, a new capability | A full `REQ-` document (new, or a substantial extension) | **2–3 alternative options** with a recommendation |

No UI/UX impact (logic, data, build, config, invisible refactor) → requirement only; the design
sample and stage 2 are skipped together (see `SKILL.md`). When in doubt, size up.

## Process

1. **Intake.** Extract the business intent (what must be true afterwards, and why), the constraints
   named, and the audit configuration. Classify: new capability · change to existing behaviour ·
   removal · behaviour bug (contradicts an existing requirement) · non-behavioural.
2. **Understand it in the project context.** Build an **as-is summary** (with IDs and file paths):

   | Source | Answers |
   |--------|---------|
   | `docs/project_philosophy.md`, `AGENTS.md` | fit with beliefs, Decision Framework, "never violate" constraints |
   | `docs/finance_tracker_product.md` | PRD use case; MVP vs Phase 2 |
   | `docs/product_requirements/`, `docs/technical_designs/`, legacy `docs/user_stories/` | owning service; behaviour already described |
   | neighbouring requirements | overlaps, dependencies, behaviour that must not regress |
   | `design-system-spec/screens/`, the Blue Banking canvas | screens and states involved today; the adopted look |
   | codebase (`feature/*`, `core/*`, `app/`) | what the app actually does now: flows, validations, limits, defaults |
   | `docs/module_structure.md` | module boundaries touched |
   | prior `docs/work/` folders | earlier decisions in the area |
3. **Gap analysis.** Sort every point into added / changed / removed / unchanged-but-affected. Flag
   conflicts with a requirement, the PRD or the philosophy; overlap; dependencies; ambiguities.
4. **Resolve ambiguities** from the project first. What cannot be found becomes an explicit
   **assumption** with its source. Only a hard blocker becomes a question to the requester.
5. **Refine the requirement** — from [`../templates/requirement.md`](../templates/requirement.md)
   for a wider/new change (extend an existing document when the behaviour belongs to it; create a
   new `REQ-<SERVICE>-<n>` for a genuinely new capability; update the service's `index.md`), or as a
   summary plus an in-place amendment for a small change. Status `📝 Proposed`.
6. **Map requirements to screens.** List every screen the change will **create** or **update**, and
   the **unchanged-but-affected** ones; include navigation in and out of the flow.
7. **Draw the design sample** on the feature's Design canvas (reuse an earlier canvas for the same
   area when one exists; phone artboards 390×844):
   - **every screen that will be implemented** (created or updated), each in its **main state**
     with **realistic sample data** — not every case in detail;
   - **properly refined**: Blue Banking tokens and existing components from
     `design-system-spec/components/` and `ui/design/` first, real copy, consistent with the
     neighbouring screens, the **Product UX lens** applied (anticipate the next action; minimize
     taps, typing and waiting). A new component or token is proposed only when nothing fits;
   - **wider/new change: 2–3 alternative options**, each a coherent direction for all its screens
     (layout, flow or interaction model — not colour tweaks), with its trade-offs and a
     recommendation; **small change: one sample** beside the as-is screen (before → after);
   - **light theme only**.

   Left for stage 2 on the approved option: the remaining states per case (empty, loading, error,
   validation, success), dark theme, the `compose-product-auditor` planning pass and the draft
   specs. Left for stage 4, after the stage 3 review: stress variants, component and content edge
   cases and annotations.
8. **Fetch the sample into the session** so the audit document can embed it:
   `node scripts/canvas-render/export-artboards.js <artboard-dir> docs/work/<session>/design/`
   (named `<option>-<screen>.png`, e.g. `a-budget-setup.png`; `asis-<screen>.png` for the current
   screen of a small change).
9. **Self-review** against the Definition of ready.
10. **Present or proceed.** Gated: write `audit-stage-1.md` (local), commit and push the requirement, publish the review
    artifact (`SKILL.md`, "Review artifact"), give its link and the canvas link in the session
    message, and stop. Bypassed: take the recommended option, record the choice and
    the other options under Assumptions & sources, and continue.

## Requirements for the output

**Requirement:** header (ID, service, screens, priority, status `📝 Proposed → ✅ Approved → ✅
Implemented`); Summary; Scope (in/out — out-of-scope items point to their owner or are labelled
post-MVP; nothing is silently added to MVP); Current behaviour; Requirements `R1…` ("The system
shall …", exact values: limits, formats, messages, defaults); Cases `C1…` (condition → expected
outcome, each referencing the requirements it checks; main success path, every business-rule
boundary, the primary failure, empty/first-use states); Non-functional constraints (only those that
apply); **Required verification**; Impact (screens, modules, other requirements, stage 3 skip
recommendation with reasons); Assumptions & sources; Open questions with proposed defaults.

**Required verification** is mandatory: one line per item of what must be proven before the
requirement counts as done (unit tests for the rules, a screenshot test per designed state, iOS
compile, a named device check, a manual check where no test is possible). If the request names
none, default from the change type: logic → unit tests; UI → Roborazzi and the UI audit;
KMP/`commonMain` → iOS compile. Later stages may add, never remove.

**Design sample:** the canvas (named by its title — its link is given in the Claude session, never
committed, because this repository is public); per option, every screen to be implemented in its
main state; a **screen map** (every user-visible requirement → the screen that carries it, per
option); per option its idea, trade-offs and what it costs to build; the recommendation and why; the
design-system delta (new components/tokens with justification, or "none").

## Definition of ready

- [ ] Every behaviour in the request maps to a requirement; nothing extra added unmarked.
- [ ] No conflict with philosophy, PRD constraints or an existing requirement — or it is called out.
- [ ] Owning service and requirement IDs correct; the index is updated (or the amendment made).
- [ ] Each requirement is atomic and testable and has at least one case.
- [ ] Required verification is stated (explicitly or defaulted).
- [ ] As-is behaviour verified in the codebase, not assumed from docs.
- [ ] Scope boundaries and out-of-scope pointers are explicit.
- [ ] UI/UX impact: every screen to be implemented is in the sample, in every option.
- [ ] Wider/new change has 2–3 genuinely different options and a recommendation; small change has
      the before → after pair.
- [ ] The sample is refined: tokens and existing components, real copy, consistent with
      neighbouring screens, Product UX lens applied.
- [ ] Every user-visible requirement maps to a screen in the screen map.
- [ ] Assumptions have sources; open questions have proposed defaults; stage 3 recommendation stated.

If existing requirements and cases already cover the request fully, the requirement output is a
**traceability note** mapping it to those IDs with no change; it is still shown for approval when
gated.

## Audit document — `audit-stage-1.md`

Use [`../templates/audit-stage-1.md`](../templates/audit-stage-1.md). The audit is for the **idea, the
layout, the important points, the trade-offs, other considerations and the options** — a reviewer
understands it at a glance. Rules:

- **No document codes in the audit body** (no `REQ-…`, `R1`, `C1`, `US-…`): rules are written in plain
  words, and the requirement document is linked once, in "Key points". The requirement, its rules,
  cases and required verification are described in full in the requirement document, not repeated here.
- **Concise:** one sentence per bullet, short tables, at most two screens per image row; a section with
  nothing to say is dropped.
- **Order:** what and why; key points; options (with the recommendation and cost per option); how it
  moves (back stack, states, what must never flash); what it touches; other things to know (privacy and
  security, risks, how it is checked, assumptions); open questions; the decision (approve and pick an
  option, or request changes) with the next stages in one line. The PR review report keeps the full
  security checklist.
- Changes can be requested in the
document or as comments on the canvas.

On approval: stage row ✅ with the chosen option, requirement status `✅ Approved`, the chosen option
recorded in the requirement's Impact section and in `status.md`. The review artifact and the audit
document are **kept** (deleted only at cleanup, `SKILL.md` "Review artifact"), as are the requirement
and the Design canvas. On changes: revise requirement
and/or sample, re-run the self-review, present again.
