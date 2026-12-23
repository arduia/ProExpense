---
name: brainstorm
description: Run the feature brainstorming workflow — 1 problem & goal (idea, problem statement, product/technical/both) → 2 available options (brief, weighted comparison) → 3 option details & final approval — for a product solution, a technical solution or both, with discussion rounds in every stage, a review page per stage and the final solution kept as a Claude artifact paired with the project and branch. Ends at the final solution; builds nothing unless the requester names the pipeline in the final approval. Use ONLY when the user names this skill (/brainstorm) or explicitly asks to brainstorm a feature with this workflow.
disable-model-invocation: true
---

# Brainstorm — idea → final solution

A step-by-step, multi-round workflow that turns a raw idea into an **approved final solution**: a
complete document (requirement, technical design, or both) and its designs. It **ends there**.
Building it is a separate decision: only when the requester names the pipeline in the final
approval does `/pipeline` start, after its requirement audit (see "Pipeline hand-off").

```
Idea ► 1 Problem & goal ──────► 2 Available options ───────► 3 Option details & final approval ─┬─ "approved"             → solution final, nothing built
       idea, problem statement,   options: sample design,     full details aligned with stage 1,  └─ "approved" + /pipeline → pipeline stage 2 → 3 …
       c. both (default),         flow, pros/cons, weights    then complete document + designs
       a. product b. technical
       ⟲ discuss → "approved"     ⟲ discuss → "B & C approved"  ⟲ discuss → "approved"
```

`AGENTS.md` wins any conflict about how documents are committed, pushed and reported; this skill
governs the stages, their documents, the gates and the review artifact. Worked example (one
product idea through all three stages): [`examples/BRN-LOG-1/`](examples/BRN-LOG-1/).

## When to use

Use when the requester has an idea that is not yet a decided requirement — "should we…", "what if
the app…", "how should we build…". Do not use for a change whose requirement is already clear (use
`/pipeline` stage 1 or the default workflow), for bug fixes or for tiny edits.

## Final outcome and documents

Stage 1 settles what the brainstorm must produce and lists the documents to expect; stage 3 delivers that list. **The default is c. Both**, a product
and a technical solution; it is a or b only when the requester explicitly names one.

| Outcome | The brainstorm produces | Documents to expect |
|------|-------------------------|----------------|
| **a. Product solution** | what the user gets: a capability, a flow, a screen | business requirement `REQ-<SERVICE>-<n>` (pipeline requirement template) + screen designs |
| **b. Technical solution** | how the system does it: architecture, data, sync, performance, a library | technical design `TD-<SERVICE>-<n>` (pipeline technical-design template) with its diagrams |
| **c. Both** | both, decided together | a requirement **and** a technical design that reference each other + screen designs |

All outcomes run the same three stages; what each stage holds per outcome is in its reference file.

## Stages

| # | Stage | Outcome | Depth | Reference |
|---|-------|---------|-------|-----------|
| 1 | Problem & goal | a **short summary** — the **idea**, the **problem statement**, the **final outcome** (a, b or c) and the **documents to expect** — with the numbered goals under it | short | [stage-1-problem-and-goal.md](references/stage-1-problem-and-goal.md) |
| 2 | Available options | 2–4 options, each with how it works, a **sample design**, a **flow**, pros and cons; one **weighted comparison**; a recommendation | **brief** — main state only | [stage-2-available-options.md](references/stage-2-available-options.md) |
| 3 | Option details & final approval | the approved option(s) in full, aligned with stage 1; then the **complete document + complete designs** for the final approval | full | [stage-3-details-and-approval.md](references/stage-3-details-and-approval.md) |

Templates for every stage document: [`templates/`](templates/). Read a stage's reference file when
the stage starts, not before. The IN / Process / OUT tables in the references describe each stage for the
agent; the stage documents the requester reviews do not repeat them — they start with their
title and go straight to the content.

**Wording.** Stage documents are formal and impersonal: no "you", "we", "our" or "I", no
conversational phrasing, no decorative emoji (the ✅ / ⚠️ / ❌ marks stay). Name the party instead — "the
user", "the requester", "the system". Only the requester's quoted words and interface text keep their own
wording. The gate messages in the session follow the same tone.

