# TD-HOME-2 — Drag-and-drop reorder for the Customize quick access sheet

> **Service:** `app` (Home) · **Requirements:** REQ-HOME-3 · **Screens:** 03a Customize quick access, 03 Home quick-access row
> **Status:** ✅ Approved (stage 3)  *(→ ✅ Implemented)* · **Review:** light (UI impact, one module pair, no contract or storage change)

## Scope

R1–R10 and C1–C11 of REQ-HOME-3. Not covered: new tile types, drag on Home itself, tile destinations.

## Current state

- `app/.../ui/home/QuickAccessPickerSheet.kt` — `QuickAccessPickerSheetContent(order, onToggle, onMoveUp, onMoveDown)`: flat list, chevron move buttons, no scroll.
- `app/.../ui/ExpenseApp.kt:778-818` — owns `quickAccessVisible`, toggle / move-up / move-down logic inline, persists through `QuickAccessPrefs.save`.
- `app/.../ui/home/QuickAccessPrefs.kt` — ordered list in SharedPreferences (present = visible); unchanged.
- `shared/.../ui/design/QuickAccessTile.kt` — tile with `quickAccessIconSize` (36dp) chip / `quickAccessIconGlyph` (18dp).
- `feature/categories/.../CategoryListScreen.kt` `ReorderableCategoryGroup` — the only existing drag-reorder (long-press, translate, swap at half a row).
- `ProBottomSheetHost` already caps height and offers a close control; its content must scroll itself.

## Options

| Criterion | A — extract a shared reorder helper, pure-logic order object | B — reorder library | C — minimum: copy the categories drag code into the sheet |
|-----------|-----|-----|-----|
| Architecture fit | `ui/design` helper + `app` logic; dependency rules kept | adds a dependency to `app` | duplicates a pattern (breaks "extract the second use") |
| iOS compatibility | Android-only UI, no KMP change | n/a | n/a |
| Product principles | no new dependency, offline | external code in a finance app | fine |
| Blast radius | new file in `shared`, sheet + `ExpenseApp` edited; categories optionally migrated | library upgrade surface | sheet only |
| Risk and reversibility | low; migration of categories is separable | dependency churn | two copies drift |
| Testability | pure `QuickAccessOrder` unit-tested; drag in a Compose test | harder to fake | harder |
| Effort and size | ~6 files + tests | smaller code, larger risk | smallest now, costlier later |

**Recommended:** A — extraction is the project rule for a second use, keeps the project dependency-free, and makes the order rules testable without Compose. **Rejected:** B — new dependency for ~80 lines of gesture code; C — a second hand-built copy.

## Chosen design

- **Module impact (dependency order):**
  1. `shared/.../ui/theme/Dimensions.kt` — add the seven new tokens (**no change to `quickAccessIconSize`/`quickAccessIconGlyph`**).
  2. `shared/.../ui/design/Reorderable.kt` — `rememberReorderState` + `Modifier.reorderHandle(...)` (immediate drag) / `reorderOnLongPress(...)`; lifted-row modifier; haptics via `LocalHapticFeedback`; honours `rememberProReduceMotion()`. `@Preview` for the lifted state.
  3. `shared/.../ui/design/QuickAccessTile.kt` — chip/glyph from the new tile tokens.
  4. `app/.../ui/home/QuickAccessOrder.kt` — pure functions `toggle`, `move(from, to)`, `moveBy`, `moveToTop`; invariants (≥ 1 visible, bounds, no duplicates).
  5. `app/.../ui/home/QuickAccessPickerSheet.kt` — new layout (ON HOME / AVAILABLE, handle, select control, semantics + custom actions), API `QuickAccessPickerSheetContent(order, onToggle, onReorder, modifier)`.
  6. `app/.../ui/ExpenseApp.kt` — replace the inline lambdas by `QuickAccessOrder` calls + `QuickAccessPrefs.save`.
  7. `feature/categories` — **optional follow-up in the same PR only if** its existing tests and baselines stay green after adopting `Reorderable.kt`; otherwise left on its own copy and logged as a Decision.
  8. Strings: `quick_access_on_home`, `quick_access_available`, `quick_access_reorder`, `quick_access_keep_one`, `quick_access_all_on_home`, count pattern; keep `quick_access_move_up/down` (reused as the accessibility action labels); add "Move to top".
