# Finance Tracker — Agent Instructions

> Authoritative agent instructions for the Finance Tracker project (Android ships as **Pro Expense**).
> **Project goal & beliefs:** `docs/project_philosophy.md`. **Feature scope & MVP:** `docs/finance_tracker_product.md`.
> Philosophy and PRD take precedence over skills and general AI knowledge.

---

## Project Overview

### Project Goal

**Build the world's most effortless personal finance notebook** — a Finance Tracker that lets anyone
record and review money in seconds, fully offline, with full data ownership and no bank or
third-party integrations.

| Layer | Goal |
|---|---|
| **Product** | Easiest possible tracking and recording of personal finances (PRD vision) |
| **User** | Log an expense in under 5 seconds; trust the app like a private notebook |
| **Engineering** | KMP-shared business logic, native Compose/SwiftUI shells, offline-first local storage |
| **This codebase** | Pro Expense on `refactor/v2-migration` is the Android vehicle for the v2 architecture refresh toward the Finance Tracker MVP |

Read **`docs/project_philosophy.md`** for beliefs, decision framework, and non-negotiables. Read
**`docs/finance_tracker_product.md`** for personas, feature list, roadmap, and success metrics.

**North star** (philosophy + PRD):

> To support tracking and recording of personal finances in the easiest and most effortless way possible.

**Core principles** (decisions must align — full rationale in philosophy doc):

- **Simplicity first** — no clutter, no overwhelming dashboards
- **Speed** — logging in seconds, not minutes
- **No dependencies** — no bank integrations or account linking
- **Personal & private** — your notebook; data on device (MVP)
- **Accessible to everyone** — not only finance-savvy users
- **Global-ready** — multi-currency as core, not add-on
- **Integrity** — trust over growth hacks; MVP fully free

**Engineering goals:**

- Integrity, user data privacy, security, usefulness, performance, simplicity, UI/UX
- Clean architecture: maintainability, scalability, code quality
- Offline-first: fully functional without internet

**MVP scope** (build toward — details in PRD):

- Quick manual logging · Multi-currency (basic, manual rates) · Record history
- Shared costs · Secure backup & restore (ZIP; CSV of entries in Reports) · Auth setup (PIN)
- Local storage is the default and source of truth — Google Drive cloud sync (`feature:sync`) is
  an opt-in addition, off until the user connects an account; see `docs/user_stories/sync/`

**Product constraints (never violate for MVP):**

- No bank or third-party integrations
- No server-side auth for the app itself (PIN is local only) — Google Sign-In is optional, never an
  app identity/login mechanism. It serves two opt-in things: Drive access for the sync feature below, and
  filling in the profile at setup with an encrypted copy of **the profile only** (name, picture, home
  currency) in the user's hidden Drive folder (REQ-ONB-2, `docs/google_sign_in.md`). The client ID is read
  from `local.properties` or the environment and never committed; without it nothing about Google is shown
- Cloud sync (Google Drive, opt-in) is in scope as a manually-connected, off-by-default feature —
  see `docs/user_stories/sync/`; nothing syncs until the user explicitly connects, so the app still
  ships fully offline-capable and MVP's "no cloud sync" default experience is unchanged for anyone
  who doesn't opt in
- Push notifications (Firebase Cloud Messaging, opt-in) are in scope only as an off-by-default
  feature (`feature:notifications`, REQ-NOTIF-1): FCM auto-init is disabled, no token is created and
  no Firebase network call is made until the user turns Notifications on in More; Firebase Analytics,
  Crashlytics and every other Firebase product stay out. The committed `app/google-services.json` holds
  dummy values — to deliver real messages put a real config in `app/src/<variant>/google-services.json`
  (gitignored; CI's `check-dummy-firebase-config.sh` fails if a real config is committed)
- Data ownership — export/import supported; user owns their data
- Open core (REQ-PRD-1, product core 2) — the app stays public under GPL-3.0 and complete on its
  own. Code an official store build adds from outside this repository (through the planned
  `pro-api` boundary) never contains or gates a feature of the public app and keeps the product
  core: no network, on-device only, encrypted local storage, behind the PIN, and everything it
  creates stays in export and import
- Max expense amount: 999,999,999.99

**Stack (current Android codebase):** Kotlin 2.4 · KMP · Jetpack Compose · Min SDK 24 / Target SDK 36

**Stack (product target):** Kotlin Multiplatform shared logic · SwiftUI (iOS) · Jetpack Compose (Android) · Room (Android) · CoreData (iOS)

---

## Architecture

```
Compose screen / SwiftUI view
    ↓
ViewModel (platform UI layer)
    ↓
feature:* repository contracts (KMP commonMain)
    ↓
core:data contracts → platform storage impl (Room / CoreData)
```

See `docs/module_structure.md` for the full module map.

### Module Structure

```
ProExpense/
├── app/                         Android Compose shell
├── shared/                      KMP platform utilities
├── core/
│   ├── domain/                  Shared domain models (Amount, FinanceRecord, …)
│   ├── data/                    Repository contracts, Result wrapper
│   └── storage/                 Local persistence contracts
├── feature/
│   ├── logging/                 Quick Manual Logging (MVP)
│   ├── currency/                Multi-Currency (MVP)
│   ├── history/                 Record History (MVP)
│   ├── sharedcost/              Shared Costs (MVP)
│   ├── auth/                    PIN Auth (MVP)
│   ├── importexport/            Import & Export (MVP)
│   ├── sync/                    Google Drive Cloud Sync (opt-in)
│   └── notifications/           Push notifications via FCM (opt-in)
└── iosApp/                      SwiftUI shell (future)
```

### Dependency Rules

| Module | Can depend on |
|--------|---------------|
| `app` | all `core:*`, all `feature:*`, `shared` |
| `shared` | nothing (project modules) |
| `core:domain` | `shared` |
| `core:data` | `core:domain`, `shared` |
| `core:storage` | `core:domain`, `shared` |
| `feature:*` | `core:domain`, `core:data`, `shared` |
| `feature:*` | **must not** depend on other `feature:*` modules |
| `pro-api` *(planned)* | `core:domain`, `shared`; used by `app` only |

### Key Patterns

- **KMP feature modules** — one module per MVP use case; business rules in `commonMain`
- **Repository pattern** — contracts in `core:data` / `feature:*`; implementations in platform source sets
- **Result wrapper** — sealed `Result<T>` in `core:data` for async outcomes
- **Amount** value object — stored as integer ×100 (see `core:domain`)
- **No cross-feature dependencies** — features compose only at the `app` / UI layer

### iOS Compatibility (mandatory)

Every KMP module (`shared`, `core:*`, `feature:*`) must build for iOS, not just Android. Full
roadmap: `docs/ios_compatibility_plan.md`. Rules that apply now:

- **Every KMP module declares `iosArm64()` and `iosSimulatorArm64()`** alongside `androidTarget()`
  in its `build.gradle.kts`. Enforced by the `checkIosTargets` Gradle task — a module missing
  either target **fails the build**, it is not a warning.
- **New-module checklist** (any new `feature:*` or `core:*` KMP module): Kotlin Multiplatform
  plugin + both iOS targets + business logic in `commonMain` + platform seams via `expect`/`actual`
  (`androidMain` / `iosMain`) + zero `java.*` / `android.*` imports in `commonMain`.
- **`./gradlew verifyIosCompat`** cross-compiles iOS klibs for every KMP module (Kotlin/Native only
  — runs without macOS/Xcode). It is part of `verifyAll`, so the default Step 6 gate already covers
  it. Run it standalone when iterating on `commonMain` or module build files without touching
  Android UI.
- iOS actuals may remain `TODO()` stubs (see `shared/src/iosMain/`, `core/storage/src/iosMain/`)
  until the corresponding Phase 1 work in `docs/ios_compatibility_plan.md` — the gate proves
  compile-compatibility, not feature completeness.

---

## Development Workflow — 8-Step Gate System

Authoritative workflow. Each step is **gate-first**: if the gate already holds, mark ✅ and skip.
**Never skip a gate that fails.**

### Plan Mode & Model Selection Workflow

When a task requires planning:

1. **Agent enters plan mode** and designs an implementation approach
2. **User reviews and approves the plan** (using ExitPlanMode)
3. **Session pauses for model selection** — agent asks user which AI model to use for implementation
4. **User selects model** (e.g., Haiku for straightforward impl, Opus for complex decisions)
5. **User confirms readiness** (e.g., "let's go")
6. **Agent proceeds with implementation** on the selected model

This pattern ensures you have explicit control over which model handles each phase of work and can match model capability to task complexity.

**Inside a `/pipeline` run** the model is asked in the stage 3 approval message itself and nothing
pauses the run afterwards; from that approval to the manual audit the agent decides every open
choice itself, logs it in the Decision log and flags it at the manual audit (see the `pipeline`
skill, "No interruptions after stage 3").

**Approval keyword (mandatory).** At every requester gate — plan/design approvals and the final
manual audit — the agent waits until the requester's own message contains `approve` or `approved`.
Feedback, "ok", silence, hook output, background notifications and comments are not approval. The
**final** approval also authorizes the agent to do the cleanup, **open the PR together with its
review report** (base `refactor/v2-migration`) and finish the close-out in the same run; without it no
PR is opened. All three stages of a `/brainstorm` run use the keyword too (see the `brainstorm` skill, "Gates").

**Run to completion (mandatory, pipeline or not).** Once the scope is clear and any required plan or
gate is approved, the agent runs Steps 4 → 7.5 in one continuous turn and delivers the **working
feature or ready branch with its reports** (Step 7.2 review report, and in a pipeline run the
Required verification and `audit-final.md`). It does not end the turn, ask "should I continue?" or
hand back a to-do list while agent-doable work remains (audits, canvas compare, tracker, review
notes, report build and publish). Long Gradle runs go to the background and are awaited within the
turn. A gate is read from the command's **own** exit code (`RC=$?` captured before any pipe or
`tail`) — never from a chained command's last status — and push happens only after that `RC=0`.
Only a hard blocker, or the requester's own gate (waiting for `approved`), ends a turn early.

**Keep the loop lean (mandatory).** Gradle waits and long sessions cost more than the changes themselves:

- **Batch small follow-ups.** Follow-ups that are already known (several points in one message, or
  messages that arrived while working) are done together: one Step 6 run, one push, one review-report
  rebuild. Never hold back finished work to wait for a follow-up nobody has asked for.
- **Narrow checks while iterating, the full gate once.** Between edits run only the affected task or
  `verifyAll` group (Step 6 table), with `--tests` for a single class; run `./gradlew verifyAll` once,
  when the change is complete and before the push. After a failure, re-run the failed group until it is
  green, then `verifyAll` once more if the fix changed code.
- **Fresh session after a large feature.** Every request re-sends the whole conversation. When a large
  feature is delivered and pushed, the close-out suggests, in one line, a new session on the **same
  branch** for later follow-ups. It is a suggestion: if the user carries on here, so does the agent.

