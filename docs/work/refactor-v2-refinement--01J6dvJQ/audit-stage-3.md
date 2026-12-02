# Audit — Stage 3: Technical design

> Run: refactor/v2-refinement · Requirement: REQ-HOME-1 · Technical design: `docs/technical_designs/app-shell/TD-HOME-1.md`

## 1. Requirement → solution

REQ-HOME-1 (R1–R6, C1–C6), screens 03 Home and 16 Notifications. The bell opens a Notifications screen implemented as a new overlay in `app`, using the same `rememberSaveable` flag pattern as Reports and Debt. The screen is stateless (`items`, `onBack`), shows the empty state for every MVP user, and renders a day-grouped list when given items. No ViewModel, repository, module or storage is added.

**Two things the code search found that you should know:**
1. `HomeShell` does not forward `onNotificationsClick`, so the bell cannot reach `ExpenseApp` today. This is the real cause of the "dead bell" and is part of the fix.
2. `PlatformDateFormatter` is English-only and 12-hour (`h:mm a`, US locale). Stage 2 proposed following the device's 12/24h setting; matching the rest of the app means the canvas's `09:41` becomes `9:41 AM` (open question 1).

## 2. Options and recommendation

| Criterion | A — overlay in `app` (recommended) | B — new `feature:notifications` module + contract | C — navigation library destination |
|-----------|------|------|------|
| Architecture fit | existing overlay pattern | one-module-per-use-case, but no logic to share | second navigation mechanism |
| iOS compatibility | no `commonMain` change | new module + iOS targets for an empty feature | n/a |
| Product principles | minimal, local | speculative abstraction | oversized |
| Blast radius | `HomeShell`, `ExpenseApp`, strings, new `ui/notifications` files | new module, DI, build files | every overlay flow |
| Risk / reversibility | trivial | hard to remove once depended on | highest |
| Testability | stateless composable + Compose UI/Roborazzi | contract tests with nothing real | needs nav test host |
| Effort | ~8 files | ~20 files | 15+ files |

**Recommended:** A. **Rejected:** B (unpopulated contract = scope beyond REQ-HOME-1), C (migrates navigation for one screen).

## 3. Chosen design (readable level)

- `app` only. New `NotificationItemUi` + `NotificationsScreen` (stateless, `LazyColumn` with stable keys, `@Preview` per state) in `ui/notifications/`.
- `HomeShell` gains a defaulted `onNotificationsClick`; `ExpenseApp` gains `showNotifications` and renders the overlay with `items = emptyList()`.
- Reuses `ProFlatHeader`, `DayHeader(total = "")`, tokens; a local empty state (making `EmptyStateContent`'s button optional would touch 8 callers for one use).
- `BackHandler` on the overlay so system back returns to Home instead of exiting; setting the flag is idempotent, which removes the double-tap risk from the planning audit.
- 3 new strings in 5 locales. No data, contract, storage or `commonMain` change; iOS unaffected.

## 4. Impact and side effects

| Affected | Evidence (caller search) | Protected by |
|----------|--------------------------|--------------|
| `HomeShell` | 1 caller (`ExpenseApp.kt:494`) + previews | defaulted param; Home baselines unchanged |
| `HomeScreenContent` | `HomeShell`, `UiCatalogContent.kt:205`, 2 tests — signature unchanged | existing wiring test + new bell test |
| `DayHeader`, `EmptyStateContent` | 2 and 8 callers | not modified |
| overlay stack in `ExpenseApp` | new flag beside `showReports` | back test; other overlays untouched |
| strings | 3 keys × 5 locales | lint |

## 5. Build plan

7 steps, ~8 files: tests first → UI model and grouping → composable and previews → strings → wiring → Roborazzi baselines → `verifyAll`.

## 6. Test plan

Unit tests for grouping (R5); Compose UI tests for bell → screen, back (control and system), double tap = one screen, labels, empty (R1–R4, C1–C3, C6); Roborazzi for the four designed states; `@Preview` per state; a `grep` check for no network (R6); the planning/post auditor passes; render-compare against the approved artboards (no `variant-blue` counterpart exists); a device check if one is available.

## 7. Risks · Assumptions · Open questions

- Risks: forgetting the `BackHandler` would let back exit the app (covered by a test); overlay must be opaque so Home does not show through; time/day labels stay English and 12h like the rest of the app.
- Assumptions (from earlier stages, un-audited ones included): no producer or persistence in this change (stage 1, approved); sample row copy is placeholder (stage 2, approved).

| Question | Proposed default |
|----------|------------------|
| 1. Time and day labels: follow the app's `PlatformDateFormatter` (12h, English, consistent with Journal/Home) or add device-aware formatting just here? | Follow the app's formatter; the canvas's 24h sample times become "9:41 AM". Locale/12-24h is a separate app-wide fix. |
| 2. Should the overlay survive process death (`rememberSaveable`, like Reports)? | Yes. |

## 8. Decision requested

☐ **Approve the recommended option (A)**  ☐ **Approve a different option:** <…>  ☐ **Changes requested**
