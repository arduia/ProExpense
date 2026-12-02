# Implementation — feature/v2-development

> The why and how for this session. Written once at planning time, then amended as decisions
> change. Live progress goes in `status.md`, not here.

## Goal and scope

Package the agreed requirement-to-working-feature process as an opt-in `pipeline` skill, per
`docs/feature_delivery_pipeline.md`.

**Non-goals:** changing the 8-step workflow, `work-tracker.sh`, the templates, or `docs/work/README.md`;
migrating `docs/user_stories/`; proving the Design canvas image export.

## Plan

Approved by the user: 2026-12-02, over the session (design doc iterated stage by stage), then
"implement relevant files by referencing the document, and create the PR".

1. `.agents/skills/pipeline/SKILL.md` — router: audit config, stage order, skip rules, gates, loop.
2. `references/` — one file per stage + `default-workflow-fit.md`.
3. `templates/` — requirement, technical design, audit documents, verification, stage table.
4. `.claude/skills/pipeline` symlink and one row in the `AGENTS.md` skills table.

## Design and decisions

| Decision | Choice | Alternatives rejected and why |
|----------|--------|-------------------------------|
| Skill location | `.agents/skills/pipeline/` + symlink in `.claude/skills/` | Copy in both dirs — drifts |
| Invocation | `disable-model-invocation: true`; used only when named | Auto-invoked — would hijack ordinary requests |
| Requirement location | `docs/product_requirements/<service>/` (placeholder, one definition in SKILL.md) | `docs/requirements/` — dropped by the user |
| Tracker | reuse `docs/work/<branch-slug>--<session-id>/` | new folder layout — needs tracker script changes |
| AGENTS.md change | one discovery row only | amending Steps 4.5/7.5 now — out of scope, listed as open items |

## Files and modules

| Path | Change | Why |
|------|--------|-----|
| `.agents/skills/pipeline/**` | new | the skill |
| `.claude/skills/pipeline` | new symlink | Claude Code discovery |
| `AGENTS.md` | +1 row | discoverability |
| `docs/feature_delivery_pipeline.md` | new (earlier commits) | design reference |
| `docs/work/feature-v2-development--01J6dvJS/` | new | session tracker |

## Story and test traceability

n/a — docs and skill files, no logic or unit-test surface.

## Risks and unverified items

- The skill has not been executed on a real feature; the Design canvas export step is untested.
- The `.claude/skills/pipeline` symlink is assumed to be followed by Claude Code; not verified here.
- Adoption needs amendments to `AGENTS.md` Steps 4.5/7.5, the Testing Contract and `docs/work/README.md`.