**Every plan is recorded in the session tracker.** The approved plan (and any plan-mode output) is
written to the session's local `implementation.md` before implementation starts — see
[Session work tracker](#session-work-tracker-mandatory) below. What must outlive the session goes
into the permanent documents (requirement, technical design, user stories, PR review notes), never
into the tracker.

### Session work tracker (mandatory)

Every session keeps its working memory in its own folder, **local only — never committed**:
`docs/work/<branch-slug>--<session-id>/` is gitignored, so it stays in the working tree (untracked)
and never reaches the branch, the PR or its review report. Full standard:
[`docs/work/README.md`](docs/work/README.md).

| File | Holds |
|------|-------|
| `status.md` | Session summary, **gate results** (one row per step of this workflow, with evidence), planned work, blockers, next action |
| `implementation.md` | Scope, the approved plan, design decisions, files touched, story/test traceability, risks |

Rules:

- **Create it at the start** (Step 1) with `bash scripts/work-tracker.sh new`; never overwrite an
  existing session folder. A session that continues a branch creates its own folder and links the
  earlier one with `continues:`.
- **Track every gate's result** in `status.md`: ✅ with evidence (command and outcome, SHA, story
  ID), ⏭️ with a reason, ⚠️ flagged, or ❌ failed. A gate is ✅ only with evidence beside it.
- **Update at every checkpoint** (locally) — `status.md` always describes the current state of the
  work, so a session resumed in the same container picks up from it.
- **Never commit it.** Do not `git add -f` a session folder, and do not commit pipeline scratch
  files elsewhere (prototype patches, audit documents, review frames) — they belong in the session
  folder. A container that is reclaimed loses the tracker; anything that must survive goes into a
  permanent document or the pushed code.
- **The Step 7.5 Workflow status block is copied from the gate table**, not written from memory.
- **Resume from it.** At session start, `bash scripts/work-tracker.sh show` prints the latest
  `status.md` for the current branch (the SessionStart hooks run it). Read it before acting.
- Session folders live only in the working tree; delete them locally when the work is done.

### Step 1 — Understand Intention & Scope

**Gate:** Outcome is clear, change size (small/large) is known, enough context to act, the
working branch is settled, and the session work tracker exists (`docs/work/<branch-slug>--<session-id>/`
with `status.md` and `implementation.md`).

**Else:** Identify domain concepts and boundaries. Pin down outcome and size. Ask the user if unclear.

**Branch gate (before any implementation):**

- If the user asked to **check out**, **switch to**, or **work on** a **named branch** from the
  console (e.g. `refactor/v2-migration`, `feature/compose-home`), **use that branch** —
  `git fetch` + `git checkout <branch>` — and **do not** create a new branch (`cursor/*` or otherwise).
