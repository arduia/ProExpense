---
name: pipeline
description: Run the requirement-to-working-feature pipeline — requirement refinement with a design sample (approved together), design refinement (no approval), technical solution review carrying the final design, implementation, verification, then a manual audit of the working feature — with audit-approval gates the requester can configure or bypass. Use ONLY when the user names this skill (/pipeline) or explicitly asks for the pipeline. Not for ordinary requests, tiny edits or docs-only changes, which use the default 8-step workflow in AGENTS.md.
disable-model-invocation: true
---

# Pipeline — requirement → working feature

An agent-driven process that turns a raw requirement into a verified, working feature in six
stages. **The pipeline is the overall workflow; the default 8-step workflow in `AGENTS.md` is the
engine that carries out its implementation.** Both run in full: no default gate is omitted, each is
attached to the stage where it runs, and a gate is absent only when its stage was legitimately
skipped.

Design reference (rationale, full detail): [`docs/feature_delivery_pipeline.md`](../../../docs/feature_delivery_pipeline.md).
`AGENTS.md` wins any conflict about how code is built, verified, pushed and reported; this skill
governs stage order, documents, approvals and the tracker lifecycle.

```
request ► 1 Requirement + design sample ► 2 Design refinement ► 3 Technical solution ► 4 Implement ⇄ 5 Verify ► 6 Working feature
           [audit: both together]            auto, report ──────►  [audit + design report]   auto        auto        [manual audit] ► cleanup
```

## When to use

Use for a **feature** that warrants a requirement, a design and a review. Do not use for one-line
fixes, tiny edits or docs changes — run the default workflow directly.

## Locations

| Item | Location | Fate |
|------|----------|------|
| Business requirement | `docs/product_requirements/<service>/REQ-<SERVICE>-<n>.md` + the service's `index.md` | **Permanent** |
| Screen designs | the feature's Design canvas (named by title, never linked in the repo); specs `design-system-spec/screens/`, images `design-system-spec/screenshots/screens/` | **Permanent** |
| Technical design | `docs/technical_designs/<service>/TD-<SERVICE>-<n>.md` + the service's `index.md` | **Permanent** |
| Tracker and audit documents | `docs/work/<branch-slug>--<session-id>/` (`status.md`, `implementation.md`, `verification.md`, `audit-*.md`, `design/`) | **Temporary** — deleted at cleanup |

The requirement location is the only place it is defined; change it here if the project picks a
different folder. Templates for every document are in [`templates/`](templates/).

## Start

1. Settle the branch as in default Step 1 (use the branch the user names; one branch per session).
2. Create the tracker: `bash scripts/work-tracker.sh new`. Continue an existing run's folder when
   the same pipeline run is resumed (read it first: `bash scripts/work-tracker.sh show`).
3. Parse the **audit configuration** (below) and record it, with the stage table, in `status.md`
   using [`templates/stage-table.md`](templates/stage-table.md).
4. Run the stages in order. **Read the stage's reference file when you reach the stage**, not
   before.

## Audit configuration

Which gates apply: the audits of stages 1 and 3 and the **manual audit** (final approval) of stage
6. Stage 1's gate approves the **requirement and the design sample together**; stage 2 has no gate —
its final design report is presented with the technical solution at stage 3, whose approval is for
the technical solution (checking the design there is optional).

| In the request | Gates |
|----------------|-------|
| nothing specified, or `audit: all` | 1 (requirement + design sample), 3 (technical solution + final design report) and the manual audit |
| `audit: refinement` (alias `requirement`) / `technical-design` / `final` (comma-separated) | only those |
| `audit: none`, or "bypass all" / "no review" | none |

`audit: design` from older runs means nothing now (stage 2 has no gate); ask once if the requester
seems to expect a separate design approval.

- Read it from the prompt or a header block in the requirement document; the prompt wins.
- Interpret by intent ("I'll review the tech design" = `audit: technical-design`). If truly
  ambiguous, ask once before starting.
- Stages 4 and 5 are never gated. The requester may change the setting mid-run; it applies to stages
  not yet started.

## Stages

| # | Stage | IN → OUT | Reference |
|---|-------|----------|-----------|
| 1 | Requirement & design sample | change request (summary or document) → refined business requirement (full `REQ-`, or summary + amendment for a small change) **and** a refined design sample of every screen to implement, with 2–3 alternative options for a new screen or wider change — approved together | [stage-1-requirement.md](references/stage-1-requirement.md) |
| 2 | Design refinement | approved option → every state, both themes, edge cases, stress variants, annotations (`design-spec-refinement` skill), specs → fetched into the project; **no approval**, the design report goes to stage 3 | [stage-2-screen-design.md](references/stage-2-screen-design.md) |
| 3 | Technical solution review | requirement + refined design → technical design with options, class relationships, database schema, engineering trade-offs; reviewed together with the final design report (optional check) | [stage-3-technical-design.md](references/stage-3-technical-design.md) |
| 4 | Implementation | designs → working code (default workflow) | [stage-4-implementation.md](references/stage-4-implementation.md) |
| 5 | Verification | implementation → proven against requirement | [stage-5-verification.md](references/stage-5-verification.md) |
| 6 | Working feature | green verification → manual audit → cleanup | [stage-6-working-feature.md](references/stage-6-working-feature.md) |

How the default workflow's gates attach to each stage, and the substitutions that apply
("story" → "requirement", the plan is the technical design, …):
[default-workflow-fit.md](references/default-workflow-fit.md). Read it before stage 1 and again
before stage 4.

## Skipping the design and stage 3

Decide per request; the requester can override either way.

