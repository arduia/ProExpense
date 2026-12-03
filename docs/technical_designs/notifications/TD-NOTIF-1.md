# TD-NOTIF-1 — FCM opt-in notifications in `feature:notifications`

> **Service:** `feature:notifications` · **Requirements:** REQ-NOTIF-1 (R1–R10, C1–C12) · **Screens:** 13 More
> **Status:** ✅ Implemented *(audits bypassed by the requester)*

## Scope

REQ-NOTIF-1 in full. Not covered: server/topics, in-app list persistence, iOS APNs.

## Current state

- No Firebase anywhere; `settings.gradle.kts` lists 12 feature modules; `verifyAll` and
  `konsist-test/.../ArchitectureTest.kt` enumerate feature modules explicitly.
- Koin starts lazily from the UI (`ExpenseApplication.ensureStarted`), so a background FCM
  delivery can run **before Koin exists** — the messaging service must not depend on Koin.
- More hub: settings rows come from `previewMoreHub.settings` and are mapped in `MoreFlow.kt`;
  toggles are dispatched in `onSettingToggle` (biometric / stayUnlocked).
- `feature:*` may depend only on `core:domain`, `core:data`, `shared` (AGENTS.md).

## Options

| Criterion | A — New `feature:notifications` KMP module (recommended) | B — Everything in `app` | C — Inside `feature:sync` |
|-----------|------|------|------|
| Architecture fit | One module per use case; logic in `commonMain` | Business rules in the shell | Mixes unrelated features |
| iOS compatibility | Policy/controller compile for iOS | Android-only logic | OK but wrong owner |
| Product principles | Opt-in isolated, easy to remove | Same behaviour, harder to remove | Couples sync opt-in with notifications |
| Blast radius | New module + app wiring | app only | sync module |
| Testability | Pure `commonTest` + Robolectric service test | Robolectric only | — |
| Effort | ~15 files | ~10 files | ~12 files |

**Recommended:** A. **Rejected:** B — business rules belong in `commonMain`; C — wrong ownership.

Sub-decisions: dummy config via the official `com.google.gms.google-services` plugin + committed
`app/google-services.json` (both application IDs) rather than manual `FirebaseOptions`, so dropping
in a real file is the only change needed; settings stored in a dedicated `SharedPreferences` file
(readable without Koin) behind a `commonMain` interface.

## Chosen design

- **Module impact:** `gradle/libs.versions.toml` (firebase-bom 35.2.0, firebase-messaging,
  google-services 4.6.0) → `feature/notifications` (new) → `settings.gradle.kts` →
  `app/build.gradle.kts` (plugin + dependency) → `app/google-services.json` → `MoreFlow.kt`,
  `MorePreviewData.kt`, strings → root `verifyAll`, Konsist feature list.
- **Contracts (`commonMain`):** `NotificationSettingsStore { isEnabled(); setEnabled(Boolean) }`,
  `PushRegistration { suspend fun setActive(Boolean) }`, `IncomingMessage(title, body)`,
  `NotificationDecision { Show(title, body) | Drop(reason) }`.
- **Logic (`commonMain`):** `IncomingMessagePolicy.decide(message, enabled, permitted, fallbackTitle)`
  enforces R7–R9 (trim, caps 100/500, title fallback, blank drop). `NotificationsController`
  persists the toggle and calls `PushRegistration`, swallowing registration failures (R6, R10).
- **Android (`androidMain`):** `SharedPrefsNotificationSettingsStore` (`notification_prefs`),
  `FirebasePushRegistration` (auto-init flag, `deleteToken`, no-op when no `FirebaseApp`),
  `NotificationPoster` (channel `general`, `NotificationCompat`, small icon from app),
  `ProMessagingService` (builds `IncomingMessage` from notification/data payload; `onNewToken`
  does nothing — no server), `NotificationPermission`. Manifest: service, `POST_NOTIFICATIONS`,
  `firebase_messaging_auto_init_enabled=false`, `firebase_analytics_collection_deactivated=true`.
  Koin `notificationsModule` for the UI side.
- **UI:** `MoreSettingRowUi("notifications", Bell, "Notifications", kind = Toggle)` after Theme;
  `MoreFlow` holds `notificationsOn`, a `RequestPermission` launcher, and shows a Toast on denial (R5).
