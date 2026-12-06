# Audit — Stage 7: Working feature (manual audit)

> Run: feature/home-week-card-ux · Requirement: REQ-HOME-2 (amended R13–R21) · Branch pushed at: `origin/feature/home-week-card-ux` @ `5fc24cee`

## 1. Requirements delivered

| Requirement | Status | Evidence |
|-------------|--------|----------|
| R13 swipe between days, into earlier weeks (C12–C14, C25 RTL) | ✅ | `HomeWeekNavigationTest`, `HomeWeekCardInteractionTest` |
| R14 week stepper ‹ › + This week pill, bounded by today and the oldest week (C15–C17) | ✅ | `HomeWeekCardInteractionTest`, `HomeWeekNavigationTest`, `WeekStepperHeaderBoundsTest` |
| R15 past week: its bars, totals and entries; no pace / Why? (C18) | ✅ | `HomeDashboardTest`, baseline `home_budget_pastWeek` |
| R16 long-press a day → Quick log dated that day (C19, C20, C27) | ✅ | `HomeWeekCardInteractionTest`, `HomeScreenNavigationWiringTest` |
| R17 caption opens the day in Journal; back → Home (C21) | ✅ | `HomeWeekCardInteractionTest`, `JournalTabRevisitTest`, `TabBackNavigationTest` |
| R18 value on touch, label ladder up to $999.9M (C22, C28) | ✅ | `HomeWeekCardInteractionTest`, `HomeDashboardTest`, baselines `home_weekCard_held(_dark)`, `home_weekCard_maxAmount` |
| R19 bars grow; reduce motion starts full (C23) | ✅ | `initialBarGrowth` tests (D6) |
| R20 haptics | ⏭️ manual | code path only — check on a device (§7) |
| R21 accessibility actions, labels, 48dp targets (C24) | ✅ | `HomeWeekCardInteractionTest`, `WeekStepperHeaderBoundsTest` |

Also in this run, at the requester's request: the empty date-picker screenshot tests are pinned to a fixed month (D7).

## 2. What changed

- **Modules / files:** `app` (Home week card, `HomeWeekNavigation`, `buildHomeWeek` week offset, `ExpenseApp` wiring, strings in 6 locales); `shared` (`ProWeekStepperHeader`, `proSelectableLongClickable`, optional displayed month on the date pickers); `feature:history` (`JournalTabState.showDay` / `clearDateRange`, Journal week strip uses the shared header); `feature:logging` (optional `initialRecordedAtEpochMillis` on Quick log). detekt baselines for `app`, `shared`, `feature:logging` (D9).
- **Screens:** 7 new Home baselines (past week, held light/dark, max amount, oldest empty, past week 200% font, past week RTL); 15 Home baselines updated for the new header, value label and caption chevron; 2 date-picker baselines pinned. All in the PR review report's Changed screens tab.

## 3. Design detail (stage 4)

*Done after the mockups were approved at stage 3; first shown here.*

- Stress variants: 39 drawn (5 states × 7 variants + 4 longest-amount) — header wraps at 200% + compact (D2), label ladder (D1), label row follows line height (D3); landscape / expanded / RTL hold.
- Component and content edge cases: settled in `design/design-report.md` (no records, empty week, maximum amount, midnight, deletion elsewhere, rapid swipes).
- Annotations: 8 (⑧–⑮ in `design-system-spec/screens/03-home.md`) — each built and tested in stage 5.

![annotated](design/home-week-current-pressed-annotated.png)

| # | Component | Edge case / concern | What happens | Requirement | Test |
|---|-----------|---------------------|--------------|-------------|------|
| ⑧ | Week header | current / oldest week, other weeks | › disabled on the current week, ‹ at the oldest; range label + This week pill elsewhere | R14 | C15–C17 |
| ⑨ | Bars area | swipe vs. vertical scroll, RTL | one day per gesture, mirrored in RTL; vertical drags scroll Home | R13 | C12–C14, C25 |
| ⑩ | Day cell | hold vs. tap vs. long-press | bubble after ~120 ms; long-press opens Quick log dated that day | R16, R18 | C19, C22 |
| ⑪ | Value label | wider than the cell | whole units, then short form, rounded down, inside the card | R18 | C28 |
| ⑫ | Caption row | open in Journal, leaving Journal | Journal filtered to the day; filter cleared when Journal is left (Q11) | R17 | C21 |
| ⑬ | Bar motion | reduce motion | growth over `screenDurationMillis`; immediate with reduce motion | R19 | C23 |
| ⑭ | Empty day Add | past empty day | Quick log dated the selected day (Q10) | R9, R16 | C27 |
| ⑮ | Pace / Why? | past week | hidden on past weeks, back (collapsed) on the current week | R15 | C18 |