- **Contracts:** none in `core` / `feature`. `QuickAccessPrefs` and the `QuickAccessTileType` enum are untouched.
- **Data:** no schema or preference change (R10).
- **Logic:** all order/visibility rules live in `QuickAccessOrder` (plain Kotlin, JVM-tested); the gesture layer only reports `(from, to)`.
- **UI architecture:** stateless sheet content over `order`; the holder stays in `ExpenseApp` (same place as today). Drag state is local to the sheet (`rememberReorderState`). Content scrolls (`verticalScroll`) under the host's height cap; while a drag is active scrolling is suspended and the pointer is consumed.
- **Platform seams / iOS:** Android UI only; no `commonMain` change, so `verifyIosCompat` is unaffected by design.
- **Errors and edge handling:** drag past an edge clamps; a cancelled drag restores the pre-drag order; last-visible toggle is a no-op with the caption.
- **Security and privacy:** none touched (local preference of tile names, no PII, no network).

### Class relationships

```mermaid
classDiagram
  class ExpenseApp {
    <<changed>>
    quickAccessVisible
  }
  class QuickAccessPickerSheetContent {
    <<changed>>
    order
    onToggle
    onReorder
  }
  class QuickAccessOrder {
    <<new>>
    toggle()
    move()
    moveBy()
    moveToTop()
  }
  class ReorderState {
    <<new, ui/design>>
    draggingIndex
    dragOffset
  }
  class QuickAccessPrefs {
    <<existing>>
    load()
    save()
  }
  class QuickAccessTile {
    <<changed tokens>>
  }
  class HomeQuickAccessSection {
    <<existing>>
  }
  ExpenseApp --> QuickAccessPickerSheetContent
  ExpenseApp --> QuickAccessOrder
  ExpenseApp --> QuickAccessPrefs
  QuickAccessPickerSheetContent --> ReorderState
  QuickAccessPickerSheetContent --> QuickAccessOrder : labels only
  HomeQuickAccessSection --> QuickAccessTile
```

### Database schema

**No schema change:** order and visibility stay in the `quick_access_prefs` SharedPreferences string (`tile_order`); no Room entity is involved.

## UX description

- **Goal and entry points:** choose which of the four shortcuts sit on Home and in what order; entered from "Customize" (pencil icon) in the Quick access header on Home.

| Action | Where | What happens | Feedback | Reversible? |
|--------|-------|--------------|----------|-------------|
| Reorder | Drag handle (immediate) or long-press the row, then drag | Row lifts, neighbours swap live, Home tiles update; saved on drop | lifted card with outline; haptic on pick-up and drop | yes, drag again |
| Hide a shortcut | Check control at the row's right (48dp target) | Row moves to AVAILABLE; count drops | row moves, count updates; announced "Hide X from Home" | yes, tap + |
| Add a shortcut | "+" control of an AVAILABLE row | Appended last in ON HOME | row moves, count updates | yes, tap the check |
| Close | Header ×, scrim tap, system back | Sheet closes to Home; everything already saved | sheet slides away | n/a |
| Reorder with TalkBack | Row actions | Move up / Move to top / Move down | position announced | yes |

- **Inert areas:** the label, the icon badge, the empty space of a row and the AVAILABLE row body do nothing when tapped. Only the check / "+" control changes the selection, and only the handle or a long-press starts a drag (a stray tap on a draggable list must never change what is on Home).
- **States and limits:** one shortcut left → its check is inert, the row is dimmed with "At least one shortcut stays on Home"; none available → "All shortcuts are on Home"; 200% text → rows grow, the sheet scrolls with a fade at the clipped edge.
- **Accidental-action check:** a stray tap on a row does nothing; a stray tap on the control toggles one shortcut and is undone with one more tap; a drag only reorders.

## Navigation stack

| Screen | Entered from | On-screen back → | System back → | `BackHandler` owner · order |
|--------|--------------|------------------|---------------|-----------------------------|
| Customize sheet | Home "Customize" | header × → Home | closes sheet → Home | `ProBottomSheetHost` (unchanged, composed after Home content) |

Root rule unchanged (tab → Home → exit). The sheet is reachable only from Home, which is behind the PIN lock; nothing draws above the lock.

## Shared components

| UI role | Reuse / extract / new | Component | Screens using it |
|---------|-----------------------|-----------|------------------|
| Bottom sheet, title, close | reuse | `ProBottomSheetHost` | all sheets |
| Drag reorder | **extract** | `ui/design/Reorderable.kt` | Customize sheet (+ categories list if migrated) |
| Home tile | reuse | `QuickAccessTile` | Home, design-system gallery |
| Select control | new (single use) | private in the sheet file | Customize sheet |

## Engineering trade-offs

