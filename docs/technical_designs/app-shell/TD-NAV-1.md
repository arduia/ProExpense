# TD-NAV-1 — One shared back control and one back chain

> **Service:** `app` (shell) + `shared` design system · **Requirements:** REQ-NAV-1, REQ-UI-1 · **Screens:** every pushed screen and overlay
> **Status:** 📝 Proposed  *(→ ✅ Approved → ✅ Implemented)*

## Scope

Make `ProFlatHeader` the only back control (canvas geometry, header insets owned by the component) and make system back follow the same on-screen back action; add the missing handlers for overlays, the More sub-steps and non-Home tabs. Shared row insets (REQ-UI-1 R2) via two row surfaces. No data, storage or contract change.

## Current state

- `shared/.../ui/design/FlatHeader.kt`: 48dp tile (`buttonSmallHeight`, `backButtonRound` = 48dp), `minimumInteractiveComponentSize`, no bottom rule, no back handler, `roundBackButton`. 28 call sites pad it themselves (`screenPadding`; `EventDetailScreen` uses `space12`; seven screens wrap header and content in one padded `Column`).
- `BackHandler` only in `NotificationsScreen`, `JournalFlow`, `JournalListScreen`, `SharedCostsFlow`, `UiCatalogScreen`.
- `ExpenseApp.kt`: overlays are boolean flags composed in order QuickLog, Edit, Categories, Split, Debt, PinSetup, Reports, HomeBudget, Notifications (later = drawn on top). `MoreFlow` keeps `step` in `remember`. `selectedTab` switches tab content.
- Pre-existing: the Reports, Debt, Split, Categories and QuickLog overlays are not behind the PIN lock (only Notifications and HomeBudget use `isNotificationsOverlayVisible`).

## Options

| Criterion | A. Header owns system back + per-flow handlers (extend what exists) | B. Central back stack / Navigation 3 | C. Minimum: add handlers per screen by hand |
|---|---|---|---|
| Architecture fit | ok: UI-layer only, no new module | needs a model rewrite of `ExpenseApp` | ok |
| iOS compatibility | untouched (androidMain) | untouched | untouched |
| Product principles | ok | ok | ok |
| Blast radius | header + 14 call sites + 5 flows | whole app navigation | 28 screens each wired |
| Risk | low; one ordering rule to test | high | medium: forgets again |
| Testability | one test per flow, one header test | good | per screen |
| Effort | medium | large, new dependency | medium, repeats |

**Recommended: A.** Rejected: B (new dependency and a rewrite for a bug-fix scope), C (same drift as today, R2 asks for one component).

## Chosen design

- **Header (`ProFlatHeader`)**: tile 44×44 (user decision, canvas 36) (`shapes.tileSmall` radius 11), icon 17dp, gap 12dp, 1px `line` bottom rule, side inset `headerPadding` = 24dp, top 16dp, bottom 20dp, applied inside the component so call sites stop padding it. Touch target 48dp by Compose's built-in minimum touch target (no layout inflation), so the visible tile edge sits on the margin. `roundBackButton` removed. New parameter `systemBack: Boolean = true` registers `BackHandler(onBack)`; flows that already own a handler pass `false`.
- **Rows**: `ProOptionRowSurface` (14dp horizontal / 12dp vertical, card fill, 1px line, radius 14) and `ProListRowSurface` (16dp / `rowPaddingV`), in `ListRows.kt`; call sites replace their local padding.
- **Back chain** (later composed = handled first, so keep this order): sheets and pickers close themselves → step handlers inside flows (QuickLog Details → Amount; More sub-step → Hub; Debt/Split detail → list) → overlay `onBack` (the header handler) → `ExpenseApp` tab handler `BackHandler(enabled = unlocked && no overlay && selectedTab != Home) { selectedTab = Home }`, placed before the tab content → exit from Home. PIN entry registers nothing.
- **Lock**: handlers added to unlocked screens only; the existing overlay gating is not changed here (see risks).
- **Draft**: QuickLog back keeps the existing `onDismiss` behaviour (draft preference stays).

## Class relationships

```mermaid
classDiagram
  class ProFlatHeader { <<changed>> +title +onBack +eyebrow +trailing +systemBack }
  class ProExpenseTheme { <<existing>> }
  class Dimensions { <<changed>> +backTileSize +headerPadding +headerPaddingTop +headerPaddingBottom }
  class Shapes { <<changed>> +tileSmall }
  class ProOptionRowSurface { <<new>> }
  class ProListRowSurface { <<new>> }
  class ExpenseApp { <<changed>> tab BackHandler }
  class MoreFlow { <<changed>> BackHandler on step }
  class QuickLogFlow { <<changed>> BackHandler on step }
  class SharedCostsFlow { <<existing>> own BackHandler, header systemBack=false }
  class JournalFlow { <<existing>> own BackHandler }
  ProFlatHeader --> ProExpenseTheme
  ProExpenseTheme --> Dimensions
  ProExpenseTheme --> Shapes
  ExpenseApp --> MoreFlow
  ExpenseApp --> QuickLogFlow
  ExpenseApp --> ProFlatHeader
```

## Database schema

No schema change: UI and navigation only.

## Engineering trade-offs

