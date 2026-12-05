# Implementation — workflow-new-refinement

> The why and how for this session. Written once at planning time, then amended as decisions
> change. Every plan produced in this session (including plan-mode output) is recorded here, on
> the branch. Live progress goes in `status.md`, not here.

## Goal and scope

Rework the PR review report (AGENTS.md Step 7.2, `scripts/pr-review-sheet.py`) so it reports what a
reviewer acts on instead of restating every file:

- **Drop** the per-file summary, `changes` bullets and per-file `ok` judgments.
- **Keep** concern points and the feedback loop for fixing them (auto-resolve → `resolved`).
- **Add** security highlights: a PR-wide security checklist + per-file security points with severity.
- **Two reports in one artifact** (one link per PR), as two tabs on the page and matching sheets in
  the `.xlsx`:
  1. **Test cases** — a summary per user-story scenario: story/requirement ID, scenario, summary,
     the tests that cover it, outcome (`pass` / `fail` / `gap` / `not-run`).
  2. **Code changes** — security highlights first (red), then open concerns for the fix, then
     "Resolved by agent", then a bare list of every changed file (path, change, module, +/−).

User answers (2026-12-05): one artifact with two tabs; test data from the notes only (no JUnit XML
parsing); keep a bare file list with text only on files that have a security point or concern;
security = fixed checklist + per-file points.

**Non-goals:** parsing test result files; changing the artifact title scheme or publishing steps;
rewriting notes files of earlier (merged) PRs — they stay as historical v1 records.

## Plan

Approved by the user: 2026-12-05 — the plan below as is; implementation on the current model.

1. Story/rules for the notes v2 format written into `docs/pr-reviews/README.md` (the durable spec).
2. Tests first: rewrite `scripts/tests/test_pr_review_sheet.py` for the v2 rules (below).
3. Rewrite `scripts/pr-review-sheet.py`: validation, template, workbook (Summary / Test cases /
   Code changes sheets), page (header facts + two tabs), console line.
4. Update `AGENTS.md` Step 7.2 (notes format, auto-resolve wording, security rule) and the Step 7.5
   close-out line; `CLAUDE.md` summary bullet; pipeline references only if their wording breaks.
5. Verify: `python3 -m unittest discover -s scripts/tests`; build this branch's own report from its
   notes and render the page in Chromium to check both tabs.
6. Commit, push; build + publish this branch's own PR review artifact (Step 7.2) as the first real use.

### Notes v2 format

```json
{
  "title": "…", "summary": "…", "impact": ["optional PR-wide points"],
  "security": {
    "pin-lock":        {"status": "untouched"},
    "data-export":     {"status": "ok",   "note": "why it is safe"},
    "storage":         {"status": "risk", "note": "what to check"},
    "network": {…}, "permissions": {…}, "secrets-config": {…}, "personal-data-logs": {…}, "dependencies": {…}
  },
  "tests": {
    "scenarios": [
      {"id": "US-LOG-2 / Scenario 3", "scenario": "Amount over the limit is rejected",
       "summary": "what the tests prove", "tests": ["AmountTest.rejectsOverMax"], "status": "pass"}
    ]
  },
  "files": {
    "path or glob": {
      "security": [{"severity": "high|medium|low", "point": "…"}],
      "concerns": ["open point for the fix"], "blocker": true,
      "resolved": ["what was wrong → what changed"],
      "critical": true, "review": "what to check"
    }
  }
}
```

### Validation rules (each gets a test)

- `title`, `summary`, `files`, `security`, `tests` required.
- Every changed file is matched by a `files` key (exact path or glob); every key matches a changed
  file. An entry may be `{}` (nothing to raise).
- `security` holds every checklist key; `status` ∈ `untouched|ok|risk`; `ok`/`risk` need a `note`;
  unknown keys fail.
- `tests` has a non-empty `scenarios` list **or** a `none` reason (docs/config-only PRs). Each
  scenario has `id`, `scenario`, `summary`, `status` ∈ `pass|fail|gap|not-run`; `tests` non-empty
  unless status is `gap`.
- Optional lists (`concerns`, `resolved`, `impact`) are non-empty strings; `security` points have a
  known severity; `blocker` needs `concerns`; `critical` needs `review`.
- Ordering: blocker files → high-severity security → critical → concerns → rest.

## Design and decisions

