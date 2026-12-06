# Audit — Stage 1: Requirement & design sample

> Run: feature/home-week-card-ux · Requirement: REQ-HOME-2 (amended, R13–R21, C12–C26) · Size: small (one existing card, no new screen) · Canvas: no Design canvas could be created in this environment — artboards are rendered HTML images under `design/` (see assumption A1) · Audit setting: default (all gates)

## 1. Request → interpretation

- **Original request:** "enhance the ux of weekly view home screen widget, we will make it interactive and other applicable ux". Clarified with the requester: the target is the **Home "This week" card** (not an Android launcher widget); wanted: swipe between days/weeks, long-press a day to add, animated bars with the value on touch, tap the day caption to open the day in Journal.
- **Understood as:** turn the card from "tap a day" into a card the user drives with gestures, with a visible route for every gesture.
- **Classification:** change to existing behaviour.

## 2. Where it lives

Service `app` (Home), REQ-HOME-2 R5–R9 (week chart, day selection, pace, why), US-HOME-1…5. Screens today: Home (`03-home`). Code today: `app/.../ui/home/HomeWeekCard.kt` (card), `HomeScreen.kt` (selection state), `ui/HomeDashboard.kt` (`buildHomeWeek`, current week only).

## 3. Change summary versus today

| Kind | Behaviour |
|------|-----------|
| Added | Swipe between days; previous/next week controls and a **This week** pill; past weeks; long-press a day to add (Quick log dated that day); caption row opens the day in Journal; value label above the selected/pressed bar; bar and selection animation; haptics; accessibility actions for every gesture |
| Changed | Header "THIS WEEK / total" gains week controls; the day caption becomes a button |
| Removed | Nothing |
| Unchanged but affected | Journal (opens on a single day), Quick log (starts with a date), the Home back stack, pace line and "why" (current week only), the R12 live update |

## 4. The requirement

Amendment to `docs/product_requirements/app-shell/REQ-HOME-2.md`, section "Interactive week card":

- **R13** swipe between days (never onto a future day; crossing the week start shows the previous week) · **R14** week navigation (‹ ›, range label, **This week** pill, limits at the oldest record and the current week) · **R15** past weeks have no pace line or "why" · **R16** long-press adds an entry dated that day · **R17** caption row opens that day in Journal; back returns to Home with the selection kept · **R18** value label on the selected bar and while pressing · **R19** bars grow on appearance/week change, honouring reduce-motion · **R20** haptics · **R21** accessibility equivalents for every gesture.
- **Cases C12–C26** cover each rule's success path, boundaries (today, oldest week, future day), the failure/no-op paths, reduce-motion, TalkBack, RTL and 200% font.
- **Required verification:** unit tests for week building and the selection reducer; Compose UI tests for the gestures and the Home → Journal → back wiring; Roborazzi baselines (current, past, font 200%, dark, RTL); `compose-product-auditor`; `./gradlew verifyAll`; a device check of haptic and gesture feel at the manual audit.

## 5. The design sample

**Screens:** created — none · updated — Home (week card only) · unchanged but affected — Journal (day filter), Quick log (start date)
**Navigation:** Home → caption tap → Journal (single day) → back → Home (same selection). Home → long-press → Quick log → save/dismiss → Home (same selection). Home stays the root: tab → Home → exit.

| Before (today) | After — current week |
|----------------|----------------------|
| ![](design/asis-home-week.png) | ![](design/a-home-week-current.png) |

| After — pressing a day | After — past week |
|------------------------|-------------------|
| ![](design/a-home-week-pressed.png) | ![](design/a-home-week-past.png) |

- **How it works:** the bar area swipes; ‹ › in the header move whole weeks (also the non-gesture route); the selected bar carries its amount; holding a day shows "hold to add" and then opens Quick log; the caption row with its › opens Journal.
- **Strengths:** no new screen or navigation surface; every gesture has a visible or accessible equivalent; speed-first (add for a past day in one hold).
- **Trade-offs / cost:** long-press is a hidden accelerator (the bubble teaches it on first press; the FAB and empty-day Add remain); past weeks need a week builder with an offset; safe-pace UI is intentionally absent for past weeks.

### Recommendation

Approve as sampled: it is the smallest change that makes the card interactive, reuses the existing Journal day filter and Quick log start state, and fits the philosophy (speed, simplicity, no new surfaces).

### Screen map

| Requirement | Where it shows |
|-------------|----------------|
| R13, R20 | swipe on the bar area (current / past images) |
| R14, R15 | header controls, range label, **This week** pill, past-week image (no pace line) |
| R16 | pressed image (hint) → Quick log (existing screen, start date) |
| R17 | caption row with › in every image → Journal (existing screen, day filter) |
| R18, R19 | value label above the selected bar; animation not visible in stills |
| R21 | semantics only, no visual change |

## 6. Design-system delta

None planned. The header controls reuse `proIconClickable` and the existing chevron glyphs; the **This week** pill reuses the chip shape and `primaryTint` / `primaryText`; the value label uses `typography.caption` on tokens. If stage 3 finds a missing token it is added first.

## 7. Assumptions & sources · Open questions

| Assumption | Source |
|------------|--------|
| A1: the sample is HTML artboards rendered to PNG, not a Claude Design canvas; "before" is the committed Roborazzi baseline `home_casual` cropped to the card | no canvas-creation tool in this environment (`DesignSync` only syncs design-system projects) |
| A2: the pace line and "why" are current-week only | REQ-HOME-2 R2/R7: safe-to-spend is a current-month figure |
| A3: Journal opens on a day by setting its date range to that day | `JournalFlow` `dateRangeStart/End`, wired in `ExpenseApp.kt` |
| A4: Quick log takes the date through its start state | `QuickLogFlow(startState)`, `ExpenseEntryState.recordedAtEpochMillis` |
| A5: no haptics exist in the app today (a seam is needed at the `app`/`shared` UI layer) | grep for `HapticFeedback` — only another in-flight session's file |
| A6: the sample is a design for the card only; the rest of Home is unchanged | scope of the request |

| Question | Proposed default |
|----------|------------------|
| Q6 Visible "Add" on non-empty days? | No; long-press, the FAB and the accessibility action cover it |
| Q7 How far back can the user go? | To the week of the oldest record |
| Q8 Label that does not fit the cell | Abbreviate (e.g. 1.2k); full amount stays in the caption |
| Q9 Add date's time of day | Current time of day on the chosen date |

## 8. Impact and recommendations

- Screens / modules / other requirements: `app` Home; Quick log start state (`feature:logging` public contract unchanged — only the caller passes a different `startState`); Journal date range (existing); REQ-NAV-1 back rules; REQ-UI-1 shared components.
- Stages 2 and 4 (mockups and design detail): **needed** — UI impact (states, dark, stress, annotations).
- Stage 3 (technical design): **needed, light** — UI impact, a new data path (week offset), cross-screen navigation and a haptics seam; no repository contract, storage or dependency change.

## 9. Decision requested

☐ **Approve the requirement and the sample** ☐ **Changes requested** — answer open questions inline if you can.

Reply `approved` to start stage 2 (mockup refinement).
