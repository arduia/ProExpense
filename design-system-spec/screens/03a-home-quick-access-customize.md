# 03a — Home · Customize quick access (sheet)

> Requirement: `REQ-HOME-3` · Parent screen: `03-home.md` · Status: draft (stage 2) — `## Annotations` added in stage 4
> Canvas: "Design canvas — Quick access customize" · Images: promoted to `design-system-spec/screenshots/screens/` at the end of stage 4

## States

| State | Description | Req |
|-------|-------------|-----|
| Resting | Sheet title + close; hint; "ON HOME  n of 4" with ordered rows; "AVAILABLE" with hidden rows | R4–R6 |
| Dragging | Picked-up row lifted (shadow, scale 1.02, primary border); other rows move aside live; Home tiles behind update | R1–R3 |
| One left | Last visible row dimmed with "At least one shortcut stays on Home"; its check is inert | R7 |
| All on Home | AVAILABLE shows "All shortcuts are on Home" | R6 |

Light and dark for each; dark uses the palette tokens only.

## Composition

`ProBottomSheetHost` (title "Customize quick access", close ×) → scrolling content: hint (`caption`, `onSurfaceMuted`); group label + count pill; rows; group label; rows.

Row (min 64dp): `[handle 44dp]` `[badge 44dp, glyph 24dp]` label (`bodyMedium`, fills) `[select 28dp]`. Available rows have no handle (12dp spacer). Row card = `shapes.card`, 1dp `line` border, `surface` fill.

Home tile: chip 40dp / glyph 22dp (`QuickAccessTile`), label unchanged.

## Behaviour

Drag from handle (immediate) or long-press anywhere on the row; haptic on pick-up and drop; tap row toggles; showing appends to ON HOME; hiding returns to AVAILABLE; last visible cannot be hidden (R7). Order and visibility persist as today.

## Tokens

New: `quickAccessTileChip`, `quickAccessTileGlyph`, `quickAccessRowMinHeight`, `quickAccessRowBadge`, `quickAccessRowGlyph`, `reorderHandleWidth`, `selectIndicator`. Existing: `space*`, `shapes.card`, `colors.surface/line/primary/primaryTint/highlightTint/onSurface*`, `typography.bodyMedium/caption`, `motion.*`.
