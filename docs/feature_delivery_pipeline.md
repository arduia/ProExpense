# Feature Delivery Pipeline — Requirement → Working Feature

> **Status: DRAFT proposal.** Not yet adopted. This document defines the **overall workflow** for
> taking a requirement to a working feature, packaged as the **`pipeline` skill** (`/pipeline`).
> It runs only when the skill is named; every other request follows the default 8-step workflow
> in `AGENTS.md` on its own.
> **Roles:** the pipeline decides *what is built and when it is approved* (requirement, design,
> technical design, gates, manual audit, cleanup). The **default workflow is its engine**: it
> decides *how the work is done* — build, test, verify, push, close-out. **Both run in full:** the
> default workflow's gates are not omitted in a pipeline run; each is attached to the stage where it
> runs (§8). A skipped stage takes its attached default steps with it — they are not checked.

An agent-driven pipeline that turns a short description or a document into a working, verified
feature. It has six stages:

- Stages 1 and 3 carry the human **audit → approval** gates. Stage 1 approves the requirement and a
  design sample with alternative options **together**. Stage 2 refines the chosen option and works
  out its edge cases **without an approval**; its final design report is presented with the
  technical solution at stage 3, whose approval is for the engineering alignment (the design check
  there is optional). The design is skipped when there is no UI/UX impact; stage 3 is skipped only
  for a small change with no UI/UX impact (§2.1).
- Stages 4–5 (implementation, verification) are always automatic and **loop**: verification
  findings go back to implementation, and the pair repeats until verification is green.
- Stage 6 is a **manual audit** of the working feature; once approved, the working tracking is
  deleted.

The work tracker (`docs/work/<branch-slug>--<session-id>/`) is **temporary**: it runs the process
and is deleted at the end. Three things are **permanent** and kept for later reference: the
**business requirement**, the **screen designs**, and the **technical design**.

Every stage is defined the same way: **IN**, **OUT**, **gate**, **process**, **requirements for the
output**, and **bypass behaviour**. A gated stage presents its result in an **audit document**; a
bypassed stage runs the same process without the pause.

```
 request ──► 1 Requirement + design sample ──► 2 Design refinement ──► 3 Technical solution ──► 4 Implement ──► 5 Verify ──► 6 Working feature
              [audit: both together]             auto, report ───────►   [audit + design report]   auto  ⇄  auto       [manual audit]
                                                              (findings → fix → re-verify)    └► cleanup
```

---

## 1. Stages

| # | Stage | IN | OUT (committed on the working branch) | Gate |
|---|-------|----|----------------------------------------|------|
| 1 | **Requirement & design sample** | Change request (summary or document) | Business requirement `REQ-<SERVICE>-<n>` (or summary + amendment for a small change) + service `index.md`; design sample of every screen to implement on a Design canvas, with alternative options; `audit-stage-1.md` when gated | audit → approval of both, option picked |
| 2 | **Design refinement** | Approved requirement + approved option | Every state, both themes, edge cases, stress variants, annotations; fetched images + screen specs in `design-system-spec/`; design report for stage 3 | none — reported at stage 3 (skippable §2.1) |
| 3 | **Technical solution review** | Business requirement + refined design | Technical design `docs/technical_designs/<service>/TD-<SERVICE>-<n>.md` + service `index.md` (options, recommendation, class relationships, database schema, engineering trade-offs, impact); `audit-stage-3.md` (technical solution + final design report) when gated | audit → approval of the technical solution (light review for a small UI change; skippable §2.1) |
| 4 | **Implementation** | Technical design + screen designs | Code, tests, `@Preview`s, Roborazzi baselines, `implementation.md` | auto (loops with 5) |
| 5 | **Verification** | Implementation + requirement + designs | `verification.md`; findings returned to stage 4 until green | auto (loops with 4) |
| 6 | **Working feature** | Green verification | Pushed branch, durable docs finalised, `audit-final.md`, then tracking deleted (§5) | manual audit → auto cleanup |

All temporary tracking files (`status.md`, `implementation.md`, `verification.md`, the
`audit-*.md` documents) live in the session folder `docs/work/<branch-slug>--<session-id>/`.

Stages are strictly ordered. A stage never starts before the previous stage's artifact exists and,
if gated, is approved. A skipped stage (§2.1) counts as complete.

### Stage 1 — Requirement & design sample

**Goal:** turn a requirement change request — a short summary or a document — into a clear
**business requirement** aligned with the project, **and** a refined **design sample** of every
screen it will produce, so the requester approves *what* is built and *how it looks* **together**
in one gate. The requirement is written for agents: plain statements of business behaviour and
rules, no personas and no "As a… I want…".

**Why requirement and design are approved together.** Reviewed alone, a requirement leaves its
user-visible consequences implicit, and a design reviewed after it can surface a requirement gap
that sends the run back to stage 1. Seeing both side by side aligns them before any detailed design
or code is paid for. The sample is deliberately cheaper than the final design: every screen in its
main state, refined on the design system, but no per-case states, dark theme, stress variants or
annotations — those are spent only on the option the requester picks (stage 2).

| | |
|---|---|
| **IN** | The change request (prompt, summary or document) plus the audit configuration (§2) |
| **OUT** | The business requirement — a new or extended `REQ-<SERVICE>-<n>` + service `index.md` (wider/new change), or a requirement summary + an in-place amendment of the owning `REQ-` (small change); the **design sample** on the feature's Design canvas, with **2–3 alternative options** for a new screen or wider change and one before → after sample for a small change (UI/UX impact only); `audit-stage-1.md` when gated |
| **Gate** | Audit → approval of requirement **and** design (the requester picks the option), unless bypassed (§2). Never skipped; without UI/UX impact it is requirement-only. |

