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
- **Workflow** — Follow the 8-step gate system (central plugin + project gates in AGENTS.md). Verify
  in-session before pushing; end every implementation task with the **Workflow status** block.
- **Toolchain** — Run `bash scripts/setup-android-toolchain.sh` once per fresh environment before
  any Gradle command (writes `local.properties`, installs SDK 36 / build-tools 36.0.0).
- **Verify** — Default flavor `devDebug`. Preferred gate: `./gradlew verifyAll`. UI changes also
  require `@Preview` per state and a green `./gradlew :app:verifyRoborazziDevDebug` before push.
- **iOS compatibility** — every KMP module must declare `iosArm64()` + `iosSimulatorArm64()`;
  `checkIosTargets` fails the build if one is missing, `verifyIosCompat` cross-compiles iOS klibs
  (part of `verifyAll`). See `docs/ios_compatibility_plan.md`.
- **Central workflow** — the generic gate workflow, session tracker, PR review report, close-out block
  and the `/agw:*` skills come from the private **`agw`** plugin (repo `AgenticWorkflows`), not from this
  repo. Install once per clone: `claude plugin marketplace add arduia/AgenticWorkflows` then
  `claude plugin install agw@agentic-workflows --scope project` (needs git read access to that repo).
  Tools: `work-tracker`, `pr-review-sheet`, `pipeline-review` (run from this repo; base branch
  `refactor/v2-migration`, set `AGW_BASE_BRANCH` if the tools do not detect it).
- **Branches** — When the user names a branch, check it out; don't create a new one. One working
  branch per session. Never open pull requests unless explicitly asked.
- **Session records** — history lives in `docs/work/<branch-slug>--<session-id>/` and review notes in
  `docs/pr-reviews/<branch-slug>.json`; both formats are defined by the plugin.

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
(`design-spec-to-compose`, `compose-motion-polish`, `compose-product-auditor`) alongside the
official Android skills; `/agw:design-spec-refinement` comes from the plugin. `kotlin-lint-style` is cross-cutting — read it before/while editing
any `.kt` file to avoid ktlint/detekt failures. AGENTS.md and the product docs take
precedence when a skill conflicts.
