# 03a — Home · Customize quick access (sheet)

> **Amendment (REQ-UI-7):** the rows have two-shade service icons, and the standard order is Reports, Split, Loans, Friends. See [39 · Service icons](39-service-icons.md); images below that differ were drawn before it.

> **Replaced (2026-12, REQ-HOME-4):** the sheet became the Customize Home and Quick access screens in [`27-home-for-each-person.md`](27-home-for-each-person.md).

> Requirement: `REQ-HOME-3` · Parent screen: `03-home.md` · Status: ready for implementation (stage 4)
> Canvas: "Design canvas — Quick access customize" · Images: `design-system-spec/screenshots/screens/03a-*.png`

## States

| State | Description | Req | Implementation |
|-------|-------------|-----|----------------|
| Resting | Sheet title + close; hint; "ON HOME  n of 4" with ordered rows; "AVAILABLE" with hidden rows | R4–R6 | — replaced by screen 27, no longer built |
| Dragging | Picked-up row lifted (shadow, scale 1.02, primary border); other rows move aside live; Home tiles behind update | R1–R3 | — replaced by screen 27, no longer built |
| One left | Last visible row dimmed with "At least one shortcut stays on Home"; its check is inert | R7 | — replaced by screen 27, no longer built |
| All on Home | AVAILABLE shows "All shortcuts are on Home" | R6 | — replaced by screen 27, no longer built |

Light and dark for each; dark uses the palette tokens only.

## Composition

`ProBottomSheetHost` (title "Customize quick access", close ×) → scrolling content: hint (`caption`, `onSurfaceMuted`); group label + count pill; rows; group label; rows.

Row (min 64dp): `[handle 44dp]` `[badge 44dp, glyph 24dp]` label (`bodyMedium`, fills) `[select 28dp]`. Available rows have no handle (12dp spacer). Row card = `shapes.card`, 1dp `line` border, `surface` fill.

Home tile: chip 40dp / glyph 22dp (`QuickAccessTile`), label unchanged.

## Behaviour

Drag from handle (immediate) or long-press anywhere on the row; haptic on pick-up and drop; tap the select control toggles (the row body does not); showing appends to ON HOME; hiding returns to AVAILABLE; last visible cannot be hidden (R7). Order and visibility persist as today.

## Tokens

New: `quickAccessTileChip`, `quickAccessTileGlyph`, `quickAccessRowMinHeight`, `quickAccessRowBadge`, `quickAccessRowGlyph`, `reorderHandleWidth`, `selectIndicator`. Existing: `space*`, `shapes.card`, `colors.surface/line/primary/primaryTint/highlightTint/onSurface*`, `typography.bodyMedium/caption`, `motion.*`.

## Stress and edge behaviour (stage 4)

| Case | Rule | Source |
|------|------|--------|
| Font scale 130 % / 200 % | Rows are `heightIn(min = 64dp)`, never fixed; the label wraps to two lines, the handle and select control keep their size and position; the title wraps; the sheet content scrolls under the host's height cap | C9, auditor flag 2 |
| Short window (360×640, landscape 844×390) | Content scrolls, header (title + ×) stays; AVAILABLE can sit below the fold; drag never auto-scrolls (four rows) | C9 |
| Drag past the first/last row | Row stays at the edge, order unchanged | C2 |
| Drag cancelled (system gesture, rotation, process death) | Pre-drag order restored; nothing half-applied is persisted | R2, R10 |
| Toggle while dragging | Ignored until drop | C4 |
| Process death / rotation with the sheet open | The sheet stays open (`rememberSaveable`) and the order comes from the persisted prefs | R10 |
| Back while dragging | Cancels the drag first, then a second back closes the sheet | TD-HOME-2 nav table |
| PIN lock | The sheet is only reachable from Home behind the lock; nothing draws above it | TD-HOME-2 nav table |
| Home tile row at 200 % | Labels shrink-to-fit as today; chips stay 40dp so tiles keep equal height | C11 |
| Corrupt or empty stored order | Falls back to all four tiles (existing `QuickAccessPrefs.load`) | R10 |

## Annotations

Marker image: `design-system-spec/screenshots/screens/03a-sheet-resting-annotated.png`.

### ① Drag handle — reorder start

- **Concern:** behaviour · accessibility
- **Requirement:** R1, R3, R9 · C1, C2, C8
- **What happens:** When the handle is pressed and moved → the row lifts at once (no long-press). When the finger moves past half a row → neighbours swap live and the Home tiles behind update. When released → the order is saved; a light haptic fires on pick-up and on drop. For TalkBack the handle is not a gesture target; the row exposes "Move up", "Move down" and "Move to top" and announces "Reports, position 2 of 3" after a move.
- **Not shown in the design because:** it happens during a gesture.

### ② Row body — inert to taps, long-press drags

- **Concern:** behaviour
- **Requirement:** R1, R4 · C3, C6
- **What happens:** When tapped → nothing happens (selection changes only through the select control ③). When held for the long-press time and moved → the same drag as the handle. A tap never starts a drag or toggles, and a drag never toggles.
- **Not shown in the design because:** two gestures share one surface.

### ③ Select control — state and the last-visible rule

- **Concern:** rule · state
- **Requirement:** R5, R7 · C5, C7
- **What happens:** On Home → filled check; available → dashed "+". When only one shortcut is left on Home → its row is dimmed, shows "At least one shortcut stays on Home" and a tap on the control does nothing. The control is the only toggle: a 28dp indicator inside a 48dp touch target.
- **Not shown in the design because:** depends on how many tiles are visible.

### ④ Count — "n of 4"

- **Concern:** state
- **Requirement:** R6
- **What happens:** The count updates on every toggle; it is announced as "3 of 4 on Home" by TalkBack.

### ⑤ Close — returns to Home

- **Concern:** behaviour · lifecycle
- **Requirement:** R2, R10 · C10
- **What happens:** Close, scrim tap and system back all close the sheet to Home; every change is already saved, there is nothing to confirm or undo.

### ⑥ Available rows — adding

- **Concern:** behaviour
- **Requirement:** R6 · C5
- **What happens:** When the "+" control is tapped (the rest of the row does nothing) → the shortcut is appended at the end of ON HOME and the Home tile row shows it last; the user can then drag it. When no shortcut is available → the group shows "All shortcuts are on Home".
