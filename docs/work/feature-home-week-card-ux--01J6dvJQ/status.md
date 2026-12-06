---
branch: feature/home-week-card-ux
base: refactor/v2-migration
session: cse_01J6dvJQeNtqAmpVx8sAZJ6Q
session_url: https://claude.ai/code/session_01J6dvJQeNtqAmpVx8sAZJ6Q
continues: docs/work/refactor-v2-migration--01J6dvJQ
state: implementing
created: 2026-12-06T13:14Z
updated: 2026-12-06T13:14Z
last_commit: none
---

# Status — feature/home-week-card-ux

> Working memory for this session. Rewrite freely; keep it short. Update it at every checkpoint
> and commit it with the code. Standard: `docs/work/README.md`. Detail: `implementation.md`.

## Pipeline stages

Audit setting: `default (all gates)` · Requirement: `REQ-HOME-2 (amended R13–R21)`

| Stage | Gated? | State | Evidence |
|-------|--------|-------|----------|
| S1 Requirement & design sample | yes | ✅ approved | REQ-HOME-2 amendment; `audit-stage-1.md`; approval: requester message `approved` (2026-12-06); no Design canvas available (A1) |
| S2 Mockup refinement | no (approved at S3) | ✅ | 5 states x light/dark in `design/`; `design/design-report.md`; draft section in `design-system-spec/screens/03-home.md`; deviation check: none; auditor planning pass F1–F10 |
| S3 Technical solution & mockup review | yes (light) | ✅ approved | option A (extend what exists), TD-HOME-3 ✅ Approved; Q10–Q12 defaults approved; approval: requester message `approved` (2026-12-06); implementation model chosen by the requester (Opus) |
| S4 Design detail | no | ✅ | 39 stress renders (5 states x 7 variants + 4 longest-amount); 8 annotations ⑧–⑮ on 4 annotated images; 0 open questions; deviation check: none; images promoted to `design-system-spec/screenshots/screens/v2/Home-WeekCard-*` |
| S5 Implementation | no | 🔄 | build plan steps 1–7 done (`:app:compileDevDebugKotlin` RC=0); tests: `HomeWeekNavigationTest`, `HomeDashboardTest` additions, `HomeWeekCardInteractionTest`, C27 wiring, Journal `showDay`, `WeekStepperHeaderBoundsTest`, 8 screenshot tests |
| S6 Verification | no | ⬜ | |
| S7 Working feature | yes (manual audit) | ⬜ | |

## Session summary

Goal: make the Home "This week" card interactive (REQ-HOME-2 R13–R21): swipe days/weeks, long-press add, value on touch + animation, caption opens Journal.
Stages 1 and 3 approved; stage 4 design detail done. Now stage 5 implementation (TD-HOME-3 build plan).
Next: run the targeted tests, record baselines, then stage 6 verification.

## Gate results

Legend: ⬜ todo · 🔄 doing · ✅ done · ⏭️ skipped (give the reason) · ⚠️ flagged · ❌ failed

| Step | Gate | Status | Result / evidence |
|------|------|--------|-------------------|
| 1 | Scope & branch settled | ✅ | |
| 2 | Codebase explored | ✅ | callers searched; see TD-HOME-3 impact table |
| 2.1 | Compose spec skill (spec-driven UI) | ✅ | spec `03-home.md` interactive week card + annotations ⑧–⑮ (S4) implemented as binding; previews per state in `HomeWeekCard.kt`, `WeekStepperHeader.kt` |
| 2.25 | Toolchain ready | ✅ | SDK at `android-sdk/` (SessionStart hook); Maven Central 429 worked around with a container-only mirror (D5) |
| 2.5 | External APIs confirmed | ✅ | no new dependency; every API already used in the codebase (TD-HOME-3 Assumptions) |
| 3 | Plan (UX lens, `compose-product-auditor` planning pass) | ✅ | UX lens on the S1 sample; auditor planning pass S2 (F1–F10) and S4 (stress, clean); plan = TD-HOME-3 approved |
| 3.1 | Canvas render-and-compare | ⬜ | |
| 4 | Tests written first | ⬜ | |
| 4.5 | PRD / user-story audit | ⬜ | |
| 5 | Implemented | ⬜ | |
| 6 | Verified in-session | ⬜ | |
| 7 | Pushed | ⬜ | |
| 7.2 | PR review report published (artifact `PR review — #<n> <branch>`) | ⬜ | |
| 7.5 | Close-out reported | ⬜ | |
| 8 | Retrospective (only if large change and a gate was missed) | ⬜ | |

## Planned work

- [x] Stage 1 requirement + sample (approved)
- [x] Stage 2 mockups, stage 3 technical design
- [x] Stage 3 approved, stage 4 design detail
- [ ] Stage 5 build plan steps 1–8 (TD-HOME-3)
- [ ] Stage 6 verifyAll, requirement matrix, audits
- [ ] Stage 7 push, review report, manual audit

## Blockers and open questions

- none

## Next action

Stage 5: targeted tests green, record Roborazzi baselines, detekt baselines, commit; then stage 6 `verifyAll`.
