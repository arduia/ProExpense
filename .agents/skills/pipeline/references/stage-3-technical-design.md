# Stage 3 — Technical solution and mockup review

**Goal:** turn the approved requirement and the refined design into a technical solution that fits
the codebase, compare it with realistic alternatives, and have it reviewed **before any code is
written** — engineering alignment on the planned design, the class relationships, the database
schema and every decision that needs an engineering trade-off — so side effects and costly rework
are caught at design time. The review also carries stage 2's **refined mockups**; the approval
covers the technical solution **and** the mockups, which stage 4 then details (stress variants, edge
cases, annotations) before implementation.

| | |
|---|---|
| **IN** | The approved requirement and, if the change has UI/UX impact, the mockups refined in stage 2 |
| **OUT** | Permanent technical design `docs/technical_designs/<service>/TD-<SERVICE>-<n>.md` (options, recommendation, class relationships, database schema, engineering trade-offs, impact) + the service's `index.md`; `audit-stage-3.md` (technical solution + mockups) when gated |
| **Gate** | audit → approval of the technical solution and the mockups, unless bypassed. **Skippable** only for a small, self-contained change **with no UI/UX impact**; with UI/UX impact a small change gets a **light** review instead (below). |
| **Default gates attached** | Step 2 (explore), Step 2.5 (external APIs), Step 3 (the implementation plan) |

## Process

1. **Applicability.** Apply the skip rules in `SKILL.md`, including the caller search. No UI/UX
   impact and small → record `⏭️ skipped` with the reason. UI/UX impact and small → a **light
   review**: a short technical note (files and classes touched, the class relationships that change,
   schema "none" unless it changes, trade-offs if any, build and test plan) instead of options for
   every decision, presented with the mockups. Otherwise the full process below.
2. **Keep a research log from the start.** While doing steps 2–5 write down, as you go, each source
   actually opened (project rules, code paths, neighbouring screens, caller searches, earlier
   documents, outside docs with versions), what it showed and what it changed in the plan, plus
   anything that could not be found or confirmed. The log goes into the technical design ("Assumptions & sources"), not the audit page,
   so it is written from what was really read — never reconstructed from memory.
2a. **Digest the inputs.** List every requirement, case and screen state to build, with IDs, and what
   each forces technically: data, validation, limits (max amount 999,999,999.99, amounts ×100),
   currency, offline behaviour, navigation, performance, platform behaviour.
3. **Map the current code.** Read actual code, not docs alone: existing technical designs for the
   area, modules, repository contracts, domain models, storage entities and migrations, ViewModels,
   navigation, DI wiring, tests. Record the as-is structure with file paths.
4. **Impact and side-effect analysis.** For every symbol, contract, table, string resource, route or
   design-system component that will change, search all callers and consumers. List everything
   affected outside the touched module and the behaviour that must not regress. This is the core
   output of the stage.
4a. **External interactions.** Check every surface outside the app binary and record what the change
   adds, changes or removes there: database schema, shared preferences and keys, files on the device,
   export/import format, network API (endpoint, request, response), push messages, Android system and
   other apps (permissions, intents, links, widget, notifications). For each touched one state the
   direction (app writes/sends, reads/receives) and what happens to existing installs and data:
   **safe** (existing data keeps working as it is), **migration** (it works after a tested conversion;
   that an older app cannot open the newer database is normal, said in the note) or **breaking**
   (existing data or backups are lost or unreadable, another phone still on the older version fails, or
   the server or other app stops understanding us). Read the code for
   each surface; "not touched" is a checked answer, not a default. Update it when the chosen solution
   (step 6) changes the answer.
