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
