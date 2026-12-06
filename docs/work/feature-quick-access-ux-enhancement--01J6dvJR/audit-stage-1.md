# Audit — Stage 1: Requirement & design sample

> Run: feature/quick-access-ux-enhancement · Requirement: REQ-HOME-3 · Size: small (one existing flow) · Canvas: "Design canvas — Quick access customize" · Audit setting: default (all)

## 1. Request → interpretation

- **Original request:** "let's enhance the UX of custom quick access, current pain point is it is difficult to order, to select the access, the icon is also too small, drag and drop is not supported."
- **Understood as:** make the Customize-quick-access sheet direct: drag to reorder, large tap-anywhere selection with a clear state, larger icons (sheet and Home tiles), non-drag alternatives for accessibility.
- **Classification:** change to existing behaviour (UX only; no data or destination changes).

## 2. Where it lives

Service `app` (Home), `REQ-HOME-2` R11 (tile destinations, unchanged), US-HOME-4. New requirement `REQ-HOME-3`. Screens today: Customize sheet (`QuickAccessPickerSheet.kt`), Home quick-access row (`HomeScreen.kt`, `QuickAccessTile.kt`).

## 3. Change summary versus today

| Kind | Behaviour |
|------|-----------|
| Added | Drag handle + long-press drag reorder; "ON HOME" / "AVAILABLE" groups with count; accessibility move actions; one-left caption |
| Changed | Row 64dp tall; 48dp badge / 26dp glyph (was 38 / 16); 28dp select control (was 16dp check); Home tile chip 44dp / 24dp (was 36 / 18) |
| Removed | The 16dp up/down chevron buttons (replaced by drag + accessibility actions) |
| Unchanged but affected | Tile destinations, `QuickAccessPrefs` storage, "at least one" rule |

## 4. The requirement

Summary — drag, bigger targets, bigger icons. Rules R1–R10 and cases C1–C11 in `docs/product_requirements/app-shell/REQ-HOME-3.md`. Required verification: unit tests for reorder/toggle rules, Compose UI drag and tap tests, Roborazzi baselines (sheet states + Home row, light/dark), bounds test, auditor pass, canvas compare of the Home row, `verifyAll`, manual device check of drag feel.

## 5. The design sample

**Screens:** updated Customize sheet, Home quick-access row · **Navigation:** Home → Customize (bottom sheet) → Done / scrim tap / back returns to Home; no new routes.

| Before | After (resting) | After (dragging Events up) |
|--------|-----------------|----------------------------|
| ![](design/asis-quick-access-sheet.png) | ![](design/a-quick-access-sheet.png) | ![](design/a-quick-access-dragging.png) |

- **How it works:** grip handle at the leading edge (also long-press anywhere); lifted row with other rows moving aside; tap anywhere toggles; trailing 28dp check / dashed "+"; Home tiles above reorder live; a primary **Done** button closes the sheet.
- **Strengths:** removes the 16dp chevrons; every target ≥ 48dp; one gesture to reorder; unchanged storage.
- **Trade-offs / cost:** custom drag code (reuse the pattern from the categories list, extracted to a shared modifier); the sheet is taller (four 64dp rows + header).

### Recommendation

Single direction — it directly answers all three pain points and follows speed + simplicity (philosophy beliefs 1–2). An alternative (edit-mode drag on Home itself) is out of scope, see open questions.

### Screen map

| Requirement | Sample screen |
|-------------|---------------|
| R1–R3, R9 | After (dragging) |
| R4–R7 | After (resting) |
| R8 | After (resting) — row icons and the Home tile row above |

## 6. Design-system delta

New named tokens: `quickAccessRowHeight` (64dp), `quickAccessBadge` (48dp), `quickAccessGlyph` (26dp), tile chip 44dp / glyph 24dp (updates `quickAccessIconSize` / `quickAccessIconGlyph`), plus a shared `reorderable` drag modifier extracted to `ui/design`. No new colours.

## 7. Assumptions & sources · Open questions

| Assumption | Source |
|------------|--------|
| "Icon too small" = sheet rows and Home tiles | request; `QuickAccessTile.kt`, `QuickAccessPickerSheet.kt` |
| In-app drag, no new library | `CategoryListScreen.kt` `ReorderableCategoryGroup` |
| Storage unchanged | `QuickAccessPrefs.kt` |

| Question | Proposed default |
|----------|------------------|
| Drag directly on Home (edit mode)? | No — keep in the sheet |
| Enlarge Home tile icons too? | Yes (44dp chip / 24dp glyph) |

## 8. Impact and recommendations

- Screens / modules / other requirements: `app`, `shared`; REQ-HOME-2 R11 unchanged; categories reorder code reused.
- Stages 2 and 4 (mockups and design detail): needed — dark theme, one-left, empty-available states, stress variants.
- Stage 3 (technical design): light review — one module pair, no contract or storage change; extract the reorder logic for tests.

## 9. Decision requested

☐ **Approve the requirement and design sample** ☐ **Changes requested** — answer open questions inline if you can.
