# Mockup report — Customize quick access (REQ-HOME-3)

Canvas: "Design canvas — Quick access customize" (private artifact; named by title only).

## Deviations from the approved stage 1 sample

| Deviation | Why | Needs requester decision? |
|-----------|-----|---------------------------|
| Icons smaller than the stage 1 sample: row badge 44dp / glyph 24dp (was 48 / 26), Home tile chip 40dp / glyph 22dp (was 44 / 24) | Requested at the stage 1 review ("a little smaller") — **not** a deviation, it is the approved direction | no |
| The **Done** button is removed | The shared `ProBottomSheetHost` already has a header close control, and changes save live; a second close action is redundant | no (polish inside the approved direction) |

No other deviation: layout, flow and screens are as approved.

## States (all in light and dark unless noted)

| State | Image | Requirement / case |
|-------|-------|--------------------|
| Resting, 3 on Home + 1 available | `design/sheet-resting-light.png`, `sheet-resting-dark.png` | R4–R6, R8 · C5, C6 |
| Dragging "Events" up (lifted row, others shift) | `design/sheet-dragging-light.png`, `sheet-dragging-dark.png` | R1–R3 · C1, C3 |
| One shortcut left (row dimmed, caption, cannot be hidden) | `design/sheet-one-left-light.png` | R7 · C7 |
| All four on Home (AVAILABLE shows "All shortcuts are on Home") | `design/sheet-all-on-home-light.png` | R6 · C5 |
| Home quick-access row — in every image above, behind the scrim; reorders live | same | R2, R8 · C11 |

Stress variants (font scale 130/200 %, short window, long labels) and annotations come in stage 4.

## Navigation map

| Screen | Entered from | On-screen back | System back | Back stack |
|--------|--------------|----------------|-------------|------------|
| Customize sheet | Home → "Customize" | header close (×) / scrim tap | closes the sheet | Home stays underneath; no new route; sheet closes before anything else; Home itself is behind the PIN lock like today |

## Component inventory

| Element | Component | Status |
|---------|-----------|--------|
| Sheet, title, close | `ProBottomSheetHost` | reuse |
| Section labels | `ProSectionHeader`-style caption + count pill | reuse typography tokens |
| Row card | existing card shape + `line` border (as today's row) | reuse |
| Drag handle | new `reorderable` modifier/state in `ui/design` (extracted from the categories list's reorder) | **extract** — a second use of the same pattern |
| Select control (check / dashed +) | local composable | new, single use |
| Home tiles | `QuickAccessTile` | reuse, chip tokens updated |

## Design-system delta

New tokens only (no existing token changes): `quickAccessTileChip` 40dp, `quickAccessTileGlyph` 22dp, `quickAccessRowMinHeight` 64dp, `quickAccessRowBadge` 44dp, `quickAccessRowGlyph` 24dp, `reorderHandleWidth` 44dp, `selectIndicator` 28dp. `quickAccessIconSize` (36dp) stays — nine other screens use it (see the technical design's impact analysis).

## compose-product-auditor — planning mode verdict

Advisory flags, all accounted for in the plan:
1. **Gesture conflicts** — a vertical row drag competes with the sheet's content scroll and tap-to-toggle: the drag must consume pointer changes, and long-press (not touch-down) arms drag on the row body. → stage 3 design, tests C3/C4.
2. **Fixed row height vs font scale** — rows are a *minimum* 64dp (`heightIn(min)`), never a fixed height; the sheet content scrolls under the host's height cap. → stage 4 stress renders at 130 % / 200 %.
3. **Hidden states** — AVAILABLE empty ("All shortcuts are on Home") and the one-left caption are drawn.
4. **Accessibility** — whole row is one toggle (role + state description), 44dp-wide handle ≥ 48dp tall, custom actions for move; reduce-motion = no lift animation. → R9, stage 4 annotations.
5. **Consistency** — drag logic is shared, not copied from the categories list.
Verdict: no blocker; no concern left open for the requester.

## Open questions

| Question | Proposed default |
|----------|------------------|
| Rename the "Events" tile to "Goals" as `03-home.md` says? | Out of scope; keep the current "Events" label (strings unchanged). |

## Stage 4 — design detail

**Stress variants (4):** 200 % font (390×844), 130 % font compact (360×640), landscape (844×390), plus the annotated resting state. Results: the title wraps, rows grow (min 64dp), the label may wrap to two lines, the handle and select control keep their size, the sheet content scrolls under the host's height cap and AVAILABLE sits below the fold at 200 %. In the 200 % mock the select control was pushed past the card edge because a label did not wrap — resolved in the spec: the label takes the remaining width and wraps, trailing controls are fixed-size (written into "Stress and edge behaviour").
**Edge cases:** ten rows in the spec table (edges, cancel, rotation/process death, back while dragging, PIN lock, corrupt prefs, 200 % Home row).
**Annotations:** 6, on the annotated resting image.
**Auditor (planning pass on the stress variants):** no blocker; concern fixed (trailing controls must not shrink) — re-rendered, clean. Open questions: none new.
**Deviation check:** no deviation from the approved mockups. Images promoted to `design-system-spec/screenshots/screens/03a-*.png`.
