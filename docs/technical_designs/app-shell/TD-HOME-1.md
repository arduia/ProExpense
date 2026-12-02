# TD-HOME-1 — Notifications screen reached from the Home bell

> **Service:** `app` (Home) · **Requirements:** REQ-HOME-1 (R1–R6, C1–C6) · **Screens:** 03 Home, 16 Notifications
> **Status:** 📝 Proposed  *(→ ✅ Approved → ✅ Implemented)*

## Scope

Covers the bell → Notifications navigation, the Notifications screen (empty + populated, light + dark) and its tests. Not covered: any producer of notifications, persistence, read/dismiss, an unread dot on the bell, a ViewModel or repository contract (see Options).

## Current state

- `app/.../ui/home/HomeScreen.kt:83` — `HomeScreenContent(onNotificationsClick: () -> Unit = {})`, wired to the bell at `:317` (`proIconClickable`, `R.string.notifications`).
- `app/.../ui/home/HomeShell.kt` — wraps `HomeScreenContent` but **does not accept or forward `onNotificationsClick`**, so the bell can never reach `ExpenseApp` today.
- `app/.../ui/ExpenseApp.kt` — no `NavHost`. Pushed screens are `rememberSaveable` boolean flags rendered as overlays above the tab content (`showReports` L134/L681, `showCategoryManager`, `showDebt`, `showSharedCosts`). Home stays composed beneath an overlay, so its scroll and state survive.
- `MainActivity.kt` has no back handling; `ReportsFlow` has no `BackHandler` either. Overlays that handle system back declare their own `BackHandler` (`SharedCostsFlow`, `JournalFlow`).
- Reusable design pieces: `ProFlatHeader` (back + eyebrow/title; `shared/.../design/FlatHeader.kt`), `DayHeader(title, total)` (`Lists.kt:201`), card surfaces, `ProIconGlyph.Bell`, `PlatformDateFormatter.dayLabel/timeLabel` (`shared/.../PlatformDateFormatter.android.kt`).
- `EmptyStateContent` (`EmptyState.kt:125`) **requires** an action label and callback and draws the ledger illustration — it cannot show the designed bell disc without a CTA.
- Strings: `notifications` and `yesterday` exist (`values/strings.xml:160, 96`); locales `cn, de, my, ru, th`.
- No notification model, repository or storage exists anywhere in `core/` or `feature/*`.

## Options

| Criterion | A — Overlay in `app` + stateless screen (recommended) | B — New `feature:notifications` KMP module + repository contract | C — Jetpack Navigation / nav3 destination |
|-----------|------|------|------|
| Architecture fit | Matches the existing overlay pattern; no new dependency edges | Follows "one module per use case" but there is no business logic to share | Introduces a second navigation mechanism beside the flags |
| iOS compatibility | Android UI only; `commonMain` untouched | New module needs both iOS targets + `checkIosTargets`; stub impl for an empty feature | n/a (Android UI) |
| Product principles | Minimal; local only | Adds an abstraction nothing populates (scope beyond REQ-HOME-1) | Large change for one screen |
| Blast radius | `HomeShell`, `ExpenseApp`, strings; new files in `app/ui/notifications` | New module, DI wiring, build files, version catalog untouched | Every overlay flow's back/state handling |
| Risk / reversibility | Trivial to revert; extend later by passing items | Harder to remove once other code depends on the contract | Highest |
| Testability | Stateless composable + hoisted flag: Compose UI test for wiring, Roborazzi per state | Contract tests with a fake — but nothing real to test | Needs nav test host |
| Effort | ~8 files | ~20 files | 15+ files |

**Recommended:** Option A. It is the smallest design that satisfies R1–R6, reuses the established overlay pattern, and leaves the producer question open: a later requirement can add a repository contract and feed `items` without touching navigation.
**Rejected:** B — an unpopulated contract is speculative scope; C — migrates navigation for one screen.

Sub-decisions (also recommended):

