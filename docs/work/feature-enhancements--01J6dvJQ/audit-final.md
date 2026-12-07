# Audit — Stage 7: Working feature (manual audit)

> Run: feature/enhancements · Requirement: REQ-HOME-2 (A3–A6) · Branch pushed at: `origin/feature/enhancements` @ see the session message

## 1. Requirements delivered

| Requirement | Status | Evidence |
|-------------|--------|----------|
| A3 × on the card (48 dp, "Dismiss") | ✅ | wiring test + baselines (light, dark, 200% font, RTL, compact phone) |
| A4 × → single "+ Set a monthly budget" line; line opens the editor | ✅ | 3 wiring tests + 4 dismissed baselines |
| A5 persists on the device; not reset by budget changes | ✅ | `HomePrefsTest` 3/3; `dismissed_thenBudgetCleared_showsLine_notCard` |
| A6 neither on first run or before load; budget replaces both | ✅ | 2 wiring tests |

## 2. What changed

- **Files:** new `HomePrefs.kt` (flag) and `HomeBudgetInvite.kt` (card, line, previews); `HomeScreen.kt`, `HomeShell.kt`, `ExpenseApp.kt`, `HandoffPreviewData.kt` (state and wiring); detekt baselines; tests; spec `03-home.md`; `TD-HOME-2` (✅ Implemented); REQ-HOME-2 A3–A6.
- **Screens (final):**

| Card with × | Dismissed |
|-------------|-----------|
| ![](design/home-card-dismissible-light.png) | ![](design/home-dismissed-light.png) |

These are the approved mockups; the recorded app baselines are `app/src/test/screenshots/*HomeScreenScreenshotTest.home_casual*.png`.

## 3. Design detail (stage 4)

- Stress variants: contract written in the spec (card and line at 130/200% font, motion, RTL); built as real renders instead of mockups (D1): `home_casual_font200`, `home_casual_dismissed_font200`, `home_casual_rtl`, `home_casual_dismissed_rtl`, `home_casual_compactPhone` — all hold, no clipping.
- Edge cases settled: long title wraps beside the ×; the line wraps rather than truncating; reduce-motion switches instantly.
- Annotations: state ⑥ in `03-home.md` extended with A3–A6 behaviour, each built and tested above.

## 4. Verification evidence

- Full gate: `./gradlew verifyAll` → ✅ BUILD SUCCESSFUL (exit 0); after it only a wiring test was added (14/14 ✅, ktlint ✅).
- Required verification: 5/5 proven (`verification.md`).
- UI audit (`compose-product-auditor`, post-implementation): 3 Low findings — 2 fixed and re-rendered ("+" glyph scaling, missing RTL baseline), 1 deferred (no `Role.Button` on the × and the line; shared helper default, affects every `ProTextAction`).
- Design conformance: ⚠️ the new states have no canvas artboard, so no `scripts/canvas-render/` comparison; baselines were compared with the approved mockups instead — match.
- 5 ⇄ 6 rounds: 2 (a detekt baseline for the plain task; the C18 test).

## 5. Deviations from the approved designs

None. Technical design: the invite composables moved to `HomeBudgetInvite.kt` (folded into `TD-HOME-2`).

## 6. Decisions taken by the agent

| # | Question | Chosen | Why | Cost to change |
|---|----------|--------|-----|----------------|
| D1 | Draw stress mockups at stage 4? | contract + real Roborazzi renders | the Home spec already works this way | none |
| D2 | Where the invite composables live | new `HomeBudgetInvite.kt` | detekt `TooManyFunctions` in the old file | one file move |
| D3 | Detekt for the plain `:app:detekt` task | regenerate `app/detekt-baseline.xml` | same Home signatures as the variant baselines | revert one file |
| D4 | 2 unrelated date-picker baselines re-recorded | reverted | outside this change | none |
| D5 | "+" glyph at large font | scales with the label | auditor finding | one line |
| D6 | Maven Central 429 | Google mirror (you approved) | wait was ~2 h | delete a container-local file; nothing in the repo |

### Escalated or waived items

none

## 7. How to review

- **PR review report:** `PR review — feature/enhancements (no PR yet)` — tabs Code changes, Changed screens, Test cases (link in the session message).
- Branch `feature/enhancements`; the PR base is `refactor/v2-migration`. Run `./gradlew :app:verifyRoborazziDevDebug`; open `HomeBudgetInvite.kt` first.
- By hand, on a device: dismiss the card, force-stop and relaunch (the line should persist), then tap the line.

## 8. Navigation and shared components

- Navigation matrix: 2/2 rows proven (no back handler touched; both entry points reach the same editor callback).
- Shared roles: 3 measured/identical to existing usage; hand-built copies found: none.

## 9. Decision requested

☐ **Approve — working feature**  ☐ **Changes requested / overrule decision(s):** <D#, …>

*After approval I run the close-out, delete the tracker folder and push.*
