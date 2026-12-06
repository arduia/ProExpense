# Audit — Stage 3: Technical solution and mockup review

> Run: feature/quick-access-ux-enhancement · Requirement: REQ-HOME-3 · Technical design: `docs/technical_designs/app-shell/TD-HOME-2.md` · Review: light · Approved design option: single sample approved at stage 1 (canvas "Design canvas — Quick access customize")

# Part A — Technical solution (for approval)

## 1. Requirement → solution

REQ-HOME-3 R1–R10 on the Customize sheet and Home tile row. The reorder rules move into a pure, unit-tested `QuickAccessOrder`; the drag gesture is extracted into a shared `ui/design/Reorderable.kt` (second use of the categories list's pattern); the sheet is rebuilt with handle, groups and a larger select control; `ExpenseApp` keeps ownership of the list and persistence. No storage, contract or iOS change.

## 2. Options and recommendation

| Criterion | A — shared helper + pure order object | B — reorder library | C — copy categories code |
|-----------|----|----|----|
| Architecture fit | fits dependency rules | new dependency | duplicates a pattern |
| iOS compatibility | Android UI only | n/a | n/a |
| Product principles | no dependency | external code | ok |
| Blast radius | `shared` + `app`, categories optional | dependency surface | sheet only |
| Risk and reversibility | low | churn | drift |
| Testability | pure logic JVM tests | harder | harder |
| Effort and size | ~6 files + tests | smaller, riskier | smallest now |

**Recommended:** A. **Rejected:** B (dependency for ~80 lines), C (second hand-built copy).

## 3. Planned technical design

Module impact, contracts (none), logic placement (`QuickAccessOrder`), UI architecture (stateless sheet, local drag state, scrolling content under the host's cap), platform seams (none), edge handling (clamp, cancel restores) and privacy (nothing touched): see `TD-HOME-2.md` "Chosen design".

## 4. Class relationships

```mermaid
classDiagram
  class ExpenseApp { <<changed>> quickAccessVisible }
  class QuickAccessPickerSheetContent { <<changed>> order onToggle onReorder }
  class QuickAccessOrder { <<new>> toggle() move() moveBy() moveToTop() }
  class ReorderState { <<new, ui/design>> draggingIndex dragOffset }
  class QuickAccessPrefs { <<existing>> load() save() }
  class QuickAccessTile { <<changed tokens>> }
  ExpenseApp --> QuickAccessPickerSheetContent
  ExpenseApp --> QuickAccessOrder
  ExpenseApp --> QuickAccessPrefs
  QuickAccessPickerSheetContent --> ReorderState
  QuickAccessPickerSheetContent --> QuickAccessOrder
```

## 5. Database schema

**No schema change:** the order stays in the `quick_access_prefs` SharedPreferences string; no Room entity, no migration.

## 5a. Navigation stack and shared components

| Screen | Entered from | On-screen back → | System back → | `BackHandler` owner · order |
|--------|--------------|------------------|---------------|-----------------------------|
| Customize sheet | Home "Customize" | header × → Home | closes sheet → Home | `ProBottomSheetHost` (unchanged) |

| UI role | Reuse / extract / new | Component | Screens using it |
|---------|-----------------------|-----------|------------------|
| Sheet, title, close | reuse | `ProBottomSheetHost` | all sheets |
| Drag reorder | extract | `ui/design/Reorderable.kt` | Customize sheet (+ categories if migrated) |
| Home tile | reuse | `QuickAccessTile` | Home, gallery |
| Select control | new, single use | private in the sheet file | Customize sheet |

## 6. Engineering trade-offs

| # | Decision | Options and their cost | Recommended | Why |
|---|----------|------------------------|-------------|-----|
| 1 | Icon sizes | change `quickAccessIconSize` (12 other call sites shift) · new tile tokens | new tokens | request covers only Home + sheet |
| 2 | Reorder state owner | `ExpenseApp` + pure helper · new ViewModel | helper | prefs-backed UI state; no DI change |
| 3 | Drag arming | handle + row long-press · handle only | both | R1 |
| 4 | Categories migration | now · later | now if its tests stay green | one implementation |
| 5 | Scroll vs drag | suspend scroll · auto-scroll | suspend | four rows |

## 7. Impact and side effects (caller search)

`QuickAccessPickerSheetContent`: only `ExpenseApp.kt:782` + preview. `quickAccessIconSize`/`Glyph`: 12 sites in `shared`, `app/more`, `feature/sharedcost`, notifications — **left unchanged**. `QuickAccessTile`: `HomeScreen.kt:601`, gallery previews/captures. `QuickAccessPrefs` format: untouched. Details and protections in `TD-HOME-2.md`.

## 8. Build plan and size

Seven steps (tokens → order logic + tests → `Reorderable` → sheet UI → wiring → UI tests + baselines → `verifyAll`); about six source files, three test files, ≈ 8 new screenshot baselines.

## 9. Test plan

Every Required-verification item of REQ-HOME-3 maps to a test (JVM unit, Compose UI, bounds, Roborazzi light/dark, navigation row, same-role measurement); drag feel and haptics are a manual device check flagged for the manual audit. See `TD-HOME-2.md`.

## 10. Risks, assumptions, open questions

Risks: drag/scroll interference (consume + suspend scroll, tested); haptics unprovable in Robolectric (manual check); categories migration (conditional). Assumptions: no new dependency; content must scroll. Open question (default applies on approval): migrate the categories list to the shared helper in this PR — yes if green.

# Part B — Mockup design (for approval)

## B1. Deviations from the approved sample

None of substance. (a) Icons smaller as asked at stage 1: row 44dp/24dp, tile 40dp/22dp. (b) The **Done** button is dropped: the sheet host already has a close ×, changes save live.

## B2. States

| State | Light | Dark |
|-------|-------|------|
| Resting | ![](design/sheet-resting-light.png) | ![](design/sheet-resting-dark.png) |
| Dragging | ![](design/sheet-dragging-light.png) | ![](design/sheet-dragging-dark.png) |

| One shortcut left | All four on Home |
|-------------------|------------------|
| ![](design/sheet-one-left-light.png) | ![](design/sheet-all-on-home-light.png) |

## B3. Design-system delta

Seven new tokens, no existing token changed; one extracted component (`Reorderable`). Details: `design/design-report.md`, draft spec `design-system-spec/screens/03a-home-quick-access-customize.md`.

## B4. compose-product-auditor (planning) verdict

No blocker. Flags accounted for: gesture conflicts, row height as a minimum (stress renders in stage 4), hidden states drawn, accessibility actions and reduce-motion, shared drag logic.

## B5. Design open questions

Keep the tile label "Events" (the Home spec's "Goals" rename is out of scope).

# Decision requested

☐ **Approve the technical solution and the mockups** · ☐ **Approve a different option** · ☐ **Changes requested** — answer open questions inline.

**Model for implementation:** reply with the model to use (Haiku / Sonnet / Opus); no answer means the current model continues.