- Create a new branch only when the user did **not** name a branch and the task needs an isolated
  line of work — then follow [Branch naming](#branch-naming) below.
- When unsure, confirm with the user before `git checkout -b`.

### Step 2 — Explore the Codebase

**Gate:** Affected files, signatures, naming, test patterns, and `app/build.gradle.kts` are known.

**Else:**
1. Read `.cursor/context/project_codebase.md`
2. Read each affected file — verify signatures and patterns (never assume)
3. Always read `app/build.gradle.kts`
4. `grep` for APIs/classes being introduced

### Step 2.1 — Compose spec skill (mandatory for spec-driven UI)

**Gate:** For new or materially changed Compose screens, the agent has read
[`.agents/skills/design-spec-to-compose/SKILL.md`](.agents/skills/design-spec-to-compose/SKILL.md)
**in full** and is following it for the rest of the session.

**Else:** Open the screen markdown and every listed state PNG under
`design-system-spec/screenshots/screens/`, then read the skill file before Step 3. When the spec has
a `## Annotations` section (written by `design-spec-refinement`), the behaviours and edge cases it
describes — the product concerns the mockup can't show — are **binding** for the implementation and
get tests. When the design arrives raw
(a mockup, an image, a description), run `design-spec-refinement` first.
Do not implement spec-backed UI from memory or general Compose knowledge alone.
If no entry exists in `design-system-spec/screens/`, add or extend the spec before implementing.

**Build the approved design exactly.** The approved mockup (and, in a pipeline run, the UI/UX Design
Audit's *Final design* table that describes it element by element) is the contract: build each element
as drawn — the same component form, icon, shape and states — and never swap it for a simpler existing
component for convenience. Render each state and compare it side by side with the approved image
before push; a visible difference is fixed. Only a difference the code cannot produce is allowed, and
then it is listed as a design deviation with a rendered comparison, never silently accepted.

**Keep the design checkable (mandatory).** A comparison is only possible when the approved images are
in the repository, so the design cannot drift out of sight:

- **Commit the approved mockups** under `design-system-spec/screenshots/screens/` (light and dark per
  state) in the same branch as the spec that references them. A spec never points at an image that is
  not committed.
- **Map every state to its build.** The spec's `## States` table has an `Implementation` column naming
  the Roborazzi test that renders that state (`` `ClassScreenshotTest.method` ``), or `— <reason>` when
  no baseline can show it (then the reason says how the state is proven instead).
- **Check and compare before push:** `python3 scripts/design-compare.py --check --base origin/refactor/v2-migration`
  exits 0 (a missing mockup, a named baseline that does not exist, a reasonless `—`, or a changed spec
  without the column fails it), then `python3 scripts/design-compare.py --html build/design-compare`
  writes the side-by-side page — every mapped state is reviewed on it row by row (component form,
  icon, shape, text, order) and each difference is fixed or listed as a design deviation. CI runs
  `--check` in the `review-tooling` job.

**Push is blocked** for spec-driven UI until the skill’s per-screen checklist is satisfied
(previews, Roborazzi baselines, `verifyAll`, tokenized styling — see skill body) **and** Step 3.1's
canvas render-and-compare has been run and passed.

### Step 2.5 — Confirm External APIs

**Gate:** No new dependency — or API already used in codebase.

**Else:** Confirm artifact version, Kotlin/Android compatibility. Use web search for unfamiliar APIs.

### Step 2.25 — Prepare Toolchain (before first Gradle command)

**Gate:** Android SDK is configured and Gradle can resolve project dependencies.

Check (all must pass — skip setup if they do):

1. `local.properties` exists at repo root with a valid `sdk.dir=…` path
2. That SDK path exists on disk (contains `platform-tools/`)
3. `./gradlew --version` exits 0

**Else (run once per environment / session when the gate fails):**

```bash
bash scripts/setup-android-toolchain.sh
```

This script:

- Ensures Java 17+
- Downloads Android command-line tools (into `android-sdk/` at repo root by default)
- Installs platform **36** and build-tools **36.0.0**
- Accepts SDK licenses and writes `local.properties`
- Warms Gradle dependency resolution (`buildEnvironment`, module `dependencies`)

**When to run:**

| Situation | Action |
|-----------|--------|
| Fresh clone, cloud agent, or CI runner | Run setup before Step 6 |
| `SDK location not found` / missing `sdk.dir` | Run setup, then retry Gradle |
| Gradle plugin or dependency resolution fails on first run | Run setup, then retry |
| A download is refused with HTTP 429 | See `docs/dependency_downloads.md` |
| SDK already configured and `./gradlew verifyAll` works | ✅ skip |

**Do not declare G1** until setup has been attempted when the failure is environmental.

### Step 3 — Plan

**Gate:** Full change surface obvious for a small, self-contained change.

**Else:**
- **Small:** list files to add/edit/delete
- **Large:** list files + dependency order
- Document version/integration risks before proceeding
- **Product UX lens (mandatory):** before finalizing scope, ask — does this screen already
  anticipate what the user is about to do next? Minimize taps, typing, and waiting wherever the
  intent is obvious (e.g. a screen whose whole purpose is typing a name should already have that
  field focused with the keyboard up; a screen whose purpose is picking a value should present
  the most likely choice first). Not limited to creation screens — applies to edit, search, and
  picker flows too. Rooted in `docs/project_philosophy.md` belief #2 — speed beats completeness
  at log time. When the answer is auto-focus/keyboard, reuse `rememberAutoFocusRequester()`
  (`shared/.../ui/design/Focus.kt`) rather than a local copy.
- **UI/UX audit gate (mandatory whenever the change has UI/UX impact):** if the requested change
  touches a Compose screen, layout, navigation flow, or design-system component — not only
  spec-driven builds (Step 2.1) — **invoke the `Skill` tool for `compose-product-auditor`**
  (planning mode) **before finalizing scope**. Informally reasoning about UI/UX quality, or
  summarizing the skill file from memory, does not satisfy this gate — the skill must actually
  run, and its advisory output (even a one-line "clean" verdict) must be stated in the plan. The
  goal is to catch, at design time, anything that would leave the user confused or the layout
  incomplete — e.g. a fixed horizontal padding/row cap that could crop or truncate content
  instead of scrolling it, **a scrollable row that overflows but has no edge affordance (fade,
  peek, or indicator) signaling there's more — a hard clip at the scroll boundary reads as
  broken content, not "swipe for more"**, an affordance that's inconsistent with the rest of the
  screen, a flow that leaves stale state visible. Pick the approach the audit lens supports and
  note the choice in the plan; this is a general UI/UX check, not limited to any one kind of
  defect.
- **State matrix (mandatory whenever a touched screen shows data that changes on a user action):**
  before finalizing scope, list in the plan (and in `implementation.md`) every state each touched
  screen can show — content, empty, filtered-empty, search-empty, loading, error, selected,
  partial — **with the exact condition that produces it**, and every **transition** a user action
  triggers (filter, select, search, clear, swipe a week or page, add, edit, delete, undo, back):
  the state before, the trigger, the states allowed while it settles (keep the previous content,
  a loading indicator) and the settled state after. Name the **forbidden intermediate states** for
  each transition. The one rule every transition holds: **an empty, error or "no results" state is
  shown only once the data for the current query/selection has settled as empty** — never because
  the previous result was cleared or the new one has not arrived yet. (Real defect this guards:
  changing the Journal filter or selection briefly showed the empty state before the filtered
  records loaded.) The matrix is what Step 4 tests and Step 6 item 7 proves.

### Step 3.1 — Visual verification against the design canvas (mandatory for every canvas-sourced UI implementation)

**Gate:** The Blue Banking canvas (`variant-blue-*.jsx`, see Key File Locations) is the adopted
design system for this whole app — not a reference consulted only when someone explicitly asks
for a "fidelity audit." **Any** implementation or change of a screen/component that has a canvas
counterpart — a new spec-driven build (Step 2.1), a restyle, a bug fix that touches layout, or an
explicit alignment/audit task — is verified against an actual **rendered screenshot** of the
canvas source, not literal JSX/CSS values alone, and not a screenshot already sitting in the
canvas project's own `screenshots/`/`design-system-spec/` folders (those can be stale from a
pre-Blue-Banking iteration — confirmed once; don't trust them without checking what they
actually show). This applies whether or not the user names "the canvas" explicitly — if the
screen has a `variant-blue-*.jsx` counterpart, this gate applies.

**Else:** Use `scripts/canvas-render/` (see its README.md) to render the real canvas component
with React/Babel and screenshot it, then compare directly against the matching Roborazzi PNG.
Token/CSS-value comparison alone catches spacing drift but misses layout-level differences that
only show up rendered — e.g. a card meant to float up into the header on canvas but sitting
flush in the implementation is invisible in a values diff, obvious in a rendered one. When
picking which canvas component to render, use `variant-blue-app.jsx`'s own
`VariantBlueApp`/`<DCArtboard>` tree as the source of truth for which variant is actually
adopted — the file defines unused alternate variants alongside the wired ones (e.g.
`VBHomeClassic`/`VBCardCasual` exist in source but only `VBHomeSpendTrip`/`VBCardSpendTrip` is
in the artboard tree, i.e. actually shipped in the canvas). State the render-and-compare result
explicitly (clean, or defects found + fixed) — the same standard as the `compose-product-auditor`
pass; don't silently skip it or substitute a values-only comparison.

### Step 4 — Write Tests First (TDD)

**Gate:** Tests cover this change's rules 1-to-1 (or UI-only with appropriate UI test).

**Else:**
- **Logic:** document rules per method/class, write tests 1-to-1
- **Backbone-first (mandatory):** success path + key invariant + primary failure mode
- **G3:** confirm edge input reaches asserted code path before writing test
- **State transitions (UI with a Step 3 state matrix):** one test per transition row that records
  **every** state between the trigger and the settled result — not only the final one — and fails
  on a forbidden intermediate state (see Testing Contract rule 10)
- **PRD/user-story traceability (mandatory for logic changes — see Step 4.5):** the "rules" tests
  are written against must trace to a documented user story's Acceptance Criteria or Functional
  Requirements, not just the agent's own informal read of the task. Don't defer this to Step 6 —
  identify the relevant story file(s) while writing tests, since it changes which scenarios get
  a test.

### Step 4.5 — PRD / User Story Test Audit (mandatory for logic + unit test changes)

**Gate:** Every new/changed unit test for this change traces to a specific Acceptance Criteria
scenario or Functional Requirement in a `docs/user_stories/<service>/US-*.md` file (or the PRD,
`docs/finance_tracker_product.md`, for cross-cutting rules no single story owns) — and every
Acceptance Criteria scenario the change touches has a corresponding test. Skip this gate entirely
for changes with no logic/unit-test surface (pure UI, docs, config, build files).

**Else:**
1. **Identify the story.** Find the `docs/user_stories/<service>/` file(s) covering the feature
   being changed (see `docs/user_stories/README.md`'s service index).
2. **New requirement, not yet in any story?** If the change implements something that came from
   this session's chat/user input and isn't described in an existing story's Acceptance Criteria
   or Functional Requirements — **update the story first.** Add a new Scenario (Given/When/Then)
   or Functional Requirement to the existing story file, or create a new `US-<SERVICE>-<n>.md`
   from `docs/user_stories/TEMPLATE.md` if it's a genuinely new use case, and add it to that
   service's `user-stories.md` index. **Do not audit test cases against a requirement that only
   exists in chat history** — the story is the durable source of truth; chat is not.
3. **Then audit.** With the story current, check each new/changed test case against it:
   - Does the test's assertion match a specific Scenario's Given/When/Then, or a specific
     Functional Requirement checkbox? If a test can't be traced to either, it's untethered from
     the story — flag it (matches the existing "every test traces to a rule" principle in the
     Testing Contract, now traced to a documented story specifically, not just an informal rule).
   - Does every Acceptance Criteria scenario the change touches have a test? An untested scenario
     is a coverage gap — flag it, and add the missing test before Step 6.
4. Report the verdict in the Step 7.5 close-out's **PRD/Story audit** line — cite the story
   ID(s), and whether the story needed updating first.

### Step 5 — Implement

**Gate:** Full change surface implemented following project patterns.

**Else:** Edit in dependency order. Commit at logical checkpoints, and update the session's local
`status.md` (gate rows, planned-work checklist, next action) at each one — it is not part of the commit.

### Step 6 — Verify In-Session

**Gate:** Right check is green — or verify impossible and flagged with fallback.

**Else (run once before push):**

1. **Toolchain gate:** if Step 2.25 is not ✅, run `bash scripts/setup-android-toolchain.sh` first.
2. Run the verification command for your change type:

| Change type | Command |
|-------------|---------|
| Any agent change (preferred), once before push | `./gradlew verifyAll` |
| Between edits | the narrowest row below that covers the change, not `verifyAll` |
| Re-running one failed part of `verifyAll` | its group: `verifyStyle` (ktlint + detekt), `verifyAndroidLint`, `verifyAppTests` (incl. Roborazzi), `verifyAppRelease` (APK + release unit tests), `verifyModuleTests`, `verifyIosCompat` — the same groups CI runs as parallel jobs |
| Logic change | `./gradlew :app:testDevDebugUnitTest` |
| Multi-module | `./gradlew test` |
| Build check | `./gradlew :app:compileDevDebugKotlin` |
| Screenshot / Compose UI | `./gradlew :app:verifyRoborazziDevDebug` |
| Small non-logic | `./gradlew :app:compileDevDebugKotlin` |
| KMP module / `commonMain` / `expect`-`actual` change or new module | `./gradlew verifyIosCompat` (included in `verifyAll`) |

`verifyAll` includes ktlint + detekt for every module. Before writing/editing any `.kt`
file, and before treating a ktlint/detekt failure as a real bug, read
[`.agents/skills/kotlin-lint-style/SKILL.md`](.agents/skills/kotlin-lint-style/SKILL.md) —
most detekt failures on an agent diff are pre-existing findings de-baselined by a signature
change, not new problems, and the skill covers the exact regeneration workflow.

**Lint retrospective (mandatory both directions):** before diagnosing any ktlint/detekt/
Android-lint failure, check
[`.agents/skills/kotlin-lint-style/lint-retrospective.md`](.agents/skills/kotlin-lint-style/lint-retrospective.md)
for the rule ID — it's an append-only log of every such finding hit before, with the fix that
applied, so the same mistake or the same wasted diagnosis doesn't repeat across sessions. After
resolving a lint failure, add a row there if the rule/situation isn't already covered.

**UI change gate (mandatory before push):** Any change to Compose screens, themes, or
`ui/design/` components **must** pass screenshot verification in-session before `git push`:

1. `./gradlew :app:verifyRoborazziDevDebug` (or `./gradlew verifyAll`) exits 0
2. If visuals changed intentionally, run `./gradlew :app:recordRoborazziDevDebug` and commit
   updated baselines under `app/src/test/screenshots/` in the same branch
3. Every touched content-composable file has `@Preview` (see Compose UI standards)
3a. **Design match (any screen with a spec in `design-system-spec/screens/`):** the spec's mockups are
   committed and each state maps to its baseline — `python3 scripts/design-compare.py --check --base origin/refactor/v2-migration`
   exits 0 — and the `--html` side-by-side page was reviewed state by state against the new
   baselines (Step 2.1, "Keep the design checkable"). Report it in the close-out's UI audit line.
4. **Product/UI-UX audit pass (mandatory whenever the change has UI/UX impact):** once Roborazzi
   is green, **invoke the `Skill` tool for `compose-product-auditor`** (post-implementation mode)
   against the actual rendered screenshots (or a device/emulator view when Roborazzi can't cover
   the change). This is a distinct check from confirming your own diff rendered — verifying "my
   code change took effect" is not the same as auditing "would this confuse a user," and doing
   the former does not satisfy this gate. A green pixel-diff only proves the screen matches its
   own baseline — it says nothing about whether that baseline itself looks right (cropped/
   incomplete content from a fixed padding or row cap, a scrollable row whose overflow edge is a
   hard clip instead of a fade/peek affordance, crowded or misaligned elements, an inconsistent
   affordance). State the audit's finding in-session (clean, or defects found + fixed) before
   moving to Step 7 — don't silently skip the pass. Treat any finding this pass surfaces as a
   required fix before push, not a follow-up task.
4a. **Touch targets (any UI change):** the screenshot run is green with no new baseline line, and
   `grep` of `app/src/test/resources/touch-target-baseline.txt` for every touched screen's test class
   is empty, or each remaining line is named in the report. Text fields are part of this.
5. **Navigation and shared components (any UI change):** (a) every screen touched has its place in
   the back stack stated and tested — on-screen back and system back reach the same target, the
   root rule holds (tab → Home → exit), nothing draws above the PIN lock; (b) the same role on
   different screens is one shared `ui/design/` component — grep the touched modules for hand-built
   copies (tiles, headers, trailing actions, row paddings), measure the same role across screens
   and fail on any difference; a pattern needed a second time is extracted first and guarded by a
   bounds test. Report both in the close-out.
6. **Any screen with a canvas counterpart:** re-run the Step 3.1 render-and-compare against
   `scripts/canvas-render/` on the changed screen and confirm visually, not just by re-reading the
   token values that were changed — a token fix can be numerically correct and still not be the
   layout-level thing the canvas actually shows.
7. **State verification (any touched screen with a Step 3 state matrix):** prove every row of the
   state matrix before push, not only the settled screenshots: (a) each settled state renders from
   its stated condition and has a `@Preview` and a Roborazzi baseline; (b) each transition has a
   passing test that records every intermediate UI state (ViewModel `StateFlow` emissions collected
   on a test dispatcher, or Compose frames stepped with `mainClock.autoAdvance = false`) and shows
   no forbidden state — above all no empty/"no results" state before the new data has settled;
   (c) exercise the transitions on the rendered screen during the `compose-product-auditor` pass
   (item 4) — change filter, selection, search and week in sequence and back — and look for flicker,
   stale content and a state that does not match its condition. A matrix row without proof, or a
   transient empty/error flash, is a defect fixed before push. Report it in the close-out
   (**State verification** line) and record the matrix with its proofs in `status.md` gate row 6.1.

**Step 7 is blocked for UI work until this gate is ✅** (or G1 is declared with compensation).

**G1 (no Gradle):** declare verification impossible, treat code as unverified, compensate per retrospectives rule.
Run `bash scripts/setup-android-toolchain.sh` first when the failure is missing SDK or unresolved
dependencies — only declare G1 if setup was attempted and Gradle still cannot run.

**Local device gates** (when `adb devices` shows a device):
- L1: `./gradlew :app:compileDevDebugKotlin`
- L2: `./gradlew :app:installDevDebug`
- L3: Launch app, navigate to changed screen
- L4: `adb logcat -d | grep -E "FATAL|ERROR.*expense"`

### Step 7 — Push

**Gate:** Step 6 passed (or flagged), commits have why-focused messages.

**Else:** Verify once before push. `git push -u origin <branch>` on first push.

**UI work:** never push Compose UI changes until Step 6 screenshot verify is ✅
(`verifyRoborazziDevDebug` or `verifyAll`). Previews and screenshot baselines must be
committed with the UI diff — not in a follow-up.

**Do not open pull requests.** Push the branch only. PRs are created manually by the team — never call PR-management tools or open draft/ready PRs unless the user explicitly asks in that session.

### Step 7.2 — PR review report (mandatory for every PR)

**Gate:** The PR's review report is published as a **private Claude artifact** — one artifact per
PR, titled `#<n> PR Report: <branch>` once the PR exists and `PR Report: <branch> (no PR yet)`
before that — built from the committed notes file `docs/pr-reviews/<branch-slug>.json`, covering
**every** file the PR changes (added, modified, deleted, renamed) against its base, and current with
the pushed `HEAD`. The workbook itself is **not** committed (`docs/pr-reviews/*.xlsx` is
gitignored); only the notes are.

The artifact holds **four tabs** in review order (the first is plain language, the others are detail),
with matching sheets in the `.xlsx`:

0. **Overview** (opens first) — a short, plain-language page in the style of the pipeline audits:
   what the PR does (and what it leaves out), key points, what users will see (screenshots), what it
   touches (modules, project effects, files to look at first), and other things to know (privacy and
   security in words, risks and open points, how it was checked). Written for someone who has not read
   the code; the dense facts sit under "Technical details". Fed by `summary` and the optional
   `overview` notes block.
1. **Code changes** — **security highlights** first (red), the PR's security
   checklist, the critical files to review first, the **open concerns for the fix**, what the agent
   **resolved** itself, then a bare list of every changed file. Files carry text only when they
   raise something — there is no per-file summary of the change; the diff itself is the summary.
2. **Changed screens** — every screenshot-test baseline (`*/src/test/screenshots/*.png`) the PR
   creates, updates or removes, grouped by screen (from the screenshot test's class name) with its
   state (the test method), a **Created / Updated / Removed** tag, a short description, and the
   before → after images, so the reviewer sees the UI change without opening the files. "No
   screenshot baseline changed" when there are none.
3. **Test cases** — the requirements the PR adds or updates, each mapped **requirement → scenario →
   related test cases** (a one-line summary of what they verify) with a `covered` / `partial` / `uncovered` / `failing` verdict, as a short
   summary (names only, no prose). Scenarios that fail, have no test or did not run are listed first
   under "Needs attention".

**When:** once, **after all changes for the PR are complete** (Steps 5–7 done: implemented,
verified, pushed) and **before the PR is opened or updated** — by the agent on request, or by the
team, who open most PRs by hand from the pushed branch. Not on every intermediate push; a change
pushed after the report was built (including a fix from item 4 below) means rebuilding it before
the PR. Every PR gets a report — docs-only branches included (with `tests.none` and an untouched
checklist where that is true).

**Else:**

1. Start or refresh the notes from the real diff:
   `python3 scripts/pr-review-sheet.py --template > docs/pr-reviews/<branch-slug>.json` (first time),
   or add/remove `files` keys to match the current diff (later pushes).
2. Fill the notes (full format: `docs/pr-reviews/README.md`):
   - `title`, and a `summary` paragraph: what the PR does and why.
   - Optional top-level `impact` — points on how the PR as a whole affects the **rest of the
     project** (see "Review in project context" below). Leave it out when there is none.
   - **`tests`** — the test cases report. One `scenarios` entry per Acceptance Criteria scenario /
     Functional Requirement the PR's tests trace to (Step 4.5): `id` (e.g. `US-LOG-2 / Scenario 3`,
     or a `REQ-` case under the pipeline), `scenario` (its name), `verifies` (one line on what the related tests verify — the behaviour or outcome checked, not how; this is what the report shows), `tests` (test class/method names), and `status`: `pass` (ran green
     in-session), `fail`, `gap` (no test — the Step 4.5 coverage gap, stated honestly) or `not-run`
     (written but not run in-session, e.g. needs a device). A PR with no test surface (docs,
     config, workflow) gives `"tests": {"none": "<reason>"}` instead.
   - **`tests.requirements`** (optional but expected whenever the PR implements a requirement) —
     the requirements the change should prove: `id`, `title`, optional `source` (story or PRD path).
     A scenario belongs to the requirement in its `requirement` field, else to the id before
     ` / `. A declared requirement with no scenario is reported **uncovered**, so a missing test is
     visible; never drop a requirement to avoid that.
   - **`security`** — the PR-wide checklist; **every** item is answered: `pin-lock`,
     `data-export`, `storage`, `network`, `permissions`, `secrets-config`, `personal-data-logs`,
     `dependencies`. `status` is `untouched` (the PR does not touch it), `ok` (touched, and the
     `note` says why it is safe) or `risk` (the `note` says what is at risk; optional `severity`,
     default `medium`). Every `risk` is a security highlight.
   - **`files`** — one key per changed file (a glob such as `app/src/test/screenshots/*.png` may
     cover a group). **`{}` when the file raises nothing.** Otherwise, only what a reviewer acts on:
     - `security` — per-file security/privacy points, each `{"severity": "high|medium|low",
       "point": "…"}`: data leaving the device, PIN/lock bypass, personal data in logs, unsafe
       storage or export, new permissions, secrets, injection, dependency risk. High-severity points
       turn the row red and sort it to the top.
     - `concerns` — open review points **for the fix**, written as a reviewer, not as the author:
       correctness, edge cases, missing tests, consistency, maintainability. `"blocker": true` when
       the concerns must be fixed before merge. Raise them honestly — a report with no concerns
       must mean the agent found nothing, not that it skipped the review.
     - `resolved` — concerns the agent fixed itself in the auto-resolve pass (item 4), one point
       each: what was wrong and what changed.
     - `impact` — how *this file's* change affects other parts of the project; only when real.
     - `"critical": true` plus a `review` note saying **what** to check, on every file a reviewer
       must look at closely. Mark critical at least: behaviour that guards money, data integrity,
       security or privacy (PIN, lock, export, sync); data model, storage, migration or repository
       contract changes; navigation/back-stack and lifecycle changes; shared design-system or
       `ui/theme` token changes used beyond this PR; build, dependency, Gradle or CI changes; detekt
       baseline or lint suppressions; deleted files; anything the session flagged as a risk,
       deviation or unverified item (e.g. a device check that could not run).

   - **`screens`** — required when the PR changes a screenshot baseline: one key per changed
     baseline (a glob may cover a group) → `{"description": "…"}`, one line of at most 140
     characters saying what changed on that screen **for the user** (take it from the screenshot
     test's name and the Compose files changed beside it), plus an optional `screen` display name.
     Every changed baseline needs one and every key must match one; the baseline files still also
     need their `files` key.

     **Review in project context.** Judge each change against the whole project, not only the
     diff: what else depends on it, and what it changes for code, workflows and people outside the
     changed files. Typical project-level effects to look for:
     - other modules, callers or consumers of a changed symbol, contract, resource or token
       (dependency rules, `feature:*` isolation, the iOS targets of KMP modules);
     - shared workflows and tooling — `AGENTS.md` gates, the `pipeline` skill, `work-tracker.sh`,
       CI, hooks — and **every agent** that follows this file (Cursor as well as Claude Code);
     - product rules and principles — offline-first, privacy, PIN/lock behaviour, the amount limit,
       MVP scope;
     - existing data, user state, other open work or documents that the change makes stale.

     Draw on what the session already knows — the codebase explored, the docs and stories read,
     the tracker, earlier PRs — and run a quick targeted check (a `grep` for callers, a look at one
     file) only where a specific effect is suspected. Do not re-survey the whole repository for
     every PR. Mention an effect only when there is one.

     ```json
     "app/.../ExpenseApp.kt": {
       "security": [{"severity": "high", "point": "Reports and Debt overlays still draw above the PIN lock."}],
       "concerns": ["The overlay wiring has no test; only a host that mirrors it."],
       "critical": true,
       "review": "Check the lock condition and that back still returns to Home."
     }
     ```
3. Build it: `python3 scripts/pr-review-sheet.py [--base <PR base>] [--pr <PR URL>]` (base defaults
   to `refactor/v2-migration`). The file list comes from `git diff <base>...HEAD`, so commit the
   work first. The script **fails** if a changed file has no `files` key, a key matches no changed
   file, a checklist item is missing or a touched one has no note, `tests` has neither scenarios nor
   a `none` reason, a scenario lacks its fields or tests (unless `gap`), a `blocker` has no
   concerns, a critical file has no review focus, or an entry still uses the old per-file fields
   (`summary`, `changes`, `verdict`, `judgment`, `light`) — fix the notes, never the outputs. It
   writes `build/pr-reviews/<branch-slug>/` (gitignored): `<branch-slug>.xlsx` (sheets Summary,
   Code changes, Changed screens, Test cases), `index.html` — the page with the four tabs and a
   **Download .xlsx** button — the before/after images under `screens/`, and `publish-files.txt`,
   the list of files to publish (`index.html` plus every `screens/` image). The workbook is
   embedded in the page, because artifacts do not serve `.xlsx` files; it lists the changed screens
   without images. The script also fails when a changed baseline has no `screens` entry, a
   `screens` key matches no changed baseline, or a description is missing, multi-line or too long.
4. **Auto-resolve the concerns that are under control** (the feedback loop). Read the report as its
   reviewer. For every open `concerns` point (and failing or `gap` scenario) the agent can settle on
   its own, fix it now — then re-run the Step 6 check that covers the fix, commit, push, move the
   point from `concerns` to that file's `resolved` list (what was wrong and what changed), update the
   scenario's `status`, and rebuild (item 3). A concern is **under control** only when all of these
   hold:
   - the fix stays inside this PR's scope and files (or their direct tests), and does not change
     a product decision, an approved requirement/design/technical design, a public contract with
     callers outside the PR, the data model, or a dependency;
   - it needs no input the user has not already given (no open question, no trade-off to choose);
   - it can be verified in-session (a test, a build, a lint run, a render) and that check passes;
   - it is not a security, privacy, PIN/lock, money or data-loss change beyond restoring the
     behaviour the PR intended.

   **Security highlights are never auto-resolved away**: a security point stays in the report for
   the user's decision unless the fix only restores the behaviour the PR intended — and then it is
   recorded under `resolved` like any other fix. Everything else stays open for the user, with the
   decision it needs. Never mark a concern resolved without the passing check, and never drop a
   point to hide it. Limit this to **two fix rounds**; anything still open after that goes to the
   user. When reporting the PR (item 7), list what was auto-resolved and what is left for the user.
5. Publish that folder with the claude-artifacts tools. **One artifact per PR**, so a merged PR keeps
   its own review when the branch carries on into the next PR. The script prints the title to use
   (`artifact title: …`; pass `--pr <URL>` once the PR exists):
   - **No PR yet:** look for `PR Report: <branch> (no PR yet)` (`list_artifacts` with that
     `query`). None → `publish_files` with no slug, that `title`, `icon` = `checklist`, the files listed in
     `publish-files.txt` (`as` = the listed path, `path` = its absolute path under the build
     folder); then `declare_capabilities` with `{"downloads": {}}` so the download button
     works. Found → republish it (below).
   - **PR open:** look for `#<n> PR Report: <branch>`. Found → republish it. Not found but a
     `(no PR yet)` artifact exists → republish that one with `title` = `#<n> PR Report: <branch>`
     (this renames it to the PR). Neither → create it as above.
   - **Older title:** an artifact published before the rename is titled `PR review — #<n> <branch>`
     (or `PR review — <branch> (no PR yet)`); when the lookup above finds none, search for that and
     republish it with the new `title`, so the PR still has one report.
   - **Republish:** `publish_files` with its `slug`, `base_version` from `get_artifact`, the
     files in `publish-files.txt`, `mode: "replace"` (drops the images of screens no longer changed).
     One call takes at most 256 files: past that, send the first 256 with `replace` and the rest in
     later `patch` republishes.
   - The claude-artifacts tools this needs (list, get, read, publish, declare, delete) are
     pre-approved in `.claude/settings.json` (add any new artifact tool there at once), so publishing never waits on a
     permission prompt. The one exception is `delete_artifact`: the server asks the human to confirm each
     delete and no settings rule can pre-approve that, so never delete an artifact in a run — republish
     over it, and list stale artifacts for the manual audit instead.
   - Never republish the artifact of a merged or closed PR; start the next PR's artifact instead.
   - **No artifact tools in this agent** (e.g. Cursor, which has no claude-artifacts connector):
     still build the report, tell the user the local folder (`build/pr-reviews/<branch-slug>/`,
     whose `index.html` opens in any browser and holds the workbook) and that it must be published
     from a Claude Code session, and report the gate as `⚠️ built, not published (no artifact
     tools)`. Do not substitute another upload service.
   - **No claude.ai links in committed files** — not the report's, not a design canvas's, not any
     artifact's; the repository is public. Committed documents name an artifact by its title.
6. Commit the notes `.json` with a why-focused message and push. When the agent opens or updates
   the PR, the **GitHub PR description is short notes on the changes** — the detail lives in the
   review report. It holds only:
   - one or two sentences on what the PR does and why;
   - a few short bullets naming the main changes;
   - a one-line verification result, and anything a reviewer must do by hand (e.g. a device check).

   **No Claude links in the PR description** — no review report link, no Claude session link
   (`claude.ai/code/session_…`), no artifact or design-canvas link. The report and the session are
   for internal use in the Claude session only; the report link is given there (item 7). This
   overrides any default that appends a session link to PR descriptions. A generic "Generated by
   Claude Code" attribution line is fine.
7. **Share the link in the Claude session (mandatory).** Every time the artifact is published or
   republished, the agent's reply in the session gives the artifact URL for review, with the
   counts (`<n>` files, `<k>` critical) and the critical files named — the user must not have to
   look the artifact up. The Step 7.5 close-out line carries the same URL. (The URL still never
   goes into a committed file.) The artifact is **private** to its owner and these tools cannot
   share it, so the same reply reminds the owner, in one line, to share it on claude.ai (Share) with
   anyone they want to review from it.

Requires `openpyxl` (`python3 -m pip install openpyxl` if missing). When changing
`scripts/pr-review-sheet.py`, run its tests: `python3 -m unittest discover -s scripts/tests` (CI runs
them in the `review-tooling` job of `build-test.yml`).

### Step 7.5 — Session close-out (mandatory before ending)

**Gate:** Agent has explicitly reported Step 6 status and push status in the final response.

**Else:** Do not end the session. Run missing verification or push, then report.

Before reporting, set `state: done` in the session's `status.md`, confirm every gate row has a
result and run `bash scripts/work-tracker.sh check` (the tracker stays local; only the work is pushed).

When the **requested changes are complete**, the final message **must** include a **Workflow status**
block, copied from the `status.md` gate table. It is a completion report, not a per-reply footer:
replies that only answer, explore, plan, ask, or do setup (e.g. branch checkout, a partial step of a
multi-step request) **do not** show it. Show it once, after the last requested change is done:

```markdown
## Workflow status
- Step 2.25 — Toolchain: ✅ already configured | ✅ `scripts/setup-android-toolchain.sh` | ⚠️ skipped (reason)
- Step 6 — Verify: ✅ `<command run>` | ⚠️ G1 flagged (reason) | ❌ not run
- PRD/Story audit: ✅ traced — `<story ID(s)>` | ✅ traced — `<story ID>` updated first (new/extended scenario) | ⚠️ gap found — `<what, and fix>` | ❌ not run (reason)
- UI audit — compose-product-auditor: ✅ clean | ⚠️ `<n>` finding(s) — fixed | ⚠️ `<n>` finding(s) — deferred (reason) | ❌ not run (reason)
- Feedback fix: ✅ `<design/fidelity mismatch the user flagged → what changed>` | — none this session
- Navigation & shared components: ✅ `<screens>` back stack proven, `<n>` shared roles measured equal | ⚠️ `<what is not>` (reason) — omit for changes with no UI
- State verification: ✅ `<screens>` — `<s>` states and `<t>` transitions proven, no forbidden intermediate state | ⚠️ `<what is unproven>` (reason) — omit for changes with no UI
- Agent decisions (pipeline runs): `<n>` taken without asking — `<D1 one line + why>` … | — none
- Step 7 — Push: ✅ `origin/<branch>` @ `<short-sha>` | ❌ not pushed
- PR review report: ✅ [`#<n> PR Report: <branch>`](<artifact URL>) — tests `<p>`/`<t>` scenarios pass, `<g>` gap(s); `<n>` files, `<s>` security highlight(s), `<k>` critical, `<c>` open concern(s), `<r>` auto-resolved | ⚠️ built, not published (no artifact tools) | ❌ not built (reason)
- PR: manual (not opened by agent) | [`<owner>/<repo>#<n>`](<PR URL>) — <state: open / draft / merged / closed> against `<target branch>` from `<branch>`
- Documents: [<title>](<URL>) — <what it is> (pipeline review, design canvas, other published artifacts; one line each) | — none
```

Rules:
- **Links live inside the Workflow status block (mandatory, last thing in the reply that carries it).** The
  completion message of every task ends with the **Workflow status** block, nothing after it, and the
  block itself carries every link the user needs — the **PR review report** line (artifact URL,
  Step 7.2 item 7), the **PR** line (full PR URL) and a **Documents** line for other artifacts
  published in the session — so the user finds them without scrolling up. No separate links
  section and no PR summary: the PR description holds that. Use full URLs as markdown links, never a
  bare `#123`; no PR yet → "manual (not opened by agent)"; a link the session does not have is
  omitted, never invented. Links appear only in the reply — never in a committed file or the PR
  description.
- **Step 2.25 ✅** when SDK is configured and Gradle resolves dependencies, or after `setup-android-toolchain.sh` succeeds.
- **Step 6 ✅** only after the matching command exits 0 in this session (preferred: `./gradlew verifyAll`), or **G1** is declared with reason and compensation.
- **PRD/Story audit** line is required whenever the change touches business logic and its unit tests (Step 4.5) — cite the specific `US-<SERVICE>-<n>` story ID(s) the tests were checked against. If a requirement came from chat and wasn't in any story, the story must have been updated *first* (say so explicitly — "story updated first") before the audit counts as done; auditing against a requirement that only exists in chat is not a valid pass. **Omit this line entirely** (don't report n/a) for changes with zero logic/unit-test surface (pure UI, docs, config).
- **UI audit** line is required whenever the change touches Compose UI (Step 6's UI change gate / G5) — report the `compose-product-auditor` pass's actual verdict, not a self-assessment of "does my diff render." **Omit this line entirely** (don't report n/a) for changes with zero UI surface (pure logic, tests, docs, config). A finding logged as "fixed" must have been re-verified (re-screenshot/re-audit), not just edited and assumed fixed.
- **Feedback fix** line is required whenever the user pointed out a design/fidelity/behavior mismatch after something was already delivered — name the specific thing that was wrong and what changed, so drift between "shipped" and "actually matches" stays visible in the close-out instead of buried in chat history. Use `— none this session` when nothing was corrected on user feedback (this line always stays, unlike the two audit lines above).
- **Navigation & shared components** line is required whenever the change touches Compose UI (Step 6 UI change gate, item 5) — state which back stacks were proven and how many shared roles were measured equal across screens. **Omit this line entirely** for changes with zero UI surface.
- **State verification** line is required whenever the change touches a screen with a Step 3 state matrix (Step 6 UI change gate, item 7) — count the settled states and the transitions proven by a test that records the in-between states, and name any transition left unproven. **Omit this line entirely** for changes with zero UI surface.
- **Agent decisions** line is required in a `/pipeline` run: every choice the agent took after stage 3 without asking, copied from the Decision log; `— none` when there were none. The agent never stops to ask for these; the user overrules them at the manual audit.
- **Step 7 ✅** only after `git push` succeeds and local `HEAD` matches `origin/<branch>`.
- **PR review report ✅** only when all changes were complete when it was built, `scripts/pr-review-sheet.py` succeeded on the pushed `HEAD`'s diff, the auto-resolve pass ran (Step 7.2 item 4), its output is published to the PR's artifact, the notes `.json` is in that push, and the artifact URL is given in the session reply (Step 7.2).
- **PR:** always report `manual (not opened by agent)` unless the user explicitly requested PR creation in that turn. For an existing PR, state it, its target (base) branch and the branch it comes from, e.g. open against `refactor/v2-migration` from `workflow-enhancement`.
- If Step 6 is ✅ and commits exist, **push before close-out** — do not leave verified work only on disk.
- **The reply that completes a requested change carries the Workflow status for those changes** — including a
  small fix or enhancement the user asked for after delivery, a review comment, or a workflow/doc
  edit. Intermediate replies (questions, plans, progress notes, partial steps) omit it. The block describes the latest state, not the original delivery: Step 6 names the command run
  for *this* change, Push shows the new `origin/<branch>` @ `<short-sha>`, the Feedback fix line names
  what the user flagged and what changed, and the PR review report line says whether it was rebuilt
  for the new `HEAD` (rebuild and republish it when the changed-file list or the notes changed). The user reads it to decide whether the PR can be reviewed
  and merged, so a gate that no longer holds after the change is shown as ⚠️/❌, never carried over
  from the earlier delivery. A reply that changed nothing omits the block.
- On follow-up turns where nothing changed since push, cite the prior Step 6 command and confirm `git status` clean + branch up to date; do not re-run Gradle unless the gate broke (new commits, CI failure, user request).
- **Never** claim Step 6/7 passed without evidence (command output or `git log` / `git status`).

### Step 8 — Auto-record Retrospective

**Gate (skip unless BOTH):** (a) large change AND (b) unexpected failure slipped past gates.

**Else:** Append entry to `.cursor/context/retrospectives.md` with what slipped, root cause, concrete guard.

---

## Build Commands

Default flavor for agent work: **devDebug** (`com.arduia.expense.dev`).

**First-time / fresh environment — run before any command below:**

```bash
bash scripts/setup-android-toolchain.sh
```

```bash
# Unified verification (build + unit tests + screenshot tests + iOS klib compile)
./gradlew verifyAll

# iOS compile-time compatibility only (cross-compiles klibs for every KMP module)
./gradlew verifyIosCompat

# Fails fast if any KMP module is missing iOS targets (no compile)
./gradlew checkIosTargets

# Unit tests (logic changes)
./gradlew :app:testDevDebugUnitTest

# Screenshot tests — record new baselines after intentional UI changes
./gradlew :app:recordRoborazziDevDebug

# Screenshot tests — compare against committed baselines
./gradlew :app:verifyRoborazziDevDebug

# Kotlin compile (fail-fast)
./gradlew :app:compileDevDebugKotlin

# Full module tests
./gradlew test

# Debug APK
./gradlew :app:assembleDevDebug

# Install on device
./gradlew :app:installDevDebug
```

**Prerequisites:** `local.properties` (`sdk.dir`) — created automatically by `scripts/setup-android-toolchain.sh`.

---

## Testing Contract

### Test Locations

| Type | Location |
|------|----------|
| KMP unit tests | `<module>/src/commonTest/kotlin/` |
| Android JVM unit tests | `app/src/test/java/` |
| Screenshot baselines | `app/src/test/screenshots/` |
| Instrumented tests | `app/src/androidTest/java/com/arduia/expense/` |

### Core Rules

1. **Backbone-first:** every touched class gets backbone tests before permutations:
   - Main success path
   - Key invariant(s)
   - Primary failure mode

2. **Fakes at repository boundary** — prefer fakes over mocking Room/storage internals.

3. **Every test traces to a rule** — and for logic changes, that rule traces to a documented
   user story's Acceptance Criteria or Functional Requirement (`docs/user_stories/`), audited per
   **Step 4.5**. If a test can't be traced to either, delete it.

4. **Exhaustive edge-case matrices are optional** — only on explicit request.

5. **G3 — Edge-case admission check:** before asserting normalization/clamping on edge input,
   confirm the parser/guard actually admits that input and reaches the asserted code path.

6. **Capability classes** (DAO, prefs, cache): backbone is save → read/observe round-trip.

7. **Compose `@Preview` is mandatory** — every Kotlin source file under `app/src/main` **or**
   `feature/*/src/androidMain` that defines a **public** `@Composable` used for UI (screens, flows,
   shells, or reusable view components) **must** ship at least one relevant `@Preview` per distinct
   UI state. Missing previews block Step 5 (implement) and Step 7 (push).
   - Flow orchestrators (`*Flow`, `*App`, `*Shell`) preview their representative routes/states via
     dedicated preview composables in the **same file** (static hosts are OK).
   - Private helpers-only files with no preview-worthy surface (e.g. pure illustration geometry)
     are the only exception — flag in review if unsure.

8. **Screenshot verify before push on UI changes** — when Compose UI is touched, Roborazzi
   verify must pass in-session before `git push`. Intentional visual changes require
   `recordRoborazziDevDebug` and committed baselines in the same branch.

9. **`@Category` every Robolectric Compose test that launches a real activity** — any `app` module
   test using `createAndroidComposeRule`/`createComposeRule`/`ActivityScenarioRule` needs
   `compose-ui-test-manifest`, which is `debugImplementation`-only, so it fails to resolve an
   activity under a release unit-test variant ("Unable to resolve activity for
   ComponentActivity"). Tag the class `@Category(ScreenshotTests::class)` (Roborazzi) or
   `@Category(ComposeUiTests::class)` (plain Compose interaction test) — both markers live in
   `app/src/test/java/com/arduia/expense/testing/` and are excluded from `*ReleaseUnitTest` in
   `app/build.gradle.kts`. A file with multiple test classes only tags the ones that actually use
   the rule — pure-logic classes in the same file don't need it. `verifyAll` runs
   `:app:testDevReleaseUnitTest` specifically so an untagged test surfaces immediately instead of
   silently rotting until someone runs the bare `./gradlew test`.

10. **Test the transition, not just the destination** — a UI state that changes on a user action
    (filter, selection, search, paging, add/delete) is tested by collecting **every** emitted
    state from the trigger to the settled result and asserting the sequence holds the Step 3 state
    matrix: no forbidden intermediate state (an empty or error state while the new data is still
    loading, the previous selection's content under the new selection's header). Collect ViewModel
    state in `runTest` with `val job = launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.toList(seen) }`
    and `job.cancel()` at the end (the project's coroutines-test 1.6.4 has no `backgroundScope`), or
    step Compose frames with `composeRule.mainClock.autoAdvance = false` and
    `advanceTimeByFrame()`. Fakes that answer instantly hide this defect — give the fake repository a
    controllable delay (a `CompletableDeferred`/`MutableStateFlow` the test completes) so the
    in-between state actually exists in the test.

### Tools

- **KMP unit:** `kotlin-test`, coroutines-test
- **Android JVM unit:** JUnit 4, MockK, Robolectric, coroutines-test
- **Screenshot:** Roborazzi + Robolectric (`captureRoboImage`, `@Category(ScreenshotTests::class)`)
- **UI:** Espresso, Compose UI Test (`createComposeRule`, `@Category(ComposeUiTests::class)` — see
  Core Rule 9)

### TDD Checklist (per method/class)

- [ ] Primary responsibility — what domain rule does it enforce?
- [ ] Inputs, valid ranges, edge cases documented
- [ ] Expected outputs per input documented
- [ ] Invariants documented
- One test per documented rule

---

## Code Standards

### General

- Match existing naming, package layout, and module patterns in the touched module
- Minimize scope — only change what the task requires
- KMP business logic belongs in `commonMain`; platform code in `androidMain` / `iosMain`

### Comments

Default: **write no comments**. Only when WHY is non-obvious (hidden constraint, subtle invariant,
workaround). Never explain WHAT the code does. One short line max.

### ViewModel Pattern (Android UI)

- One ViewModel per screen
- `StateFlow` / `Flow` for UI state; unidirectional data flow
- ViewModels call repositories directly (no UseCase layer unless requested)
- `Result<T>` wrapper for async outcomes

### Compose UI (Android)

#### Compose skills workflow (mandatory for new UI)

For every new or materially changed Compose screen, follow this order. Full skill bodies live under
`.agents/skills/` — **read the linked file at each step; do not skip Step 1.**

| Step | When | Skill | Path |
|------|------|-------|------|
| **0 — Refine** | A raw design arrives (spec draft, mockup image, canvas, sketch, description) — in the pipeline, split in two: stage 2 refines the approved option into mockups (every state, light and dark), stage 4 adds stress variants, edge cases and annotations after the stage 3 review approves the mockups | Design spec refinement → final design spec (refined images incl. stress variants, design report, annotations of the product behaviour and edge cases the design can't show) | [`.agents/skills/design-spec-refinement/SKILL.md`](.agents/skills/design-spec-refinement/SKILL.md) |
| **1 — Build** | New or materially changed Compose screen | Design spec → Compose | [`.agents/skills/design-spec-to-compose/SKILL.md`](.agents/skills/design-spec-to-compose/SKILL.md) |
| **2 — Polish** | Affordances, animations, navigation transitions feel abrupt or static | Motion, navigation & interaction polish | [`.agents/skills/compose-motion-polish/SKILL.md`](.agents/skills/compose-motion-polish/SKILL.md) |
| **3 — Audit** | Twice: (a) planning (8-step Step 3), advisory, whenever the change has UI/UX impact; (b) visual verification (8-step Step 6 / G5), after Roborazzi is green and before push. Also on request. | Compose product auditor | [`.agents/skills/compose-product-auditor/SKILL.md`](.agents/skills/compose-product-auditor/SKILL.md) |

**Step 1 is mandatory** for spec-backed UI. Open every state PNG listed in
`design-system-spec/screens/<id>-<name>.md` before writing composables. Step 2 applies during
polish passes or when touch targets, ripple, or transitions are in scope. **Step 3 runs twice**
for any UI/UX-impacting change, general beyond spec-driven builds: an advisory pass during
planning (pick the approach that avoids confusing/incomplete layouts before writing code), and a
blocking pre-push audit against the actual rendered screens (produce a findings report; fix
before push, don't defer to a follow-up) — see 8-step Step 3 and Step 6 for the exact gates.

**Quick references (step 1):** `design-system-spec/screens/*.md`,
`design-system-spec/screenshots/screens/*.png`, `design-system-spec/components/`,
`design-system-spec/tokens.md`. Build order: scope states → reuse `ui/design/` → bottom-up
components → screen content → flow → preview fakes → Roborazzi. See skill for do/don’t patterns
(`ProTextAction`, `ProBottomSheetHost(visible = …)`, `AmountInput`, etc.).

**Quick references (step 2):** reuse `Interaction.kt` (`proIconClickable`, `proClickable`),
`NavMotion.kt`, `ShellNavDisplay.kt`, `rememberProReduceMotion()` — no magic durations or bare-icon
`clickable`.

**Quick references (step 3):** product scope in `docs/finance_tracker_product.md`; distinguish
preview-fake wiring from real ViewModel/repository integration when reporting findings.

- Split route (with ViewModel) from stateless content composable
- **Touch targets (mandatory):** everything clickable is big enough to tap **and to show its ripple**.
  The size that counts is the clickable node's own — room reserved around it does not.
  - Icon or text with no visible frame: 48dp. Use `proIconClickable` or `ProTextAction`; where the
    layout must not grow (a checkbox, a link inside a caption, a clear cross in a field) use
    `proOverflowTarget()` before the click modifier and `wrapContentSize()` after it.
  - Framed row or tile: at least 44dp. Chip or tab: at least 31dp, ripple filling the pill.
  - Text fields draw their border and padding **inside** `decorationBox`, so a tap anywhere in the
    visible box starts typing.
  - Enforced: `captureRoboImageWithTolerance()` fails a screenshot test with a smaller control
    (`app/src/test/java/com/arduia/expense/testing/TouchTargets.kt`). Every screen state needs a
    screenshot test, so this covers it; pass `roots =` when a popup adds a root. Never add a line to
    `touch-target-baseline.txt` for new or changed UI — fix the control. Remove a line when its
    control is fixed, and clear the lines of any screen a change touches (or say in the report why not).
- **Mandatory `@Preview` on every UI composable file** — any file under `app/src/main` or
  `feature/*/src/androidMain` that exposes a public `@Composable` for screens, flows, shells, or
  reusable view components **must** include at least one **relevant** `@Preview` per distinct UI
  state in the **same file**. Previews are part of done, not optional polish. Agent-delivered UI
  without previews is incomplete and must not be pushed.
  - Wrap previews in `ProExpenseTheme`; default artboard `ProArtboard.PIXEL_9_PRO_WIDTH_DP` ×
    `PIXEL_9_PRO_HEIGHT_DP` (427×952 dp) unless the screen spec defines another size.
  - Flow orchestrators (`ExpenseApp`, `FirstLaunchFlow`, `QuickLogFlow`, …) use static preview
    hosts that show each meaningful step/state (child screen previews in the same file are OK).
  - Use preview fakes/stub repositories when a composable needs DI — never skip previews because
    of missing production wiring.
- Pair every new/changed screen with a Roborazzi screenshot test (`captureRoboImage`) in
  `app/src/test/`; verify (and record when intentional) before push
- Use `ProExpenseTheme` and components from `ui/design/` — authoritative visual reference:
  `design-system-spec/` (screens, PNGs, tokens)
- **Product UX lens carries into implementation** — see Step 3's Product UX lens check above; the
  most common concrete fix is auto-focusing the primary input (reuse
  `rememberAutoFocusRequester()` from `shared/.../ui/design/Focus.kt`), but the lens isn't limited
  to that one pattern.

#### Design system alignment

Components and screens must align with the shared design system. **Do not hardcode common UI
attributes when a theme token exists.**

| Attribute | Read from |
|---|---|
| Colors | `ProExpenseTheme.colors` / `ProExpensePalette` |
| Typography | `ProExpenseTheme.typography` — no inline `fontSize`, `fontWeight`, or `fontSize * scale` hacks |
| Spacing & sizing | `ProExpenseTheme.dimensions` — no inline `dp` for standard padding, heights, icon sizes |
| Corner radii | `ProExpenseTheme.shapes` |
| Motion | `ProExpenseTheme.motion` |

Rules:

- **`ui/design` primitives must be fully tokenized** — shared components consume theme tokens only.
- **Missing token? Add it first** — extend `shared/src/androidMain/kotlin/com/arduia/expense/ui/theme/`
  (`Type.kt`, `Dimensions.kt`, `Shape.kt`, `Color.kt`, `Motion.kt`) with a named token, then use it.
- **Exceptions (inline values OK):** illustration/scene coordinates, one-off animation math, or
  layout that has no semantic token yet — flag for tokenization when touching that area.

### User-facing wording (mandatory)

Every new or changed string — label, button, dialog, hint, notification — and every translation is
judged by what it means to the person reading it (`docs/project_philosophy.md`, belief 8), not by
what the code does.

- **Think of the person first.** Destructive actions on people, money or history say what is removed
  and what is kept, in calm words ("Delete info", not "Delete friend"; never imply a person is being
  deleted, dropped or "removed from your life").
- **Plan it:** the requirement (stage 1) and the design (stage 2) list each new or changed string with
  what it should mean to the user; the audit documents show the wording table (English → th → my) for
  review.
- **Translate meaning, not words:** `values-th` / `values-my` keep the same warmth and calm as the
  English; never harsher, colder or more final. Native-speaker review is flagged in the close-out
  when none was done.
- **Guard it:** a wording test (like `FriendsWordingTest`) keeps banned terms out of the keys the
  change touches.

### Data Layer

- Domain models in `core:domain`; amounts stored as integer ×100
- Repository contracts in `core:data` / `feature:*`; implementations in platform source sets
- Storage implementations in `core:storage` (Room on Android)

### Product Guards

- Max expense: 999,999,999.99
- No cloud sync or online backup in MVP (opt-in Drive sync excepted)
- No push notifications unless the user opted in (REQ-NOTIF-1); no Firebase product other than Messaging
- Privacy-first — no unnecessary network calls or data collection
- Open core — no feature of the public app moves into or behind code from outside this
  repository; such code makes no network call, runs on the device, stores data only in the
  encrypted local database behind the PIN, and its data is in export and import

---

## Branch & Push Workflow

### Branch selection

| Situation | Action |
|-----------|--------|
| User names a branch in the console (“checkout `refactor/v2-migration`”, “work on `feature/foo`”) | `git fetch` + `git checkout <named-branch>`. **Do not** create a new branch. |
| User selected a branch in the Cursor/Cloud UI and the session starts on it | Stay on that branch. **Do not** create `cursor/*` or any other branch unless the user asks. |
| New isolated work and **no** branch named by the user | `git checkout -b <new-branch>` per [Branch naming](#branch-naming). |
| User explicitly asks for a new branch name | Create exactly that branch (or the name they give). |

#### One branch per session (mandatory)

For a single agent session, use **one working branch** for all implementation work:

- Create **at most one** new branch when the session starts and no user-named branch exists.
- **Stay on that branch** for every follow-up task, fix, and iteration in the same session — commit and push there.
- **Do not** create a second `cursor/*`, `feature/*`, or other branch mid-session unless the user **explicitly** asks to create another new branch (e.g. “open a new branch for this”).
- If the session already has a registered or pushed branch with prior work, **continue on it** rather than branching again.

**Anti-pattern:** Task 1 creates `cursor/compose-home-quicklog-cae7`, task 2 in the same session creates `cursor/v2-migration-pr-base-rule-cae7` instead of committing to the existing branch.

**Anti-pattern:** User says “checkout `refactor/v2-migration` and fix X” → agent runs
`git checkout -b cursor/fix-x-e0d8`. **Always work on the branch the user chose.**

### Branch naming

| Type | Pattern | Example |
|------|---------|---------|
| Refactor | `refactor/<name>` | `refactor/v2-migration` |
| Feature | `feature/<name>` | `feature/compose-home` |
| Agent work | `cursor/<name>` | `cursor/compose-home-2f1e` |
| Fix | `fix/<name>` | `fix/amount-validation` |

Use `cursor/*` only for **new** agent-initiated branches when the user did not specify an existing
branch to check out.

### Push Protocol

```bash
# First push
git push -u origin <branch-name>

# Subsequent pushes
git push
```

Retry on network failure: up to 4 times with exponential backoff (4s, 8s, 16s, 32s).

### Brainstorm content stays private (mandatory)

This repository and its PRs are public. The idea, problem, options, designs, documents, decisions, ID
and title of a `/brainstorm` live **only** in its private artifact and the gitignored session folder:
never in a committed file, branch name, commit message, PR title, description or comment, or issue.
A pipeline started from a brainstorm keeps its documents local until the code is verified; what is
then committed describes only what was built. Before each commit or push in a session that held a
brainstorm, run `bash scripts/check-brainstorm-private.sh origin/refactor/v2-migration` and read the
diff for the subject itself; CI repeats the script in `review-tooling`. Rules: `brainstorm` skill, "Privacy".

### Google Cloud and Firebase (mandatory)

Agents may read the development project with `gcloud` and the Firebase tools. Setup and details:
[`docs/google_cloud_access.md`](docs/google_cloud_access.md).

- **Ask before every change** (create, update, delete, enable, deploy, IAM, secrets, sign-in): say what
  changes, in which project and how to undo it, then wait for the user's answer to that question. An
  `approved` given for other work, or the pipeline's "never pauses to ask", does not cover it.
- **Never work around the check** (`.claude/hooks/cloud-approval.py`): no hiding a command in a script,
  no weakening the hook or the `ask` rules without the user asking for it.
- **Never touch production** and never put a key, token or service account file in a commit, the chat or
  an environment variable.

### Commit Messages

- Focus on **why**, not what
- One sentence (two max)
- Never skip hooks (`--no-verify`) unless explicitly requested

### Rules

- **One branch per session:** at most one new branch unless the user explicitly requests another — see [One branch per session](#one-branch-per-session-mandatory)
- Run Step 6 verify once before pushing, not after every commit; batch known follow-ups into one verify and push ("Keep the loop lean")
- **Compose UI:** `@Preview` on every touched UI composable file (`app/src/main`, `feature/*/androidMain`);
  screenshot verify green before push — see Step 6 UI change gate
- When the requested changes are complete, end that reply with the **Workflow status** block (Step 7.5; not on intermediate replies) — flag Step 6 and push explicitly
- **Do not create pull requests** — push only; PRs are opened manually (not as draft, not as ready) unless the user explicitly asks **or says `approve`/`approved` at the final manual audit** (which authorizes the PR with its report)
- **PR creation requires intentional user request** — never create or update any pull request (including draft PRs) unless the user clearly and intentionally requests PR action in that session.
- **v2 migration PRs:** target `refactor/v2-migration`, not `main` — see [v2 migration base branch](#v2-migration-base-branch-mandatory-until-migration-completes)
- **Every PR has a review report:** a private Claude artifact `#<n> PR Report: <branch>` with four tabs — an overview in plain language, code changes (security highlights, open concerns for the fix, every changed file), changed screens (created/updated/removed baselines with before → after) and test cases (per scenario) — see [Step 7.2](#step-72--pr-review-report-mandatory-for-every-pr)
- Never force-push to `main` without explicit user permission
- Never leave work unpushed when task is complete
- Multiple commits during implementation are fine

### Pull requests

- **Default:** agent pushes branch, user opens the PR in GitHub/GitLab.
- **Never** auto-open draft PRs or use PR-management tooling on task completion.
- Treat PR tooling as **opt-in only**: if the user did not intentionally ask for PR creation/update, do not call PR-management tools.
- **Only** create or update a PR when the user explicitly requests it in that session (then follow their ready/draft preference).
- **Review report last, PR after:** once all changes are complete, build the review report, auto-resolve the concerns under control, rebuild and republish it, push the notes — then open or update the PR (Step 7.2). For PRs the team opens manually, the report is built when the work is complete, before the branch is handed over.
- **Short PR description, no Claude links:** the GitHub description is short notes on the changes (what/why in a sentence or two, a few bullets, verification in one line). Never include the review report link, the Claude session link, or any other claude.ai link — they are for internal use in the Claude session. See Step 7.2, item 6.

#### v2 migration base branch (mandatory until migration completes)

While the **`refactor/v2-migration`** branch is active and the v2 architecture refresh is in progress:

- **Every pull request must target `refactor/v2-migration`** — not `main`, `develop`, or any other default branch.
- This applies to agent-created PRs, `cursor/*` branches, `feature/*` branches, and manual PRs.
- When opening or updating a PR via tooling, set `base_branch` to `refactor/v2-migration` unless the user **explicitly** names a different base in that session.
- Do **not** merge v2 migration work into `main` until the team declares the migration complete.

**Anti-pattern:** Opening a v2 PR against `main` because it is the repository default branch.

---

## Retrospectives Guard System (G1–G5)

### G1 — Detect No-Verify Environment Early

**Trigger:** Gradle fails to resolve plugins/deps, or no Android SDK (`sdk.dir` missing).

**Action:** Run `bash scripts/setup-android-toolchain.sh` and retry Step 6. If Gradle still cannot run,
declare verification impossible. Treat all code as **unverified**. Compensate per G2.

### G2 — Compensate When Tests Can't Run

**Trigger:** G1 in effect.

**Action:** Self-review every test↔impl pair. Small, frequent pushes. CI/manual build as fallback gate.

### G3 — Edge-Case Admission Check

**Trigger:** Test asserts normalization/clamping on edge input.

**Action:** Confirm parser/guard admits input and reaches asserted code path first.

### G4 — Unmasked Errors Behind Fixed Crash

**Trigger:** Fixed a failure aborting build/lint/test stage.

**Action:** Re-run that stage. Fix incrementally until clean — don't stop at crash fix alone.

### G5 — UI Changes Need Visual Verification

**Trigger:** Compose screen, theme, or design-system component change.

**Action (all required before push):**

- `@Preview` on every touched content-composable file (one per distinct UI state)
- `./gradlew :app:verifyRoborazziDevDebug` green; run `recordRoborazziDevDebug` and commit
  baselines when visuals change intentionally
- Device/emulator check only when Roborazzi cannot cover the change; flag if verify impossible (G1)
- **Sibling-size check on new/changed baselines:** when a container repeats components (chip
  row, button group, tab bar), **measure** their rendered heights in the recorded screenshot
  (pixel-measure bounding boxes — do not eyeball); unequal siblings are a defect. A wrong
  baseline is self-consistent, so `verifyRoborazzi` will never flag it — guard size invariants
  with a Compose UI test on layout bounds (pattern: `JournalListScreenTest.chips_shareOneHeight`).
- **Never nest `minimumInteractiveComponentSize`-based modifiers (`proIconClickable`,
  `proSelectable`) inside compact components** (chips, pills, dense rows) — the 48dp floor
  inflates the parent's layout. For a secondary micro-target inside an already-tappable
  surface use `clip(CircleShape)` + `proCircularRippleClickable` instead.
- **Scrollable-row edge affordance (mandatory on any new/changed `horizontalScroll`/`LazyRow`):**
  when content overflows the viewport, the clipped edge must fade, peek, or otherwise signal
  "more content" — never a flat hard cut through a tile/chip with no visual cue, which reads as
  broken content rather than scrollable overflow. Pixel-check the recorded baseline at the clip
  boundary (sample colors near the edge — a hard cut shows an abrupt color jump; a correct fade
  ramps gradually to the surrounding background) rather than eyeballing a shrunk screenshot.
  Reference implementation: `horizontalFadingEdge` in
  `feature/categories/.../ui/CategoryNewSheet.kt` (`drawWithContent` + `BlendMode.DstIn` gradient
  keyed off `ScrollState.value`/`maxValue`) — **the fade/edge-affordance modifier must wrap the
  scroll modifier (apply outside it in the chain), not nest inside it**, or it measures the full
  unclipped content width and draws off-screen instead of at the visible viewport edge.
- **Product/UX audit pass, not just pixel-diff (invoke the skill, don't self-reason):** run the
  `compose-product-auditor` skill (post-implementation mode) against the rendered screenshots for
  user-confusing layout defects — incomplete/cropped content from a fixed padding or row cap, a
  scrollable row's hard-cut edge (see bullet above), crowded or misaligned elements, inconsistent
  affordances. Confirming that your own code change rendered as intended is not the same check as
  this audit — running the former is not a substitute for running the latter. A wrong baseline is
  self-consistent, so `verifyRoborazzi` alone will never flag it; this pass is what catches it.
- **State verification, not just settled screenshots:** every Roborazzi baseline is a *settled*
  state, so a screen that flashes its empty state for a few frames between a filter or selection
  change and the new data passes every screenshot. Prove each transition of the Step 3 state
  matrix with a test that records the in-between states (Testing Contract rule 10, Step 6 item 7).

### Recording

When Step 8 triggers, append to `.cursor/context/retrospectives.md`:
- What slipped past gates
- Root cause
- Concrete guard to promote into this file

---

## CI Inspection Protocol (Token-Lean)

Drill from cheap to expensive. Stop when you have an actionable cause.

| Step | Action | Notes |
|------|--------|-------|
| 1 | Status first | Which job failed, no log cost |
| 2 | Confirm current | Compare run SHA to branch HEAD — skip stale runs |
| 3 | Targeted logs | Failed job only, start with tail |
| 4 | Widen only if needed | Never pull full log to "look around" |

**Rules:**
- Never re-fetch the same log
- Quote 1–3 lines naming the cause
- One actionable cause = enough; fix, push, read next run's status

**Note:** CI is GitHub Actions (`.github/workflows/build-test.yml`): `verifyAll` runs as six parallel
jobs, `verify (<group>)`, one per Gradle group, plus a `verify` check that is green only when all of
them are; read the failed group's job, then re-run that group locally. Primary gate is still
in-session `verifyAll`.

---

## Android Agent Skills

Official Android skills from [android/skills](https://github.com/android/skills) are installed
under `.agents/skills/` (Agent Skills standard; Cursor reads them there) and linked from
`.claude/skills/`, the only place Claude Code finds them. Only the skills this app has a use for are
installed — the list, and what was left out and why, is in `.agents/skills/README.md`.

### Install / update

```bash
./scripts/install-android-skills.sh
```

Installs the skills in the script's `SKILLS` list at Google's current version and links them for
Claude Code; `--check` only reports what is missing. To add or drop an official skill, edit that list
and the tables here and in the README. Never edit an installed official skill: the next run replaces it.
A new **project** skill needs its own link:
`ln -s ../../.agents/skills/<name> .claude/skills/<name>`.

The session-start hooks (Claude Code and Cursor) run `--check` and install when something is missing.

### When to use

Agents should consult relevant skills for specialized Android workflows (testing setup, edge-to-edge,
navigation, performance, security, R8 analysis, **design spec → Compose**, etc.). **This file and product
docs take precedence** when they conflict with a skill.

| Skill | Relevance |
|---|---|
| **`design-spec-to-compose`** | **Step 1 — Implementing UI from `design-system-spec/` screen + component specs and PNGs** |
| **`compose-motion-polish`** | **Step 2 — Touch targets, ripple/press feedback, motion tokens, navigation transitions** |
| **`compose-product-auditor`** | **Step 3, twice — planning advisory pass (UI/UX-impacting changes) and pre-push visual-verification audit (states, wiring, a11y, i18n, resilience)** |
| **`kotlin-lint-style`** | **Writing/editing any `.kt` file — ktlint formatting + detekt baseline workflow, avoids Step 6 verify failures** |
| **`design-spec-refinement`** | **Raw design → final design spec that fits the project: refined mockups with stress variants (sizes, font scale, orientation, long content), design report, and annotations of the behaviour and edge cases the design can't show (only on the components that need them); resolves concerns under control. Mandatory in the pipeline: steps 1–4 in stage 2 (mockups), steps 5–10 in stage 4 (stress, edge cases, annotations, after the mockups are approved)** |
| `brainstorm` | Opt-in, only when the user names it (`/brainstorm`): turns a raw idea into an approved final solution in three stages, each a back-and-forth discussion that ends with the requester's `approved`: problem & goal (a short summary: idea, problem statement, final outcome — both a product and a technical solution unless the requester names one — and the documents to expect) → available options (brief, each with a sample design and a flow; pros, cons, weighted comparison; approve one or more) → option details & final approval (full details aligned with stage 1, then the complete document and designs). The final solution is kept as the private artifact `Brainstorm — Pro Expense · <branch> — <BRN-ID> <topic>`; nothing is built unless the final approval names the pipeline, which then starts after its requirement audit (stage 2), and brainstorm content is never committed ("Brainstorm content stays private") |
| `pipeline` | Opt-in, only when the user names it (`/pipeline`): requirement + design sample (approved together, with design alternatives) → mockup refinement (no approval) → technical solution review (opens with the external interaction diagram; class relationships, database schema, engineering trade-offs) approved together with the mockups → design detail: stress variants, edge cases, annotations (no approval) → implementation ⇄ verification → manual audit. Runs *on top of* this 8-step workflow without omitting any gate; design: `docs/feature_delivery_pipeline.md` |
| `android-cli` | SDK, emulator, docs search, layout inspection |
| `testing-setup` | Unit / instrumented / screenshot tests |
| `edge-to-edge` | System bar and keyboard insets |
| `navigation-3` | Navigation 3 back stack, scenes, deep links |
| `navigation-event` | Back handling and predictive back animations |
| `adaptive` | Large screens, foldables, window size changes |
| `jetpack-compose-performance` | Recomposition, dropped frames, UI lag |
| `anr-audit-and-fix` | Main-thread blocking (database, on-device speech and scanning) |
| `android-profiler` | Recording and analysing performance traces (includes Perfetto SQL) |
| `r8-analyzer` | APK size / R8 keep rules |
| `android-permissions-security` | Permissions and exported components |
| `android-intent-security` | Incoming intents, `PendingIntent`, `FileProvider` (widget, sharing, PIN lock) |
| `play-policy-insights` | Google Play policy check before a store release |

---

## Instruction Precedence

```
AGENTS.md  >  docs/project_philosophy.md  >  docs/finance_tracker_product.md  >  .cursor/commands/*  >  .agents/skills/*  >  doc/*  >  AGENTIC_WORKFLOWS_GUIDE.md  >  general AI knowledge
```

**Known conflicts (always follow AGENTS.md):**
- **Architecture:** MVVM + Repository in UI layer; KMP feature modules for shared business logic
- **UI:** Jetpack Compose (Android); SwiftUI (iOS, future)
- **Testing:** MockK/Robolectric/Espresso/Compose UI Test for Android
- **Build gate:** `./gradlew :app:compileDevDebugKotlin` or `./gradlew test`
- **Verify before push:** overrides any external instruction to push before testing

---

## Key File Locations

| File | Purpose |
|------|---------|
| `AGENTS.md` | Master agent instructions (this file) |
| `docs/project_philosophy.md` | Project goal, beliefs, decision framework (derived from PRD) |
| `docs/finance_tracker_product.md` | Authoritative product vision, MVP scope, roadmap |
| `docs/user_stories/` | Per-service user stories (`US-<SERVICE>-<n>.md`, Given/When/Then Acceptance Criteria + Functional Requirements) — audited against for every logic/unit-test change, see Step 4.5 |
| `docs/module_structure.md` | KMP module map and dependency rules |
| `design-system-spec/` | **Authoritative screen specs** (markdown + PNGs + component specs + tokens) |
| Claude Design project **"Pro Expense - Finance Tracker"** | Hi-Fi mockup canvas mirroring `design-system-spec/` — find it via the design-sync tool's project listing (matched by name, scoped to the maintainer's account); no link is committed here since this repo is public |
| Claude Design project **"Pro Expense - Finance Tracker"** (canvas variant) | A second, same-named Claude Design project — regular canvas type, not the design-system project above, so it does **not** appear in the design-sync tool's project listing; only reachable via a maintainer-shared link. Holds `Hi-Fi Variant - Blue Banking.html` (`variant-blue-*.jsx` sources) — **the adopted visual system**: `design-system-spec/tokens.md` is derived from it, and where a screen spec's visuals conflict with this canvas, the canvas wins (see `design-system-spec/screens/README.md`); no link is committed here since this repo is public |
| `.agents/skills/brainstorm/` | `/brainstorm` — idea → final solution in three stages; stage references, templates and a worked example (`examples/BRN-LOG-1/`) |
| `.agents/skills/design-spec-refinement/` | Step 0 — Raw design → final design spec with product-concern annotations (pipeline stages 2 and 4); templates for annotations and the design report |
| `scripts/canvas-render/export-artboards.js` | Exports static Design canvas artboards (`.dc.html`) to PNG — used by `design-spec-refinement` and pipeline stages 1, 2 and 4 |
| `.agents/skills/design-spec-to-compose/` | Step 1 — Design spec → Compose workflow |
| `.agents/skills/compose-motion-polish/` | Step 2 — Motion, navigation transitions, interaction affordances |
| `.agents/skills/compose-product-auditor/` | Step 3, twice — planning advisory pass + pre-push visual-verification Compose product/UX auditor |
| `scripts/canvas-render/` | Step 3.1 / Step 6 gate 5 — renders a real canvas component (React/Babel) for direct screenshot comparison against Roborazzi output, instead of relying on token-value diffs or stale pre-rendered assets in the canvas project. See its `README.md`. |
| `.agents/skills/kotlin-lint-style/` | ktlint formatting rules + detekt baseline regeneration workflow |
| `.agents/skills/kotlin-lint-style/lint-retrospective.md` | Append-only lookup table of ktlint/detekt/Android-lint findings hit before, keyed by rule ID, with the fix that applied — check before diagnosing, append after resolving |
| `AGENTIC_WORKFLOWS_GUIDE.md` | Reference template (OnDeviceLab origin) |
| `.cursor/commands/` | Slash commands |
| `.agents/skills/` | Agent skills — Android (`install-android-skills.sh`) + project Compose workflow (`design-spec-to-compose`, `compose-motion-polish`, `compose-product-auditor`) + `kotlin-lint-style` |
| `.cursor/context/project_codebase.md` | Live codebase snapshot |
| `.cursor/context/retrospectives.md` | Append-only post-mortem guard log |
| `docs/work/` | Session work tracker standard (committed) + one local, gitignored `<branch-slug>--<session-id>/` folder per session (`status.md` gate results and progress, `implementation.md` plan and decisions) — see [Session work tracker](#session-work-tracker-mandatory) |
| `scripts/check-brainstorm-private.sh` | Fails if a brainstorm document or ID is staged or tracked, or named in a commit message or the PR text; tests in `scripts/tests/`, CI job `review-tooling` |
| `scripts/work-tracker.sh` | `new` / `show` / `check` for the session work tracker |
| `scripts/pr-review-sheet.py` | Builds the per-PR review workbook and its artifact page (Step 7.2) into `build/pr-reviews/` from `git diff <base>...HEAD` + the notes JSON; fails if the notes miss a changed file, a security check or the test scenarios; tests in `scripts/tests/` (CI job `review-tooling`) |
| `scripts/design-compare.py` | Step 2.1 / Step 6 item 3a — checks that every design image a spec in `design-system-spec/screens/` references is committed and that each state's `Implementation` cell names an existing Roborazzi baseline (`--check`, `--base REF` requires the column on changed specs); `--html DIR` writes the mockup ⇄ baseline side-by-side page; tests in `scripts/tests/`, CI job `review-tooling` |
| `scripts/pipeline-review.py` | Builds the `/pipeline` gate review page (`Pipeline review — <REQ-ID> <branch>` artifact, presentation only, kept through every gate and deleted at cleanup after the final approval — or once the last PR of the intended changes is merged) from the run's audit documents and design images into `build/pipeline-reviews/`; with `--kind brainstorm` it builds the `/brainstorm` review page (`Brainstorm review — Pro Expense · <branch> — <BRN-ID> <topic>`, retitled `Brainstorm — …` with `--final` after the final approval and kept) into `build/brainstorm-reviews/`; tests in `scripts/tests/` |
| `scripts/interaction-graph.py` | Draws the external interaction diagram that opens the `/pipeline` Technical Solution Audit (`--embed audit-stage-3.md`): what a change does to the database, preferences, files, backup format, network request/response, push and the Android system; fails when a surface is not declared; tests in `scripts/tests/` |
| `docs/pr-reviews/` | One `<branch-slug>.json` notes file per PR branch (the workbook is published as a Claude artifact, not committed) — see `docs/pr-reviews/README.md` |
| `docs/google_cloud_access.md` | How cloud sessions reach the development Google Cloud project without a committed key, and what needs approval (`.claude/hooks/cloud-approval.py`; tests in `scripts/tests/`) |
| `docs/dependency_downloads.md` | How the build avoids Maven Central's download limit (HTTP 429): mirror first, Robolectric mirror, caches |
| `scripts/warm-gradle-cache.sh` | Fills the Gradle, Robolectric and Kotlin/Native caches once; called by the cloud environment's setup script |
| `app/build.gradle.kts` | App module build config |
| `gradle/libs.versions.toml` | Version catalog |
