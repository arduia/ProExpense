# REQ-NOTIF-1 — Opt-in push notifications via Firebase (dummy config)

> **Service:** `feature:notifications` · **Screens:** 13 More (new "Notifications" toggle row) · **Priority:** 🟡 Should
> **Status:** ✅ Implemented — R7/R8 superseded by REQ-NOTIF-2 R1/R9  *(scope exception approved by the requester 2026-12-02; audits bypassed)*

## Summary

Integrate Firebase into the Android app with a committed **dummy** `google-services.json`, and let
the user opt in to push notifications. Off by default: until the user turns Notifications on in
More, Firebase Cloud Messaging (FCM) is dormant (no token, no Firebase network call). Once on,
incoming FCM messages are shown as system notifications. A real project config replaces the dummy
file locally to deliver real messages.

## Scope

**In scope**
- Firebase SDK (Messaging only) wired into the Android build with a dummy config for every flavor.
- A "Notifications" toggle in More → Settings, off by default, persisted on the device.
- Android 13+ runtime notification permission requested when the user turns the toggle on.
- Showing an incoming FCM message (title + body) as a system notification on an app channel.

**Out of scope**
- A server, topic subscriptions or sending messages — post-MVP, needs its own requirement.
- Adding incoming messages to the in-app Notifications list (REQ-HOME-1) — post-MVP.
- Firebase Analytics, Crashlytics, Remote Config or any other Firebase product — excluded by philosophy.
- Local reminders (daily log, debt due) — US-DEBT-2 forbids due reminders in MVP; post-MVP.
- iOS (APNs) delivery — iOS shell is future; `commonMain` logic is iOS-compilable.

## Current behaviour

- No Firebase dependency or config; only CI mentions Firebase Test Lab (`app/build.gradle.kts`).
- No `POST_NOTIFICATIONS` permission, notification channel or messaging service in any manifest.
- More hub settings (`app/.../ui/more/MoreFlow.kt`, `MorePreviewData.kt`) support `Toggle` rows
  (biometric, stay unlocked); there is no notifications setting.
