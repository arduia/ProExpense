# Audit — Stage 7: Working feature (manual audit)

> Run: feature/quick-access-ux-enhancement · Requirement: REQ-HOME-3 · Branch: `origin/feature/quick-access-ux-enhancement` (HEAD)

## 1. Requirements delivered

| Requirement | Status | Evidence |
|-------------|--------|----------|
| R1–R3 drag reorder (handle at once, row after long press) | ✅ | sheet UI tests C1–C4 |
| R4–R7 tap-anywhere select, clear state, keep one | ✅ | C5–C7 |
| R8 bigger icons (sheet 24dp/44dp, Home 22dp/40dp) | ✅ | baselines, size tests |
| R9 non-drag alternatives (TalkBack move actions) | ✅ | C8 |
| R10 data unchanged | ✅ | prefs tests, order invariants |

## 2. What changed

- Sheet rebuilt (`QuickAccessPickerSheet.kt`), pure `QuickAccessOrder`, shared `Reorderable.kt`, `verticalFadingEdge`, seven tokens, `ProBottomSheetHost` back handling.
- Screens: see the Changed screens tab of the PR review report.

## 3. Design detail (stage 4)

Stress variants (130% compact, 200%, landscape), edge cases and annotations ①–⑥ are in `design-system-spec/screens/03a-home-quick-access-customize.md`; each was built and tested (matrix in the report's Test cases tab).

## 4. Verification evidence

- Full gate: `./gradlew verifyAll` → RC=0
- Required verification: 10/11 proven by tests, drag feel/haptics on a device remains (see §7)
- UI audit (`compose-product-auditor`, post-implementation): 0 blocker, 0 high, 1 medium (hard-clipped vertical overflow → shared fade), nits fixed (alignment of the empty-state text); re-verified by `verifyAll`
- Design conformance (canvas render-and-compare): not run for the Home row (D5); sheet screenshots match the approved mockups
- 5 ⇄ 6 rounds: 3 (translations; shared detekt baseline; back handler and fade)

## 5. Deviations from the approved designs

TD-HOME-2 assumed `ProBottomSheetHost` owned system back; it did not, so the host now does (D1). Handle is decorative for TalkBack, moves come from custom actions.

## 6. Decisions taken by the agent

| # | Question | Chosen | Why | Cost to change |
|---|----------|--------|-----|----------------|
| D1 | Who owns system back for sheets | The host, for every sheet | Only way to satisfy the navigation rule without per-caller code | one line |
| D2 | Vertical overflow affordance | Extract shared `verticalFadingEdge` | Second use | small |
| D3 | Categories list on the shared reorder helper | Not migrated | Avoids baseline churn | follow-up PR |
| D4 | Locales | Translated the 9 new strings in all 5 locales | Lint error, repo convention | trivial |
| D5 | Home row canvas compare | Not run | DesignSync is restricted to /design-sync | one manual compare |

### Escalated or waived items

None hit the 5-round limit.

## 7. How to review

- **PR review report:** `PR review — feature/quick-access-ux-enhancement (no PR yet)` (link in the session message, never here)
- On a device: drag a row by the handle and by long press (feel, haptics, auto-scroll on a short list), check the sheet at 200% font scrolls with the bottom fade, and press system back with the sheet open.
- Compare the Home quick-access row with the canvas once (D5).

## 8. Navigation and shared components

- Navigation matrix: 1/1 proven (system back closes the sheet to Home; on-screen × calls the same `onClose`)
- Shared roles: 2 measured equal (Home tiles, sheet rows); hand-built copies found: the private Categories fade, now shared

## 9. Decision requested

☐ **Approve — working feature**  ☐ **Changes requested / overrule decision(s):** <D#, …>

*After approval the agent runs the close-out, deletes the tracker folder and pushes.*