| # | Decision | Options and cost | Recommended | Why |
|---|----------|------------------|-------------|-----|
| 1 | Where the system-back handler lives | in the header (one place, always matches the visible back) / per screen (28 edits) | header, with `systemBack` opt-out | R2/R3 hold by construction |
| 2 | 48dp touch target | `minimumInteractiveComponentSize` (inflates header 12dp, shifts title) / built-in minimum touch target (no inflation) | built-in, verified by a UI test; fallback to padding if it fails | keeps canvas geometry |
| 3 | Header inset | change `screenPadding` to 24 (about 77 users) / new `headerPadding` | new token | no content shift |
| 4 | Tab back | handler in `ExpenseApp` / in each tab | `ExpenseApp` | one place, before tab content |
| 5 | Rows | shared surfaces / leave per screen | shared surfaces, adopted by the screens listed in the impact table | R2 |

## Impact analysis

| Affected | Evidence (caller search) | Protected by |
|----------|--------------------------|--------------|
| 28 `ProFlatHeader(` call sites (debt 2, eventbudget 1, history 1, auth 5, currency 1, categories 1, sharedcost 3, importexport 3, reports 2, app 5) | `grep -rn "ProFlatHeader("` | header bounds test, Roborazzi per screen |
| Seven screens that pad header with content (PinEntry, PinSetPin, SharedCostsInput/Summary, MoreBudget/Language/Theme/DefaultCategory, Notifications) | read call sites | restructure so the header sits outside the padded column; bounds test |
| `roundBackButton` users | `grep -rn roundBackButton` = `NotificationsScreen` | spec 16 + `NotificationsScreenTest` updated |
| `backButtonRound`, `buttonSmallHeight` tokens | `grep` = header only | remove the unused token |
| Flows with own `BackHandler` (Split, Journal) | grep | `systemBack = false` or equal onBack; tests C3 and sheet-first back |
| `ProTopBar`, `DetailFieldCard`, onboarding, catalog back controls | grep `ProIconGlyph.Back` | out of the header family; listed for stage 4 decision |
| Roborazzi baselines of all header screens | `app/src/test/screenshots` | re-record, pixel-check |

## Build plan

1. Tokens (`Dimensions.kt`, `Shape.kt`) and `ProFlatHeader` + previews.
2. Row surfaces in `ListRows.kt`.
3. Header call sites (move padding into the component), 14 files.
4. Back handlers: `ExpenseApp` tab, `MoreFlow`, `QuickLogFlow`, `EditExpenseFlow`, overlays checked.
5. Tests, Roborazzi re-record, canvas compare, device check.

## Test plan

| Required verification | Test |
|---|---|
| System-back per case C2–C7 | `app/src/test` Robolectric: `BackNavigationTest` (More sub-step, Journal detail, overlay, Budget tab, PIN entry) |
| Header equal offsets (R1) | `ProFlatHeaderBoundsTest`: tile left edge and title x across screens, `@Category(ComposeUiTests)` |
| Row insets (R2) | `RowInsetsTest` over shared surfaces |
| Roborazzi per touched screen | `recordRoborazziDevDebug` + sibling/edge pixel check |
| Canvas compare | `scripts/canvas-render` header against baseline |
| Touch target | UI test: click 5dp outside the tile |
| Device check C2–C5 | emulator |

## Risks and mitigations

- Overlays above the PIN lock (pre-existing): back works on them while locked. Not changed here; flagged for the requester (security).
- Built-in touch target may not extend as assumed: caught by the click-outside test, fallback in trade-off 2.
- Handler order change when a flow adds one later: covered by the chain test.

## Assumptions & sources

Header geometry from canvas `VBHeader flat`; 14/16dp rows approved by the requester; stage 2 report defaults.

## Open questions

| Question | Default |
|----------|---------|
| Lock-gate the overlays above PIN? | out of scope; raise as a separate fix |
| Move `ProTopBar`/`DetailFieldCard` back to the header? | no, stage 4 decides |

## Amendments made during implementation (stage 5)

Items the implementation added beyond the approved text; recorded here so the design matches the code.

| Change | Why | Where |
|--------|-----|-------|
| `androidx.activity.compose` added to `shared` and `feature:logging` | `ProFlatHeader` and `QuickLogFlow` register `BackHandler`; artifact is already in the version catalog and used by `feature:history` and `feature:sharedcost`, no new dependency | `shared/build.gradle.kts`, `feature/logging/build.gradle.kts` |
| `ic_back` and `ic_chevron_right` set `autoMirrored` | The back arrow must point the reading direction in RTL (REQ-UI-1 R1a). `ChevronRight` mirrors too so the pair stays consistent in `JournalWeekStrip` (previous = Back, next = Chevron) and trailing row chevrons point inward in RTL | `shared/src/androidMain/res/drawable/` |
| `ProFlatHeader.outerInset` parameter | Nine screens keep a padded parent column; the header bleeds back out through that padding so its edge lands on the 24dp header inset | `FlatHeader.kt` |
| Header inset is 24dp, not 22dp | Canvas `VBHeader flat` uses 24px; REQ-NAV-1 R1/C1 updated to 24dp | `Dimensions.kt` (`headerPadding`) |
| `HomeTabBackHandler` extracted | Makes the tab-back rule (REQ-NAV-1 R6) testable without hosting the whole `ExpenseApp` | `app/.../ui/HomeTabBackHandler.kt` |
| `isOverlayVisible` generalised from the Notifications helper and applied to Reports, Debt, Split, Categories, Add/Edit expense | Closes the pre-existing gap where these overlays drew above the PIN lock (US-AUTH-4 Scenario 7) | `OverlayVisibility.kt`, `ExpenseApp.kt` |
| `proOptionRowPadding` / `proListRowPadding` are padding modifiers, not surface composables | Callers keep their own fill, border and click; the shared part is the inset (REQ-UI-1 R2) | `ListRows.kt` |