- Philosophy/PRD listed push notifications as out of MVP scope; this requirement adds a sanctioned
  opt-in exception (recorded in `AGENTS.md`, `docs/project_philosophy.md`, `docs/finance_tracker_product.md`).

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | The app shall build with the Firebase Messaging SDK and the committed dummy `google-services.json` for both `dev` (`com.arduia.expense.dev`) and `production` (`com.arduia.expense`) flavors. A real config goes in a variant folder (`app/src/<variant>/google-services.json`), which git ignores; CI shall fail if the committed root file is not the dummy. |
| R2 | The system shall keep FCM auto-init disabled and make no FCM registration while Notifications is off; Firebase Analytics collection shall be deactivated. |
| R3 | The More → Settings list shall show a "Notifications" toggle row, off on first use, whose state persists across restarts. The whole row is the toggle's touch target, and the row matches its neighbours' height. |
| R4 | Turning the toggle on shall, on Android 13+ without the permission, request `POST_NOTIFICATIONS`; granted (or not needed below Android 13) → the setting turns on and FCM auto-init is enabled. |
| R5 | If the permission is denied, the setting shall stay off and the app shall show "Allow notifications in system settings to turn this on." |
| R6 | Turning the toggle off shall persist off, disable FCM auto-init and delete the FCM token, waiting for the deletion so a failure is reported as a registration failure (R10). |
| R7 | When a message arrives while the setting is on and notifications are permitted, the system shall show a notification on the "General" channel with the message title and body (notification payload first, else data keys `title`/`body`). |
| R8 | A blank title shall fall back to the app name; a message with a blank body and blank title shall not be shown; title and body are trimmed and capped at 100 and 500 characters. |
| R9 | A message arriving while the setting is off, or without notification permission, shall be dropped silently. |
| R10 | A registration failure (e.g. the dummy config rejecting token creation) shall not crash the app or revert the toggle. |
| R11 | The toggle shall show on only while the setting is on **and** notifications are permitted, re-checked whenever More returns to the foreground (e.g. after the user changes system settings). |
| R12 | Turning the toggle on when notifications are blocked for the app and no runtime request is possible (below Android 13, or app notifications switched off) shall open the app's system notification settings; if notifications are allowed on return, the setting turns on as in R4; if they are still blocked, or no settings screen can open, the R5 message is shown and the setting stays off. |
| R14 | Toggle changes shall apply one at a time, in order: a later change never starts registration before an earlier one (including its token deletion) has finished. |
| R13 | A notification tap shall be routed once: a fresh launch or a new intent carrying a destination routes to it; recreating the activity (rotation, language change) shall not route again. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Setting on, permission granted, message "Hi"/"Body" | Notification shown with "Hi"/"Body" | R7 |
| C2 | Setting off, message arrives | Nothing shown | R9 |
| C3 | Setting on, permission revoked, message arrives | Nothing shown | R9 |
| C4 | Title blank, body "Body" | Notification titled with the app name | R8 |
| C5 | Title and body blank | Nothing shown | R8 |
| C6 | Title 150 chars | Title capped to 100 chars | R8 |
| C7 | First launch | Toggle off; no token requested | R2, R3 |
| C8 | Toggle on → permission granted | Setting on; auto-init enabled | R4 |
| C9 | Toggle on → permission denied | Setting stays off; message shown | R5 |
| C10 | Toggle off | Setting off; auto-init off; token deleted | R6 |
| C11 | Registration throws | Setting stays on; no crash | R10 |
| C12 | Build both flavors | Builds succeed with the dummy config | R1 |
| C13 | Token deletion fails while turning off | Setting stays off; failure reported; no crash | R6, R10 |
| C14 | Setting on, permission revoked in system settings, user returns to More | Toggle shows off | R11 |
| C15 | Below Android 13, app notifications blocked, toggle on | App notification settings open; allowed on return → setting on | R12 |
| C16 | Android 13+, permission granted / not granted; below 13, app switch on / off | Runtime request needed only on 13+ without grant; permitted only when granted and the app switch is on | R4, R9, R11 |
| C17 | Activity launched with destination; then recreated | Routed on launch; not again on recreate | R13 |
| C19 | Toggle off then on quickly, deletion slow | The off's deletion finishes before the on re-enables auto-init | R14 |
| C18 | Committed `app/google-services.json` replaced by a non-dummy file | CI check fails | R1 |
| C20 | Tap the "Notifications" label, not the switch | Toggle flips; the row is as tall as the Theme row above it | R3 |

## Non-functional constraints

- Privacy: no network call from Firebase before opt-in; no message content logged; no analytics.
- Offline-first: every core flow works with Notifications off and with no network.
- `commonMain` stays free of `java.*`/`android.*`; module declares both iOS targets.

## Required verification

- Unit tests for R3, R6, R8, R9, R10 (policy + settings controller) in `commonTest`.
- Robolectric test: messaging service posts a notification for C1 and none for C2/C5.
- Roborazzi: More hub baselines re-recorded with the Notifications row (light + dark).
- `./gradlew verifyAll` (build both test variants, lint, detekt, ktlint, iOS klib compile, Konsist).

## Impact

- **Screens:** 13 More · **Modules:** new `feature:notifications`; `app` (build, manifest, More) · **Other requirements:** REQ-HOME-1 (unchanged)
- **Stage 2 (screen design):** needed — one new toggle row on More; reuses the existing Toggle row component.
- **Stage 3 (technical design):** needed — new module, new dependency, new manifest service, privacy handling.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| Opt-in exception modelled on Google Drive sync | Requester choice 2026-12-02; `AGENTS.md` sync constraint |
| "Support notification" = show incoming FCM messages | Requester choice 2026-12-02 |
| Toggle lives in More → Settings | `13-more.md` settings list; existing Toggle rows |
| Caps 100/500 chars | Inferred: keeps notification readable; no source defines a limit |
| Channel name "General" | Inferred; single channel until more types exist |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Should the in-app list also store messages? | No — separate post-MVP requirement |
| Real Firebase project? | Out of repo; maintainers replace `app/google-services.json` locally |