- **Platform seams / iOS:** none needed — interfaces only; iOS gets no implementation yet.
- **Errors:** registration exceptions caught in controller; poster no-ops if the channel/permission
  is missing; service never throws.
- **Security / privacy:** no logging of content; no analytics; auto-init off until opt-in.

## Impact analysis

| Changed symbol | Consumers (search) | Must not regress | Protected by |
|----------------|--------------------|------------------|--------------|
| `previewMoreHub.settings` | `MoreFlow`, More screenshot tests (`grep previewMoreHub`) | other rows, PIN insertion | Roborazzi re-record + review |
| `onSettingToggle` in `MoreFlow` | MoreHubScreen | biometric/stayUnlocked | unchanged branches |
| `verifyAll`, Konsist list | build | all modules still verified | `verifyAll` run |

## Build plan

| # | Step | Verified by |
|---|------|-------------|
| 1 | Version catalog + module skeleton + settings include | `:feature:notifications:compileKotlinMetadata` |
| 2 | commonMain logic + commonTest | `:feature:notifications:testDebugUnitTest` |
| 3 | androidMain service/poster/store/registration + manifest | compile |
| 4 | app plugin, dummy json, DI, More row, strings | `:app:assembleDevDebug` |
| 5 | Robolectric service test, Roborazzi re-record | `:app:testDevDebugUnitTest` |
| 6 | verifyAll | `./gradlew verifyAll` |

## Test plan

| Item | Type | Location |
|------|------|----------|
| R7–R9, C1–C6 | unit | `feature/notifications/src/commonTest/.../IncomingMessagePolicyTest.kt` |
| R3, R6, R10, C7, C10, C11 | unit | `.../NotificationsControllerTest.kt` |
| C1, C2, C5 (service) | Robolectric | `app/src/test/.../notifications/ProMessagingServiceTest.kt` |
| R3 UI | Roborazzi | existing More hub screenshot tests |
| R1, C12 | build | `verifyAll` (`assembleDevDebug`) + `:app:assembleProductionDebug` |
| R4, R5, C8, C9 | manual/device | permission dialog — no device here (flagged) |

## Risks and mitigations

- Dummy config makes token creation fail at runtime — expected; caught (R10).
- Firebase adds APK size — Messaging only; R8 shrinks release.
- FirebaseInitProvider initialises `FirebaseApp` at start (no network); FCM itself stays dormant.

## Assumptions & sources

See REQ-NOTIF-1. Firebase versions: Google Maven metadata (firebase-bom 35.2.0, google-services 4.6.0) checked 2026-12-02.

## Open questions

| Question | Proposed default |
|----------|------------------|
| Notification tap target | Opens the app launcher activity |

## As-built notes *(filled at stage 6)*

- Final option: A.
- ~~`FirebasePushRegistration` does not await `deleteToken()`.~~ It now does (REQ-NOTIF-1 R6): FCM
  calls sit behind an `FcmClient` seam and `deleteToken()` is awaited with `Tasks.await` on
  `Dispatchers.IO` (no `suspendCancellableCoroutine` bridge, which crashed detekt 1.23.8), so a failed
  deletion is reported as a registration failure (R10) and is unit-tested with a fake client.
- The More toggle shows the effective state (setting on **and** permitted), re-read on every resume,
  and opens the app's notification settings when notifications are blocked with no dialog to ask
  (R11, R12; rules in `NotificationToggle`, commonMain).
- A real Firebase config goes in gitignored `app/src/<variant>/google-services.json`;
  `scripts/check-dummy-firebase-config.sh` (CI `review-tooling` job) fails if a real one is committed (R1).
- ~~FCM displays *notification*-payload messages itself while the app is in the background.~~
  Fixed by REQ-NOTIF-2 R12: `ProMessagingService.handleIntent` routes notification-payload messages
  through the same parser → policy → poster path as data messages (the SDK's auto-display never
  runs), and the manifest sets `firebase_messaging_notification_delegation_enabled=false` so Google
  Play services cannot display them as proxy notifications either.
- The More row sits after Theme (scroll position below the fold on a Pixel 9 Pro artboard).
- R4/R5 (the runtime permission dialog itself) and the settings detour still need an Android 13+
  device check; the permission rules (C16) and toggle decisions are unit-tested.
- `verifyAll` now also runs `:feature:notifications:testDebugUnitTest`; Konsist lists the module.