| Decision | Choice | Alternatives rejected and why |
|----------|--------|-------------------------------|
| Packaging | One artifact, two tabs | Two artifacts: two links per PR, double publish steps |
| Test data | Agent-written notes | JUnit XML parsing: user chose notes only |
| File list | Bare list kept, text only where raised | Drop list: loses the "covers the whole diff" check |
| Security | Fixed 8-item checklist + per-file points | Per-file only: silent when the agent forgets to look |
| Concern verdict | `concerns` list + `blocker` flag | Keep `verdict`: redundant once `ok` rows carry no text |
| Old notes files | Left as v1 history; not rebuilt | Migrating them: merged PRs never republish |

## Files and modules

| Path | Change | Why |
|------|--------|-----|
| `scripts/pr-review-sheet.py` | Rewrite for notes v2 | New report shape |
| `scripts/tests/test_pr_review_sheet.py` | Rewrite tests | One per validation/layout rule |
| `docs/pr-reviews/README.md` | Document v2 | Durable spec of the format |
| `AGENTS.md` | Step 7.2 + 7.5 line | Workflow rules every agent follows |
| `CLAUDE.md` | Summary bullet | Keep orientation accurate |
| `docs/pr-reviews/workflow-new-refinement.json` | This PR's notes | First real use |

## Story and test traceability

n/a for app stories — tooling change. Each test traces to a validation/layout rule above.

## Risks and unverified items

- Every agent (Cursor too) follows Step 7.2; the new notes format is a breaking change for any
  branch mid-flight with a v1 notes file — they must convert before their next build.

---

# Enhancement 2 — requirement and design approved together (`/pipeline`)

## Goal and scope

Inside the `/pipeline` skill only (user, 2026-12-05): stage 1 stops being a requirement-only gate.
When a requirement change arrives (chat summary or document), the agent understands it in the
project context, refines it into the product requirement (a full `REQ-` document, or a summary +
in-place amendment of the existing `REQ-` for a small change), and draws **UI/UX design samples** of
the use cases on the Design canvas — **alternative options** for a new screen or a wider change, one
sample for a small change. The requester approves requirement and design **together** in one gate,
from the audit markdown + canvas.

The samples exist to align requirement and design, not to finish the design: no
`design-spec-refinement`, stress variants or annotations at this point (saves tokens). That detail
moves to stage 2, which now refines the **approved** option.

**Non-goals:** the default AGENTS.md workflow outside `/pipeline`; stages 3–6; the PR review report.

## Plan

Approved by the user: 2026-12-05, with one change folded in below — the sample covers **every
screen that will be implemented**, properly refined (polished on the design system), not every case
in detail; alternatives presented. Implementation continues on the current model.

1. Stage 1 → **Requirement & design sample** (`references/stage-1-requirement.md`, renamed content):
   - requirement refinement as today, sized: **small** (one existing screen, a few rules) → summary
     in the audit + amend the existing `REQ-`; **wider/new** → full `REQ-` document;
   - **design samples** when there is UI/UX impact: on the feature's Design canvas, **every screen
     that will be implemented** (created or updated), each in its main state with realistic sample
     data, light theme, **properly refined**: Blue Banking tokens and existing components, real copy,
     the Product UX lens applied, consistent with neighbouring screens. Not every case in detail.
     New screen / wider change → **2–3 options** with a recommendation and trade-offs; small change
     → **one sample** shown as before → after;
   - a **screen map**: every user-visible requirement → the screen that carries it, per option;
   - left for stage 2: the remaining states per case (empty, error, validation…), dark theme,
     stress variants, annotations and spec writing.
2. `templates/audit-stage-1.md` → combined document: request → interpretation, requirement (or
   summary for small), **design options** (images embedded per option, trade-offs, recommendation),
   coverage map, assumptions/open questions, impact, decision: approve requirement + **pick option**.