| Decision | Choice | Rejected |
|----------|--------|----------|
| Empty-state component | Local `NotificationsEmptyState` in the screen file | Making `EmptyStateContent`'s action optional (8 callers; shared-module change for one use) |
| Day header | Reuse `DayHeader(title, total = "")` (2 callers; unchanged) | New header composable |
| State holder | Stateless `NotificationsScreen(items, onBack)`; hoisted flag in `ExpenseApp`; **no ViewModel** (no data source, no logic) | ViewModel returning `emptyList()` |
| Day/time formatting | Existing `PlatformDateFormatter` (same as Journal/Home rows) | Per-screen device-12/24h formatting (see Open question 1) |

## Chosen design

- **Module impact** (dependency order): `app` only.
  1. `app/.../ui/notifications/NotificationItemUi.kt` — `data class NotificationItemUi(id: String, title: String, body: String?, epochMillis: Long)`.
  2. `app/.../ui/notifications/NotificationsScreen.kt` — `NotificationsScreen(items, onBack, modifier)`; grouping helper `groupByDay(items, now)`; `@Preview` per state (empty, populated, each light + dark).
  3. `HomeShell.kt` — add `onNotificationsClick: () -> Unit = {}`, forward to `HomeScreenContent`.
  4. `ExpenseApp.kt` — `var showNotifications by rememberSaveable { mutableStateOf(false) }`; `HomeShell(onNotificationsClick = { showNotifications = true })`; overlay `if (showNotifications) NotificationsScreen(items = emptyList(), onBack = { showNotifications = false })` beside `showReports`.
  5. Strings: `notifications_empty_title`, `notifications_empty_body`, `notifications_back_to_home` in `values` + `cn/de/my/ru/th`.
- **Contracts / data:** none. No `core:*` or `feature:*` change; amounts and currency are not involved.
- **Logic:** the only rule (newest-first, grouped by day) is a pure function `groupByDay` — unit-tested; kept in `app` because it is presentation grouping over a UI model (no `commonMain` reuse yet).
- **UI architecture:** route/content split is unnecessary without a ViewModel; one stateless composable. `Scaffold`-free `Box` with `statusBarsPadding`/`navigationBarsPadding` like `MoreThemeScreen`. `ProFlatHeader(eyebrow = Home, title = notifications, backContentDescription = notifications_back_to_home)`. List is a `LazyColumn` with `key = { it.id }`. Rows are non-clickable (no chevron/ripple). A `BackHandler(enabled = true)` returns to Home (R2) — needed because overlays otherwise let system back exit the app.
- **Double-tap guard:** `showNotifications = true` is idempotent, so a rapid second tap cannot stack a second copy (auditor finding 1) — no extra code.
- **Motion:** forward entry follows the existing overlay behaviour; honour `rememberProReduceMotion()` if an enter transition is added (match `DebtFlow`).
- **Platform seams / iOS:** none; `verifyIosCompat` unaffected (no `commonMain` change). If `groupByDay` is later needed on iOS it moves to `commonMain` then.
- **Errors / edge:** empty list → empty state; long text clamps (title 2 lines, body 3); items with the same day collapse into one group; future-dated items sort first (newest-first) under their own day label.
- **Security / privacy:** no network, no analytics, no logging of item text (R6).

## Impact analysis

| Changed symbol / resource | Callers and consumers found (search used) | Must not regress | Protected by |
|---|---|---|---|
| `HomeShell` (new defaulted param) | `grep "HomeShell("`: `ExpenseApp.kt:494`, previews in `HomeShell.kt` | Home layout, bottom nav, other callbacks | defaulted param (source-compatible); existing `HomeScreenScreenshotTest` baselines unchanged |
| `HomeScreenContent` | unchanged signature; callers `HomeShell`, `UiCatalogContent.kt:205`, 2 tests | bell touch target ≥48dp, `notifications` a11y label | `HomeScreenNavigationWiringTest` + new bell test |
| `ExpenseApp` overlay stack | new flag beside `showReports` | back/overlay behaviour of Reports, Debt, Split, Category manager | unchanged code paths; new test for Notifications back |
| `DayHeader(total = "")` | 2 existing callers (`grep "DayHeader("`) | their rendering | not modified |
| `EmptyStateContent` | 8 callers | unchanged | not modified |
| `strings.xml` (5 locales) | `notifications` reused; 3 new keys | lint MissingTranslation | keys added in all locales |
| `PlatformDateFormatter` | not modified | Journal/Home labels | not modified |