**Sizing.** *Small* — one existing screen or flow, a few rules, no new screen: requirement summary +
amendment, one design sample. *Wider/new* — a new screen, several screens or flows, a new
capability: full requirement document, 2–3 design options with a recommendation. When in doubt,
size up.

**Process (summary).** Intake and classify → understand the request in the project context (as-is
summary from the philosophy, PRD, requirements, designs, code, module map, earlier work) → gap
analysis → resolve ambiguities from the project, the rest become sourced assumptions → refine the
requirement → map requirements to screens → draw the design sample (every screen to implement, main
state, realistic sample data, light theme, Blue Banking tokens and existing components, real copy,
Product UX lens; options are genuinely different directions, not colour tweaks) → fetch the sample
into the session → self-review → present (gated) or take the recommended option and continue
(bypassed).

**Output.** The requirement keeps its sections: header, summary, scope, current behaviour,
requirements `R…`, cases `C…`, non-functional constraints, the mandatory **Required verification**
(defaulted from the change type when the request names none; later stages may add, never remove),
impact, assumptions & sources, open questions with defaults. The design sample adds: the canvas
(named by title, never linked in the repo), each option's screens, idea, trade-offs and cost, the
recommendation, a **screen map** (every user-visible requirement → its screen, per option), and the
design-system delta.

**Audit document** (`audit-stage-1.md`): request → interpretation; where it lives; change summary;
the requirement (or summary); the design sample — options with embedded images, trade-offs,
recommendation, screen map; design-system delta; assumptions and open questions; impact and the
stage 3 recommendation; decision — approve the requirement **and pick an option**, or request
changes to either. Canvas comments count as change requests. On approval the requirement becomes
`✅ Approved` and the chosen option is recorded in it and in `status.md`.

**Bypass.** The same process without the pause; the recommended option is taken and the others are
recorded under *Assumptions & sources*, where a later gate can challenge them. A hard blocker (§3)
still stops the run.

Full process, output rules and Definition of ready: the `pipeline` skill,
`references/stage-1-requirement.md`.

### Stage 2 — Design refinement

**Goal:** turn the approved design option into the final design spec implementation follows —
every state per case, light and dark, edge cases worked out, stress-tested and annotated with the
`design-spec-refinement` skill — without reopening the approved direction and **without a separate
approval**, then fetch it into the project.

**Why no approval here.** The requester already aligned requirement and design at stage 1; the
detail added here (states, edge cases, stress fixes) rarely changes a decision, and reviewing it
alone would add a pause for little value. It is reported where engineering decisions are made —
stage 3 — so the requester can check it there if they want.

| | |
|---|---|
| **IN** | The approved requirement and the approved design option (stage 1 canvas and images) |
| **OUT** | The canvas extended with every state (both themes) and stress variants; images fetched and promoted to `design-system-spec/screenshots/screens/`; screen specs with `## Annotations` in `design-system-spec/screens/`; the design report, presented in Part B of the stage 3 review |
| **Gate** | **None.** Any **deviation** from the approved sample (layout direction or flow, a screen added or removed, a case outcome that differs, a requirement the design can no longer meet) is listed first in the design report at stage 3. Skipped with the stage 1 sample when there is no UI/UX impact (§2.1). |

A deviation that changes a requirement loops back to stage 1 (§4) before stage 3. Polish inside the
approved direction — states added, spacing, copy, stress fixes — is not a deviation.

Full process, output rules and Definition of ready: the `pipeline` skill,
`references/stage-2-screen-design.md`.

### Stage 3 — Technical solution review (with the final design)

**Goal:** turn the approved business requirement and the refined design into a technical solution
that fits the codebase, compare it with realistic alternatives, and have it reviewed **before any
code is written**, so side effects and costly rework are caught at design time. The review is for
**engineering alignment**: the planned technical design, the **class relationships** (Mermaid class
diagram), the **database schema** and migration (Mermaid ER diagram + column table), and every
decision that needs an **engineering trade-off**. It also carries stage 2's **final design report**
(Part B) — an optional check for the requester; the approval is for the technical solution, and a
design change asked for there loops back to stage 2. A small change with UI/UX impact gets a **light
review** (a short technical note instead of options for every decision) so the final design is
always seen before code.

| | |
|---|---|
| **IN** | The approved business requirement (stage 1) and, when stage 2 ran, the approved screen designs |
| **OUT** | A permanent **technical design** document `docs/technical_designs/<service>/TD-<SERVICE>-<n>.md` (new or updated; the design with alternative options and a recommendation) and the service's `index.md` entry; when gated, the audit document `audit-stage-3.md` |
| **Gate** | Audit → approval, unless bypassed (§2). Skipped for small, self-contained changes (§2.1). |

#### Process

1. **Decide applicability.** Apply §2.1: skip only if the change is small and self-contained and the
   caller search shows no effect outside the touched module. Otherwise run the stage. If skipped,
   record `⏭️ skipped` with the reason.
2. **Digest the inputs.** List every requirement and case to be satisfied, and every screen state
   to be built, with IDs. Extract what they force technically: data to store or show, validation,
   limits (e.g. max amount 999,999,999.99, amounts ×100), currency handling, offline behaviour,
   navigation, performance goals, platform behaviour.