5. **Name the challenges, then generate solutions.** First list the technical challenges the approved
   requirements create (a data rule, storage, motion, algorithm, entity or state problem) and why each is
   hard in this project. Then, for each challenge, **two or three realistic solutions at most** (module placement, contract shape, data model, state management, offline handling, reuse vs new
   component, animation or algorithm approach) (module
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
6a. **Cover-check.** List every requirement, case, screen state and limit in plain words and map each
   to how the chosen solution handles it and where; anything unmapped is either added to the design or
   stated as "not covered" with the reason. Score every option on the same criteria (the table above)
   so the weighing is behind the options table, not just the winner.
7. **Detail the chosen solution** so an implementer needs no further design decisions, including:
   - **Class relationships** — a Mermaid `classDiagram` of the classes, interfaces and composables
     added or changed and their neighbours (ViewModel → repository contract → implementation →
     DAO/storage; domain models; UI state), marking new vs changed vs existing;
   - **Database schema** — a Mermaid `erDiagram` of the entities touched, a table of every column
     added, changed or removed (type, nullability, default, index, key), the migration (version,
     steps, backfill, downgrade/compatibility) and how amounts (×100) and currencies are stored —
     or "no schema change" with the reason;
   - **Navigation stack** — a table of every screen touched: entry point, on-screen back target,
     system back target (must match), which composable owns each `BackHandler` and the order they
     are composed in (the last enabled one wins; an overlay composed later beats a tab), what the
     PIN lock does, and the tab → Home → exit rule — checked against the neighbouring flows;
   - **Shared components** — a table of every UI role in the feature: the `ui/design/` component
     reused, a component to **extract** (a pattern about to exist twice) or a **new** one with why
     nothing fits, and every screen that will use it, so one change lands everywhere;
   - **State matrix** (UI/UX impact) — a table of every state each touched screen can show with the
     exact condition that produces it (from the UI state model, e.g. `isLoading`, `days`, the
     active filter), and a table of every transition: before, trigger, allowed while settling,
     after, **forbidden intermediate states**, and the test that will prove it. State how the
     state model rules out the forbidden states — e.g. keep the
     previous result until the new one arrives, or derive "empty" from a settled result rather than
     from an empty list that is also the loading value;
   - **UX description** (UI/UX impact) — the detailed interaction in plain words, so the requester
     approves how it behaves before it is built: goal and entry points; a table of every action
     (where, what happens, feedback — visual, haptic, announcement — and whether it is reversible);
     the **inert areas** that must not react to taps or drags (broad surfaces never change data by
     accident: selection, deletion and reorder go through a named control); touch targets; states
     and limits; non-gesture alternatives; back and exit; and an accidental-action check per action
     (the worst a stray tap or drag can do, and the guard). Shown in the UI/UX Design Audit (`audit-stage-3-design.md`), beside each screen's design;
   - **Engineering trade-offs** — one row per decision that needs alignment (state ownership,
     contract shape, sync vs async, caching, denormalisation, migration strategy, reuse vs new
     component, …): the options, what each costs, the recommendation and why.
8. **Plan the build** in dependency order (contracts and domain → storage → repository → ViewModel →
   UI → wiring), and write the test plan mapping every requirement, case and Required verification
   item to a test type and location.
9. **Self-review** against the Definition of ready.
10. **Present or proceed.** Gated: write the two stage 3 pages — `audit-stage-3.md` (Technical
    Solution Audit) and `audit-stage-3-design.md` (UI/UX Design Audit: the stage 2 mockups, deviations
    first), both kept local, one approval for both — commit and push the technical design, publish the review artifact
    (`SKILL.md`, "Review artifact"), and stop. Bypassed: continue with the recommended option,
    keeping alternatives and reasoning in the technical design.

## Requirements for the output

The technical design document (from [`../templates/technical-design.md`](../templates/technical-design.md))
has a header (ID, service, requirement IDs and screens covered, status `📝 Proposed → ✅ Approved →
✅ Implemented`) and: Scope; **External interactions** (every surface, untouched ones included); Current state (file paths); Options (each with pros/cons and the
criteria comparison, the recommended one and why, one-line reasons for rejected ones); Chosen design
(module impact, contracts, **UX description**, **class relationships**, **database schema** and migration, where each
business rule lives, UI architecture, platform seams and iOS, errors and edge handling, security and
privacy); **Engineering trade-offs**; Impact analysis (every
caller or consumer affected, behaviour that must not regress, how each is protected); Build plan;
Test plan (covers **every item of the requirement's Required verification**, one navigation test
per row of the navigation table and one measure-the-same check per shared role); Risks and
mitigations; Assumptions & sources; Open questions with defaults. Every open question's default is
the agent's recommendation: approving the review approves the defaults, and after approval the
agent applies them without asking (`SKILL.md`, "No interruptions after stage 3").

## Definition of ready

- [ ] Every requirement, case and designed state is covered by the design and the test plan.
- [ ] The research (sources opened, what each changed, what could not be confirmed) and the cover-check (every need mapped, gaps stated) are recorded in the technical design, and their outcome shows in the audit's description, key points and options — without a section describing the process.
- [ ] The external interaction diagram opens the audit; every surface was checked in the code and is
      shown as changed (with before → after and its effect on existing installs) or not touched, and
      it agrees with the database schema, contracts and privacy sections.
- [ ] Every technical challenge has two or three solutions (no more), or the reason there is only one is stated.
- [ ] The engineering report covers schema, code relationships, data storage, APIs and integration, each with how a future change is absorbed.
- [ ] The recommendation is justified against the criteria.
- [ ] The impact analysis comes from an actual caller/consumer search, not memory.
- [ ] Respects dependency rules, iOS compatibility rules and Product Guards (amount limit, privacy,
      no unnecessary network).
- [ ] Data changes include migration and compatibility handling.
- [ ] The class diagram covers every class added or changed and its direct neighbours.
- [ ] The navigation table covers every screen touched; on-screen and system back agree; handler
      ownership and order are stated.
- [ ] The shared-component table covers every UI role; repeats are extracted, not copied.
- [ ] With UI/UX impact, the state matrix covers every state with its condition and every
      transition with its forbidden intermediate states and the test that proves it.
- [ ] With UI/UX impact, the UX description covers every action, the inert areas, the states and
      limits, the non-gesture alternatives and the accidental-action check.
- [ ] The database schema lists every column change and its migration — or states "no schema change".
- [ ] Every decision that needs an engineering trade-off has its options, costs and recommendation.
- [ ] With UI/UX impact, the stage 2 mockups and report are attached (deviations first).
- [ ] The build plan is in dependency order and each step is verifiable.
- [ ] No scope beyond the approved requirement.
- [ ] Assumptions sourced; open questions have defaults.

## Audit documents — `audit-stage-3.md` and `audit-stage-3-design.md`

Two pages, **one approval**: the agent prepares both, publishes them together and the run continues on
a single `approved`.

- **Technical Solution Audit** — [`../templates/audit-stage-3.md`](../templates/audit-stage-3.md): a
  concise page for the approach, the options and the trade-offs. **No document codes in the body**
  (no `REQ`/`R`/`C`/`US`/`TD` IDs); the technical design document is linked once and carries the detail
  (class relationships, schema tables, trade-off rows, test plan). Order: **external interactions** (an SVG drawn **inside the audit document** by `python3 scripts/interaction-graph.py --embed audit-stage-3.md` from a spec comment — the app on the left, a card for each outside surface the change touches with what is added, changed or removed, the direction, and safe / needs migration / breaking for existing users, then the surfaces not touched; always first, also in a light review and when nothing outside changes; a filled-in example is [`../examples/audit-stage-3.sample.md`](../examples/audit-stage-3.sample.md)); description; **technical challenges** (what makes the approved requirements hard to build here); **available solutions and recommendation** per challenge (two or three at most — data saving, animation, algorithm, entity, state — each with the idea, good, watch out, fit with the project, size, the recommended one and why it suits the project and its goal); **engineering report** (database schema, code relationships, data storage, APIs and contracts, integration — each with the design and how a future update or change is absorbed); what it touches; other things to know (privacy and security, risks, how we will check it, what cannot be checked in-session, assumptions); open questions with proposed answers. A section with nothing to say is dropped.
- **UI/UX Design Audit** — [`../templates/audit-stage-3-design.md`](../templates/audit-stage-3-design.md):
  the product design for a non-technical reader. It opens with the **screen navigation graph** (an SVG drawn **inside the audit document** by `python3 scripts/nav-graph.py --embed audit-stage-3-design.md` from a spec comment — tall rectangles for screens, short ones stacked below the screen that opens them for sheets and dialogs, aligned on a grid — plus an edge table: the new or updated screens, dialogs and sheets, and the screens one step away that open them or that they open — drawn from the real navigation code, with root rule, PIN lock and deep links; a filled-in example is [`../examples/audit-stage-3-design.sample.md`](../examples/audit-stage-3-design.sample.md)); then what changed from the approved sample (a line each); then **one block
  per new or updated screen**: its mockups in every state, both themes, with right beside them when each
  state shows, the **Final design** table (the exact form of every element, which becomes the design contract), and every action on that screen — where it leads, what shows while it settles, motion and
  feedback, what it affects (back stack, state kept or reset, other screens), what must never show, and
  whether it can be undone — so each outcome is read with its design (the **UX description** lives
  there); alternatives; other things to know (navigation notes, new components, auditor verdict, open questions). No document codes in the body; the screen specs and design report carry the detail. Stress
  variants, edge cases and annotations are not here — stage 4 adds them after approval. It ends with
  the **decision requested** for both pages — together with the model to use for implementation (no
  separate pause follows) — *approve the technical solution and the UI/UX design*, *approve a
  different option*, or *changes requested* (on either page).

On approval: stage row ✅ with the chosen option and approval reference, the review artifact and
both audit documents kept until cleanup; **the approved technical design is the plan** for implementation and the approved mockups
are what stage 4 details. A mockup change requested in the review is made in stage 2 and presented
again; a requirement change loops back to stage 1.
