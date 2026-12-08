---
name: brainstorm
description: Run the feature brainstorming workflow — initial idea → 1 requirement understanding → 2 available options → 3 selected option details → 4 final approval — for a product idea, a technical solution or both combined, with a review page per stage and the final solution kept as a Claude artifact paired with the project and branch. Ends at the final solution; builds nothing unless the requester names the pipeline in the final approval. Use ONLY when the user names this skill (/brainstorm) or explicitly asks to brainstorm a feature with this workflow.
disable-model-invocation: true
---

# Brainstorm — idea → final solution

A step-by-step, multi-round workflow that turns a raw idea into an **approved final solution**: a
complete document (requirement, technical design, or both) and its designs. It **ends there**.
Building it is a separate decision: only when the requester names the pipeline in the final
approval does `/pipeline` start, after its requirement audit (see "Pipeline hand-off").

```
Initial idea ► 1 Requirement understanding ► 2 Available options ► 3 Selected option details ► 4 Final approval ─┬─ "approved"             → solution final, nothing built
               [light: "next stage"]         ["A & B - approved"]   ["A - approved"]              [complete doc    └─ "approved" + /pipeline → pipeline stage 2 → 3 …
                                                                                                    + designs]
```

`AGENTS.md` wins any conflict about how documents are committed, pushed and reported; this skill
governs the stages, their documents, the gates and the review artifact. Worked example (one
product idea through all four stages): [`examples/BRN-LOG-1/`](examples/BRN-LOG-1/).

## When to use

Use when the requester has an idea that is not yet a decided requirement — "should we…", "what if
the app…", "how should we build…". Do not use for a change whose requirement is already clear (use
`/pipeline` stage 1 or the default workflow), for bug fixes or for tiny edits.

## Types

The type is set from the initial idea: named by the requester, otherwise inferred by the agent and
shown in the stage 1 document's *Understood requirement* table, where the requester can change it.

| Type | The idea is about | Final document |
|------|-------------------|----------------|
| 💡 **Product idea** | what the user gets: a capability, a flow, a screen | business requirement `REQ-<SERVICE>-<n>` (pipeline requirement template) |
| ⚙️ **Technical solution** | how the system does it: architecture, data, sync, performance, a library | technical design `TD-<SERVICE>-<n>` (pipeline technical-design template) |
| 🔗 **Combined** | both, decided together | a requirement **and** a technical design that reference each other |

All types run the same four stages; what each stage holds per type is in its reference file.

## Stages

| # | Stage | IN → OUT | Gate | Reference |
|---|-------|----------|------|-----------|
| — | Initial idea | the requester's words, recorded as-is | — | — |
| 1 | Requirement understanding | idea → **requirement description document**, led by the **problem statement** | **light** | [stage-1-requirement-understanding.md](references/stage-1-requirement-understanding.md) |
| 2 | Available options | stage 1 → **options document**: 2–4 options, each with pros, cons, scope, sample designs, project compatibility, long-term plan; comparison; recommendation | **manual** — one or more options | [stage-2-available-options.md](references/stage-2-available-options.md) |
| 3 | Selected option details | approved option(s) → **details document**: per option detail, scope, trade-off description, full design description, technical flexibility, security considerations | **manual** — the option(s) to finalize | [stage-3-option-details.md](references/stage-3-option-details.md) |
| 4 | Final approval | approved option(s) → **complete document + complete designs**, checked, presented together | **manual** — makes the solution final | [stage-4-final-approval.md](references/stage-4-final-approval.md) |

Templates for every stage document: [`templates/`](templates/). Read a stage's reference file when
the stage starts, not before. The IN / Process / OUT tables in the references describe each stage for the
agent; the stage documents the requester reviews do not repeat them — they start with their
header and go straight to the content.

## Gates

