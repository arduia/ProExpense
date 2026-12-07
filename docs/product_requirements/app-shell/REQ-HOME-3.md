# REQ-HOME-3 — Customize Home quick access: easy to reorder, easy to select, easy to see

> **Service:** `app` (Home) · **Screens:** Customize quick access sheet; Home quick-access row · **Priority:** 🟡 Should
> **Status:** ✅ Approved (stage 1, with the icon-size change below)  *(→ ✅ Implemented)*
> **Builds on:** REQ-HOME-2 R11 (tile destinations), US-HOME-4

## Summary

The user chooses which shortcuts sit on Home and in what order. Today the sheet makes this slow:
ordering means tapping tiny up/down chevrons one step at a time, selecting means hitting a small
check on a text-sized row, the icons are small, and a row cannot be dragged. Customizing should feel
direct: grab a row and drop it where it belongs, change what is shown with one clear control, with
icons large enough to recognize at a glance. (Amended after the manual audit: tapping the row body
must not change the selection — an accidental tap on a list that is also dragged is a bad surprise.)

## Scope

**In scope**
- Drag-and-drop reordering of the visible shortcuts in the Customize sheet.
- A larger selection target and a clear selected / not-selected state per row.
- Larger icons in the sheet rows and on the Home tiles.
- A sheet layout that separates "On Home" (ordered) from "Available" (hidden) shortcuts.
- Non-drag alternatives (accessibility actions) so reordering never depends on dragging.

**Out of scope**
- New shortcut types or user-defined shortcuts (the four existing tiles only) — post-MVP.
- Drag-and-drop directly on the Home tile row — see Open questions.
- Changing tile destinations (REQ-HOME-2 R11).

## Current behaviour

- `QuickAccessPickerSheetContent` (`app/.../ui/home/QuickAccessPickerSheet.kt`): one flat list, visible
  rows first then hidden; each visible row carries 16dp up/down chevrons and a 16dp check; the whole
  row toggles; icon is a 16dp glyph in a 38dp badge; no drag.
- Order and visibility persist together in `QuickAccessPrefs` (ordered list; present = visible); at
  least one tile must stay visible.
- Home tile icon chip is 36dp with an 18dp glyph (`QuickAccessTile`).

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | The Customize sheet shall let the user reorder visible shortcuts by dragging a row's handle (a 48dp-wide target at the row's leading edge) up or down; dragging a row also works from a long press anywhere on it. |
| R2 | While dragging, the row shall appear lifted (elevation + slight scale), the other rows shall move aside live, and the new order shall be applied on drop and persisted at once; the Home tile row shall behind the sheet reflect the new order. |
| R3 | A drag shall give a light haptic tick on pick-up and on drop, and shall not scroll the sheet or dismiss it. |
| R4 | Every row shall be at least 64dp tall. Only the trailing select control (check / "+", with a 48dp touch target) shall show or hide a shortcut; tapping any other part of the row (label, icon, handle) shall not change the selection. |
| R5 | Selection shall be shown by a 28dp control at the row's trailing edge: a filled check when on Home, a dashed "+" when available. |
| R6 | Rows shall be grouped under "ON HOME" (ordered, with a "n of 4" count) and "AVAILABLE" (hidden shortcuts, no handle). Showing a hidden shortcut appends it to the end of "ON HOME"; hiding one moves it to "AVAILABLE". |
| R7 | At least one shortcut shall stay on Home: when only one remains, its row cannot be hidden and shows the caption "At least one shortcut stays on Home". |
| R8 | Row icons shall be 24dp glyphs in 44dp badges (from 16dp / 38dp), and Home tile icons 22dp glyphs in 40dp chips (from 18dp / 36dp) — a modest step up, per the stage 1 review; the tile label and tap target stay readable at large font sizes. |
| R9 | Each visible row shall expose accessibility actions "Move up" and "Move down" (and "Move to top"), and the order shall be announced after a move ("Reports, position 2 of 3"); the drag handle shall have the content description "Reorder <name>". |
| R10 | Order and visibility shall persist exactly as today (`QuickAccessPrefs`; no new storage and no data migration). |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Order Split, Reports, Events; drag Events above Reports and drop | Order Split, Events, Reports; persisted; Home tiles match | R1, R2, R10 |
| C2 | Drag the first row up past the top / the last row down past the bottom | Row stays at the edge; order unchanged | R1 |
| C3 | Long-press Reports and drag it to the end | Same as handle drag; haptic on pick-up and drop | R1, R3 |
| C4 | Drag starts, finger leaves the row horizontally | Drag continues; sheet does not close | R3 |
| C5 | Tap the "+" control of an Available row (Debt) | Debt appears last in ON HOME, count "4 of 4", AVAILABLE empty | R4, R5, R6 |
| C6 | Tap the check control of a visible row | Row moves to AVAILABLE; count decreases | R4, R6 |
| C6b | Tap the label, icon or empty area of any row | Nothing changes (no toggle, no reorder) | R4 |
| C7 | Only one shortcut left on Home, user taps its check | Nothing is hidden; caption shown | R7 |
| C8 | TalkBack on a visible row, choose "Move down" | Row moves one step; position announced | R9 |
| C9 | Font scale 200 % | Rows grow, labels never clip; targets stay ≥ 48dp | R4, R8 |
| C10 | App restart after reorder | Same order and visibility on Home | R10 |
| C11 | Home with 4 tiles at font scale 200 % | Labels shrink-to-fit as today; no tile height jump between tiles | R8 |

