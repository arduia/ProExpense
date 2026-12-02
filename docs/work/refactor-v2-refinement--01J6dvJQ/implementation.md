# Implementation — refactor/v2-refinement

> Pipeline run: the plan is the approved technical design `docs/technical_designs/app-shell/TD-HOME-1.md`.
> This file logs progress and deviations only (see `.agents/skills/pipeline/references/default-workflow-fit.md`).

## Goal and scope

REQ-HOME-1: the Home header bell opens a Notifications list screen; back returns to Home. Empty state
for every MVP user; populated state rendered when items exist.

**Non-goals:** notification producers, persistence, read/dismiss, unread dot, ViewModel/repository.

## Plan

Approved by the user: 2026-12-02 in chat — REQ-HOME-1 (stage 1), screen designs (stage 2),
TD-HOME-1 option A with both open-question defaults (stage 3). Build plan: TD-HOME-1 § Build plan.

## Progress

| # | Build-plan step | State | Evidence |
|---|-----------------|-------|----------|
| 1 | Tests first | ✅ | 4 test classes written before the code; first run 2 failures, both test bugs (below) |
| 2 | UI model + grouping | ✅ | `NotificationItemUi.kt`; `NotificationGroupingTest` 3/3 |
| 3 | Composable, empty state, previews | ✅ | `NotificationsScreen.kt`, 4 `@Preview`s |
| 4 | Strings (6 locale files) | ✅ | `values`, `cn`, `de`, `my`, `ru`, `th` |
| 5 | Wire `HomeShell` + `ExpenseApp` | ✅ | `NotificationsNavigationTest` 4/4 |
| 6 | Roborazzi baselines | ✅ | 4 PNGs recorded for `NotificationsScreenshotTest` only |
| 7 | Full gate | ⬜ | stage 5 |

## Deviations (minor — fold into TD-HOME-1 at stage 6)

| Deviation | Reason |
|-----------|--------|
| Added two tokens `emptyIconDiscSize` (96dp) and `emptyIconDiscGlyph` (40dp) to `ProDimens` in `:shared` | AGENTS.md: missing token → add it first; the TD said "no shared change". Single constructor, no other callers. |
| Overlay root absorbs taps with `pointerInput { detectTapGestures {} }` | Found while implementing: an overlay sibling without a pointer handler lets taps fall through to Home (same defect `PinOverlayClickThroughTest` guards). Used instead of the repo's `clickable(indication = null)` so the whole screen is not announced as a button. Covered by `r2_tapOnEmptySpace_doesNotReachHomeBehindTheOverlay`. |
| Row body uses `caption` (11.5sp), empty title uses `sectionHead`, row tile uses `shapes.tile` (14dp radius) | Nearest existing tokens to the canvas values (12.5sp body, 18sp title, 11dp radius); tokens win over canvas pixels. |
| Times show "11:40 AM" (12h) | Approved stage 3 question 1: follow `PlatformDateFormatter`. |
| `app/detekt-baseline.xml` (umbrella) also dropped a stale `LongParameterList` entry for `HomeScreenNavigationWiringTest` | Regeneration keeps only current findings; that one is no longer reported. |

## Files and modules

| Path | Change |
|------|--------|
| `app/.../ui/notifications/NotificationItemUi.kt` | new — UI model, day group, `groupNotificationsByDay` |
| `app/.../ui/notifications/NotificationsScreen.kt` | new — screen, empty state, list, row, 4 previews |
| `app/.../ui/preview/NotificationsPreviewData.kt` | new — fixed "now" + sample rows |
| `app/.../ui/home/HomeShell.kt` | forward `onNotificationsClick` |
| `app/.../ui/ExpenseApp.kt` | `showNotifications` flag + overlay |
| `app/src/main/res/values*/strings.xml` | 3 keys × 6 files |
| `shared/.../ui/theme/Dimensions.kt` | 2 tokens |
| `app/detekt-baseline*.xml` (5) | new composables + re-keyed `HomeShell` |
| `app/src/test/.../ui/notifications/*` | 4 test classes, 17 tests |
| `app/src/test/screenshots/...Notifications*` | 4 baselines |

## Requirement and test traceability

| Requirement / case | Test |
|--------------------|------|
| R1, C1 | `NotificationsNavigationTest.c1_tappingBell_opensNotifications` |
| R2, C2 | `NotificationsNavigationTest.c2_backControl_returnsToHome`, `c2_systemBack_returnsToHome`, `c2_doubleTapOnBell_stillReturnsHomeWithOneBack`; `NotificationsScreenTest.c2_*`, `r2_tapOnEmptySpace_doesNotReachHomeBehindTheOverlay` |
| R3, C6 | `NotificationsScreenTest.c6_titleAndLabelledBackControl_arePresent` |
| R4, C3 | `NotificationsScreenTest.c3_noItems_showsEmptyState`, `NotificationGroupingTest.c3_*`, screenshot `notifications_empty_*` |
| R5, C4 | `NotificationGroupingTest.c4_*` (2), `NotificationsScreenTest.c4_*`, screenshot `notifications_populated_*` |
| R6, C5 | stage 5 check: no network API in the new files |

## Test bugs fixed during stage 4

- Duplicate sample title made a text lookup match two nodes → assert on a unique title.
- Nav-level system-back test pressed back before the overlay's `BackHandler` was registered → `waitForIdle()` after the bell tap.

## Risks and unverified items

- `ExpenseApp`'s one-line wiring is covered by review plus a host that mirrors it, not by an `ExpenseApp` test (it needs Koin DI); device check in stage 5.
