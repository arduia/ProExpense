# Implementation — feature/quick-access-ux-enhancement

## Scope
REQ-HOME-3: Customize quick access — drag reorder, tap-anywhere select, larger icons. Plan = `docs/technical_designs/app-shell/TD-HOME-2.md` once approved.

## Decision log
| # | Stage | Decision | Why | Cost to change |
|---|-------|----------|-----|----------------|
| D0 | 2 | Drop the Done button; keep the host's close × | `ProBottomSheetHost` already closes the sheet; changes save live | trivial (one composable) |
| D0b | 3 | New tile/row tokens instead of changing `quickAccessIconSize` | 12 other call sites use it | trivial |
| D1 | 5 | `ProBottomSheetHost` gets `BackHandler(enabled = visible, onBack = onClose)` for every sheet | TD-HOME-2 assumed the host owned back; a bounds test showed it did not, so back acted on the screen behind the sheet. All 20+ callers only clear a visibility flag | trivial (one line); behaviour change for all sheets |
| D2 | 5 | Extract `verticalFadingEdge` from Categories into `shared` and use it on the sheet | Second use (AGENTS.md: extract at the second use); fixes the hard-clipped vertical overflow the auditor found | small |
| D3 | 5 | Categories list NOT migrated to `Reorderable.kt` | Keeps its tests and baselines untouched; the TD default was "only if green with no churn" | follow-up PR |
| D4 | 5 | Translated the 9 new strings into de, ru, th, cn, my | Lint `MissingTranslation` is an error; repo convention is every locale | trivial |
| D5 | 6 | Step 3.1 canvas compare of the Home row not run | Fetching the canvas needs `DesignSync`, restricted to the user-started `/design-sync` skill; the change is two size tokens taken from the approved mockup | manual audit: compare the Home row once |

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
