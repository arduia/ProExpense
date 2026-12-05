---
branch: claude/practical-cannon-qbkoxe
base: refactor/v2-migration
session: cse_01J6dvJRB85k77VXFjvCZtRV
session_url: none (no claude.ai links in committed files, AGENTS.md Step 7.2)
continues: none
state: in-progress
created: 2026-12-03T18:12Z
updated: 2026-12-03T18:12Z
last_commit: 000c4721
---

# Status — claude/practical-cannon-qbkoxe

> Working memory for this session. Rewrite freely; keep it short. Update it at every checkpoint
> and commit it with the code. Standard: `docs/work/README.md`. Detail: `implementation.md`.

## Session summary

Round 6 (user: /design-spec-refinement "check remaining 16 screens … support edges without any deformation"),
IN PROGRESS. Checkpoint verified: `./gradlew verifyAll :app:verifyRoborazziDevDebug` exit 0 after detekt fixes +
rebaseline, 43 baselines re-recorded (pixel-diff triaged; 70 noise-only restored), search-field 48dp stretch fixed.
Done so far: shared ProSectionHeader / ProButtonRow / horizontalFadingEdge / fitMaterialDatePickerWidth, 3-slot
ProTopBar, SearchField min height, onPrimaryTint token + selected-row tint, dark export toggle ink, Reports donut
fitting, Home quick-access equal tiles + event header wrap, translated event status labels (th/my).

Round 5 (user: "review the remaining screen with the new skill and apply the fix" + two follow-ups):
design-spec-refinement on the More Notifications row: fixed toggle-row height (row-level toggleable,
C20), duplicate bell (App version → Note), settings labels truncating at large text (wrap + stacked
value), bottom-nav labels clipping at 200% (scale capped at 1.3). Annotations ①–④ in spec 13; design
report in `design/design-report.md`. Auditor planning + post passes clean. verifyAll exit 0.

Round 4 (user: "check against the design, it has rounded button"): the spec-16 design draws a 40dp circle
back button; added `ProFlatHeader(roundBackButton = true)` + `backButtonRound` token, used on Notifications only
(default tile unchanged for the other screens). verifyAll exit 0.

Round 3 (user: "pull v2 migration ... run the design-spec-to-compose audit for the new screen of notification"):
merged refactor/v2-migration (deff4e13), audited spec 16 Notifications against its 4 state PNGs and fixed 3 gaps:
day labels inset 8dp from the card edge, row body 11.5 instead of 12.5, no 200%-text coverage. Header drift
(PNG 40dp circle / uppercase / 17sp vs shared ProFlatHeader) recorded in the spec, not changed (canvas wins).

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
| 2.1 | Compose spec skill (spec-driven UI) | ✅ | Round 3: design-spec-to-compose read in full; spec 16 + 4 PNGs compared with baselines; checklist walked (tokens, 48dp back target, display-only rows, previews per state, strings, stable keys) |
| 2.25 | Toolchain ready | ✅ | SDK at `android-sdk/` (already configured) |
| 2.5 | External APIs confirmed | ✅ | No new dependency; APIs checked with `javap` on the resolved firebase-messaging 26.0.2 |
| 3 | Plan (UX lens, `compose-product-auditor` planning pass) | ✅ | Round 1: no UI. Round 2: `compose-product-auditor` planning pass on the More toggle: 1 Medium (settings-detour return) + 1 Low (lifecycle-aware resume), both built in. Round 3: post-implementation auditor pass on the Notifications baselines: clean, 2 open design questions |
| 3.1 | Canvas render-and-compare | ⚠️ | Round 3: no Blue Banking `variant-blue-*.jsx` or Notifications canvas source in this container (canvas link not committed); compared against the spec PNGs instead |
| 4 | Tests written first | ✅ | Round 1: `ProMessagingServiceTest` C13/C14/R12. Round 2: `NotificationToggleTest` (6), `NotificationPermissionTest` (5), `NotificationLaunchTest` (2), `FirebasePushRegistrationTest` (4), `NotificationRouteTest` +2 |
| 4.5 | PRD / user-story audit | ✅ | Stories updated first: REQ-NOTIF-2 R12, C13–C15, R10 wording; REQ-NOTIF-1 R1, R6, R12 wording, R11–R14, C13–C19. Every new test names its case |
| 5 | Implemented | ✅ | Round 1: service override + manifest flag. Round 2: FcmClient seam, NotificationToggle, permission helpers, launchDestination, applyNotificationRoute, MoreFlow wiring, CI config guard |
| 6 | Verified in-session | ✅ | Round 3: `./gradlew verifyAll` exit 0 after baseline re-keys (app preview, shared DayHeader) and ktlintFormat. Earlier: verifyAll exit 0 on 000c4721 |
| 7 | Pushed | ✅ | `origin/claude/practical-cannon-qbkoxe`: round 1 @ 582716ea, round 2 code @ 000c4721 + this tracker update |
| 7.2 | PR review report published (artifact `PR review — #<n> <branch>`) | ✅ | `PR review — #181 claude/practical-cannon-qbkoxe` republished from this HEAD |
| 7.5 | Close-out reported | ✅ | Workflow status block in the session reply |
| 8 | Retrospective (only if large change and a gate was missed) | ⏭️ | Small change |

## Planned work

- [x] Round 1: ProMessagingService background payloads
- [x] Round 2: stories, code, tests for the other six concerns
- [x] Round 2: post-implementation UI audit (1 Medium + 2 Low, fixed: settings fallback, blocked-return message, serialized toggle)
- [x] Round 2: final verifyAll, push, republish report
- [x] Round 5: More row refinement + large-text fixes, verifyAll, push, republish report
- [x] Round 4: round 40dp back button on Notifications (user feedback), verifyAll, push, republish report
- [x] Round 3: merge v2-migration, spec-16 audit + fixes, compose-product-auditor post pass (clean), verifyAll, push, republish report

## Blockers and open questions

- none

## Next action

Round 6: keypad / short-height fixes, tablet max width, RTL amount isolation, remaining per-screen fixes, stress
screenshot tests, spec annotations + images + design report, auditor post pass, re-record baselines, verifyAll, push.