## 4. Verification evidence

- Full gate: `./gradlew verifyAll` (run 4) → RC=0, BUILD SUCCESSFUL
- Required verification: 5/6 proven, 1 manual (device feel) — `verification.md`
- UI audit (`compose-product-auditor`, post-implementation): 3 findings — F1 (This week pill under 48dp) and F2 (value read twice) fixed with tests; F3 (range label in `Locale.US`) kept as D8
- Design conformance: no Blue Banking canvas artboard for the interactive card (Step 3.1 ⏭️); recorded screenshots match the approved stage 2/4 images
- 5 ⇄ 6 rounds: 4 (see `verification.md`)

| Required verification item | How proven | Result |
|----------------------------|------------|--------|
| Unit tests: week building, reducer C12–C18, Quick log date C19 | `HomeWeekNavigationTest`, `HomeDashboardTest` | ✅ |
| Compose UI tests: swipe, long-press, caption, future day; Home → Journal day → back; header bounds | `HomeWeekCardInteractionTest`, `JournalTabRevisitTest`, `TabBackNavigationTest`, `WeekStepperHeaderBoundsTest` | ✅ |
| Roborazzi baselines: value label, past week, large font, dark, RTL | `HomeScreenScreenshotTest` (8 new) | ✅ |
| Auditor post-implementation; navigation and shared components | `verification.md` | ✅ |
| `verifyAll` incl. `verifyIosCompat` | run 4 RC=0 | ✅ |
| Manual: haptic and gesture feel on a device | no device in this environment | ⏭️ §7 |

## 5. Deviations from the approved designs

none in the screens. Test-approach deviations D4, D6 and the picker parameter D7 are recorded in `verification.md` and TD-HOME-3's as-built notes.

## 6. Decisions taken by the agent

| # | Question | Chosen | Why | Cost to change |
|---|----------|--------|-----|----------------|
| D1 | Value label wider than its cell | ladder full → whole units → short form, rounded down, clamped in the card | keeps the exact figure whenever it fits | one formatter |
| D2 | Header at 200% font / compact | pill and total wrap under the stepper | range label keeps its meaning | header layout |
| D3 | Label row height | follows the line height | a fixed row clips at 200% | one modifier |
| D4 | Journal date in tests | millis literal; shared header rendered with Journal's arguments | no new test dependency | add `kotlinx-datetime` to app tests |
| D5 | Maven Central 429 | container-only mirror init script | same artifacts; nothing committed | none |
| D6 | Testing growth / reduce motion | test `initialBarGrowth` start value | a paused clock draws no frame | a capture-based test |
| D7 | Picker baselines followed the real date | optional displayed month on both pickers (requested in session) | stable baselines, default unchanged | revert parameter |
| D8 | Range label in `Locale.US` (F3) | follow the existing caption | localising both changes baselines beyond this PR | a follow-up localising both |
| D9 | detekt on new code | fix genuine findings; baseline Compose idioms and signature churn | matches the existing baselines and the lint retrospective | none |

### Escalated or waived items

none

## 7. How to review

- **PR review report:** `PR review — feature/home-week-card-ux (no PR yet)` — tabs Code changes, Changed screens, Test cases (link in the session message, never here).
- Install `devDebug` from the branch, open Home with a few weeks of records, and check by hand: swipe feel and the haptic tick on each step, long-press haptic and Quick log date, the hold bubble, ‹ › and the This week pill, caption → Journal → back.
- Translations of the new strings (cn, de, my, ru, th) were written by the agent; a native speaker should glance at them.

## 8. Navigation and shared components

- Navigation matrix: 3/3 rows proven (Home root, Quick log from long-press, Journal day; on-screen and system back reach the same target; root rule tab → Home → exit).
- Shared roles: 3 measured — week stepper equal on Home and Journal (bounds test), long-pressable cell, caption row; hand-built copies found: Journal's private header, replaced by the shared one.

## 9. Decision requested

☐ **Approve — working feature**  ☐ **Changes requested / overrule decision(s):** <D#, …>

*Reply `approved` (or `approve`) to continue. Nothing proceeds without that keyword. After it the agent runs the close-out, pushes, opens the PR (base `refactor/v2-migration`) and republishes the report.*
