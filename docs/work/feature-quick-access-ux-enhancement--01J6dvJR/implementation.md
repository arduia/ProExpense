# Implementation — feature/quick-access-ux-enhancement

## Scope
REQ-HOME-3: Customize quick access — drag reorder, tap-anywhere select, larger icons. Plan = `docs/technical_designs/app-shell/TD-HOME-2.md` once approved.

## Decision log
| # | Stage | Decision | Why | Cost to change |
|---|-------|----------|-----|----------------|
| D0 | 2 | Drop the Done button; keep the host's close × | `ProBottomSheetHost` already closes the sheet; changes save live | trivial (one composable) |
| D0b | 3 | New tile/row tokens instead of changing `quickAccessIconSize` | 12 other call sites use it | trivial |

## Risks
Drag vs scroll interference; haptic feel needs a device check.
