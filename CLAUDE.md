# CLAUDE.md

This file orients Claude Code (claude.ai/code) when working in this repository.

## Source of truth

**[`AGENTS.md`](AGENTS.md) is the authoritative agent instruction file.** It is shared by
all AI agents (Claude Code, Cursor, etc.). Read it in full before acting — it takes precedence
over general AI knowledge and over any skill.

@AGENTS.md

## Quick orientation for Claude Code

The sections below summarize what AGENTS.md covers; follow AGENTS.md for the full detail.

- **What this is** — Finance Tracker (Android ships as *Pro Expense*): an offline-first,
  privacy-first personal finance notebook. KMP-shared business logic, Jetpack Compose (Android),
  SwiftUI (iOS, future). Active branch for the v2 architecture refresh: `refactor/v2-migration`.
- **Architecture** — Compose/SwiftUI → ViewModel → `feature:*` repository contracts (KMP
  `commonMain`) → `core:data` contracts → platform storage (Room/CoreData). Features never depend
  on other features. See `docs/module_structure.md`.
- **Workflow** — Follow the 8-step gate system in AGENTS.md. Verify in-session before pushing;
  show the **Workflow status** block (Step 7.5) once the requested changes are complete — not on every reply.
- **Toolchain** — Run `bash scripts/setup-android-toolchain.sh` once per fresh environment before
  any Gradle command (writes `local.properties`, installs SDK 36 / build-tools 36.0.0).
- **Verify** — Default flavor `devDebug`. Preferred gate: `./gradlew verifyAll`. UI changes also
  require `@Preview` per state and a green `./gradlew :app:verifyRoborazziDevDebug` before push.
- **iOS compatibility** — every KMP module must declare `iosArm64()` + `iosSimulatorArm64()`;
  `checkIosTargets` fails the build if one is missing, `verifyIosCompat` cross-compiles iOS klibs
  (part of `verifyAll`). See `docs/ios_compatibility_plan.md`.
- **PR review report** — every PR gets one private Claude artifact (`#<n> PR Report: <branch>`,
  AGENTS.md Step 7.2) with four tabs: an **overview** in plain language (what it does, key points, what it touches, risks, how it was checked), then **code changes** (security checklist + highlights, open
  concerns for the fix, every changed file), **changed screens** (each created/updated/removed
  screenshot baseline with a short description and before → after) and **test cases** (the requirement →
  scenario → related test cases summary per added/updated requirement). Built once all changes are complete and before the PR; the agent
  auto-resolves the concerns under its control first. Build it with `python3 scripts/pr-review-sheet.py` from the committed notes
  `docs/pr-reviews/<branch-slug>.json`; the `.xlsx` is not committed.
- **No interruptions after stage 3 (pipeline)** — once the technical solution is approved the agent
  never pauses to ask: it decides (sources first, then its recommendation), logs each choice in the
  Decision log and flags it at the manual audit and in the final status. Only a hard blocker stops
  the run. Navigation stack and shared components are checked at every stage (map → design →
  build → verify); see the `pipeline` skill.
- **Exact design** — the UI/UX Design Audit describes the possible final design element by element
  (*Final design* table per screen); implementation builds exactly that and compares each rendered
  state with the approved mockup before push. A difference the code cannot produce is a flagged design
  deviation, never a quiet simplification (AGENTS.md Step 2.1; `pipeline` skill, stages 3, 5, 6).
  The approved mockups are committed under `design-system-spec/screenshots/screens/`, each spec state
  names its Roborazzi test in an `Implementation` column, and `python3 scripts/design-compare.py --check`
  plus its `--html` side-by-side page are run and reviewed before push.
- **Approval keyword** — at every gate (stages 1, 3 and the final manual audit) the agent waits until
  the requester's own message says `approve`/`approved`; nothing else counts. The final approval lets
  the agent clean up and open the PR with the review report in the same run (AGENTS.md).
