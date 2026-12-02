# Feature Delivery Pipeline — Requirement → Working Feature

> **Status: DRAFT proposal.** Not yet adopted. `AGENTS.md` and the existing 8-step gate system are
> unchanged; this document defines the automated pipeline that would sit on top of them.
> Precedence, if adopted: `AGENTS.md` > this document > skills.

An agent-driven pipeline that turns a short description or a document into a working, verified
feature. It has six stages. Stages 1–3 can each carry a human **audit → approval** gate, stages 4–5
are always automatic, and stage 6 ends with a **final approval** of the working feature, after
which the working tracking is deleted. Stages 2 and 3 are **skippable** when the change does not need them (§2.1).

```
 request ──► 1 Refine ──► 2 Design ──► 3 Tech design ──► 4 Implement ──► 5 Verify ──► 6 Working feature
              [audit]      [audit]       [audit]            auto           auto        [final approval]
                                                                                           └► cleanup
```

---

## 1. Stages

| # | Stage | Input | Output (committed on the working branch) | Gate |
|---|-------|-------|------------------------------------------|------|
| 1 | **Requirement refinement** | Short description or document | `docs/user_stories/<service>/US-<SERVICE>-<n>.md` (from `TEMPLATE.md`) + the service's `user-stories.md` index entry | audit → approval |
| 2 | **Screen design** | Approved stories | `design-system-spec/screens/<id>-<name>.md` + rendered mockup PNGs (canvas render, `scripts/canvas-render/`) | audit → approval |
| 3 | **Technical design** | Stories + screen design | `technical-design.md` in the session folder (see §5) | audit → approval |
| 4 | **Implementation** | Technical design + screen design | Code, `@Preview`s, tests, Roborazzi baselines | auto |
| 5 | **Verification** | Implementation + stories | `verification.md` in the session folder (see §6) | auto |
| 6 | **Working feature** | Green verification | Pushed branch, durable docs updated, then tracking deleted (§5.1) | final approval → auto cleanup |

Stages are strictly ordered. A stage never starts before the previous stage's artifact exists and,
if gated, is approved. A skipped stage (§2.1) counts as complete.

### Stage 1 — Requirement refinement
- Locate the owning service via `docs/user_stories/README.md`; extend an existing story or create a
  new one from `TEMPLATE.md`.
- Every story: ID, priority, persona, As/Want/So, in/out of scope, numbered **Given/When/Then**
  scenarios, functional and non-functional requirements, business rules, assumptions, risks.
- Check against `docs/project_philosophy.md` (Decision Framework) and the PRD's "never violate"
  constraints. Out-of-MVP-scope work is labelled Phase 2, not silently added.
- Done when: every behaviour in the request maps to a scenario or requirement, and open questions
  are either answered or recorded under Assumptions.

### Stage 2 — Screen design
- **Skipped when the change has no UI/UX impact** (§2.1).
- Derive screens and states from the story scenarios (one state per distinct scenario outcome:
  default, empty, loading, error, validation).
- Source of truth for visuals is the Blue Banking canvas and `design-system-spec/tokens.md`; reuse
  `ui/design/` components before inventing new ones.
- Produce the screen spec markdown and rendered mockup PNGs for every state, saved under
  `design-system-spec/screenshots/screens/`.
- Run the `compose-product-auditor` skill in planning mode and record its verdict.
- Done when: every story scenario with UI has a mockup state, and tokens/components are named.

### Stage 3 — Technical design
- **Purpose: have the solution designed and reviewed before coding, so side effects are caught
  early.** Skipped only for small, self-contained changes (§2.1).
- Map the stories and screens onto the architecture: modules touched, `feature:*` repository
  contracts (KMP `commonMain`), `core:*` changes, platform seams (`expect`/`actual`), ViewModel and
  state shape, navigation.
- Respect the dependency rules (`feature:*` never depends on another `feature:*`) and the iOS
  compatibility rules.
- Specify data model/migrations, error handling (`Result<T>`), and the test plan (each scenario →
  test type and location).
- Record risks and alternatives considered, with the chosen option.
- Done when: an implementer could build it without further design decisions.

### Stage 4 — Implementation (auto)
- Follow the technical design in dependency order; tests first for logic.
- Existing mechanics apply: Steps 2.1, 4, 5 of the 8-step system, `kotlin-lint-style`, `@Preview` on
  every UI composable file, commit at logical checkpoints with `status.md` updated.
- A deviation from the technical design is recorded in `implementation.md` with the reason; a
  deviation that changes a contract or story re-opens that stage (see §4).

### Stage 5 — Verification (auto)
- Verify against the **requirements**, not just the code: every story scenario has a passing test or
  a documented manual check (Step 4.5 audit).