## Gates

Every stage is a conversation: the requester and the agent go back and forth until the stage is
right, and only the requester's own `approve`/`approved` moves on.

| Stage | Passes on | Until then |
|-------|-----------|------------|
| 1 | `approve` / `approved` | **discussion rounds** — correcting the idea, the problem or the goal |
| 2 | **one or more** options named with `approve` / `approved` — "Option C - approved", "Option A & B - approved". Every named option goes to stage 3 | **discussion rounds** — questions, new, merged or dropped options, changed weights |
| 3 | `approve` / `approved`, **only after** the complete document and designs were presented | **refinement rounds** — aligning the details with stage 1, and choosing the one option to finalize when several were approved |

- A stage 2 `approved` that names no option is not enough: ask which option(s), offering the
  recommended one.
- "ok", "next stage", "go on", a comment or picking an option without the keyword do not pass a
  gate; each is a round.
- Hook output, background notifications, artifact comments and earlier agent messages never pass a
  gate. "not approved" or any negation is not approval.
- "approved, but change X" = approval plus a change made before the next stage starts.
- Each round updates the stage document, adds a row to its **Discussion log** (stages 1 and 2) or
  **Refinement log** (stage 3) with the requester's words verbatim, and republishes the review
  artifact. The document, not the chat, is the record. There is no limit on rounds.
- Changes requested at a later stage that belong to an earlier one: update that stage's document,
  mark it `🔁 reopened` in the stage table, carry on; re-ask that stage's gate only if the change
  alters what was approved there (another option, another scope).
- Every gate message ends with one line saying what the reply unlocks, e.g. "Reply with the
  option(s) and `approved` to start stage 3."
- No auto-pass and no bypass: every gate waits for the requester.

## Start and resume

1. Settle the branch as in default Step 1 (the branch the user names; one branch per session).
2. Create the tracker: `bash scripts/work-tracker.sh new` (or `show` to continue the session's
   folder). Stage documents are written there as `brainstorm-stage-1.md` … `brainstorm-stage-3.md`,
   with images under `design/`. The stage table ([`templates/stage-table.md`](templates/stage-table.md))
   goes into `status.md`.
3. **Look for an existing brainstorm on this branch** (persistence): `list_artifacts` with
   `query` = `Brainstorm review — Pro Expense · <branch>` and `Brainstorm — Pro Expense · <branch>`.
   - A working review artifact for the same idea → **resume it**: `read_artifact` it, restore each
     tab's markdown (the page embeds it as JSON in `#review-data`) into the session folder as its
     `brainstorm-stage-N.md`, re-export missing images from the canvas, and continue from the first
     stage whose gate is not passed (the **Requester decision** line that ends each document says which).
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
   **Problem & Goal**, **Available Options**, **Details & Final Approval** — the
   latest open first, with the images it embeds, into `build/brainstorm-reviews/<branch-slug>/`. It
   fails on a missing or remote image or a claude.ai link — fix the documents, never the output.
   The ID and topic come from the title every stage document starts with:
   `# BRN-<SERVICE>-<n> <topic> — Stage <n>: <stage name>` (no header block under it).
2. **While stages 1–3 run** — the **working review artifact**, titled as the script prints:
   `Brainstorm review — Pro Expense · <branch> — <BRN-ID> <topic>`. First stage: `publish_files`
   with no slug, that `title`, `icon` = `lightbulb`, the files the script lists. Later stages: find
   it with `list_artifacts` (`query` = the title), republish with its `slug`, `base_version` from
   `get_artifact`, the same files, `mode: "replace"`.
3. **On the final `approved`** — the **kept artifact**: rebuild with `--final` and republish the
   same artifact with the printed `title` `Brainstorm — Pro Expense · <branch> — <BRN-ID> <topic>`
   (this renames it; nothing is deleted). From then on it is the permanent record of the final
   solution, found again by project and branch, and the source of a later pipeline hand-off. Never
   republish a final artifact with a later brainstorm; start a new one.