| # | Decision | Options and their cost | Recommended | Why |
|---|----------|------------------------|-------------|-----|
| 1 | Icon sizes | A: change `quickAccessIconSize` 36→40 (9 other call sites shift) · B: add tile-specific tokens | B | the token is used by More, Shared Costs, Event Budget and list rows; REQ-HOME-3 only asks for Home and the sheet |
| 2 | Where reorder state lives | A: `ExpenseApp` + pure helper · B: new ViewModel | A | prefs-backed local UI state today; a ViewModel adds no value and changes DI |
| 3 | Drag arming | A: handle immediate + row long-press · B: handle only | A | R1; long-press is the pattern the categories list already teaches |
| 4 | Categories migration | A: adopt helper now · B: later | A if its tests stay green | avoids two implementations; separable if red |
| 5 | Scroll vs drag | A: suspend sheet scroll while dragging · B: auto-scroll | A | four rows; no need for auto-scroll |

## Impact analysis

| Changed symbol / contract / resource | Callers and consumers found (search used) | Must not regress | Protected by |
|--------------------------------------|-------------------------------------------|------------------|--------------|
| `QuickAccessPickerSheetContent` signature | `grep`: only `ExpenseApp.kt:782` and its own preview | sheet opens, toggles, persists | updated wiring + UI test |
| `quickAccessIconSize` / `quickAccessIconGlyph` | 12 call sites in `shared`, `app/more`, `feature/sharedcost`, notifications | other screens' icon chips | **tokens left unchanged**; new tokens added |
| `QuickAccessTile` chip | `HomeScreen.kt:601`, gallery previews/captures | Home row layout at 4 tiles, equal heights | Roborazzi Home + gallery baselines, bounds test |
| `quick_access_*` strings | `strings.xml`, picker, Home | labels in all locales | lint (missing translations) |
| `QuickAccessPrefs` format | `ExpenseApp`, `QuickAccessPrefsTest` | stored order survives upgrade | unchanged + existing test |
| Categories `ReorderableCategoryGroup` (if migrated) | `CategoryListScreen.kt` only | category reorder | existing categories tests + baselines |

## Build plan

| # | Step (dependency order) | Files | Verified by |
|---|-------------------------|-------|-------------|
| 1 | Tokens | `Dimensions.kt` | compile |
| 2 | `QuickAccessOrder` + unit tests (red → green) | `QuickAccessOrder.kt`, `QuickAccessOrderTest.kt` | `:app:testDevDebugUnitTest` |
| 3 | `Reorderable.kt` + preview | `shared/.../Reorderable.kt` | compile, preview |
| 4 | Sheet UI + strings + previews | `QuickAccessPickerSheet.kt`, `strings.xml` | compile |
| 5 | Wire `ExpenseApp`; tile tokens | `ExpenseApp.kt`, `QuickAccessTile.kt` | compile |
| 6 | Compose UI tests (drag, tap, a11y actions, bounds) + Roborazzi | `app/src/test/...` | `verifyRoborazziDevDebug` |
| 7 | Full gate | — | `./gradlew verifyAll` |

## Test plan

| Requirement / case / verification item | Test type | Location |
|----------------------------------------|-----------|----------|
| R1, R2, R6, R7, R10 · C1, C2, C5–C7, C10 | JVM unit | `app/src/test/.../home/QuickAccessOrderTest.kt`, existing `QuickAccessPrefsTest` |
| R1, R3, R4, R5 · C1, C3, C4, C5, C6 | Compose UI (`@Category(ComposeUiTests)`) | `QuickAccessPickerSheetTest.kt` |
| R9 · C8 | Compose UI semantics (custom actions, state description) | same |
| R4, R8 bounds · C9, C11 | Compose UI layout-bounds | `QuickAccessLayoutBoundsTest.kt` |
| Sheet states + Home row, light/dark | Roborazzi | `QuickAccessScreenshotTest.kt` → `app/src/test/screenshots/` |
| Drag feel and haptics | manual device check (flagged at the manual audit) | — |
| iOS compile | unchanged by design | `verifyIosCompat` in `verifyAll` |
| Navigation table row | Compose UI: back closes the sheet to Home | `QuickAccessPickerSheetTest.kt` |
| Same-role measurement | bounds test: all rows equal height, targets ≥ 48dp | `QuickAccessLayoutBoundsTest.kt` |

## Risks and mitigations

- Drag vs sheet scroll interference — consume pointer changes, suspend scroll while dragging, test C4.
- Haptics/feel cannot be proven by Robolectric — manual device check flagged.
- Categories migration regressions — migration is conditional on green tests, else deferred.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| No dependency added | AGENTS.md principles; `CategoryListScreen.kt` shows in-app drag works |
| Sheet content must scroll | `ProBottomSheetHost` height cap, `BottomSheet.kt` |
| `quickAccessIconSize` stays | caller search above |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Migrate the categories list to the shared helper in this PR? | Yes, if its tests and baselines stay green; else a Decision-log entry and a follow-up. |
