# TD-NOTIF-2 — Rich `PushNotification` model, per-category channels, tap routing

> **Service:** `feature:notifications` · **Requirements:** REQ-NOTIF-2 (R1–R11, C1–C12) · **Screens:** none new
> **Status:** ✅ Implemented *(approvals bypassed by the requester)*

## Scope

REQ-NOTIF-2 in full. Not covered: images, actions, in-app list persistence, record-level deep links.

## Current state

- `commonMain`: `IncomingMessage(title, body)`, `NotificationDecision.Show(title, body)`,
  `IncomingMessagePolicy` (TD-NOTIF-1).
- `androidMain`: `ProMessagingService` builds `IncomingMessage`; `NotificationPoster` posts on one
  `general` channel with a launcher `PendingIntent` (request code 0, no extras).
- `MainActivity` (standard launch mode) never reads intent extras; `ExpenseApp` owns
  `selectedTab` / `showNotifications` as `rememberSaveable` state.

## Options

| Criterion | A — Typed model + pure parser in `commonMain` (recommended) | B — Map-based bag passed through | C — Kotlinx-serialization of a JSON `data.payload` |
|-----------|------|------|------|
| Architecture fit | Business rules in `commonMain`, Android maps only | Rules scattered across Android code | Adds a plugin + dependency for one parse |
| iOS | Same parser for APNs later | Duplicated | OK |
| Validation | Exhaustive, deterministic defaults | Ad hoc | Schema errors drop the whole message |
| Testability | Pure `commonTest` with an injected clock | Robolectric only | Good |
| Effort | Medium | Small | Medium + new dependency |

**Recommended:** A. **Rejected:** B — untestable rules; C — new dependency, sender must nest JSON.

## Chosen design

- **Model (`commonMain`):** `PushPayload(messageId, notificationTitle, notificationBody, data,
  sentAtMillis, collapseKey)`; `PushNotification(id, title, body, category, priority,
  destination, sentAtMillis, expiresAtMillis, groupKey, collapseKey, silent, extras)` with
  `displayId` (collapse key → else id, stable `String.hashCode`); enums `NotificationCategory`
  (wire value, channel id, default priority), `NotificationPriority`, `NotificationDestination`,
  each with a `fromWire(String?)` that defaults safely.
- **Parser:** `PushNotificationParser(clock: () -> Long).parse(payload, fallbackTitle):
  ParseResult = Parsed(notification) | Rejected(RejectReason.Empty | Expired)`; constants for caps
  and reserved keys.
- **Policy:** `NotificationPolicy.decide(result, enabled, permitted): NotificationDecision =
  Show(notification) | Drop(DropReason.Disabled | NotPermitted | Empty | Expired)` — supersedes
  `IncomingMessagePolicy`/`IncomingMessage` (removed).
- **Android:** `RemoteMessage.toPushPayload()`; `NotificationChannels.ensure(context)` creates the
  four channels (localized names, importance from category default); `NotificationPoster.post(n)`
  maps priority → `NotificationCompat.PRIORITY_*`, category → `CATEGORY_REMINDER` / `CATEGORY_STATUS` /
  `CATEGORY_RECOMMENDATION`, `setWhen`/`setShowWhen`, `setGroup`, `setSilent`, `setTimeoutAfter`,
  content intent = launcher intent + `FLAG_ACTIVITY_SINGLE_TOP|CLEAR_TOP` + extra
  `NotificationIntents.EXTRA_DESTINATION` (wire value), request code = `displayId`.
  `NotificationIntents.destinationFrom(intent)` reads it back (unknown → null).
- **App:** `MainActivity` keeps `pendingDestination` state from `onCreate`/`onNewIntent` and passes
  it to `ExpenseApp(pendingDestination, onDestinationHandled)`; `ExpenseApp` applies it once via
  `LaunchedEffect` using pure `notificationRoute(destination): NotificationRoute(tab, showNotifications)`.
  The PIN gate is unaffected (state changes beneath the lock).
- **Privacy:** no image/URL fields; extras stay in the model only.

## Impact analysis

| Changed symbol | Consumers (search) | Must not regress | Protected by |
|----------------|--------------------|------------------|--------------|
| `IncomingMessage`, `IncomingMessagePolicy`, `NotificationDecision.Show` | `ProMessagingService`, tests (`grep -r IncomingMessage`) | REQ-NOTIF-1 rules | ported tests in `PushNotificationParserTest`/`NotificationPolicyTest` |
| `NotificationPoster.post` | `ProMessagingService` | posting | `ProMessagingServiceTest`, `NotificationPosterTest` |
| `ExpenseApp` signature (new defaulted params) | `MainActivity`, previews/tests | existing callers | defaults; `verifyAll` |

## Build plan

1. commonMain model/parser/policy + tests → 2. androidMain mapper/channels/poster/service/intents →
3. app MainActivity/ExpenseApp routing + tests → 4. `verifyAll`.

## Test plan

| Item | Type | Location |
|------|------|----------|
| R1–R8, C1–C9 | unit | `feature/notifications/src/commonTest/.../PushNotificationParserTest.kt` |
| R11, C10 | unit | `.../NotificationPolicyTest.kt` |
| C11, intent extra | Robolectric | `app/src/test/.../notifications/ProMessagingServiceTest.kt` |
| C12 routing | unit | `app/src/test/.../notifications/NotificationRouteTest.kt` |

## Risks and mitigations

- `String.hashCode` collisions between unrelated ids → acceptable (only replaces a notification).
- Channel importance can't change after creation on device — names/ids chosen now; changing later
  needs a new channel id.

## Assumptions & sources

See REQ-NOTIF-2.

## As-built notes *(filled at stage 6)*

- Final option: A.
- `PushNotificationParser.parse` has one rejection point (`when` → `Rejected` or `build(...)`) to
  satisfy detekt `ReturnCount`; wire-value lookups use block bodies so `ktlintFormat` and detekt
  `MaxLineLength` agree (see `lint-retrospective.md`).
- `ExpenseApp` closes Reports/Debt/Shared costs/Category manager before applying a destination;
  Quick Log is left open so an in-progress draft is never discarded by a tap.
- `MainActivity` ignores the launch extra on recreation (`savedInstanceState != null`) so rotation
  or a language change does not replay a handled tap; `onNewIntent` handles taps while running.
- App detekt baselines re-keyed for the `ExpenseApp`/`ThemedExpenseApp` signature change only.
- Device check still outstanding: tap routing and channel settings on a real Android 13+ device.
