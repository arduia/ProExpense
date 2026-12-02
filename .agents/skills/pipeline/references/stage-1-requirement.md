# Stage 1 — Requirement refinement

**Goal:** turn a raw requirement or short command into a clear **business requirement**, aligned
with the project's product docs and existing codebase, so every later stage works from one agreed
definition of "what". Written for agents: plain statements of business behaviour and rules, no
personas and no "As a… I want…".

| | |
|---|---|
| **IN** | Raw requirement (prompt, document) + the audit configuration |
| **OUT** | Business requirement `REQ-<SERVICE>-<n>` (new or updated) + the service's `index.md` entry; `audit-stage-1.md` when gated |
| **Gate** | audit → approval unless bypassed. Never skipped. |
| **Default gates attached** | Step 1 (scope, branch, tracker) |

## Process

1. **Intake.** Extract the business intent (what must be true afterwards, and why), constraints
   named, and the audit configuration. Classify: new capability · change to existing behaviour ·
   removal · behaviour bug (contradicts an existing requirement) · non-behavioural.
2. **Align with the project.** Build an **as-is summary** (with IDs and file paths) from:

   | Source | Answers |
   |--------|---------|
   | `docs/project_philosophy.md`, `AGENTS.md` | fit with beliefs, Decision Framework, "never violate" constraints |
   | `docs/finance_tracker_product.md` | PRD use case; MVP vs Phase 2 |
   | `docs/product_requirements/`, `docs/technical_designs/`, legacy `docs/user_stories/` | owning service; behaviour already described |
   | neighbouring requirements | overlaps, dependencies, behaviour that must not regress |
   | `design-system-spec/screens/` | screens and states involved today |
   | codebase (`feature/*`, `core/*`, `app/`) | what the app actually does now: flows, validations, limits, defaults |
   | `docs/module_structure.md` | module boundaries touched |
   | prior `docs/work/` folders | earlier decisions in the area |
3. **Gap analysis.** Sort every point into added / changed / removed / unchanged-but-affected. Flag
   conflicts with a requirement, the PRD or the philosophy; overlap; dependencies; ambiguities.
4. **Resolve ambiguities** from the project first. What cannot be found becomes an explicit
   **assumption** with its source. Only a hard blocker becomes a question to the requester.
5. **Write the business requirement** from [`../templates/requirement.md`](../templates/requirement.md).
   Extend an existing document when the behaviour belongs to it; create a new `REQ-<SERVICE>-<n>`
   for a genuinely new capability. Status `📝 Proposed`. Update the service's `index.md`.
6. **Self-review** against the Definition of ready.
7. **Present or proceed.** Gated: write `audit-stage-1.md` and stop. Bypassed: continue, keeping the
   same content under Assumptions & sources.

## Requirements for the output

Header (ID, service, screens, priority, status `📝 Proposed → ✅ Approved → ✅ Implemented`);
Summary; Scope (in/out, out-of-scope items point to their owner or are labelled post-MVP — nothing
is silently added to MVP); Current behaviour; Requirements `R1…` ("The system shall …", exact
values: limits, formats, messages, defaults; business rules stated as requirements); Cases `C1…`
(condition → expected outcome, each referencing the requirements it checks; must cover the main
success path, every business-rule boundary, the primary failure, empty/first-use states);
Non-functional constraints (only those that apply); **Required verification**; Impact (screens,
modules, other requirements, plus the stage 2 / stage 3 skip recommendation with reasons);
Assumptions & sources; Open questions with proposed defaults.

**Required verification** is mandatory: one line per item of what must be proven before the
requirement counts as done (unit tests for the rules, a screenshot test per designed state, iOS
compile, a named device check, a manual check where no test is possible). If the request names
none, default from the change type: logic → unit tests; UI → Roborazzi and the UI audit;
KMP/`commonMain` → iOS compile. Later stages may add, never remove.

## Definition of ready

- [ ] Every behaviour in the request maps to a requirement; nothing extra added unmarked.
- [ ] No conflict with philosophy, PRD constraints or an existing requirement — or it is called out.
- [ ] Owning service and requirement IDs correct; the index is updated.
- [ ] Each requirement is atomic and testable and has at least one case.
- [ ] Required verification is stated (explicitly or defaulted).
- [ ] As-is behaviour verified in the codebase, not assumed from docs.
- [ ] Scope boundaries and out-of-scope pointers are explicit.
- [ ] Assumptions have sources; open questions have proposed defaults.
- [ ] Stage 2 / stage 3 recommendations stated.

If existing requirements and cases already cover the request fully, the output is a **traceability
note** mapping it to those IDs with no change; it is still shown for approval when gated.

## Audit document — `audit-stage-1.md`

Use [`../templates/audit-stage-1.md`](../templates/audit-stage-1.md). Sections in order: request →
interpretation; where it lives; change summary (added/changed/removed/unchanged-but-affected);
the business requirement (summary, scope, requirements, cases, required verification); assumptions
& sources and open questions; impact and stage 2/3 recommendations; decision requested.

On approval: stage row ✅, requirement status `✅ Approved`. On changes: revise, re-run
self-review, present again.