- Run `./gradlew verifyAll`; for UI, `verifyRoborazziDevDebug`, the canvas render-and-compare
  (Step 3.1), and the `compose-product-auditor` post-implementation pass.
- Findings are fixed and re-verified, not deferred.
- Output is `verification.md` (§6).

### Stage 6 — Working feature (final approval, then cleanup)
1. **Prepare:** push the branch (never open a PR unless asked), promote durable knowledge (§5.1),
   and write the final summary: stories delivered, what changed, verification evidence, deviations.
2. **Final approval (gate):** set the stage to `⏸ awaiting approval` and end the turn with the
   summary. The requester approves the working feature, or requests changes (loop-back to the
   affected stage, §4).
3. **Cleanup (auto, after approval):** delete the session tracking folder in a final commit and
   push (§5.1). The Workflow status block is reported in the final message, copied from
   `status.md` before deletion.

If final approval is bypassed (`audit: none`), steps 2 is skipped and cleanup runs right after
verification is green.

---

## 2. Audit configuration

Each request carries an **audit configuration** saying which of stages 1–3 are gated.

| Value in the request | Gated stages |
|----------------------|--------------|
| `audit: all` (default when unspecified) | 1, 2, 3 and the final approval |
| `audit: refinement` / `design` / `technical-design` / `final` | only the named stage(s); comma-separate to combine |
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

### 2.1 Skipping stages 2 and 3

The agent decides, from the request and a quick look at the code, whether each stage applies. The
requester can override either way ("skip the design", "do a technical design").

| Stage | Skip when | Do **not** skip when |
|-------|-----------|----------------------|
| 2 Screen design | No UI/UX impact: pure logic, data, build, config, docs, or a refactor with no visible change | The change touches a Compose screen, layout, navigation flow, state shown to the user, or a design-system component |
| 3 Technical design | **Small and self-contained**: the whole change surface is obvious, stays inside one module, and has no side effects outside it | Any of: new or changed repository contract or public API with other callers; data model, storage or migration change; a new module, dependency or `expect`/`actual` seam; behaviour shared by several screens or features; money, currency or security handling |

Side-effect check before skipping stage 3: search for callers/consumers of every symbol being
changed. If anything outside the touched module depends on it, the change is not small. When in
doubt, do the technical design, because its purpose is to prevent side effects.

Rules:
- A skipped stage produces no artifact and has **no gate**, even if the audit configuration lists
  it. The skip and its reason are recorded in `status.md` (state `⏭️ skipped`).
- Stage 1 always runs, at minimum as the Step 4.5 check that the change is covered by a story.
- If implementation shows the change was not small or did touch UI, the agent stops, runs the
  skipped stage, and applies the audit configuration to it (loop-back, §4) before continuing.
- Stages 4–6 are never skipped.

---

## 3. Bypassed (un-audited) stages

A stage without a gate **still runs and still produces its artifact**; only the pause is removed.
(This is different from a *skipped* stage, which does not apply to the change at all — §2.1.)
The goal is that, when the pipeline reaches a gated stage, everything upstream is complete and
consistent.

Gap-filling order when the request lacks information:

1. `docs/project_philosophy.md` and `AGENTS.md`
2. PRD (`docs/finance_tracker_product.md`)
3. Existing stories in `docs/user_stories/` (same service first, then neighbouring services)
4. `design-system-spec/` and the Blue Banking canvas
5. Existing code and patterns in the touched modules
6. Prior session folders in `docs/work/` for the same feature area

Rules:
- Every inferred decision is written to an **Assumptions & sources** section of that stage's
  artifact: what was assumed, and which source justified it.
- The agent does not ask the requester about things it can find in the project.
- The agent stops and reports (even under `audit: none`) only for a **hard blocker**: the request
  conflicts with a "never violate" product constraint, contradicts an approved story, or has no
  answer in any source and a wrong guess would be costly to reverse (data model, security, money
  handling).
- A reviewer at a later gate can send the work back to an earlier un-audited stage (§4).

---

## 4. Gate protocol and loop-back

**At a gated stage:**
1. Commit the artifact on the working branch.
2. Set the stage's row in `status.md` to `⏸ awaiting approval` with the artifact path.
3. End the turn with a short review summary: what was produced, key decisions, assumptions, open
   questions.
4. Approval from the requester → row becomes ✅ with the approval reference; the next stage starts.
   Changes requested → revise, re-commit, present again.

**Loop-back:** if a later stage finds that an earlier artifact is wrong or incomplete (a scenario
cannot be built as designed, a mockup state is missing), the agent updates the earlier artifact
first, marks that stage `🔁 reopened`, and re-requests approval only if that stage is gated.

