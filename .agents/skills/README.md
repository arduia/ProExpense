# Android Agent Skills

Official [Android skills](https://github.com/android/skills) and this project's own skills, in the
[Agent Skills](https://agentskills.io/home) open standard.

**Source:** https://github.com/android/skills (Apache 2.0)

## Update

```bash
./scripts/install-android-skills.sh
```

Copies the skills in the script's `SKILLS` list from Google's repository and links them for Claude
Code. Needs only `git`. Add `--check` to report missing skills without changing anything.

## Layout

Each subdirectory contains a `SKILL.md` with YAML frontmatter. Cursor discovers these under
`.agents/skills/` automatically. Claude Code reads `.claude/skills/`, which holds a symlink to each
skill here.

**Project skills** (not overwritten by `install-android-skills.sh`):

Compose implementation workflow — run in order for new UI; linked from `AGENTS.md` § Compose UI:

| Step | Skill | Path |
|------|-------|------|
| 0 — Refine | `design-spec-refinement` | `.agents/skills/design-spec-refinement/SKILL.md` |
| 1 — Build | `design-spec-to-compose` | `.agents/skills/design-spec-to-compose/SKILL.md` |
| 2 — Polish | `compose-motion-polish` | `.agents/skills/compose-motion-polish/SKILL.md` |
| 3 — Audit | `compose-product-auditor` | `.agents/skills/compose-product-auditor/SKILL.md` |

Feature workflows — opt-in, only when the user names them:

| Skill | When | Path |
|-------|------|------|
| `brainstorm` | Raw idea → approved final solution (3 stages); optional hand-off to `pipeline` | `.agents/skills/brainstorm/SKILL.md` |
| `pipeline` | Approved requirement → working feature (7 stages) | `.agents/skills/pipeline/SKILL.md` |

Cross-cutting — applies to any `.kt` file, not just Compose UI:

| Skill | Path |
|-------|------|
| `kotlin-lint-style` | `.agents/skills/kotlin-lint-style/SKILL.md` |

**Official Android skills** (installed/updated via `install-android-skills.sh`; do not edit them here,
an update replaces them):

| Skill | When to use |
|-------|-------------|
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

Chosen from Google's [full list](https://developer.android.com/tools/agents/android-skills/browse)
(reviewed 2026-12-24). Add one of these when its work starts:

| Skill | Add when |
|-------|----------|
| `glance-canonical-layouts`, `glance-appwidget-updates-and-memory` | The home screen widget is redesigned or moves to Glance |
| `litert-lm`, `litert-runtime`, `ml-kit-genai-prompt-api`, `ml-kit-genai-decision` | On-device AI moves beyond Vosk and Tesseract |
| `camerax` | The app gets its own camera instead of opening the phone's |
| `play-billing-library-version-upgrade` | A store build uses Play Billing |
| `appfunctions` | Exposing actions to device assistants is approved (privacy decision first) |
| `agp-9-upgrade` | AGP 9 upgrade; the skill says it is not for Kotlin Multiplatform projects |

The rest do not fit the app: cars, TV, Wear, XR, digital credentials, drawing, casting, native code,
porting from iOS, and the finished move from XML views to Compose.

## Precedence

Project `AGENTS.md` takes precedence over skill guidance when they conflict.

## Project skills at a glance

| Skill | When to use |
|---|---|
| **`design-spec-to-compose`** | **Step 1 — Building Compose UI from `design-system-spec/` screen + component specs and PNGs** |
| **`compose-motion-polish`** | **Step 2 — Touch targets, ripple/press feedback, motion tokens, navigation transitions** |
| **`compose-product-auditor`** | **Step 3 — Pre-merge audit: states, wiring, a11y, i18n, performance, sensitive data** |
| **`kotlin-lint-style`** | **Any `.kt` edit — ktlint formatting + detekt baseline regeneration workflow** |