| Stage | Skip when | Never skip when |
|-------|-----------|-----------------|
| Stage 1 design sample + stage 2 (together) | no UI/UX impact (logic, data, build, config, docs, invisible refactor) | the change touches a Compose screen, layout, navigation, user-visible state or a design-system component |
| 3 Technical solution | **small and self-contained** (obvious change surface, one module, no side effects outside it) **and no UI/UX impact** — with UI/UX impact a small change gets a light stage 3 review instead, so the final design is always seen before code | any of: new or changed repository contract or public API with other callers; data model, storage or migration change; new module, dependency or `expect`/`actual` seam; behaviour shared across screens or features; money, currency or security handling |

Before skipping stage 3, search for callers and consumers of every symbol being changed; if anything
outside the touched module depends on it, it is not small. When in doubt, do the technical design.
A skipped stage has no artifact and no gate (even if listed in `audit:`), is recorded `⏭️ skipped`
with the reason, and its attached default-workflow gates are `⏭️ pipeline stage skipped` — **not
checked**. Stages 1, 4, 5 and 6 are never skipped (stage 1 without UI/UX impact is requirement-only). If implementation shows the change was not small
or did touch UI, stop, run the skipped stage, and apply the audit configuration to it.

## Gates and bypass

**At a gated stage:** write the stage's audit document (`templates/audit-stage-N.md`) into the
session folder, commit and **push** it (docs-only commits are safe to push), set the stage row in
`status.md` to `⏸ awaiting approval`, **publish the review artifact** (below), and end the turn with
a short **pipeline status** — the stage table, the pending decision, the review artifact's link and
the Design canvas link — not the full Workflow status block. Approval → ✅ with the approval
reference, **delete the review artifact**, next stage. Changes requested → revise, re-commit,
rebuild and republish, present again.

**Review artifact — presentation only** (the same method as the PR review report, AGENTS.md
Step 7.2). The requester reviews a gate from one private Claude artifact page:

1. Build it: `python3 scripts/pipeline-review.py` (session folder defaults to the branch's latest;
   `--session docs/work/<folder>` to choose). It renders every audit document of the run as a tab,
   the current gate open first, with the design images it embeds, into
   `build/pipeline-reviews/<branch-slug>/` (gitignored). It fails on a missing or remote image or a
   claude.ai link in a committed document — fix the documents, never the output.
2. Publish with the claude-artifacts tools, one artifact per run, titled as the script prints
   (`Pipeline review — <REQ-ID> <branch>`): look it up with `list_artifacts` (`query` = the title);
   none → `publish_files` with no slug, that `title`, `icon` = `checklist`, and the files the script
   lists (`index.html` and each `design/…` image); found → republish with its `slug`,
   `base_version` from `get_artifact`, the same files, `mode: "replace"`.
3. Give its URL in the session message, beside the Design canvas link. Neither link is committed.
4. **After approval, delete it** with `delete_artifact`. It only presents the gate: the permanent
   record is the committed requirement, the screen specs and images, the technical design and the
   audit document, and the **Design canvas is kept** — it is the design source for the next stages.
   The next gate publishes a fresh review artifact.

The artifact tools (publish, read, delete) are pre-approved in `.claude/settings.json`. An agent
without them (e.g. Cursor) builds the folder, tells the requester to open its `index.html` locally,
and leaves publishing to a Claude Code session.

**At a bypassed stage:** run the same process, produce the same artifact, skip only the pause. Fill
gaps in this order: `docs/project_philosophy.md` and `AGENTS.md` → PRD → existing requirements and
technical designs (same service first) → `design-system-spec/` and the Blue Banking canvas →
existing code → prior `docs/work/` folders. Record every inference under **Assumptions & sources**
in that stage's artifact; later audit documents repeat those assumptions so a reviewer can send the
work back. Do not ask the requester what the project can answer.

**Hard blockers** stop the run even under `audit: none`: the request conflicts with a "never
violate" product constraint, contradicts an approved requirement, or has no answer in any source
and a wrong guess would be costly to reverse (data model, security, money handling).

**Loop-back:** if a later stage finds an earlier artifact wrong or incomplete, update that artifact
first, mark the stage `🔁 reopened`, and re-request approval only if that stage is gated. The 4 ⇄ 5
fix loop is routine and is **not** a loop-back.

## Implementation ⇄ verification loop

Stage 5 returns each finding to stage 4 as a fix item (what failed, evidence, requirement or case
ID); stage 4 fixes it test-first; stage 5 re-runs the affected checks. The **same failure gets at
most 5 rounds**. On the fifth failed round: mark it `🚧 escalated` in `verification.md` with the
attempts and evidence, stop working on that finding, **continue everything that does not depend on
it**, and **ask the requester for a suggestion** (a direction, a constraint change, or a waiver).
Their reply restarts that finding with its counter reset. If the escalated finding blocks all other
progress, stop and wait. This applies under `audit: none` too.

## Required verification

Every business requirement states a short **Required verification** list: what must be proven before
it counts as done. It defaults from the change type (default Step 6 table) when the request names
none. Later stages may add checks, never remove one. Stage 5 must prove every item; stage 6 cannot
start until every item is ✅ or an escalated item is explicitly waived by the requester.

## Hard rules

- Never skip a default-workflow gate that applies; a failing gate is fixed, not skipped.
- Never self-approve a gate or the manual audit. Never open a PR unless the user asks.
- Record results actually observed; a gate is ✅ only with evidence beside it.
- Nothing secret or personal in any document; the repository is public.
- Keep the tracker accurate at every checkpoint, in the same commit as the work it describes.