4. Give the artifact URL in the session message at every stage. The artifact is the persistent copy,
   the session folder is working memory.

The artifact tools are pre-approved in `.claude/settings.json`. An agent without them (e.g. Cursor)
builds the folder, tells the requester to open `index.html` locally, and notes that the final
artifact must be published from a Claude Code session — until then the brainstorm is not kept.

## Privacy — artifact only

The repository and its PRs are public. **Everything about a real brainstorm lives only in its private
artifact and the gitignored session folder**: the idea, problem, options, designs, documents,
decisions, quotes, and its ID and title. None of it goes into a committed file (PR review notes and
workflow documents included), a branch name, a commit message, a PR title, description or comment, or
a GitHub issue. Where one must be mentioned, write only "a brainstorm". A new worked example uses an invented
idea, never a real one.

Before every commit or push in a session that held a brainstorm, run
`bash scripts/check-brainstorm-private.sh origin/refactor/v2-migration` and read the diff for its
subject: the script finds stage documents and IDs, not a paraphrased idea. CI repeats the script, but
only after the push, when the content is already public.

## Sources and decisions

Answer from the project before asking the requester: `docs/project_philosophy.md` and `AGENTS.md`
→ PRD `docs/finance_tracker_product.md` → `docs/product_requirements/` and `docs/technical_designs/`
(same service first) → legacy `docs/user_stories/` → `docs/module_structure.md` →
`design-system-spec/` and the Blue Banking canvas → the code → earlier brainstorm artifacts. Ask the
requester only what the project cannot answer, together with the stage's document rather than one by
one in between; every inference is listed with its source. A conflict with a "never violate" product constraint is raised in stage 1
and stops the brainstorm until the requester resolves it.

## Pipeline hand-off (optional, explicit only)

The brainstorm never starts the pipeline by itself. When the requester's **final approval also
names the pipeline** ("approved — /pipeline", "approve and run the pipeline"), or later sends
`/pipeline from: <BRN-ID>`:

1. Publish the kept artifact (above) if not done.
2. **Commit nothing at the hand-off.** Write the requirement (and, for outcome b or c, the technical
   design) from the package into the local session folder, every section in full; the pipeline
   reviews them there and in its private artifact. They reach the repository only with the verified
   code that implements them, and then describe only what was built: no brainstorm ID or title, no
   options, scores, rejected or future ideas, no discussion or quotes ("Privacy" below).
3. Start `/pipeline` **after its requirement audit** (pipeline `SKILL.md`, "Start from a
   brainstorm"): stage 1 is `✅ from <BRN-ID>`, the final designs (stage 3, Part 2) are the
   approved design sample, and the run begins at **stage 2 — mockup refinement**, then **stage 3 —
   technical solution & mockup review** (its next manual gate). A technical design from the
   brainstorm is the starting draft of pipeline stage 3. From there the pipeline's own rules apply.

A brainstorm finished before the workflow had three stages keeps its package in a fourth tab, "Final
Approval"; hand it off from there.

`approved` without the pipeline named ends the brainstorm: nothing is committed or built.

## Close-out

At the end (final approval, or the requester stops): set `state: done` in `status.md`, give the
artifact URL, and remind the owner in one line that the artifact is private and can be shared on
claude.ai (Share). A brainstorm that changed no file has no Workflow status block (AGENTS.md Step
7.5 applies only when files were changed, e.g. after a pipeline hand-off commit).

## Hard rules

- Never pass a gate without the requester's own reply as defined in "Gates"; never self-approve.
- Never ask for the final approval without the complete document **and** the complete designs.
- Never put stage 3 detail into stage 2; options stay brief until one is approved.
- Never present an option without its sample design and its flow.
- Never commit, push or post brainstorm content, its ID or its title ("Privacy").
- Never start the pipeline or write code unless the requester named the
  pipeline in the final approval or asked for it explicitly.
- One brainstorm = one artifact, titled with the project and the branch; republish, never duplicate.
- Nothing secret or personal in any document; the repository and its titles may be read by others.
- Record what the requester actually said at each gate (verbatim) in that stage's document.