3. **Map the current code.** For each area involved, read the actual code, not the docs alone:
   existing technical designs for the same area in `docs/technical_designs/`, modules and packages, existing repository contracts, domain models, storage entities and
   migrations, ViewModels, navigation, DI wiring, existing tests. Record the as-is structure with
   file paths.
4. **Impact and side-effect analysis.** For every symbol, contract, table, string resource, route
   or design-system component that will change, search for all callers and consumers. List
   everything affected outside the touched module, and the behaviour that must not regress. This
   is the core output of the stage: it is what prevents surprises in implementation.
5. **Generate options.** Produce at least two realistic solution options for the decisions that
   matter (module placement, contract shape, data model, state management, sync/offline handling,
   reuse vs new component). If only one approach is genuinely viable, say so and explain why the
   obvious alternatives were rejected. Always include "extend what exists" and, where relevant,
   "do the minimum" as candidates.
6. **Evaluate and recommend.** Compare options against the same criteria and pick one:

   | Criterion | Question |
   |-----------|----------|
   | Fit with architecture | Respects the dependency rules, KMP `commonMain` for business logic, no `feature:*` → `feature:*` dependency? |
   | iOS compatibility | Business logic in `commonMain`, both iOS targets keep compiling, platform seams via `expect`/`actual`? |
   | Product principles | Offline-first, privacy-first, simple, fast — and no scope beyond the requirement? |
   | Blast radius | How many modules, callers and screens change? Any migration or irreversible step? |
   | Risk and reversibility | Data loss, money/currency correctness, security; can it be rolled back? |
   | Testability | Can each requirement and case be tested with fakes at the repository boundary? |
   | Effort and size | Number of files and phases; can it ship incrementally? |

   State the decision and the reasoning in a sentence or two per criterion that decided it.
7. **Detail the chosen solution.** Write the design sections listed under *Requirements for the
   output*, in enough detail that an implementer needs no further design decisions.
8. **Plan the build.** Break the work into ordered, individually verifiable steps (dependency
   order: contracts and domain → storage → repository → ViewModel → UI → wiring), and write the
   test plan mapping every requirement and case to a test type and location.
9. **Self-review** against the *Definition of ready* below.
10. **Present or proceed.** Gated: write the audit document (below) and stop. Bypassed: continue to
    stage 4 using the recommended option, keeping the alternatives and reasoning in the technical
    design's *Assumptions & sources* section.

#### Requirements for the output

The technical design document contains (in addition to a header with ID, service, the requirement IDs and screens it covers, and status `📝 Proposed` → `✅ Approved` → `✅ Implemented`):

- **Scope** — requirement IDs and screens covered; what is explicitly not covered.
- **Current state** — the as-is code relevant to the change, with file paths.
- **Options** — each alternative with a description, pros and cons, and the criteria comparison;
  the **recommended option** and why. Rejected options keep a one-line reason.
- **Chosen design**
  - *Module impact* — modules and files added, changed or removed, in dependency order.
  - *Contracts* — repository interfaces, domain models, `Result<T>` usage, public API changes.
  - *Data* — storage entities, schema changes and migrations, defaults and backfill, amount and
    currency handling.
  - *Logic* — where each business rule lives (`commonMain` vs platform) and how limits and
    invariants are enforced.
  - *UI architecture* — route vs content composables, ViewModel state and events, navigation,
    which design-system components are reused, preview fakes needed.
  - *Platform seams and iOS* — `expect`/`actual`, impact on `iosArm64`/`iosSimulatorArm64`.
  - *Errors and edge handling* — failure modes and how each surfaces.
  - *Security and privacy* — data exposure, permissions, no new network calls unless required.
- **Impact analysis** — every caller or consumer affected, existing behaviour that must not
  regress, and how each is protected (test, unchanged contract, migration).
- **Build plan** — ordered steps, each with the files touched and how it is verified.
- **Test plan** — requirement / case → test type → location, using fakes at the repository
  boundary; screenshot tests for each designed UI state. It must cover every item of the
  requirement's **Required verification**.
- **Risks and mitigations** — including rollback or compatibility concerns.
- **Assumptions & sources** — inferred decisions and where they came from.
- **Open questions** — each with a proposed default.

#### Definition of ready (self-review checklist)

- [ ] Every requirement, case and designed screen state is covered by the design and the test plan.
- [ ] At least two options were considered, or the reason there is only one is stated.
- [ ] The recommendation is justified against the criteria, not just asserted.
- [ ] The impact analysis is based on an actual search of callers and consumers, not on memory.
- [ ] The design respects the dependency rules, iOS compatibility rules and Product Guards
      (amount limit, privacy, no unnecessary network).
- [ ] Data changes include migration and compatibility handling.
- [ ] The build plan is in dependency order and each step is verifiable.
- [ ] No scope beyond the approved requirement; extras are listed as out of scope.
- [ ] Assumptions have sources; open questions have proposed defaults.

#### Audit document (what the requester sees when stage 3 is gated)

When no bypass was given, the agent writes `docs/work/<session>/audit-stage-3.md` and stops. Contents,
in this order:

1. **Requirement → solution** — the approved requirement IDs and screens, and the one-paragraph
   summary of the solution.
2. **Options and recommendation** — a comparison table of the alternatives against the criteria,
   the recommended option, and why the others were rejected.