- **Brainstorm (`/brainstorm`)** — opt-in, three stages, each discussed back and forth until
  `approved`: problem & goal (short summary: idea, problem statement, final outcome, documents to expect) → available
  options (brief, each with a sample design and a flow; pros and cons, weighted comparison) → option details & final approval (complete
  document and designs). Ends at the final solution, kept as
  the artifact `Brainstorm — Pro Expense · <branch> — <BRN-ID> <topic>`; the pipeline starts (at its
  stage 2) only when the final approval names it. Brainstorm content (idea, options, designs,
  documents, ID, title) is **private**: never in a commit, branch name or PR — run
  `bash scripts/check-brainstorm-private.sh origin/refactor/v2-migration` before each commit or push. See the `brainstorm` skill.
- **Run to completion** — after the plan/technical design is approved the agent runs implement →
  verify → push → reports in one continuous turn and stops only at the manual audit (or a hard
  blocker): no "should I continue?", no to-do hand-backs, long commands awaited in the background,
  gate read from the command's own exit code (`RC=$?` before any pipe), push only after `RC=0`
  (AGENTS.md "Run to completion"; `pipeline` skill).
- **State verification** — for UI whose data changes on a user action, the plan lists a state
  matrix (every state with its condition, every transition with its forbidden intermediate states);
  each transition gets a test that records every in-between state, so an empty state never flashes
  between a filter/selection change and the new data. Proven before push (AGENTS.md Step 6 item 7,
  Testing Contract rule 10, tracker gate 6.1).
- **Workflow status follows completed changes** — the reply that completes a fix or update (a small fix,
  a review comment, an enhancement) shows the Workflow status for *that* change; intermediate,
  answer-only or partial-step replies omit it: the command run,
  the new pushed SHA, the feedback fix, and whether the review report was rebuilt, so the PR can be
  judged for merge without reading back.
- **Links inside the status** — the completion reply ends with the Workflow status block, and the
  block carries the PR review report link, the PR link and any other published documents
  (AGENTS.md Step 7.5); no separate links section, no PR summary.
- **Agent performance log** — name each workflow as it starts, mark its stages and, at close-out, add one
  row (short name, scope of change, time, tokens) to the private sheet `Agent workflow log — Pro Expense`
  and the detail to the private page `Agent performance — Pro Expense` (AGENTS.md Step 7.4,
  `docs/agent_performance.md`). Never commit the numbers or the links.
- **Branches** — When the user names a branch, check it out; don't create a new one. One working
  branch per session. Open a pull request only when explicitly asked or after `approved` at the final manual audit.
- **Session work tracker** — every session keeps `status.md` (gate results, progress) and
  `implementation.md` (approved plan, decisions) in `docs/work/<branch-slug>--<session-id>/`,
  **local only** — the folder is gitignored and never committed (pipeline audit documents, review
  frames and prototype patches live there too). Start with `bash scripts/work-tracker.sh new`; resume with
  `bash scripts/work-tracker.sh show`. See `docs/work/README.md`.

## Common commands

```bash
bash scripts/setup-android-toolchain.sh    # one-time toolchain setup (fresh env)
./gradlew verifyAll                         # build + unit tests + screenshot tests + iOS klib compile
./gradlew verifyIosCompat                   # iOS klib cross-compile only (all KMP modules)
./gradlew verifyStyle                       # one verifyAll group (also verifyAndroidLint, verifyAppTests,
                                            #   verifyAppRelease, verifyModuleTests) — CI runs them in parallel
./gradlew checkIosTargets                   # fails fast if a KMP module lacks iOS targets
./gradlew :app:testDevDebugUnitTest         # unit tests (logic changes)
./gradlew :app:compileDevDebugKotlin        # fast compile check
./gradlew :app:verifyRoborazziDevDebug      # screenshot verify (UI changes)
./gradlew :app:recordRoborazziDevDebug      # record new screenshot baselines
```

## Skills

Project Compose workflow skills live under `.agents/skills/`
(`design-spec-refinement`, `design-spec-to-compose`, `compose-motion-polish`, `compose-product-auditor`) alongside the
official Android skills. `kotlin-lint-style` is cross-cutting — read it before/while editing
any `.kt` file to avoid ktlint/detekt failures. AGENTS.md and the product docs take
precedence when a skill conflicts.
