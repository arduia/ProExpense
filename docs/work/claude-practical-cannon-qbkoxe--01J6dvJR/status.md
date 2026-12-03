---
branch: claude/practical-cannon-qbkoxe
base: refactor/v2-migration
session: cse_01J6dvJRB85k77VXFjvCZtRV
session_url: none (no claude.ai links in committed files, AGENTS.md Step 7.2)
continues: none
state: done
created: 2026-12-03T18:12Z
updated: 2026-12-03T18:12Z
last_commit: 000c4721
---

# Status — claude/practical-cannon-qbkoxe

> Working memory for this session. Rewrite freely; keep it short. Update it at every checkpoint
> and commit it with the code. Standard: `docs/work/README.md`. Detail: `implementation.md`.

## Session summary

Round 2 (user: "let's fix other concerns if we have the control"): fixed the remaining PR #181 review
concerns: awaited FCM token deletion behind an `FcmClient` seam, permission rules tested on API 30/33,
one-time tap routing extracted and tested, ExpenseApp routing extracted and tested, More toggle shows
the effective state and opens system settings when blocked, and a CI guard keeps real Firebase configs
out of the repo. Round 1 fixed `ProMessagingService` (background notification payloads).

## Gate results

Legend: ⬜ todo · 🔄 doing · ✅ done · ⏭️ skipped (give the reason) · ⚠️ flagged · ❌ failed

| Step | Gate | Status | Result / evidence |
|------|------|--------|-------------------|
| 1 | Scope & branch settled | ✅ | Small change; user named the ProMessagingService concern; branch `claude/practical-cannon-qbkoxe` (PR #181) |
| 2 | Codebase explored | ✅ | Read the service, manifest, test; inspected firebase-messaging 26.0.2 classes (`handleIntent` open, `NotificationParams.isNotification` public, delegation defaults to on) |
| 2.1 | Compose spec skill (spec-driven UI) | ⏭️ | No new or restyled screen; the More toggle row is unchanged visually |
| 2.25 | Toolchain ready | ✅ | SDK at `android-sdk/` (already configured) |
| 2.5 | External APIs confirmed | ✅ | No new dependency; APIs checked with `javap` on the resolved firebase-messaging 26.0.2 |
| 3 | Plan (UX lens, `compose-product-auditor` planning pass) | ✅ | Round 1: no UI. Round 2: `compose-product-auditor` planning pass on the More toggle: 1 Medium (settings-detour return) + 1 Low (lifecycle-aware resume), both built in |
| 3.1 | Canvas render-and-compare | ⏭️ | No layout or visual change |
| 4 | Tests written first | ✅ | Round 1: `ProMessagingServiceTest` C13/C14/R12. Round 2: `NotificationToggleTest` (6), `NotificationPermissionTest` (5), `NotificationLaunchTest` (2), `FirebasePushRegistrationTest` (4), `NotificationRouteTest` +2 |
| 4.5 | PRD / user-story audit | ✅ | Stories updated first: REQ-NOTIF-2 R12, C13–C15, R10 wording; REQ-NOTIF-1 R1, R6, R12 wording, R11–R14, C13–C19. Every new test names its case |
| 5 | Implemented | ✅ | Round 1: service override + manifest flag. Round 2: FcmClient seam, NotificationToggle, permission helpers, launchDestination, applyNotificationRoute, MoreFlow wiring, CI config guard |
| 6 | Verified in-session | ✅ | `./gradlew verifyAll` exit 0 on 000c4721 (after MaxLineLength + InjectDispatcher fixes); notifications tests 6+5+4+4+6+2+8+16+4 green; C13 and C19 checked to fail without their fixes |
| 7 | Pushed | ✅ | `origin/claude/practical-cannon-qbkoxe`: round 1 @ 582716ea, round 2 code @ 000c4721 + this tracker update |
| 7.2 | PR review report published (artifact `PR review — #<n> <branch>`) | ✅ | `PR review — #181 claude/practical-cannon-qbkoxe` republished from this HEAD |
| 7.5 | Close-out reported | ✅ | Workflow status block in the session reply |
| 8 | Retrospective (only if large change and a gate was missed) | ⏭️ | Small change |

## Planned work

- [x] Round 1: ProMessagingService background payloads
- [x] Round 2: stories, code, tests for the other six concerns
- [x] Round 2: post-implementation UI audit (1 Medium + 2 Low, fixed: settings fallback, blocked-return message, serialized toggle)
- [x] Round 2: final verifyAll, push, republish report

## Blockers and open questions

- none

## Next action

None. Still needs a device: the permission dialog, the settings round trip and real FCM delivery (dummy config).