**Resume:** all state lives in `status.md`, so a new session continues from the first stage that is
not ✅ (`bash scripts/work-tracker.sh show`). Once the tracking is deleted at cleanup, the feature
is closed and there is nothing to resume.

---

## 5. Stage artifacts

**`technical-design.md`** (session folder) contains:

| Section | Content |
|---------|---------|
| Scope | Stories and screens covered, with IDs |
| Module impact | Modules/files added or changed, dependency order |
| Contracts | Repository interfaces, domain models, `Result` usage |
| Data | Storage model, migrations, amount/currency handling |
| UI architecture | Route vs content composables, ViewModel state, navigation |
| Platform seams | `expect`/`actual`, iOS impact |
| Test plan | Scenario → test type → location |
| Risks & alternatives | Options considered and why one was chosen |
| Assumptions & sources | Inferred decisions and where they came from |

**Stories and screen specs** follow `docs/user_stories/TEMPLATE.md` and the existing
`design-system-spec/screens/` format; each also carries an Assumptions & sources section when the
stage was un-audited.

### 5.1 Durable documents vs. tracking

The purpose of the pipeline is a documented, structured path from requirement to working feature.
Only the durable documents describe the feature afterwards; the tracking exists to run the
process and is removed once the feature is approved.

| Kept (permanent) | Deleted at cleanup (tracking) |
|------------------|-------------------------------|
| User stories in `docs/user_stories/` — status set to ✅ Implemented, scenarios final | `docs/work/<branch-slug>--<session-id>/status.md` |
| Screen specs and mockup PNGs in `design-system-spec/` | `implementation.md` |
| Code, tests, `@Preview`s, Roborazzi baselines | `technical-design.md` |
| Final summary in the closing commit message / final message | `verification.md` |

Before deleting, the agent checks that nothing durable lives only in the tracking: story
scenarios and screen specs reflect what was actually built, and decisions future contributors
need are in code comments (only where non-obvious), the story's Business Rules, or
`docs/module_structure.md`.

---

## 6. Verification report

`verification.md` (session folder):

| Section | Content |
|---------|---------|
| Scenario matrix | Story scenario → test/manual check → result |
| Commands | Each command run and its outcome (`verifyAll`, Roborazzi, iOS compat) |
| UI audits | `compose-product-auditor` verdict; canvas render-and-compare result |
| Deviations | Differences from the technical design and why |
| Findings | Issues found, fix commit, re-verification evidence |

The feature is "working" only when every in-scope scenario is ✅ with evidence. The report is
deleted with the tracking at cleanup (§5.1); the evidence is summarised in the final message.

---

## 7. `status.md` gate table (proposed)

One row per stage, plus the existing 8-step rows beneath it:

| Stage | Gated? | State | Evidence |
|-------|--------|-------|----------|
| 1 Refinement | yes/no | ⬜ pending · 🔄 in progress · ⏸ awaiting approval · ✅ done · ⏭️ skipped (reason) · 🔁 reopened · ❌ blocked | artifact path, approval ref |
| 2 Screen design | … | … | … |
| 3 Technical design | … | … | … |
| 4 Implementation | no | … | commit SHAs |
| 5 Verification | no | … | `verification.md`, commands |
| 6 Working feature | yes/no (final approval) | … | `origin/<branch>` @ SHA, approval ref, cleanup commit |

---

## 8. Mapping to the existing 8-step gates

| Pipeline stage | Existing steps it uses |
|----------------|------------------------|
| 1 Refinement | 1 (scope), 4.5 (story created/updated first) |
| 2 Screen design | 2.1 (spec skill), 3 (UX lens, auditor planning pass), 3.1 (canvas render) |
| 3 Technical design | 2 (explore), 2.5 (external APIs), 3 (plan) |
| 4 Implementation | 2.25 (toolchain), 4 (tests first), 5 (implement) |
| 5 Verification | 4.5 (audit), 6 (verify, UI gate, auditor post-pass) |
| 6 Working feature | 7 (push), 7.5 (close-out), 8 (retrospective if triggered) |

---

## 9. Open items

- Where the pipeline is declared for agents (AGENTS.md section, slash command, skill).
- Whether `work-tracker.sh` gains per-stage rows and the `⏸ awaiting approval` state.
- Mockup tooling for stage 2 beyond the canvas render (e.g. Figma).
- Default audit configuration when none is given (this draft assumes `audit: all`).
- Whether `technical-design.md` should be promoted to a permanent doc for large changes (this
  draft deletes it with the tracking, since the stories and screen specs are the durable record).
- Conflict to resolve on adoption: `AGENTS.md` (Step 7.5) and `docs/work/README.md` say session
  folders are kept after merge and require `state: done` pushed; both would need amending to
  allow deletion after final approval.
