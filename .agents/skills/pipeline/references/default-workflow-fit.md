# How the pipeline and the default workflow fit together

The pipeline decides *what is built and when it is approved*. The default 8-step workflow
(`AGENTS.md`) decides *how the work is done*. **Both run in full.** The default workflow's gates are
not omitted; each is attached to the pipeline stage where it runs and is checked there. A stage's
artifact or command output is the evidence recorded in `status.md`.

## Where each default gate runs

| Default step | Runs in stage | If that stage is skipped |
|--------------|---------------|--------------------------|
| 1 Scope, branch, tracker | 1 Requirement & design sample | stage 1 is never skipped |
| 3 Plan — Product UX lens | 1 Requirement & design sample (applied to the sample) | ⏭️ not checked (no UI/UX impact) |
| 2.1 Spec skill (UI) — spec drafted in stage 2, annotations added in stage 4, skill read before building | 2 Mockup refinement and 4 Design detail (read again in stage 5) | ⏭️ not checked |
| 3 Plan — `compose-product-auditor` planning pass | 2 Mockup refinement (on the states) and 4 Design detail (on the stress variants) | ⏭️ not checked |
| 2 Explore the codebase | 3 Technical solution & mockup review | ⏭️ not checked |
| 2.5 Confirm external APIs | 3 Technical solution & mockup review | ⏭️ not checked |
| 3 Plan — the implementation plan | 3 Technical solution & mockup review | ⏭️ not checked |
| 2.25 Toolchain, 4 Tests first, 5 Implement | 5 Implementation | never skipped |
| 3.1 Canvas compare, 4.5 Requirement audit, 6 Verify (incl. the UI change gate) | 6 Verification | never skipped |
| 7 Push, 7.2 PR review report, 7.5 Close-out, 8 Retrospective | 7 Working feature | never skipped |

Step 3 has three parts: the Product UX lens belongs to stage 1 (the design sample), the auditor
pass to stages 2 and 4, the implementation plan to stage 3; each is skipped only with its own stage.

A skipped stage's gates are marked `⏭️ pipeline stage skipped` in `status.md` and no check is run
for them (the tracker rule: mark a gate that does not apply ⏭️ with a reason, never delete the row).
The skip itself is allowed only under the skip rules in `SKILL.md`, including the caller search.

## Substitutions inside a pipeline run

Read the default workflow's wording with these substitutions:

| Default workflow says | In a pipeline run, read |
|-----------------------|-------------------------|
| "user story", `US-<…>`, "PRD/Story audit" | "business requirement", `REQ-<…>`, **Requirement audit** (including the Required verification) |
| Plan approved in plan mode and recorded in `implementation.md` | The plan is the **approved technical design**; stage 3's audit approval is the plan approval. `implementation.md` logs progress and deviations only |
| After plan approval, pause to choose the model | No pause: the model is asked **inside the stage 3 approval message** (or the last audited gate before implementation); no answer means the current model continues. From approval to the manual audit nothing pauses the run |
| Session tracker (local, never committed) | The tracker is **temporary**: deleted locally at stage 7 cleanup |
| Step 6 "verify once before push" | Within the 5 ⇄ 6 loop, rounds re-run only the affected checks; the **full gate runs once** when no finding remains, before the push |

## Push, interim status, close-out

- **Push:** the permanent documents of a gate (requirement, specs, technical design) are pushed at
  that gate; the tracker and audit documents are never committed. Code follows default Step 7: after
  Step 6 is green, never UI changes before screenshot verification passes. Stage 5 work is
  committed locally during the 5 ⇄ 6 loop and pushed as soon as the first fully green verification
  allows.
- **Interim status:** a turn that ends at a gate or an escalation reports a short pipeline status
  (stage table, pending decision). The full Workflow status block is reserved for the final
  message.
- **Close-out block:** default Step 7.5's block gains two lines, copied from `status.md` before it
  is deleted:

```markdown
- Delivery pipeline: S1 ✅ approved · S2 ⏭️ skipped (no UI impact) · S3 ✅ approved · S4 ⏭️ skipped (no UI impact) · S5⇄S6 ✅ <n> round(s) · S7 ✅ manual audit approved
- Required verification: ✅ <n>/<n> items proven (see requirement <REQ-ID>)
- Agent decisions: <n> taken without asking — D1 <one line + why> · D2 … (full table in the manual audit) | — none
```

The final message ends with the status block, which carries the links (AGENTS.md Step 7.5): the PR
review report, the PR and the other documents published in the run (a **Documents** line). At a
gate or manual-audit turn the same block carries the review artifact, the Design canvas and the
audit document.

The "PRD/Story audit" line becomes **Requirement audit**, citing `REQ-` IDs. The default block's
**PR review report** line (Step 7.2) stays as is: the review report is built and published in stage
7, after the push and before the manual audit, so the requester can audit from it — titled
`PR review — <branch> (no PR yet)`, as PRs are opened by hand — and rebuilt and republished after
any fix from the manual audit and after cleanup, so the final block reports the
report as it matches the pushed branch.

- **Notes file:** `docs/pr-reviews/<branch-slug>.json` is a permanent, committed record and is
  **not** deleted with the tracker at stage 7 cleanup.

## Tracker

The tracker keeps both layers: the seven **stage rows** (outer, from `templates/stage-table.md`) and
the default workflow's **step rows** (inner, from `docs/work/_templates/status.md`). Both tables
live in `status.md`; skipped steps stay as `⏭️` rows with a reason.

## Precedence

The pipeline governs the order, documents, approvals and tracker lifecycle. `AGENTS.md` governs how
code is built, verified, pushed and reported, and wins any conflict about those mechanics. The
pipeline can add checks (Required verification, the manual audit) but never lowers a default gate
that applies.
