# Mockup report — REQ-NAV-1 / REQ-UI-1

Canvas: *Hi-Fi Variant - Blue Banking* (`VBHeader flat`), rendered with `scripts/canvas-render` (fonts fall back because Google Fonts is blocked here, so type metrics differ from the real canvas; geometry is exact).

## Target (the approved "after")

- `canvas-flat-header-light.png`, `canvas-flat-header-dark.png`: flat header with eyebrow + title, and with a trailing "Closed" pill. 36×36 back tile (radius 11, 1px line, card fill), 24px side inset, 1px bottom rule, 12px tile-to-title gap.
- No other states: the header has no empty/loading/error variants. Row insets keep the screens' own states.

## Deviation check

No deviation from the approved sample. The header geometry matches §5a of `audit-stage-1.md`. The round Notifications button is replaced by the tile, as approved.

## Component inventory and design-system delta

- Reused: `ProFlatHeader`, `ProIcon`, `shapes.tile`, `colors.line`, `colors.surface`.
- New tokens: back tile size 36dp, header inset 24dp (header only), header bottom rule. `roundBackButton` removed.

## Planning audit (`compose-product-auditor`) — advisory

1. Visible tile edge, not the 48dp box edge, sits on the margin; trim vertical padding so the header is not taller than the canvas.
2. No global `screenPadding` change (about 77 users); header-only token.
3. Every new back handler respects the PIN lock; PIN entry keeps no back.
4. One ordered back chain: sheet, step, overlay, tab, Home, exit; keep the add-expense draft behaviour.
5. Check 130% and 200% font scale and right-to-left mirroring; update spec 16, its tests and baselines.
6. Add layout-bounds tests for header and row insets.

## Open questions (defaults)

| Question | Default |
|----------|---------|
| Header inset 24 vs content 22/20: the canvas itself differs per layer | follow the canvas: 24 header, content unchanged |
| Back on Add-expense with an unsaved amount | keep the draft, close without a prompt |
