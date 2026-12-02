# Verification — refactor/v2-refinement · REQ-HOME-1

## Requirement matrix

| Requirement / case | Test or manual check | Result |
|--------------------|----------------------|--------|
| R1, C1 bell opens Notifications | `NotificationsNavigationTest.c1_tappingBell_opensNotifications` | ✅ |
| R2, C2 back control → Home | `NotificationsNavigationTest.c2_backControl_returnsToHome`, `NotificationsScreenTest.c2_backControl_invokesOnBack` | ✅ |
| R2, C2 system back → Home (not app exit) | `NotificationsNavigationTest.c2_systemBack_returnsToHome`, `NotificationsScreenTest.c2_systemBack_invokesOnBack_insteadOfLeavingTheApp` | ✅ |
| R2 one copy on double tap | `NotificationsNavigationTest.c2_doubleTapOnBell_stillReturnsHomeWithOneBack` | ✅ |
| R2 Home not reachable through the overlay | `NotificationsScreenTest.r2_tapOnEmptySpace_doesNotReachHomeBehindTheOverlay` | ✅ |
| R3, C6 title + labelled back | `NotificationsScreenTest.c6_titleAndLabelledBackControl_arePresent` | ✅ |
| R4, C3 empty state | `NotificationsScreenTest.c3_noItems_showsEmptyState`, `NotificationGroupingTest.c3_*`, screenshots `notifications_empty_*` | ✅ |
| R5, C4 grouped, newest first, clamped | `NotificationGroupingTest.c4_*` (2), `NotificationsScreenTest.c4_*`, screenshots `notifications_populated_*` | ✅ |
| R6, C5 no network / data collection | `grep` for network, HTTP, analytics and logging APIs in the new files: none; no manifest change | ✅ |
| US-AUTH-4 Scenario 4 (re-lock not covered by the overlay) — found in S5 | `NotificationsOverlayVisibilityTest` (4) | ✅ |

## Required verification

| Item (from REQ-HOME-1) | How proven | Result |
|------------------------|------------|--------|
| Unit/ViewModel tests for empty, populated, navigation | 21 tests in 5 classes (incl. 4 lock-gating tests) (no ViewModel by approved design) | ✅ |
| Roborazzi per designed state | 4 baselines: empty/populated × light/dark | ✅ |
| `@Preview` per state in the same file | 4 previews in `NotificationsScreen.kt` | ✅ |
| `compose-product-auditor` pass | post-implementation run: 1 high + 1 medium fixed, 1 nit accepted (below) | ✅ |
| Canvas render-and-compare (if counterpart exists) | no `variant-blue-*.jsx` counterpart; Roborazzi compared side by side with the approved stage 2 artboards | ✅ |
| Device check bell → screen → back | `adb devices`: no device attached in this cloud container | ⚠️ not possible here — covered by Robolectric navigation tests; please check on a device at the manual audit |

## Commands

| Command | Outcome |
|---------|---------|
| `./gradlew :app:testDevDebugUnitTest --tests notifications.* --tests home.*` (round 0) | 2 failures — both test bugs, fixed |
| same (after fixes) | ✅ green |
| `./gradlew :app:recordRoborazziDevDebug --tests NotificationsScreenshotTest` | ✅ 4 baselines |
| `./gradlew :app:detekt :app:detektDevDebug :shared:detektAndroidDebug :shared:detektMetadataCommonMain` | expected `FunctionNaming`/`UnusedPrivateMember`/re-keyed `HomeShell` only → baselines regenerated, diff reviewed |
| `./gradlew verifyAll` (pass 1, on `060e952d`) | ❌ `:app:compileDevDebugUnitTestKotlin` — race: round-1 test file added while the run was in progress (unresolved `isNotificationsOverlayVisible`); not a code defect |
| `./gradlew :app:recordRoborazziDevDebug --tests NotificationsScreenshotTest` (round 1) | ✅ populated light/dark re-recorded (timestamp colour); empty unchanged |
| `./gradlew verifyAll` (final, on `91828a50`) | ✅ BUILD SUCCESSFUL — 289 app unit tests, 0 failures; ktlint, detekt, lint, iOS klib compile included |
| `./gradlew :app:verifyRoborazziDevDebug` (final, on `91828a50`) | ✅ BUILD SUCCESSFUL — screenshot comparison against committed baselines |

## UI audits

- `compose-product-auditor` (post-implementation): 0 blocker · 1 high · 1 medium · 1 nit.
  - High — overlay drew above the PIN lock after a background relock → gated with `isNotificationsOverlayVisible` (tested). Same pre-existing defect in other overlays suggested as a separate task.
  - Medium — timestamp contrast 2.68:1 (light) / 3.45:1 (dark) → `onSurfaceMuted` 4.61:1 / 5.35:1.
  - Nit — empty state ~40dp lower than the canvas (centred in remaining height): accepted.
- Design conformance: composition matches all four approved artboards; repeated tiles pixel-measured 38×38 ×4. Differences come from existing tokens/components: smaller row body and empty title, `ProFlatHeader` back size and eyebrow casing, 12h times (approved).

## Rounds (4 ⇄ 5)

| Round | Findings returned | Fix commit | Re-verification | Count per failure (max 5) |
|-------|-------------------|------------|-----------------|---------------------------|
| 1 | Overlay above PIN lock (US-AUTH-4 S4); timestamp contrast (R3/C6 a11y) | `d8054bc7`, baselines `91828a50` | `NotificationsOverlayVisibilityTest` 4/4; contrast 4.61:1 / 5.35:1; final `verifyAll` + `verifyRoborazziDevDebug` green | 1 / 1 — closed |

## Escalations

none

## Deviations from the technical design

See `implementation.md` § Deviations, plus: the overlay is hidden while the app is locked (`isNotificationsOverlayVisible`), added in round 1.
