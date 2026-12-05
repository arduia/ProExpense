# Stage 3 — Technical design

**Goal:** turn the approved requirement and screen designs into a technical solution that fits the
codebase, compare it with realistic alternatives, and have it reviewed **before any code is
written**, so side effects and costly rework are caught at design time.

| | |
|---|---|
| **IN** | The approved requirement and, if the change has UI/UX impact, the approved design option refined in stage 2 |
| **OUT** | Permanent technical design `docs/technical_designs/<service>/TD-<SERVICE>-<n>.md` (options, recommendation, impact) + the service's `index.md`; `audit-stage-3.md` when gated |
| **Gate** | audit → approval unless bypassed. **Skippable** for small, self-contained changes. |
| **Default gates attached** | Step 2 (explore), Step 2.5 (external APIs), Step 3 (the implementation plan) |

## Process

1. **Applicability.** Apply the skip rules in `SKILL.md`, including the caller search. If skipped,
   record `⏭️ skipped` with the reason.
2. **Digest the inputs.** List every requirement, case and screen state to build, with IDs, and what
   each forces technically: data, validation, limits (max amount 999,999,999.99, amounts ×100),
   currency, offline behaviour, navigation, performance, platform behaviour.
3. **Map the current code.** Read actual code, not docs alone: existing technical designs for the
   area, modules, repository contracts, domain models, storage entities and migrations, ViewModels,
   navigation, DI wiring, tests. Record the as-is structure with file paths.
4. **Impact and side-effect analysis.** For every symbol, contract, table, string resource, route or
   design-system component that will change, search all callers and consumers. List everything
   affected outside the touched module and the behaviour that must not regress. This is the core
   output of the stage.
5. **Generate options.** At least two realistic options for each decision that matters (module
   placement, contract shape, data model, state management, offline handling, reuse vs new
   component); always include "extend what exists" and, where relevant, "do the minimum". If only
   one is viable, say why the alternatives were rejected.
6. **Evaluate and recommend** against the same criteria:

   | Criterion | Question |
   |-----------|----------|
   | Architecture fit | dependency rules respected, business logic in KMP `commonMain`, no `feature:*` → `feature:*` dependency? |
   | iOS compatibility | both iOS targets keep compiling; platform seams via `expect`/`actual`? |
   | Product principles | offline-first, privacy-first, simple, fast; no scope beyond the requirement? |
   | Blast radius | modules, callers, screens changed; any migration or irreversible step? |
   | Risk and reversibility | data loss, money/currency correctness, security; can it be rolled back? |
   | Testability | each requirement and case testable with fakes at the repository boundary? |
   | Effort and size | files, phases; can it ship incrementally? |
7. **Detail the chosen solution** so an implementer needs no further design decisions.
8. **Plan the build** in dependency order (contracts and domain → storage → repository → ViewModel →
   UI → wiring), and write the test plan mapping every requirement, case and Required verification
   item to a test type and location.
9. **Self-review** against the Definition of ready.
10. **Present or proceed.** Gated: write `audit-stage-3.md` and stop. Bypassed: continue with the
    recommended option, keeping alternatives and reasoning in the technical design.

## Requirements for the output

The technical design document (from [`../templates/technical-design.md`](../templates/technical-design.md))
has a header (ID, service, requirement IDs and screens covered, status `📝 Proposed → ✅ Approved →
✅ Implemented`) and: Scope; Current state (file paths); Options (each with pros/cons and the
criteria comparison, the recommended one and why, one-line reasons for rejected ones); Chosen design
(module impact, contracts, data and migration, where each business rule lives, UI architecture,
platform seams and iOS, errors and edge handling, security and privacy); Impact analysis (every
caller or consumer affected, behaviour that must not regress, how each is protected); Build plan;
Test plan (covers **every item of the requirement's Required verification**); Risks and
mitigations; Assumptions & sources; Open questions with defaults.

## Definition of ready

- [ ] Every requirement, case and designed state is covered by the design and the test plan.
- [ ] At least two options considered, or the reason there is only one is stated.
- [ ] The recommendation is justified against the criteria.
- [ ] The impact analysis comes from an actual caller/consumer search, not memory.
- [ ] Respects dependency rules, iOS compatibility rules and Product Guards (amount limit, privacy,
      no unnecessary network).
- [ ] Data changes include migration and compatibility handling.
- [ ] The build plan is in dependency order and each step is verifiable.
- [ ] No scope beyond the approved requirement.
- [ ] Assumptions sourced; open questions have defaults.

## Audit document — `audit-stage-3.md`

Use [`../templates/audit-stage-3.md`](../templates/audit-stage-3.md). Sections in order: requirement
→ solution; **options and recommendation** (comparison table, why others were rejected); chosen
design at a readable level; impact and side effects with caller-search evidence; build plan and
size; test plan; risks, assumptions, open questions; decision requested — *approve the recommended
option*, *approve a different option*, or *changes requested*.

On approval: stage row ✅ with the chosen option and approval reference; **the approved technical
design is the plan** for implementation. If review changes the requirement or screens, loop back.
