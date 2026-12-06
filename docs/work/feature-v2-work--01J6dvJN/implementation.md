# Implementation — feature/v2-work

> The why and how for this session. Written once at planning time, then amended as decisions
> change. Every plan produced in this session (including plan-mode output) is recorded here, on
> the branch. Live progress goes in `status.md`, not here.

## Goal and scope

REQ-UI-2: 48dp hit areas, shared press feedback, semantics and meaningful motion on every screen; shell navigation moved to Navigation 3 (TD-UI-2 option C).

**Non-goals:** layout/colour changes (REQ-UI-1), feature-internal navigation rewrite, data changes.

## Plan

Approved by the user: 2026-12-06 — stage 1 (REQ-UI-2, option A motion model) and stage 3 ("approved - option C Nav3").

The plan is the approved technical design `docs/technical_designs/app-shell/TD-UI-2.md` (Build plan section).

## Design and decisions

| Decision | Choice | Alternatives rejected and why |
|----------|--------|-------------------------------|
| | | |

## Files and modules

| Path | Change | Why |
|------|--------|-----|
| | | |

## Story and test traceability

| Story / scenario | Test or check |
|------------------|---------------|
| | |

Write `n/a` for changes with no logic or unit-test surface (docs, config, build files).

## Risks and unverified items

- none

## Decision log

> Decisions the agent took without asking after stage 3 was approved. The requester can overrule any row at the manual audit.

| # | Stage | Question | Options considered | Chosen | Why | Cost to change | Docs updated |
|---|-------|----------|--------------------|--------|-----|----------------|--------------|
| D1 | 3→5 | How far Nav3 reaches | shell only / also every feature's inner steps | shell only | inner steps already animate with `stepTransition`; keeps `feature:*` free of the dependency | each feature flow rewritten (≈9 modules) | TD-UI-2 |
| D2 | 3→5 | Keep a covered entry's typed state | custom overlay scene / `rememberSaveable` | `rememberSaveable` (QuickLog state, More step) | supported Nav3 path; also fixes rotation losing a typed amount | revert 2 files | TD-UI-2, REQ-UI-2 R7/C11 |
| D3 | 3→5 | Nav3 version | 1.0.1 / 1.1.x–1.2.x | 1.0.1 | Compose stays 1.9.x (1.9.5); smallest transitive bump | version bump + baselines | TD-UI-2 |
| D4 | 3→5 | Back-stack keys | `NavKey` + serialization plugin / sealed routes + id `Saver` | own `Saver` | no new plugin | add plugin, annotate keys | TD-UI-2 |
| D5 | 3→5 | Tabs on Nav3 | multiple back stacks / root entry + fade | root entry | REQ-NAV-1 tab → Home → exit unchanged | per-tab stacks | TD-UI-2 |
| D6 | 1 loop-back | REQ-UI-2 said "no new dependencies" and "predictive back out of scope" | keep / amend | amended to match option C | requester chose Nav3 | — | REQ-UI-2 |
| D7 | 4 | Stress variants without a canvas | draw artboards / stress the built screens | stress the built screens in stage 6 | resting layouts are unchanged; the hit-area walker measures every node at each scale | — | design report §8 |
| D8 | 5 | How the hit-area walker measures size | layout size / Compose touch bounds | touch bounds (Compose extends a small clickable to 48dp); targets cut off at the viewport edge are skipped | matches what a finger actually hits; a 24dp layout box is not a defect when its touch area is 48dp | small: one function in `HitAreaTest` | — |
| D9 | 5 | Switch rows (R2) | label the Switch / make the row the switch | whole row is one `Role.Switch` target via new shared `proSwitchRow` + `ProSwitch` (More, monthly budget, PIN setup, debt add, shared summary) | one tap target, one TalkBack stop, same as the existing More toggle rows; second use → extracted | medium: 5 rows + 1 component | — |
| D10 | 5 | Labels for category icon and colour tiles (R3) | new strings per icon / derive from catalogue id | "<Id> icon" / "<Id> colour" from the catalogue id plus `selected` state | no new string per icon; English ids are readable; a translated name list is a follow-up for i18n | small: one helper | flagged at manual audit |
| D11 | 5 | `PickerScreenShell` exit motion | keep / use backward exit | backward exit with RTL mirroring, like every other screen pop | the pop must slide the same way as system back (R5) | trivial | — |
| D12 | 6 | Ripple of the three unpadded switch rows (debt add, split summary, monthly budget) sits flush with the text | add row padding now / keep layout | keep layout | padding moves rest layout and baselines (R8); press-only cosmetic | small: padding + 3 baselines | flagged at manual audit |