3. **Chosen design** — module impact, contracts, data and migration, logic placement and UI
   architecture, at a readable level (full detail lives in the technical design document).
4. **Impact and side effects** — what else changes or could regress, with evidence from the caller
   search, and how each is protected.
5. **Build plan** — the ordered steps and approximate size (files, phases).
6. **Test plan** — how each requirement and case will be verified.
7. **Risks, assumptions and open questions**, with proposed defaults.
8. **Decision requested** — *approve the recommended option*, *approve a different option*, or
   *changes requested*.

On approval, `status.md` records stage 3 as ✅ with the chosen option and the approval reference, and
implementation starts from the approved design. On changes requested, the agent revises the design
(re-running the impact analysis if the choice changed) and presents again. If review changes the
requirement or the screen design, the loop-back (§4) reopens that stage.

#### Bypass behaviour

With stage 3 un-audited, the agent runs the same steps without pausing and proceeds with the
recommended option. The alternatives, the reasoning and the impact analysis stay in
the technical design document, so a later reviewer can still see and challenge the choice. A hard blocker
(§3) still stops the run.

### Stage 4 — Implementation (auto)

**Goal:** build exactly what the approved designs specify, test-first, in small verified steps.

| | |
|---|---|
| **IN** | The approved technical design (or, if stage 3 was skipped, the approved requirement plus the change list from the code) and the approved screen designs — on re-entry, the **findings** returned by stage 5 |
| **OUT** | Working code on the branch: implementation, tests, `@Preview`s, Roborazzi baselines, and `implementation.md` (progress and deviations) |
| **Gate** | None — automatic |

#### Process

Stage 4 is carried out by the **default workflow** (§8): its Steps 2.25, 2.1 (UI work), 4 and 5 run
here, with their gate checks. Steps 1, 2, 2.5 and 3 were checked in the earlier stages they belong
to, if those stages ran.

1. **Prepare.** Make sure the toolchain works (Step 2.25) and read the lint skill before touching
   any `.kt` file. For UI work, read the `design-spec-to-compose` skill in full and open the state
   images (Step 2.1). Re-read the approved inputs and confirm the build plan. If stage 3 was
   skipped there is no build plan and no Step 2/2.5/3 gate check; work from the requirement and the
   caller search that justified the skip (§2.1), and log the files touched in `implementation.md`.
