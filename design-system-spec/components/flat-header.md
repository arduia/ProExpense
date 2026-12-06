# Flat header (`ProFlatHeader`)

Source: Blue Banking canvas `VBHeader flat` (*Hi-Fi Variant - Blue Banking*). Requirements: REQ-NAV-1 R1–R3, REQ-UI-1 R1/R1a. Used by every pushed screen that is not a bottom-nav tab.

| Light | Dark |
|---|---|
| ![](../screenshots/screens/flat-header-light.png) | ![](../screenshots/screens/flat-header-dark.png) |

## Spec

| Part | Value (token) |
|---|---|
| Side inset | 24dp (`headerPadding`, new; content padding unchanged) |
| Top / bottom | 16dp under the status bar / 20dp (`headerPaddingTop`, `headerPaddingBottom`, new) |
| Back tile | 44×44dp (user decision, canvas is 36), radius 11 (`shapes.tileSmall`, new), fill `colors.surface`, 1px `colors.line`; glyph 17dp `onSurfaceVariant` (`backTileSize`, new) |
| Touch target | 48dp via the built-in minimum touch target, not by enlarging the layout |
| Gap tile → title | 12dp (`space12`) |
| Eyebrow / title | `typography.eyebrow` / `typography.sheetTitle` |
| Bottom rule | 1px `colors.line` across the full width |
| Trailing slot | optional, right-aligned, never shrinks |

## Stress variants (light)

| Long title | 320dp wide | Landscape | RTL |
|---|---|---|---|
| ![](../screenshots/screens/flat-header-long.png) | ![](../screenshots/screens/flat-header-narrow.png) | ![](../screenshots/screens/flat-header-landscape.png) | ![](../screenshots/screens/flat-header-rtl.png) |

- Title wraps to at most 2 lines, then ellipsis; the tile is centred on the eyebrow + title block; the header grows with font scale (no fixed height).
- The title takes the width left by the tile and the trailing slot; the slot keeps its size.
- Landscape and split screen: the top inset is the real status-bar inset plus 16dp, not a fixed 66dp.

## Annotations

1. **Back tile** — When the user taps the tile or presses system back on a screen that shows it → the same action runs once (REQ-NAV-1 R3). A flow that already handles back itself (Split, Journal) sets `systemBack = false` and keeps its order: sheet, step, screen.
2. **Back tile** — When the tap lands up to 2dp outside the 44dp tile (inside the 48dp target) → it still counts as a tap with the ripple on the tile (REQ-NAV-1 R1).
3. **Back glyph** — When the layout direction is right-to-left → the chevron mirrors (the canvas does not draw this; Android must).
4. **Title** — When the title exceeds 2 lines or the font scale is 200% → it ends with an ellipsis; the full title stays in the accessibility label of the screen.
5. **Back label** — When a deep link overrides the destination (Debt/Split from Journal or Home) → the screen-reader label names the destination; the drawn tile stays icon-only (REQ-NAV-1 C6).
6. **Lock** — When the PIN lock is showing → no back control and no back handler (REQ-NAV-1 R7, C7).