3. Stage 2 → **Design refinement** of the approved option (`references/stage-2-screen-design.md`):
   every remaining state per case, both themes, `design-spec-refinement` (stress, auditor pass, annotations), specs,
   fetch and promote. Its gate: paused only when `audit` names `design` explicitly, or when
   refinement changes what was approved (behaviour, layout direction, a case's outcome) — then
   `audit-stage-2.md` shows only the deviations. `templates/audit-stage-2.md` reshaped to that.
4. Audit configuration (SKILL.md, design doc): unspecified → **1 (requirement + design), 3, final**;
   `audit: all` → 1, 2, 3, final; keywords `refinement` (alias `requirement`), `design`,
   `technical-design`, `final`, `none`.
5. Skip rules: the design-sample part of stage 1 and all of stage 2 are skipped together when there
   is no UI/UX impact.
6. Update `SKILL.md` (diagram, stages table, audit table, skip table), `default-workflow-fit.md`
   (Step 3 UX lens now starts in stage 1, auditor pass stays in stage 2), `templates/stage-table.md`,
   `templates/requirement.md` (stage 2 line), `docs/feature_delivery_pipeline.md` (§1, stage 1/2,
   §2), `design-spec-refinement/SKILL.md` (runs on the approved option), AGENTS.md skill rows.
7. Verify: docs-only — consistency grep for old stage names/gates; `work-tracker.sh check`.
   Rebuild and republish this branch's PR review report (Step 7.2).

## Design and decisions

| Decision | Choice | Alternatives rejected and why |
|----------|--------|-------------------------------|
| Where it applies | `/pipeline` only | Every requirement change: user chose pipeline only |
| Stage count | Keep 6 stages, re-scope 1 and 2 | New stage numbering: churns every reference for no gain |
| Sample fidelity | Every screen to implement, main state, refined visually, light theme | Every case state + stress + annotations per option: costly; user wants those after approval |
| Review medium | Audit markdown + canvas | Approval artifact page: user chose the current form |
| Small change | Summary + amend existing `REQ-` | Summary only: approved behaviour would live only in the temporary tracker |
| Stage 2 gate | Only on `audit: design`/`all` or a deviation from the approved sample | Always gated: duplicates the combined approval |

## Risks and unverified items

- Docs-only; no automated check covers skill wording — a consistency grep is the verification.
- Runs already in flight under the old stage 1/2 split keep their recorded configuration.

### Follow-up decisions (user, 2026-12-05, mid-implementation)

| Decision | Choice | Supersedes |
|----------|--------|-----------|
| Review medium for /pipeline gates | A private **review artifact** built from the committed audit documents and design images (`scripts/pipeline-review.py`), the same method as the PR review report; link given in the session only | "Audit markdown + canvas" answer earlier in the session |
| Review artifact lifecycle | Presentation only: **deleted after approval**; the requirement, specs, images, technical design, audit documents and the Design canvas are kept for the next stages and documentation | — |
| Artifact permissions | Every session has the claude-artifacts tools pre-approved in `.claude/settings.json`, delete included | — |

Files: `scripts/pipeline-review.py` (new), `scripts/tests/test_pipeline_review.py` (new),
`.claude/settings.json`, `.github/workflows/build-test.yml` (step name), pipeline `SKILL.md` gate
protocol, stage 1/2 references, `docs/feature_delivery_pipeline.md` §4, `AGENTS.md` (Step 7.2 note,
key files row).

---

# Enhancement 3 — technical review carries the final design (`/pipeline`)

## Goal and scope

After the requirement + design sample is approved (stage 1), the agent refines the approved design
and works out its edge cases (stage 2) **without asking for approval**; that design report is
presented **together with** the technical solution at the stage 3 review, which is the approval.
Stage 3 presents what needs engineering alignment: the planned technical design, the **class
relationships**, the **database schema** (with migration) and the **engineering trade-off
decisions**. Checking the design detail there is optional for the requester.

Approved by the user: 2026-12-05 — plan as asked in the session, with "light stage 3 review" for a
small UI change (a short technical note + the design report; stage 3 is never skipped when there is
UI/UX impact).

## Plan

1. Stage 2 (`stage-2-screen-design.md`): no gate, never pauses; ends with the design report for the
   stage 3 review; deviation check stays — deviations are highlighted there; one that changes a
   requirement loops back to stage 1. Remove `templates/audit-stage-2.md` (its content moves into the
   stage 3 audit).
2. Stage 3 (`stage-3-technical-design.md`, `templates/technical-design.md`, `templates/audit-stage-3.md`):
   add class relationships (Mermaid `classDiagram`), database schema (Mermaid `erDiagram` + table of
   changes + migration), and an engineering trade-offs table; the audit leads with the technical
   solution (decision) and appends the final design report (optional check, deviations first).
   With UI/UX impact stage 3 is never skipped: a small change gets a **light** review (short note:
   files and classes touched, schema "none", trade-offs if any).
3. Audit configuration: unspecified or `all` → 1, 3, final; keywords `refinement` (alias
   `requirement`), `technical-design`, `final`, `none`; `design` dropped (stage 2 has no gate).
4. `scripts/pipeline-review.py`: render ```mermaid blocks (Mermaid pinned from cdnjs, loaded only when
   a diagram exists); gate tabs = stage 1, stage 3, final; tests.
5. Update SKILL.md, stage table, workflow fit, design-spec-refinement skill, `docs/feature_delivery_pipeline.md`.
6. Verify: tests; render a sample stage 3 review with diagrams in Chromium; review notes; republish.

# Enhancement 4 — Changed screens in the PR review report

## Goal and scope

User request: in the PR report, add a tag for the created/updated screens with a short description
(from the screenshot tests or the changed file list), and order the tabs Code changes → Changed
screens → Test cases so the changed screens can be reviewed in the report.

## Design and decisions

- Screens come from git, never from memory: every changed `*/src/test/screenshots/*.png` baseline.
  Screen = screenshot test class without `ScreenshotTest`; state = test method; tag = Created /
  Updated / Removed (from the git status).
- Description: a new notes key `screens` (path or glob → `{description, screen?}`), required when a
  baseline changed, one line ≤ 140 chars, written by the agent from the test name and the Compose
  files changed beside it. Coverage is enforced like `files` (missing / stale keys fail).
- Images: before (merge base, like the PR diff) and after (HEAD) are copied beside the page under
  `screens/before|after/`, named `<module>-<file>` so `app` and `shared` cannot collide;
  `publish-files.txt` lists `index.html` plus every image for `publish_files` (`replace` mode drops
  images no longer changed; > 256 files are sent in later `patch` calls).
- Workbook: sheet order Summary, Code changes, Changed screens, Test cases; the screens sheet is
  text only (CI installs openpyxl without Pillow).
- Page: Code changes is the default tab; the screens tab groups cards by screen with the tag, the
  description and lazy-loaded before/after images linked to the full image.

## Files

`scripts/pr-review-sheet.py`, `scripts/tests/test_pr_review_sheet.py`, AGENTS.md Step 7.2,
CLAUDE.md, `docs/pr-reviews/README.md`, this branch's notes.

## Risks

- Descriptions are agent-written; the reviewer checks them against the images beside them.

# Enhancement 5 — design detail after the stage 3 review (`/pipeline`)

## Goal and scope

User request: annotations made before gate 3 are double work when the review changes the mockups.
Gate 3 reviews the technical solution and the mockups; annotations, stress tests and component and
content edge cases come right before implementation. User choice: a new step after the technical
solution, before implementation.

## Design and decisions

- New **stage 4 — Design detail** (no gate): `design-spec-refinement` steps 5–10 on the approved
  mockups — stress variants, component and content edge cases (using the approved technical
  design's limits and errors), the auditor pass on the stress variants, fixes, annotations, export,
  report completed, images promoted. Shown at the manual audit (`audit-final.md`, "Design detail").
  A change to the approved direction loops back; fixes inside it do not.
- **Stage 2 — Mockup refinement:** every screen and state, light and dark (skill steps 1–4 and an
  auditor pass on the states), draft specs without `## Annotations`.
- **Gate 3** approves the technical solution **and** the mockups (Part B is no longer optional);
  the stress/annotation section left `audit-stage-3.md`.
- Implementation, verification and working feature renumbered 5, 6, 7 (reference files renamed);
  the 5 ⇄ 6 loop. Gate keywords unchanged. Past technical designs keep their old stage wording.
- Stage 5 builds every annotation as binding and tests it, traced to its number.

## Files

Pipeline SKILL.md, references (stage 2, 3, new 4, renamed 5–7, workflow fit, stage 1), templates
(audit-stage-1, audit-stage-3, audit-final, stage-table, requirement, technical-design,
verification), `docs/feature_delivery_pipeline.md`, `design-spec-refinement/SKILL.md`, AGENTS.md
rows, `scripts/pipeline-review.py` tab labels.

## Risks

- Stage 4 has no gate: its stress fixes and annotations are first seen at the manual audit.

# Enhancement 6 — parallel CI for verifyAll

## Goal

`verifyAll` ran as one ~10-minute Gradle invocation in a single CI job. Split it so CI runs its
parts in parallel, without changing what `verifyAll` checks locally.

## Design and decisions

- Root `build.gradle.kts` gets six groups — `verifyStyle` (ktlint + detekt main variants),
  `verifyAndroidLint`, `verifyAppTests` (devDebug unit tests incl. Roborazzi), `verifyAppRelease`
  (devDebug APK + devRelease unit tests), `verifyModuleTests` (module tests + Konsist),
  `verifyIosCompat` (existing) — and `verifyAll` depends on exactly these. Proof: `--dry-run` task
  list identical before and after (2,571 tasks).
- CI: matrix job `verify (<group>)`, `fail-fast: false`, same setup as before; Kotlin/Native cache
  only for ios-compat; reports uploaded per group; a `verify` job (needs the matrix, `if: always()`)
  is the one stable check name.
- Scope unchanged on purpose: modules whose tests were never in `verifyAll` stay out (follow-up).

## Risks

- More runner minutes (setup and shared compilation repeated per job); wall time should drop to the
  slowest group.
