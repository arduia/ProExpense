# REQ-HOME-1 — Open the notification list from the Home bell

> **Service:** `app` (Home) · **Screens:** 03 Home, new "Notifications" screen · **Priority:** 🟡 Should
> **Status:** 📝 Proposed  *(→ ✅ Approved → ✅ Implemented)*

## Summary

The bell icon in the Home header must open a Notifications list screen, and back must return to
Home. Today the bell is visible but does nothing. This requirement covers the navigation and the
list screen itself, including its empty state; it does not define what produces notifications.

## Scope

**In scope**
- Tapping the Home bell navigates to a Notifications list screen.
- The Notifications screen with a back affordance, a list of notification rows, and an empty state.
- Screen-reader label and 48dp touch target for the bell (already present; must not regress).

**Out of scope**
- Push / system notifications — out of MVP (PRD "Out of Scope for MVP"; philosophy non-goals).
- Debt due-date reminders — US-DEBT-2 states due dates never trigger reminders in the MVP.
- Any producer of notification items (budget alerts, event alerts, sync status) — post-MVP, needs its own requirement.
- Unread badge / dot on the bell — post-MVP, depends on a producer existing.

## Current behaviour

- `HomeScreen.kt` renders the bell (`ProIconGlyph.Bell`, `R.string.notifications`) with a
  `proIconClickable(onClick = onNotificationsClick)`; the callback defaults to `{}` and no caller
  supplies a destination.
- No Notifications screen exists in `app/`, `feature/*` or `design-system-spec/screens/`.
- No notification data model or repository exists in `core/` or `feature/*`.

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | The system shall open the Notifications screen when the user taps the bell on Home. |
| R2 | The system shall return to Home, with its prior state intact, when the user navigates back from Notifications (system back or the screen's back control). |
| R3 | The Notifications screen shall show its title "Notifications" (`R.string.notifications`) and a back control with an accessible label. |
| R4 | The Notifications screen shall show an empty state ("No notifications yet") when there are no items. |
| R5 | The Notifications screen shall render a vertically scrolling list of rows when items exist; each row shows a title, optional body text and a timestamp. |
| R6 | The system shall make no network call and collect no data in order to show Notifications. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | User on Home taps the bell | Notifications screen is shown | R1, R3 |
| C2 | User presses back on Notifications | Home is shown with the same scroll position and header state | R2 |
| C3 | No items exist (all MVP installs initially) | Empty state is shown, no list | R4 |
| C4 | Items exist (preview/test data) | Rows render in a scrollable list, newest first | R5 |
| C5 | Device offline, airplane mode | Screen behaves identically | R6 |
| C6 | Screen reader on | Bell announces "Notifications"; back control is labelled | R1, R3 |

## Non-functional constraints

- Offline-first and privacy-first: no network, no analytics (R6).
- Touch target of the bell stays ≥ 48dp; list rows are individually reachable by screen reader.
- Text scales with system font size without clipping.

## Required verification

- Unit/ViewModel test for the empty and populated states (C3, C4) and the navigation event (C1, C2).
- Roborazzi screenshot per designed state: empty, populated.
- `@Preview` for each state in the same file as the composable.
- `compose-product-auditor` post-implementation pass (clean or findings fixed).
- Canvas render-and-compare, if a Blue Banking counterpart exists for the screen (Step 3.1).
- Device/emulator check: bell → Notifications → back (if a device is available; otherwise flagged).

## Impact

- **Screens:** 03 Home (wire the existing bell), new Notifications screen.
- **Modules:** `app` (navigation, screen, ViewModel); possibly `feature:*` only if a repository contract is chosen (see open question 1).
- **Other requirements:** US-HOME-1 (header), US-DEBT-2 (no reminders), PRD out-of-scope list.
- **Stage 2 (screen design):** needed — new screen and navigation target.
- **Stage 3 (technical design):** needed — introduces a navigation destination and decides whether a notification model/repository contract exists (public API, shared across features).

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| The bell is the intended entry point; its `onNotificationsClick` seam is the wiring point | `app/.../ui/home/HomeScreen.kt` |
| "Notification" means an in-app list, not push/system notifications | PRD and philosophy list *push* notifications as out of scope, not an in-app list |
| Nothing produces notifications in the MVP, so the shipped list is empty | US-DEBT-2 (no reminders); no producer exists in code |
| Sync status is not shown here | `docs/user_stories/sync/` defines its own surfaces |
| Rows are newest-first with title, optional body, timestamp | Common list convention; no project source — flagged for review |

## Open questions

| Question | Proposed default |
|----------|------------------|
| 1. What puts items in the list? | None in this change. Ship navigation + empty/populated rendering; producers get their own requirement. |
| 2. Is an in-app list consistent with the "no push notifications" MVP exclusion? | Yes — it is local only and shows nothing unless a future producer exists. Confirm. |
| 3. Should items persist and be dismissible / mark-as-read? | No for this change; display-only. |
| 4. Is an unread dot on the bell wanted now (`highlight` gold token exists)? | No — post-MVP, needs a producer. |
| 5. Is it right to expose a bell that leads to an always-empty screen? | Alternative: keep the bell inert until a producer exists. Needs your call. |
