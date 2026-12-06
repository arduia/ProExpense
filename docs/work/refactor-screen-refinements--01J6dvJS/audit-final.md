# Final audit — refactor/screen-refinements

For the manual audit gate. Review: the PR review report (`PR review — refactor/screen-refinements (no PR yet)` artifact) and the files below.

## What changed for the user
- Every pushed screen has the same back tile (36dp, 24dp from the edge) and a rule under the header; Notifications no longer has a round back button.
- System back: tabs go to Home then exit; More steps return to the hub; QuickLog steps back; overlays close first.
- Reports, Debt, Split, Categories and Add/Edit expense no longer show above the PIN lock.

## Design detail (stage 4)
Annotations and stress variants: `design-system-spec/components/flat-header.md`, `design/canvas-flat-header-*.png`. Built as written: 2-line title cap, tile centred on the block, header grows with font scale, RTL mirror.

## Open for the reviewer
- No test hosts the full `ExpenseApp`; rules are tested through extracted units.
- No device run (C2-C5); RTL excluded.
- Date-picker baselines depend on today's date (pre-existing).
- Back arrows and chevrons now mirror in RTL everywhere (TD-NAV-1 amendments).
