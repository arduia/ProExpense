# Design report — Home "This week" card (REQ-HOME-2 R13–R21)

> Stage 2 (mockup refinement) · approved option: stage 1 sample "as sampled" · Canvas: none available — artboards are HTML renders (assumption A1) · Stress variants, edge cases and annotations follow in stage 4.

## Deviation check

**No deviation from the approved sample.** Polish inside the approved direction: the header is 48dp tall so its controls meet the touch-target rule, a 16dp label row is reserved above the bars so the selected amount never overlaps a tall bar, and a pressed-day tint was added. The card is about 28dp taller than the stage 1 sample (12dp header + 16dp label row). One **addition** is flagged for the stage 3 review, not made in the requirement: Q10 (the empty-day Add uses the selected day's date).

## States designed (light and dark)

| State | Case | Images |
|-------|------|--------|
| Current week, selected day over pace (Why? collapsed) | C12, C15 | `home-week-current-over-{light,dark}.png` |
| Current week, selected day on pace | C12, C15 | `home-week-current-onpace-{light,dark}.png` |
| Pressing another day (value label + "hold to add") | C19, C22 | `home-week-current-pressed-{light,dark}.png` |
| Past week, a day selected (no pace line, This week pill) | C14, C16, C18 | `home-week-past-week-{light,dark}.png` |
| Oldest week, empty (‹ disabled, no spend) | C17 | `home-week-past-oldest-empty-{light,dark}.png` |

Unchanged states (Why? expanded, no-budget, empty, loading) keep today's design; the new header and label row apply to every state where the card shows.

## Navigation map

| Screen | Entered from | On-screen back → | System back → | Back stack after | Notes |
|--------|--------------|------------------|---------------|------------------|-------|
| Home (week card) | Home tab, app start, back from Journal | none (root tab) | exits the app (root rule: tab → Home → exit) | `[Home]` | week and day selection kept when coming back (R17) |
| Quick log (long-press) | long-press on a day | close / save → Home | same as on-screen (the overlay's own handler) | `[Home, QuickLog overlay]` | opens only after the PIN gate (`isOverlayVisible`); nothing draws above the PIN lock; Home keeps the same week and day |
| Journal, single day (caption tap) | caption row on Home | Journal is a tab: the Home tab | `HomeTabBackHandler` → Home (same target as the Home tab) | `[Home]` → Journal tab (tab switch, not a push) | the day filter must not linger in Journal after leaving (Q11) |
| Past week | ‹ / swipe / This week pill | n/a (same screen) | exits the app (still Home) | `[Home]` | week navigation is in-place state, never a back-stack entry |

Compared with neighbours: Journal's own week strip already moves weeks in place, and tab switches never push entries — the Home card follows both.

## Shared-component alignment

| Element | Component | Same role elsewhere | Verdict |
|---------|-----------|---------------------|---------|
| Previous / next week controls with a centred range label | `proIconClickable` + `ProIcon(Back / ChevronRight)` + eyebrow text | `JournalWeekStrip` header (feature:history) draws the identical role | **Extract to `shared/.../ui/design/`** as a week stepper header; both screens use it, Journal pixel-identical |
| "This week" pill | chip shape (`shapes.chip`), `primaryTint` fill, `primaryText` caption | no other pill of this kind; closest is the Journal range chip | **New, small** — built from tokens only |
| Caption row as a button ("Wed · May 25 ›") | `proClickable`, caption type, `ProIcon(ChevronRight)` | section headers with trailing chevron (`ProSectionHeader`) | reuse `proClickable`; no new primitive |
| Value label above a bar | `typography.caption` on `primaryText` | none | local to the card |
| Pace line, Why?, bars | unchanged | — | unchanged |

## Design-system delta

None needed in colours, type, shapes or motion tokens: bars grow with `ProExpenseTheme.motion` (`screenDurationMillis` 280 ≈ the 300 ms of R19; the stage 3 design confirms it reuses that token rather than adding one). The only new shared piece is the extracted week stepper header (above).

## Auditor verdict — `compose-product-auditor` planning pass

| # | Severity | Finding | Resolution |
|---|----------|---------|------------|
| F1 | High | Header chevrons (32dp) and caption row (44dp) were under the 48dp target | **Fixed in the mockups**: 48dp header and 48dp caption row |
| F2 | Medium | Value label overlapped a full-height bar | **Fixed**: constant 16dp label row above the bars (no layout shift on selection) |
| F3 | Medium | The pressed hint bubble covers the header controls | **Accepted, transient**: it exists only while a finger is down on a bar, so the covered controls cannot be tapped by accident |
| F4 | Medium | The bubble would flash on every quick tap | **Open question Q12** (default: appears after about 120 ms of holding) |
| F5 | Medium | A swipe that starts at the screen edge triggers the system back gesture, which exits the app from Home | **Mitigated**: the swipe area is the bars inside the card (28dp from the screen edge); ‹ › is the primary non-gesture route; the residual edge case is documented for stage 4 |
| F6 | High | Home's selection lives in `rememberSaveable` inside the tab `when`, which is dropped on a tab switch, so R17's "back keeps the selection" fails | **Stage 3**: hoist week and day selection above the tab switch |
| F7 | Medium | Journal's tab state keeps its date range after the user leaves, so a Home-opened day would show up stale later | **Open question Q11** (default: clear the day filter when returning to Home) |
| F8 | Medium | The empty-day Add (R9) would create an entry for today while the user is looking at a past day | **Open question Q10** (default: it uses the selected day's date, like R16) |
| F9 | Low | The label at 200% font will not fit a 44dp cell | **Stage 4** stress variant: centred overflow clamped inside the card, then abbreviated |
| F10 | Low | Hit areas, ripple surfaces | no finding: day cells ≥ 48dp, caption and header 48dp, pill sits inside the 48dp header |

Other dimensions (empty and zero-spend week, dark theme, RTL mirroring of swipe and chevrons, TalkBack actions, reduce motion) are covered by the requirement's cases or are stage 4 stress items; none changes the mockups.

## Changes from the stage 1 sample

| Change | Why |
|--------|-----|
| Header 36 → 48dp, caption row 44 → 48dp | F1 |
| Reserved 16dp label row above the bars | F2 |
| Pressed-day tint and bubble text "$ · hold to add" | R18, teaches the long-press |
| Cell backgrounds transparent when idle | renders a clean card, no per-cell surfaces |

## Open questions (default = the agent's recommendation)

| Question | Proposed default |
|----------|------------------|
| Q10 Empty-day Add on a past day | creates the entry on the selected day (extends R9/R16) |
| Q11 Journal day filter after returning to Home | cleared on return to Home |
| Q12 When the value bubble appears | after about 120 ms of holding; a quick tap only selects |

---

## Stage 4 — design detail (after the stage 3 approval)

Built on the approved mockups and TD-HOME-3; Q10–Q12 defaults were approved with stage 3.

### Stress results

Every approved state (5) drawn at compact 360, expanded 800, landscape 844, 130% and 200% font, 200% font + compact, and RTL (35 renders, `home-week-<state>-<variant>.png`), plus the longest amount 999,999,999.99 at 100%, 200% and compact, and pressed (4 renders). Every baseline element (‹ › label, pill, total, bars, letters, label, caption, total + count, pace line, Why?) is present in every variant; nothing crops or hides an action.

| # | Found | Fix (inside the approved direction) |
|---|-------|-------------------------------------|
| S1 | 200% font + compact: ‹ label › + pill + total cannot share one row | header is two groups; the trailing group (pill + total) wraps under the stepper, aligned to the end; the pill moves from after › to beside the total (D2) |
| S2 | 200% font: a full label ("$62.90") is wider than a 44dp cell | abbreviation ladder full → whole units → short form, rounded down, centred and clamped inside the card (D1, REQ-HOME-2 R18 wording settled, C28) |
| S3 | 200% font: a fixed 16dp label row would clip the label | label row height follows the label's line height (D3) |
| S4 | longest amount: bubble wider than its cell | bubble centred and kept inside the card |
| S5 | landscape / expanded | cells grow to ~110dp; no change needed |
| S6 | RTL | order, chevrons and caption chevron mirror; swipe sign mirrored (R13) |

The card lives in Home's `LazyColumn`, so height growth scrolls; every non-scrolling area's overflow rule is written into `03-home.md`.

### Component and content edge cases

| Case | Settled as | Trace |
|------|-----------|-------|
| No records at all | ‹ disabled on the current week; stub bars; caption "$0.00 · 0 entries" | R14 |
| Week with no entries | stub bars, no label, "Nothing logged" + Add dated the selected day | R9, C27 |
| Maximum amount / week total above the per-entry maximum | label short form; header and caption show the full amount and wrap | R18, C28 |
| Midnight while Home is open | selection is a date; "today" moves forward; no stale index | TD-HOME-3 trade-off 1 |
| Entry deleted elsewhere | `observeAll` refreshes the displayed week | R12, C26 |
| Rapid repeated swipes | one step per gesture; each step bounded by today and the oldest week | R13 |
| Locale week start (Sunday-first) | weeks and offsets follow `Calendar.firstDayOfWeek` | R5 |
| Offline | nothing is loaded; no network | product guard |

### Navigation edge cases

| Case | Outcome |
|------|---------|
| Back while Quick log (from a long-press) is open | the overlay's handler closes it to Home; selection kept |
| Back in a Journal day opened from Home | `HomeTabBackHandler` → Home; selection kept; day filter cleared |
| Back on Home (any week) | exits the app — week navigation is never a back-stack entry |
| Rotation / process death | selection restored (`rememberSaveable` in `ExpenseApp`) |
| PIN lock while Quick log or Journal day is open | the lock covers everything; the overlay re-shows after unlock as today |

### Auditor planning pass on the stress variants (`compose-product-auditor`, planning mode)

Clean after S1–S4. Checked: clip vs scroll (the card scrolls with Home; every fixed area has a rule), elements missing in stress renders (none), touch targets (header controls 48dp, caption row 48dp, cells ≥ 44dp × 100dp — as today), RTL, contrast (tokens unchanged), the bubble covering the header (F3, transient), no repeated-component size differences (seven equal cells). No open question remains.

### Annotations

⑧ week header · ⑨ bars swipe and selection · ⑩ day cell press and long-press · ⑪ value label · ⑫ caption row → Journal · ⑬ motion and haptics · ⑭ empty-day Add date · ⑮ pace only on the current week — in `design-system-spec/screens/03-home.md`, markers on `home-week-*-annotated.png`.

### Deviation check

None. S1–S4 are wrapping, a clamp and an abbreviation rule inside the approved direction; R18's abbreviation wording was made exact, which the requirement already called for.

### Promoted images

`design-system-spec/screenshots/screens/v2/Home-WeekCard-*.png` (10 states light/dark, 4 annotated, 10 stress).