## Non-functional constraints

- Offline, no network; preferences only (privacy-first, unchanged).
- Accessibility: every drag has a non-drag equivalent (R9); touch targets ≥ 48dp; respects reduce-motion
  (no lift animation, items snap).
- Uses existing design-system tokens; any new dimension (row height, badge, chip) becomes a named token.

## Required verification

- Unit tests for reorder and toggle rules R1, R2, R6, R7, R10 (pure list logic extracted from `ExpenseApp`).
- Compose UI test: drag a row (handle and long press) reorders; tap on the control toggles and tap on the row body does not; accessibility actions work (C1–C8).
- Roborazzi baselines for the sheet (resting, dragging, one-left, hidden-only-one) and the Home quick-access row, light and dark.
- Layout-bounds test: all rows ≥ 64dp and equal height; handle and toggle targets ≥ 48dp.
- `compose-product-auditor` pass; Step 3.1 canvas render-and-compare of the Home tile row; `./gradlew verifyAll`.
- Manual device check of drag feel and haptics (cannot be proven by Roborazzi) — flagged for the manual audit.

## Impact

- **Screens:** Customize quick access sheet (updated), Home quick-access row (icon size only) · **Modules:** `app`, `shared` (`QuickAccessTile`, theme tokens) · **Other requirements:** REQ-HOME-2 R11 unchanged.
- **Design (stage 1 sample + stage 2 mockups + stage 4 detail):** needed — approved: single sample (stage 1), with icons "a little smaller" than first drawn (44dp/24dp rows, 40dp/22dp tiles); the sheet keeps its existing header close control (no Done button)
- **Stage 3 (technical design):** light review only — one module pair, no repository/contract/data change; the reorder state moves from `ExpenseApp` into a testable holder.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| "Icon too small" covers both the sheet rows and the Home tiles | request wording; `QuickAccessTile.kt`, `QuickAccessPickerSheet.kt` |
| Drag is implemented in-app (no new library) following the categories screen's long-press reorder | `feature/categories/.../CategoryListScreen.kt` (`ReorderableCategoryGroup`); AGENTS.md "no dependencies" bias |
| The four tile types stay fixed; persistence unchanged | `QuickAccessPrefs.kt`; PRD MVP scope |
| A single sheet (not a full screen) is enough for four shortcuts | `docs/project_philosophy.md` simplicity; four items fit one sheet |

## Open questions

| Question | Proposed default |
|----------|------------------|
| ~~Drag tiles directly on Home?~~ | Resolved: no (approved as proposed). |
| ~~Enlarge the Home tile icons too?~~ | Resolved at the stage 1 review: yes, both, modestly (R8). |
