# Implementation — claude/practical-cannon-qbkoxe

> The why and how for this session. Written once at planning time, then amended as decisions
> change. Every plan produced in this session (including plan-mode output) is recorded here, on
> the branch. Live progress goes in `status.md`, not here.

## Goal and scope

Close the PR #181 review concern on `ProMessagingService`: every FCM message, including a notification-payload
message received in the background, must go through the app's parser, opt-in policy and channels.

**Non-goals:** the other review concerns (permission tests, token deletion, More toggle staleness, google-services.json guard).

## Plan

Approved by the user: 2026-12-03, "proMessagingservice, let's fix the concerns".

1. Add R12 + C13/C14 to REQ-NOTIF-2.
2. Override `handleIntent`: receive intents whose extras are a notification message go to the app's own handler, not `super`.
3. Manifest: `firebase_messaging_notification_delegation_enabled=false`.
4. Robolectric tests C13, C14, R12 meta-data; update TD-NOTIF-1 as-built note and the review notes.

## Design and decisions

| Decision | Choice | Alternatives rejected and why |
|----------|--------|-------------------------------|
| Intercept point | Override `handleIntent` for notification messages | Stripping the `gcm.n.e` flag and calling super loses the notification title/body (RemoteMessage.getData drops `gcm.*` keys); documenting "send data-only" leaves it unenforced |
| Proxy display | Disable notification delegation in the manifest | Play services would otherwise display notification messages without starting the service on Android 10+ |
| Skipping super | Accepted | Loses the SDK's duplicate-id check and delivery metrics; a duplicate only re-posts under the same id, and Analytics is off anyway |

## Files and modules

| Path | Change | Why |
|------|--------|-----|
| `feature/notifications/.../ProMessagingService.kt` | `handleIntent` override, shared `handle()` | R12 |
| `feature/notifications/src/androidMain/AndroidManifest.xml` | delegation off | R12 |
| `app/src/test/.../ProMessagingServiceTest.kt` | C13, C14, R12 tests | R12 |
| `docs/product_requirements/notifications/REQ-NOTIF-2.md` | R12, C13, C14 | story first |
| `docs/technical_designs/notifications/TD-NOTIF-1.md` | as-built note replaced | the caveat no longer holds |

## Story and test traceability

| Story / scenario | Test or check |
|------------------|---------------|
| REQ-NOTIF-2 C13 | `C13 background notification payload goes through the app's own channels and routing` |
| REQ-NOTIF-2 C14 | `C14 background notification payload is not shown when notifications are off` |
| REQ-NOTIF-2 R12 (delegation) | `R12 Play services notification delegation is disabled` |

Write `n/a` for changes with no logic or unit-test surface (docs, config, build files).

## Risks and unverified items

- Real background delivery and Play-services proxy behaviour are not device-tested (dummy config, no device).
- C14 also passes without the fix under Robolectric (the SDK's display path posts nothing there); C13 is the regression guard.