## Build plan

| # | Step | Files | Verified by |
|---|------|-------|-------------|
| 1 | Tests first: `groupByDay` unit tests; bell wiring + screen interaction tests (red) | `app/src/test/.../notifications/*Test.kt`, `HomeScreenNavigationWiringTest.kt` | tests fail, then pass |
| 2 | UI model + `groupByDay` | `NotificationItemUi.kt`, `NotificationsScreen.kt` | unit tests |
| 3 | Composable + empty state + previews | `NotificationsScreen.kt` | `@Preview` per state |
| 4 | Strings (5 locales) | `values*/strings.xml` | lint |
| 5 | Wire `HomeShell` + `ExpenseApp` | `HomeShell.kt`, `ExpenseApp.kt` | wiring tests; `:app:compileDevDebugKotlin` |
| 6 | Roborazzi per state; record baselines | `NotificationsScreenshotTest.kt`, `app/src/test/screenshots/` | `verifyRoborazziDevDebug` |
| 7 | Full gate | — | `./gradlew verifyAll` |

## Test plan

| Requirement / case / Required-verification item | Test type | Location |
|---|---|---|
| R1, C1 bell opens screen | Compose UI test (`@Category(ComposeUiTests)`) rendering `ExpenseApp`-level host or `HomeShell` + overlay | `app/src/test/.../notifications/NotificationsNavigationTest.kt` |
| R2, C2 back returns, Home intact; double tap = one copy | same test: system back + back control; two clicks → one overlay | same |
| R3, C6 title and labels | Compose UI test (semantics) | `NotificationsScreenTest.kt` |
| R4, C3 empty | Compose UI test + Roborazzi | `NotificationsScreenTest.kt`, `NotificationsScreenshotTest.kt` |
| R5, C4 newest-first, grouped, clamped | unit test for `groupByDay`; Roborazzi populated | `GroupByDayTest.kt`, screenshot test |
| R6, C5 no network | review: no network APIs imported (`grep`); no permission added | verification step |
| Roborazzi per designed state (4) | screenshot test | `app/src/test/screenshots/` |
| `@Preview` per state | files in `NotificationsScreen.kt` | review |
| `compose-product-auditor` post-implementation | skill run on rendered screenshots | stage 5 |
| Canvas render-and-compare | `scripts/canvas-render/` is for `variant-blue-*.jsx`; no counterpart exists — compare Roborazzi to the approved artboards instead | stage 5 |
| Device check bell → screen → back | `adb` if a device is available, else flagged | stage 5 |

## Risks and mitigations

- System back exits the app if `BackHandler` is forgotten — covered by a test (C2).
- Home content hidden under the overlay is still composed — acceptable (same as Reports); overlay uses an opaque `paper` background so it does not show through.
- Sample data in previews could be mistaken for product copy — kept in preview/test files only.
- Time/day labels are English-only and 12h (`PlatformDateFormatter`), same as the rest of the app — pre-existing limitation, not widened.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| Overlay-flag pattern is the app's navigation convention | `ExpenseApp.kt` L113–135, L681 |
| No producer or persistence in this change | REQ-HOME-1 (approved) |
| Reuse of `PlatformDateFormatter` matches Journal/Home | `Lists.kt`, `PlatformDateFormatter.android.kt` |

## Open questions

| Question | Proposed default |
|----------|------------------|
| 1. Stage 2 asked for time to follow the device 12/24h setting. `PlatformDateFormatter.timeLabel` is fixed `h:mm a` (US), and `dayLabel` is hard-coded English. Follow the app's formatter or add device-aware formatting? | Follow the app's formatter for consistency with every other row; the canvas's 24h sample times become "9:41 AM". Fixing locale/12-24h is a separate, app-wide change. |
| 2. Should `showNotifications` survive process death (`rememberSaveable`, like the other overlays)? | Yes, same as `showReports`. |

## As-built notes *(filled at stage 6)*

- Final option: <…> · Deviations folded in from `implementation.md`: <…>
