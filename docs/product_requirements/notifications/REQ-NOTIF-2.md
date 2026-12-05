# REQ-NOTIF-2 — Rich notification model (category, priority, destination, expiry, grouping)

> **Service:** `feature:notifications` · **Screens:** none new (system notifications; tap opens an existing tab/overlay) · **Priority:** 🟡 Should
> **Status:** ✅ Implemented  *(requester 2026-12-02: "refine this integration with better engineering… notification object with plenty of properties"; approvals bypassed)*

## Summary

Replace REQ-NOTIF-1's bare title/body message with a validated **notification object** parsed from
the FCM payload: identity, category, priority, in-app destination, sent time, expiry, grouping,
silent flag and bounded extras. Each category posts to its own Android channel so users can tune
them in system settings, and tapping a notification opens the screen it points to. REQ-NOTIF-1's
opt-in, permission and privacy rules are unchanged.

## Scope

**In scope**
- A platform-neutral `PushNotification` model and parser in `commonMain`, with deterministic
  validation and defaults for every field.
- Per-category notification channels; priority, grouping, timestamp, silent and expiry applied to
  the posted notification; replacement of an earlier notification with the same collapse key.
- Tap → open the app on the notification's destination (whitelisted, never an arbitrary URL).

**Out of scope**
- Images / large icons fetched from a URL — a network fetch the user did not ask for (privacy); post-MVP.
- Action buttons, reply, per-category in-app toggles — post-MVP.
- Persisting messages into the in-app Notifications list (REQ-HOME-1) — post-MVP.

## Current behaviour

REQ-NOTIF-1 as built: `IncomingMessage(title, body)` → `IncomingMessagePolicy` (trim, caps 100/500,
fallback title, drop blank/disabled/not permitted) → one "General" channel; tap opens the launcher
activity at whatever screen it was on (`feature/notifications/...`).

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | The system shall build a `PushNotification` from the FCM notification payload, falling back to data keys `title` and `body`; title/body are trimmed and capped at 100 / 500 characters; a blank title falls back to the app name; blank title and body → rejected (Empty). |
| R2 | `id` shall be the FCM message id, else the collapse key, else derived from sent time + title; the Android notification id shall derive from the collapse key when present (so a newer message replaces the older) and from `id` otherwise. |
| R3 | `category` shall come from data key `category` (`general`, `reminder`, `budget`, `update`; case-insensitive); unknown or missing → `general`. |
| R4 | `priority` shall come from data key `priority` (`low`, `default`, `high`); unknown or missing → the category's default (general: default, reminder: high, budget: high, update: low). |
| R5 | `destination` shall come from data key `destination` (`home`, `journal`, `budget`, `more`, `notifications`); unknown or missing → `home`. Only these values are ever routed; no URL is opened. |
| R6 | `sentAt` shall be the FCM sent time when positive, else absent; `expiresAt` shall come from data key `expires_at` (epoch milliseconds, positive) and a notification whose `expiresAt` is at or before now shall be rejected (Expired). A malformed `expires_at` is ignored. |
| R7 | `groupKey` shall come from data key `group` (trimmed, ≤ 64 chars, blank → none); `silent` shall be true only for data `silent` = `true` (case-insensitive). |
| R8 | `extras` shall hold the remaining data keys (reserved keys excluded), at most 10 entries, keys ≤ 40 and values ≤ 200 characters, in key order; overflow is dropped. |
| R9 | A shown notification shall post on its category's channel ("General", "Reminders", "Budget alerts", "Updates") with the mapped priority, sent time as its timestamp, its group, silent when `silent`, auto-cancel, and a timeout at `expiresAt` when present. |
| R10 | Tapping the notification shall open the app on its destination tab (Home, Journal, Budget, More) or the Notifications overlay; the PIN lock (if on) still applies first. Other open overlays (Reports, Debt, Shared costs, Category manager) close; an open Quick Log stays open so an unsaved entry is never lost. |
| R11 | REQ-NOTIF-1 R2–R6, R9, R10 (opt-in, permission, drop when off/not permitted, failures safe) continue to hold. |
| R12 | Every incoming message — including a *notification*-payload message received while the app is in the background — shall go through R1–R11 in the app. Neither the Firebase SDK nor Google Play services shall display a message on the app's behalf (no auto-display, no notification delegation). |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Full data payload (all keys valid) | Every field populated as sent | R1–R8 |
| C2 | Notification payload only | Title/body from it; category general, priority default, destination home | R1, R3–R5 |
| C3 | `category=REMINDER`, no priority | Category reminder, priority high | R3, R4 |
| C4 | `category=promo`, `destination=https://x` | general / home | R3, R5 |
| C5 | `expires_at` in the past | Rejected Expired | R6 |
| C6 | `expires_at=abc` | Field ignored; shown | R6 |
| C7 | 12 extra keys, one 300-char value | 10 extras, value capped at 200 | R8 |
| C8 | Two messages, same collapse key | Same Android notification id | R2 |
| C9 | Blank title + blank body | Rejected Empty | R1 |
| C10 | Setting off / not permitted | Dropped | R11 |
| C11 | Posted budget/high/silent/grouped message | Channel `budget`, high priority, group set, silent, `when` = sentAt | R9 |
| C12 | Tap with destination journal | App opens on Journal | R10 |
| C13 | Notification-payload message with `category=budget`, `destination=journal`, app in background, setting on | Shown on channel `budget` with its own title/body; tap opens Journal | R12, R9, R10 |
| C14 | Same notification-payload message with the setting off | Nothing shown | R12, R11 |
| C15 | Tap with destination notifications while another overlay is open | Overlays closed, Home tab, Notifications overlay shown; Quick Log untouched | R10 |

## Non-functional constraints

- Privacy: no network fetch for any notification field; extras are never logged or routed.
- `commonMain` only for model/parser/policy (iOS compilable); Android mapping in `androidMain`.

## Required verification

- Unit tests for R1–R8 and C1–C10 in `commonTest`.
- Robolectric: posted notification fields for C11; tap intent carries the destination (C12 mapping);
  destination → tab mapping unit-tested in `app`.
- `./gradlew verifyAll` (includes iOS klib compile, lint, detekt, ktlint, Roborazzi verify).

## Impact

- **Screens:** none new; ExpenseApp tab/overlay selection on launch · **Modules:** `feature:notifications`, `app` (MainActivity, ExpenseApp) · **Other requirements:** REQ-NOTIF-1 (R7/R8 superseded by R1/R9 here), REQ-HOME-1 (overlay is a destination)
- **Stage 2:** minimal — no new visual; navigation-in documented in `16-notifications.md` / `13-more.md` not needed; recorded in the TD.
- **Stage 3:** needed — public model/parser change, new channels, activity intent handling.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| Categories general/reminder/budget/update | Inferred from product areas (Budget planner, reminders post-MVP, app updates); PRD |
| No image URL support | Philosophy: no unnecessary network calls |
| Destinations limited to existing tabs + Notifications overlay | `ExpenseApp.kt` `HomeNavTab`, REQ-HOME-1 |
| Caps (64/10/40/200) | Inferred: bounded payload, no source defines limits |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Should destinations deep-link to a specific record? | No — tab level only until a record-id contract exists |