2. **Build in plan order.** For each build-plan step, in dependency order (contracts and domain →
   storage → repository → ViewModel → UI → wiring):
   - write the tests first, each traced to a requirement or case ID;
   - implement to make them pass, following project patterns;
   - run the narrowest meaningful check (compile or the module's tests);
   - commit at the checkpoint with a why-focused message, updating `status.md` in the same commit.
3. **UI work.** Use the approved screen images as the target. Reuse design-system components and
   tokens (no hardcoded styling), add a `@Preview` for every distinct state of every touched UI
   composable file, and pair each designed state with a Roborazzi screenshot test.
4. **Handle deviations.** A *minor* deviation (internal structure, naming) is logged in
   `implementation.md` with the reason; stage 6 folds it into the technical design. A *material* deviation — a contract, data model, behaviour,
   scope or screen design that differs from the approved ones — stops the stage and loops back
   (§4) to the stage that owns it.
5. **Hand to verification.** Stage 4 hands over when every build-plan step is done and the project
   compiles and its unit tests pass locally.
6. **Re-entry from verification.** When stage 5 returns findings, fix them test-first (a failing
   test that reproduces the finding, then the fix), commit, and hand back to stage 5. Only the
   findings are in scope on re-entry; nothing else is changed.

#### Requirements for the output

- Every build-plan step is implemented; nothing outside the approved scope was added.
- Every requirement and case has a test (or a documented manual check where a test is not
  feasible), named so it can be traced.
- Every touched UI composable file has `@Preview`s; every designed state has a screenshot test and
  recorded baseline.
- Lint, formatting and detekt rules are respected (`kotlin-lint-style`).
- `implementation.md` lists the steps done, commits, and every deviation with its reason.
- No pull request is opened.

#### Bypass behaviour

Not applicable — the stage is always automatic. A hard blocker (§3) or a material deviation stops
the run.

### Stage 5 — Verification (auto)

**Goal:** prove the implementation satisfies the **requirement**, matches the **approved design**,
and causes no regression — not merely that it compiles.

| | |
|---|---|
| **IN** | The implementation, the approved business requirement including its **Required verification**, the approved screen designs, and the impact analysis from the technical design |
| **OUT** | `verification.md`, and a fix-and-re-verify trail for every finding |
| **Gate** | None — automatic. Stage 6 cannot start until every in-scope item and every item of the Required verification is ✅, or an escalated item has been explicitly waived by the requester. |

#### Process

1. **Run the build gate (default Step 6).** First pass: `./gradlew verifyAll` (build, unit tests,
   lint, screenshot tests, iOS klib compile), or the narrower command for the change type when the
   full gate does not apply. On later rounds, re-run only the checks that failed and the ones the
   fix could affect; run the full gate once more when no finding remains, so the full gate runs
   once before push, as the default workflow requires.
2. **Requirement matrix and required verification.** For every requirement and case, find its test
   or manual check and record the result. Then tick off every item of the requirement's **Required
   verification**. A requirement with no check, or a required item not yet proven, is a finding.
3. **Design conformance (UI changes).** Run the canvas render-and-compare (default Step 3.1) for
   every screen that has a Blue Banking canvas counterpart, and compare the recorded Roborazzi
   screenshots of every designed state against the approved screen images, side by side. Check sibling sizes in repeated
   components and edge affordances on scrollable rows. Run the `compose-product-auditor`
   post-implementation pass on the rendered screens.
4. **Regression check.** Run the tests of every module and screen listed in the technical design's
   impact analysis, and confirm that the behaviour marked "must not regress" is still covered.
5. **Return findings to implementation (the 4 ⇄ 5 loop).** Send each finding to stage 4 as a fix
   item: what failed, the evidence, and the requirement or case ID. After stage 4 fixes them,
   re-run the affected checks (step 1), so a fix that unmasks a later failure is caught. Log each
   round in `verification.md`. Repeat until everything is ✅. If a finding traces to the design or
   the requirement rather than the code, loop back to that stage instead (§4).
6. **Escalate, don't loop forever.** The **same failure** gets at most **5 fix rounds**. A failure
   is "the same" when it is the same requirement, case or required-verification item failing for the
   same underlying cause. On the fifth failed round the agent:
   - marks the finding `🚧 escalated` in `verification.md`, with the 5 attempts, what each tried,
     and the evidence;
   - **stops working on that finding** and continues with everything that does not depend on it
     (implementing and verifying the other items, finishing the other stages' work);
   - **asks the requester for a suggestion** — a direction, a constraint change, or a decision to
     waive it — presenting the attempts and the agent's best remaining hypotheses.

   When the requester replies, the finding re-enters the loop with its counter reset, guided by the
   suggestion. If nothing else can proceed because the escalated finding blocks the build or every
   other item, the agent stops and waits for the suggestion.
7. **Write `verification.md`** (§6).

#### Requirements for the output

- The requirement matrix has no unchecked requirement or case, and every item of the **Required
  verification** is ✅ with evidence.
- Every command run is listed with its outcome; the final `verifyAll` (or equivalent) is green.
- The UI audit verdict and the design-conformance result are stated explicitly (clean, or
  findings fixed and re-verified).
- Deviations from the technical design are listed with reasons.
- Nothing is deferred as a follow-up, except items the requester explicitly accepts or waives.
- Any escalated finding (5 failed rounds) is listed with its attempts, and the requester has been
  asked for a suggestion; it is never silently dropped or marked ✅.

#### Bypass behaviour

Not applicable — the stage is always automatic. This includes `audit: none`: the 5-round limit and
the request for a suggestion still apply, because a failure that cannot be fixed is the one case
where the agent must ask.

### Stage 6 — Working feature (manual audit, then cleanup)

**Goal:** hand over a verified, pushed feature with durable documentation, get the requester's
approval, and leave only the durable documents behind.

| | |
|---|---|
| **IN** | Green verification (stage 5) |
| **OUT** | Pushed branch, finalised durable documents (§5), `audit-final.md`, and — after approval — the tracking deleted in a final commit |
| **Gate** | **Manual audit** by the requester (final approval), unless the request explicitly says `audit: none` (§2) |

#### Process

1. **Prepare.** Push the branch (never open a PR unless asked). Finalise the durable documents:
   requirement and technical design status → `✅ Implemented`; requirements, cases, screen specs
   and the **technical design** match what was actually built (fold in the deviations logged in
   `implementation.md`, and note the final option chosen); promote anything durable that lives only
   in the tracking (§5). Write `audit-final.md`.
2. **Manual audit (gate).** A human reviews the working feature; the agent never self-approves. Set the stage to `⏸ awaiting approval` and present `audit-final.md`:
   requirements delivered, what changed (modules, screens), the final screen images, verification
   evidence, deviations, any escalated or waived items, and how to review the change. The requester approves the working feature
   or requests changes (loop-back to the affected stage, §4).
3. **Cleanup (auto, after approval).** Run the default close-out (Step 7.5): set `state: done` in
   `status.md`, run `bash scripts/work-tracker.sh check`, and copy the Workflow status block from
   it. Then delete the session tracking folder in a final commit and push, and report the block in
   the final message.

If the manual audit is explicitly bypassed (`audit: none`), step 2 is skipped and cleanup runs right after
verification is green.

#### Requirements for the output

- The branch is pushed and local `HEAD` matches `origin/<branch>`.
- Durable documents are final; nothing durable exists only in the tracking.
- `audit-final.md` lets the requester approve without opening other files.
- After cleanup, the session folder no longer exists and the working tree is clean.

---

## 2. Audit configuration

Each request carries an **audit configuration** saying which gates apply: the audits of stages 1 and 3 and the manual audit (final approval) of stage 6. Stage 2 has no gate.

| Value in the request | Gated stages |
|----------------------|--------------|
| nothing specified (default), or `audit: all` | 1 (requirement + design sample), 3 (technical solution + final design report) and the manual audit of the working feature (stage 6) |
| `audit: refinement` (alias `requirement`) / `technical-design` / `final` | only the named gate(s); comma-separate to combine |
| `audit: none` — or wording such as "bypass all", "no review" | none; the pipeline runs end to end |

Rules:
- The configuration is read from the prompt or from a header block in the requirement document. If
  both exist, the prompt wins.
- Wording is interpreted by intent: "I'll review the tech design" means `audit: technical-design`.
- If the intent is ambiguous, the agent asks once, before starting, then records the resolved
  configuration in `status.md`.
- Stages 4 and 5 have no gate and cannot be configured to have one. The final approval (`final`)
  is part of stage 6 and follows the same configuration as stages 1–3.
- The requester may change the configuration mid-run; the new setting applies to stages not yet
  started.
- A gate is also one of the places a bypassed stage can be challenged later: the audit document of
  a later gate reports assumptions made in earlier un-audited stages (§3).

### 2.1 Skipping the design and stage 3

The agent decides, from the request and a quick look at the code, whether each stage applies. The
requester can override either way ("skip the design", "do a technical design").

| Stage | Skip when | Do **not** skip when |
|-------|-----------|----------------------|
| Stage 1 design sample + stage 2 | No UI/UX impact: pure logic, data, build, config, docs, or a refactor with no visible change | The change touches a Compose screen, layout, navigation flow, state shown to the user, or a design-system component |
| 3 Technical solution review | **Small and self-contained** (the whole change surface is obvious, stays inside one module, no side effects outside it) **and no UI/UX impact**; with UI/UX impact a small change gets a light review instead | Any of: new or changed repository contract or public API with other callers; data model, storage or migration change; a new module, dependency or `expect`/`actual` seam; behaviour shared by several screens or features; money, currency or security handling |

Side-effect check before skipping stage 3: search for callers/consumers of every symbol being
changed. If anything outside the touched module depends on it, the change is not small. When in
doubt, do the technical design, because its purpose is to prevent side effects.

Rules:
- A skipped stage produces no artifact and has **no gate**, even if the audit configuration lists
  it. The skip and its reason are recorded in `status.md` (state `⏭️ skipped`).
- The default-workflow steps attached to a skipped stage (§8) are skipped with it: their rows in
  `status.md` become `⏭️ pipeline stage skipped`, and **no gate check is run for them**.
- Stage 1 always runs, at minimum as a check that the change is covered by an existing requirement.
- If implementation shows the change was not small or did touch UI, the agent stops, runs the
  skipped stage, and applies the audit configuration to it (loop-back, §4) before continuing.
- Stages 4–6 are never skipped.

---

## 3. Bypassed (un-audited) stages

A stage without a gate **still runs, follows the same process and still produces its artifact**; only the pause is removed.
(This is different from a *skipped* stage, which does not apply to the change at all — §2.1.)
The goal is that, when the pipeline reaches a gated stage, everything upstream is complete and
consistent.

Gap-filling order when the request lacks information:

1. `docs/project_philosophy.md` and `AGENTS.md`
2. PRD (`docs/finance_tracker_product.md`)
3. Existing requirements in the requirement store, technical designs in `docs/technical_designs/`, and legacy `docs/user_stories/` (same service first, then neighbouring services)
4. `design-system-spec/` and the Blue Banking canvas
5. Existing code and patterns in the touched modules
6. Prior session folders in `docs/work/` for the same feature area

Rules:
- Every inferred decision is written to an **Assumptions & sources** section of that stage's
  artifact: what was assumed, and which source justified it.
- The agent does not ask the requester about things it can find in the project.
- A failure that survives 5 fix rounds (stage 5, step 6) does **not** stop the run: the agent keeps
  working on everything else and asks the requester for a suggestion about that one failure.
- The agent stops and reports (even under `audit: none`) only for a **hard blocker**: the request
  conflicts with a "never violate" product constraint, contradicts an approved requirement, or has no
  answer in any source and a wrong guess would be costly to reverse (data model, security, money
  handling).
- Every later audit document lists the assumptions made in earlier un-audited stages, and a
  reviewer at that gate can send the work back to one of them (§4).

---

## 4. Gate protocol and loop-back

**At a gated stage (1, 3 and the final approval):**
1. Write the stage's **audit document** (`audit-stage-1.md`, `audit-stage-3.md`, `audit-final.md`), commit it with the stage's artifacts on the working
   branch, and **push** (documentation-only commits are always safe to push, and a reclaimed
   container must not lose a pending approval).
2. Set the stage's row in `status.md` to `⏸ awaiting approval` with the document path.
2a. **Publish the review artifact** — the audit documents of the run rendered as one private Claude
   artifact page (`scripts/pipeline-review.py`, the same method as the PR review report). It is for
   presentation only: its link is given in the session (never committed) and it is **deleted after
   approval**. The committed requirement, specs, images, technical design and audit documents, and
   the Design canvas, are the record kept for the next stages and for documentation.
3. End the turn with a short summary that points to the review artifact and the audit document (an interim **pipeline
   status**: the stage table and the pending decision — not the full Workflow status block): what was produced, key
   decisions, assumptions, open questions, and the decision requested.
4. Approval from the requester → row becomes ✅ with the approval reference, the review artifact is
   deleted; the next stage starts.
   Changes requested → revise, re-commit, present again.

**The 4 ⇄ 5 loop is routine, not a loop-back:** verification findings go to implementation and back
(stage 5, step 5) without reopening any stage or requesting approval. Loop-back below is for
problems in a *gated or planning* artifact (requirement, design, technical design).

**Loop-back:** if a later stage finds that an earlier artifact is wrong or incomplete (a case
cannot be built as designed, a screen state is missing, a deviation changes a contract), the agent updates the earlier artifact
first, marks that stage `🔁 reopened`, and re-requests approval only if that stage is gated.

**Resume:** all state lives in `status.md`, so a new session continues from the first stage that is
not ✅ (`bash scripts/work-tracker.sh show`). Once the tracking is deleted at cleanup, the feature
is closed and there is nothing to resume.

---

## 5. Artifacts and what is kept

Details of each document live in its stage section; this table is the index.

| Stage | Artifact | Location | Fate at cleanup |
|-------|----------|----------|-----------------|
| 1 | Business requirement | Requirement store (`REQ-<SERVICE>-<n>`, location set by the `pipeline` skill) + `index.md` | **Kept** — status `✅ Implemented` |
| 1 | `audit-stage-1.md` | session folder | Deleted |
| 2 | Screen specs | `design-system-spec/screens/` (+ screens index) | **Kept** — names the Design canvas (title only; no link in the public repo) |
| 2 | Screen images | `design-system-spec/screenshots/screens/` (draft in `design/` in the session folder) | **Kept** (final images only) |
| 2 | `design/design-report.md` | session folder (presented in `audit-stage-3.md`) | Deleted |
| 3 | Technical design | `docs/technical_designs/<service>/TD-<SERVICE>-<n>.md` + `index.md` | **Kept** — updated to as-built at stage 6, status `✅ Implemented` |
| 3 | `audit-stage-3.md` | session folder | Deleted |
| 4 | Code, tests, `@Preview`s, Roborazzi baselines | the modules / `app/src/test/screenshots/` | **Kept** |
| 4 | `implementation.md` | session folder | Deleted |
| 5 | `verification.md` | session folder (§6) | Deleted — evidence summarised in the final message |
| 6 | `audit-final.md` | session folder | Deleted |
| all | `status.md` | session folder | Deleted — Workflow status block reported in the final message |

The purpose of the pipeline is a documented, structured path from requirement to working feature.
The three permanent documents — **business requirement, screen designs, technical design** — are
the reference for later work; each later change starts by reading them (stages 1–3 research).
Everything else is temporary tracking, removed once the feature is approved.

Before deleting, the agent checks that nothing durable lives only in the tracking: requirements,
cases, screen specs and the technical design reflect what was actually built, and decisions future
contributors need are in those documents, in code comments (only where non-obvious), or in
`docs/module_structure.md`.

Each kept or tracked document also carries an *Assumptions & sources* section when its stage was
un-audited.

---

## 6. Verification report

`verification.md` (session folder):

| Section | Content |
|---------|---------|
| Requirement matrix | Requirement / case → test or manual check → result |
| Required verification | Each item from the requirement → how it was proven → result |
| Rounds | Each 4 ⇄ 5 round: findings returned, fix commit, re-verification result, and the count per failure (max 5) |
| Escalations | Failures that hit 5 rounds: attempts, evidence, the suggestion requested, and the reply |
| Commands | Each command run and its outcome (`verifyAll`, Roborazzi, iOS compat) |
| UI audits | `compose-product-auditor` verdict; screenshot-vs-approved-design comparison result |
| Deviations | Differences from the technical design and why |
| Findings | Issues found, fix commit, re-verification evidence |

The feature is "working" only when every in-scope requirement and case is ✅ with evidence. The report is
deleted with the tracking at cleanup (§5); the evidence is summarised in the final message.

---

## 7. `status.md` gate table (proposed)

One row per stage, plus the existing 8-step rows beneath it:

| Stage | Gated? | State | Evidence |
|-------|--------|-------|----------|
| 1 Requirement & design sample | yes/no | ⬜ pending · 🔄 in progress · ⏸ awaiting approval · ✅ done · ⏭️ skipped (reason) · 🔁 reopened · 🚧 escalated (item awaiting the requester's suggestion) · ❌ blocked | artifact path, approval ref |
| 2 Design refinement | no (reported at 3) | … | … |
| 3 Technical solution review | … | … | … |
| 4 Implementation | no | … | commit SHAs |
| 5 Verification | no | … | `verification.md`, commands |
| 6 Working feature | yes/no (final approval) | … | `origin/<branch>` @ SHA, `audit-final.md`, approval ref, cleanup commit |

---

## 8. How the pipeline and the default workflow fit together

**The pipeline is the overall workflow; the default 8-step workflow is the engine that carries out
its implementation.** The pipeline owns the sequence, the documents, the approvals and the tracker
lifecycle. The default workflow owns the engineering mechanics: toolchain, tests-first, building,
verifying, pushing and closing out. The default workflow is not weakened or bypassed by the
pipeline; it is run inside it.

### Where each default gate runs

The default workflow keeps **all** its gates in a pipeline run. Each one is attached to the pipeline
stage where it belongs, and is checked there — the stage's artifact or command output is the
evidence recorded in `status.md`:

| Default step | Runs in pipeline stage | If that stage is skipped |
|--------------|------------------------|--------------------------|
| 1 Scope, branch, tracker | 1 Requirement & design sample | Stage 1 is never skipped |
| 3 Plan — Product UX lens | 1 Requirement & design sample (applied to the sample) | ⏭️ not checked (no UI impact) |
| 2.1 Spec skill (UI) — the spec is written in stage 2, the skill is read before building | 2 Design refinement (read again in stage 4) | ⏭️ not checked (no UI impact) |
| 3 Plan — `compose-product-auditor` planning pass | 2 Design refinement | ⏭️ not checked |
| 2 Explore the codebase | 3 Technical solution review | ⏭️ not checked |
| 2.5 Confirm external APIs | 3 Technical solution review | ⏭️ not checked |
| 3 Plan — the implementation plan | 3 Technical solution review | ⏭️ not checked |
| 2.25 Toolchain, 4 Tests first, 5 Implement | 4 Implementation | Stage 4 is never skipped |
| 3.1 Canvas compare, 4.5 Requirement audit, 6 Verify (incl. UI change gate) | 5 Verification | Stage 5 is never skipped |
| 7 Push, 7.2 PR review report, 7.5 Close-out, 8 Retrospective | 6 Working feature | Stage 6 is never skipped |

Step 3 appears three times because it has three parts: the Product UX lens belongs to stage 1 (the
design sample), the auditor pass to stage 2, the plan to stage 3. Each part is skipped only with its
own stage.

A skipped stage's gates are marked `⏭️ pipeline stage skipped` in `status.md` and no check is run for
them, which matches the default tracker rule: mark a gate that does not apply ⏭️ with a reason, never
delete the row. The skip itself is only allowed under §2.1 (including its caller search), so the
checks that would have caught side effects have already been replaced by that search.

### Substitutions inside a `pipeline` run

The default workflow's wording is read with these substitutions:

| Default workflow says | In a pipeline run, read |
|-----------------------|-------------------------|
| "user story", `US-<…>`, "PRD/Story audit" | "business requirement", `REQ-<…>`, **Requirement audit** (including the Required verification) |
| The plan is approved in plan mode and recorded in `implementation.md` | The plan is the **approved technical design**; stage 3's audit approval is the plan approval. `implementation.md` logs progress and deviations only |
| After plan approval, pause to choose the model | The pause follows the **last audited gate before implementation**; there is none if every pre-implementation gate was bypassed, and it is re-asked if that approval came in an earlier session |
| Session tracker is kept after merge | The tracker is **temporary** and deleted at stage 6 cleanup |
| Step 6 "verify once before push" | Within the 4 ⇄ 5 loop, rounds re-run only the affected checks; the **full gate runs once** when no finding remains, before the push |

### Push, interim status and close-out

- **Push:** documentation-only commits are pushed at every gate. Code is pushed under the default
  Step 7 rule — after Step 6 is green, and never UI changes before screenshot verification passes.
  Stage 4 work is therefore committed locally during a long 4 ⇄ 5 loop; push it as soon as the
  first fully green verification allows.
- **Interim status:** a turn that ends at a gate or an escalation reports a short **pipeline
  status** (stage table, pending decision). The full Workflow status block is reserved for the
  final message, after the manual audit and cleanup.
- **Close-out block:** the default Step 7.5 block gains two lines, copied from `status.md` before it
  is deleted:

```markdown
- Delivery pipeline: S1 ✅ approved · S2 ⏭️ skipped (no UI impact) · S3 ✅ approved · S4⇄S5 ✅ <n> round(s) · S6 ✅ manual audit approved
- Required verification: ✅ <n>/<n> items proven (see requirement <REQ-ID>)
```

### Precedence

The pipeline governs the **order, documents, approvals and tracker lifecycle**. `AGENTS.md` governs
**how code is built, verified, pushed and reported**, and it wins any conflict about those
mechanics. The pipeline can add checks (Required verification, the manual audit) but never lowers a
default gate that applies: a failing gate is fixed, not skipped. A gate is only absent when its
stage was legitimately skipped (§2.1).

### Scope

`/pipeline` is for features that warrant a requirement, design and review. Tiny edits, docs changes
and one-line fixes use the default workflow directly.

---

## 9. Open items

- Where the pipeline is declared for agents (AGENTS.md section, slash command, skill).
- Whether `work-tracker.sh` gains per-stage rows and the `⏸ awaiting approval` state.
- Stage 2 export: settled — static `.dc.html` artboards are exported to PNG with
  `scripts/canvas-render/export-artboards.js` (verified on the Notifications canvas). Decided: the canvas link is **not** committed (public
  repository; links are shared in the Claude session) — keeping the `.dc.html` sources in the repo
  as the editable master is still open. If Figma is wanted later, it plugs in at
  the same step.
- Work tracker alignment (not yet applied): the tracker (`scripts/work-tracker.sh`, templates,
  `docs/work/README.md`) is session-scoped, tracks only `status.md` and `implementation.md`, and
  checks the 8-step gate rows. It needs per-run folders, stage rows with the new states, scaffolding
  and checks for the extra tracking files, and a way to tell a closed feature from one never
  started. See the tracker review.
- Conflict to resolve on adoption: `AGENTS.md` (Step 7.5) and `docs/work/README.md` say session
  folders are kept after merge and require `state: done` pushed. The pipeline sets `done`, runs
  `check` and reports the block *before* deleting the folder in the cleanup commit, so the sequence
  is respected, but both documents would need amending to allow the deletion.
- Step 3.1 compares against the Blue Banking canvas source. If the new Design canvas becomes the
  design source of truth, Step 3.1 and `scripts/canvas-render/` need updating to match; until then
  stage 2 designs must conform to the Blue Banking canvas and tokens.
- **Decided:** `audit: all` is the default when a request does not specify one; the work tracker is
  temporary; business requirement, screen designs and technical design are permanent.
- **Replaces user stories for this pipeline.** The pipeline writes business requirements
  (`REQ-<SERVICE>-<n>`, in a location the `pipeline` skill will define), not user stories. Existing `docs/user_stories/` stays
  untouched and is read as legacy as-is reference. On adoption, decide whether to migrate it, and
  amend `AGENTS.md` Step 4.5 and the Testing Contract, which currently trace tests to user stories,
  to trace to requirements and cases instead.
