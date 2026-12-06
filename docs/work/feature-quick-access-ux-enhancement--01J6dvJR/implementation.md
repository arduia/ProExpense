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

## Stage 5 progress
- Tokens, `ic_drag_handle`, `ProIconGlyph.DragHandle`, `QuickAccessTile` chip tokens — done (compile ✅).
- `QuickAccessOrder` + `QuickAccessOrderTest` (11 tests, REQ-HOME-3 R1/R2/R6/R7/R9/R10).
- `ui/design/Reorderable.kt` (`ReorderState`, `reorderItem`, `reorderGesture`) extracted from the categories drag.
- Sheet rebuilt (`QuickAccessPickerSheet.kt`), `ExpenseApp` wired: live reorder, persist on drop, restore persisted order on cancel.
- Tests: `QuickAccessPickerSheetTest` (drag/long-press/tap/a11y/bounds), `QuickAccessScreenshotTest` (5 states).

## Minor deviations (logged)
- The drag handle is decorative for TalkBack; moves are exposed as custom actions on the merged row (annotation ①), so no separate "Reorder <name>" focus target.
- Environment: Maven Central returned HTTP 429 for one Kotlin build-tools POM on the first Gradle runs; retried with `--max-workers=2` and it resolved. `scripts/setup-android-toolchain.sh` fails at its Java version check here because `JAVA_TOOL_OPTIONS` prints a "Picked up…" line (unbound variable `Picked`); the SDK, `local.properties` and Gradle were already fine, so the script was not needed.