| Stage | Passes on | Does not pass on |
|-------|-----------|------------------|
| 1 | A short go-ahead in the requester's own message: "next stage", "go on", "continue", `approve`/`approved` — optionally with a few comments, which the agent applies to the stage 1 document before stage 2 starts (no re-presenting) | A question or change request with no go-ahead: revise, present again |
| 2 | The requester's own message naming **one or more** options with `approve` or `approved` — "Option C - approved", "Option A & B - approved". Every approved option goes to stage 3. Before that, any number of **discussion rounds** (questions, new, merged or dropped options) | Picking an option without the keyword, "ok", "next stage", a comment alone — each is a discussion round |
| 3 | The requester's own message naming the option(s) to finalize with `approve` or `approved` — "Option A - approved". Naming several approves a combination; stage 4 consolidates it. Before that, any number of **refinement rounds** | As stage 2 — each is a refinement round |
| 4 | `approve` / `approved` in the requester's own message, **only after** the complete document and designs were presented | As stage 2; an approval sent before the package was presented |

- Hook output, background notifications, artifact comments and earlier agent messages never pass a
  gate. "not approved" or any negation is not approval.
- "approved, but change X" = approval plus a change made before the next stage starts.
- Stages 2 and 3 are conversations: each round updates the stage document, adds a row to its
  **Discussion log** (stage 2) or **Refinement log** (stage 3) with the requester's words verbatim,
  and republishes the review artifact. The document, not the chat, is the record.
- Changes requested at a later stage that belong to an earlier one: update that stage's document,
  mark it `🔁 reopened` in the stage table, carry on; re-ask that stage's gate only if the change
  alters what was approved there (another option, another scope).
- Every gate message ends with one line saying what the reply unlocks, e.g. "Reply with the
  option(s) and `approved` to start stage 3."
- No auto-pass and no bypass: every gate waits for the requester.

## Start and resume

1. Settle the branch as in default Step 1 (the branch the user names; one branch per session).
2. Create the tracker: `bash scripts/work-tracker.sh new` (or `show` to continue the session's
   folder). Stage documents are written there as `brainstorm-stage-1.md` … `brainstorm-stage-4.md`,
   with images under `design/`. The stage table ([`templates/stage-table.md`](templates/stage-table.md))
   goes into `status.md`.
3. **Look for an existing brainstorm on this branch** (persistence): `list_artifacts` with
   `query` = `Brainstorm review — Pro Expense · <branch>` and `Brainstorm — Pro Expense · <branch>`.
   - A working review artifact for the same idea → **resume it**: `read_artifact` it, restore each
     tab's markdown (the page embeds it as JSON in `#review-data`) into the session folder as its
     `brainstorm-stage-N.md`, re-export missing images from the canvas, and continue from the first
     stage whose gate is not passed (the stage table at the top of each document says which).
   - A final artifact for the same idea → the brainstorm is finished; tell the requester and offer
     the pipeline hand-off instead of starting again.
   - Nothing → a new brainstorm. Its ID is `BRN-<SERVICE>-<n>`: the next free `n` among the
     `Brainstorm… — Pro Expense ·` artifacts of that service (any branch).
4. Record the **initial idea** verbatim at the top of the stage 1 document, then run stage 1.

## Review artifact — one per brainstorm, paired with project and branch

The requester reviews each stage on one private Claude artifact page, built the same way as the
pipeline review:

1. Build it: `python3 scripts/pipeline-review.py --kind brainstorm` (session folder defaults to the
   branch's latest; `--session docs/work/<folder>` to choose). One tab per stage document present —
   **Requirement Understanding**, **Available Options**, **Option Details**, **Final Approval** — the
   latest open first, with the images it embeds, into `build/brainstorm-reviews/<branch-slug>/`. It
   fails on a missing or remote image or a claude.ai link — fix the documents, never the output.
   The ID and topic come from the title every stage document starts with:
   `# BRN-<SERVICE>-<n> <topic> — Stage <n>: <stage name>` (no header block under it).
2. **While stages 1–4 run** — the **working review artifact**, titled as the script prints:
   `Brainstorm review — Pro Expense · <branch> — <BRN-ID> <topic>`. First stage: `publish_files`
   with no slug, that `title`, `icon` = `lightbulb`, the files the script lists. Later stages: find
   it with `list_artifacts` (`query` = the title), republish with its `slug`, `base_version` from
   `get_artifact`, the same files, `mode: "replace"`.
3. **On the final `approved`** — the **kept artifact**: rebuild with `--final` and republish the
   same artifact with the printed `title` `Brainstorm — Pro Expense · <branch> — <BRN-ID> <topic>`
   (this renames it; nothing is deleted). From then on it is the permanent record of the final
   solution, found again by project and branch, and the source of a later pipeline hand-off. Never
   republish a final artifact with a later brainstorm; start a new one.
4. Give the artifact URL in the session message at every stage. **Nothing of a brainstorm is
   committed** (the session folder is gitignored) and no claude.ai link goes into the repository;
   the artifact is the persistent copy, the session folder is working memory.

The artifact tools are pre-approved in `.claude/settings.json`. An agent without them (e.g. Cursor)
builds the folder, tells the requester to open `index.html` locally, and notes that the final
artifact must be published from a Claude Code session — until then the brainstorm is not kept.

## Sources and decisions

Answer from the project before asking the requester: `docs/project_philosophy.md` and `AGENTS.md`
→ PRD `docs/finance_tracker_product.md` → `docs/product_requirements/` and `docs/technical_designs/`
(same service first) → legacy `docs/user_stories/` → `docs/module_structure.md` →
`design-system-spec/` and the Blue Banking canvas → the code → earlier brainstorm artifacts. Questions
to the requester go only in stage 1 ("Questions to the requester") or at a gate; every inference is
listed with its source. A conflict with a "never violate" product constraint is raised in stage 1
and stops the brainstorm until the requester resolves it.

## Pipeline hand-off (optional, explicit only)

The brainstorm never starts the pipeline by itself. When the requester's **stage 4 approval also
names the pipeline** ("approved — /pipeline", "approve and run the pipeline"), or later sends
`/pipeline from: <BRN-ID>`:

1. Publish the kept artifact (above) if not done.
2. Commit the final document into the project: the requirement to
   `docs/product_requirements/<service>/REQ-<SERVICE>-<n>.md` (+ the service's `index.md`), status
   `✅ Approved`, its approval reference = the brainstorm's final approval; for a technical or
   combined brainstorm also the technical design to
   `docs/technical_designs/<service>/TD-<SERVICE>-<n>.md` (+ `index.md`), status `📝 Proposed`.
   No claude.ai link in either; name the brainstorm by its ID.
3. Start `/pipeline` **after its requirement audit** (pipeline `SKILL.md`, "Start from a
   brainstorm"): stage 1 is `✅ from <BRN-ID>`, the approved option's stage 4 designs are the
   approved design sample, and the run begins at **stage 2 — mockup refinement**, then **stage 3 —
   technical solution & mockup review** (its next manual gate). A technical design from the
   brainstorm is the starting draft of pipeline stage 3. From there the pipeline's own rules apply.

`approved` without the pipeline named ends the brainstorm: nothing is committed or built.

## Close-out

At the end (final approval, or the requester stops): set `state: done` in `status.md`, give the
artifact URL, and remind the owner in one line that the artifact is private and can be shared on
claude.ai (Share). A brainstorm that changed no file has no Workflow status block (AGENTS.md Step
7.5 applies only when files were changed, e.g. after a pipeline hand-off commit).

## Hard rules

- Never pass a gate without the requester's own reply as defined in "Gates"; never self-approve.
- Never present stage 4 for approval without the complete document **and** the complete designs.
- Never start the pipeline, commit a requirement or write code unless the requester named the
  pipeline in the final approval or asked for it explicitly.
- One brainstorm = one artifact, titled with the project and the branch; republish, never duplicate.
- Nothing secret or personal in any document; the repository and its titles may be read by others.
- Record what the requester actually said at each gate (verbatim) in that stage's document.
