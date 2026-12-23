# 27 · Home for each kind of user (REQ-HOME-4)

> Technical design: TD-HOME-5. Canvas: "Brainstorm — Pro Expense · claude/sweet-turing-a6ej9r — BRN-HOME-1 Home for each kind of user", option D.
> This replaces the layout in `03-home.md` and the sheet in `03a-home-quick-access-customize.md`.

## States

| State | Condition | Light | Dark | Implementation |
|-------|-----------|-------|------|----------------|
| Home · month with a budget (top) | budget set, no plan showing (R8) | ![](../screenshots/screens/27-home-budget-light.png) | ![](../screenshots/screens/27-home-budget-dark.png) | — not built yet |
| Home · month with a budget (end of the page) | budget set, no plan showing (R8) | ![](../screenshots/screens/27-home-end-light.png) | ![](../screenshots/screens/27-home-end-dark.png) | — not built yet |
| Home · month without a budget | no budget (R9) | ![](../screenshots/screens/27-home-nobudget-light.png) | ![](../screenshots/screens/27-home-nobudget-dark.png) | — not built yet |
| Home · trip | running trip showing (R5) | ![](../screenshots/screens/27-home-trip-light.png) | ![](../screenshots/screens/27-home-trip-dark.png) | — not built yet |
| Home · trip (with a limit) | running trip showing (R5) | ![](../screenshots/screens/27-card-trip-limit-light.png) | ![](../screenshots/screens/27-card-trip-limit-dark.png) | — not built yet |
| Home · event | running event showing (R6) | ![](../screenshots/screens/27-home-event-light.png) | ![](../screenshots/screens/27-home-event-dark.png) | — not built yet |
| Home · event (two plans) | running event showing (R6) | ![](../screenshots/screens/27-card-two-plans-light.png) | ![](../screenshots/screens/27-card-two-plans-dark.png) | — not built yet |
| Home · group cost | running group cost showing (R6) | ![](../screenshots/screens/27-home-group-light.png) | ![](../screenshots/screens/27-home-group-dark.png) | — not built yet |
| Home · group cost (no budget) | running group cost showing (R6) | ![](../screenshots/screens/27-card-group-open-light.png) | ![](../screenshots/screens/27-card-group-open-dark.png) | — not built yet |
| Home · first day | everything loaded, no entry exists (R16) | ![](../screenshots/screens/27-home-first-light.png) | ![](../screenshots/screens/27-home-first-dark.png) | — not built yet |
| Home · nothing today | today loaded and empty; no bill due; phone without voice and photo (R17–R19) | ![](../screenshots/screens/27-home-quiet-light.png) | ![](../screenshots/screens/27-home-quiet-dark.png) | — not built yet |
| Home · many bills | more than 3 due; one in another currency (R14, R17) | ![](../screenshots/screens/27-home-bills-light.png) | ![](../screenshots/screens/27-home-bills-dark.png) | — not built yet |
| Home · long shortcut names | a label does not fit a quarter of the width (R23) | ![](../screenshots/screens/27-home-wide-light.png) | ![](../screenshots/screens/27-home-wide-dark.png) | — not built yet |
| Home · loading | main card or section data not ready (R27) | ![](../screenshots/screens/27-home-loading-light.png) | ![](../screenshots/screens/27-home-loading-dark.png) | — not built yet |
| Home · text 200% | font scale 2.0 (C31) | ![](../screenshots/screens/27-home-large-light.png) | ![](../screenshots/screens/27-home-large-dark.png) | — not built yet |
| Card · 80% used | spent ≥ 80% of the budget (R13) | ![](../screenshots/screens/27-card-warning-light.png) | ![](../screenshots/screens/27-card-warning-dark.png) | — not built yet |
| Card · bills more than what is left | bills > budget − spent (R12) | ![](../screenshots/screens/27-card-bills-over-light.png) | ![](../screenshots/screens/27-card-bills-over-dark.png) | — not built yet |
| Card · over budget | spent > budget (R12) | ![](../screenshots/screens/27-card-over-light.png) | ![](../screenshots/screens/27-card-over-dark.png) | — not built yet |
| Card · last day | no day left after today (R11) | ![](../screenshots/screens/27-card-last-day-light.png) | ![](../screenshots/screens/27-card-last-day-dark.png) | — not built yet |
| Card · cannot read | reading the month failed (R28) | ![](../screenshots/screens/27-card-error-light.png) | ![](../screenshots/screens/27-card-error-dark.png) | — not built yet |
| Debt sheet | open loans (R25) | ![](../screenshots/screens/27-sheet-debt-light.png) | ![](../screenshots/screens/27-sheet-debt-dark.png) | — not built yet |
| Debt sheet (both ways) | open loans (R25) | ![](../screenshots/screens/27-sheet-debt-both-light.png) | ![](../screenshots/screens/27-sheet-debt-both-dark.png) | — not built yet |
| Debt sheet · empty | loaded, no open loan (R25) | ![](../screenshots/screens/27-sheet-debt-empty-light.png) | ![](../screenshots/screens/27-sheet-debt-empty-dark.png) | — not built yet |
| Split sheet | open shares (R25) | ![](../screenshots/screens/27-sheet-split-light.png) | ![](../screenshots/screens/27-sheet-split-dark.png) | — not built yet |
| Split sheet · empty | loaded, no open share (R25) | ![](../screenshots/screens/27-sheet-split-empty-light.png) | ![](../screenshots/screens/27-sheet-split-empty-dark.png) | — not built yet |
| Customize Home | standard; changed while dragging; reset question (R20–R24) | ![](../screenshots/screens/27-customize-light.png) | ![](../screenshots/screens/27-customize-dark.png) | — not built yet |
| Customize Home (changed) | standard; changed while dragging; reset question (R20–R24) | ![](../screenshots/screens/27-customize-changed-light.png) | ![](../screenshots/screens/27-customize-changed-dark.png) | — not built yet |
| Customize Home (reset question) | standard; changed while dragging; reset question (R20–R24) | ![](../screenshots/screens/27-customize-reset-light.png) | ![](../screenshots/screens/27-customize-reset-dark.png) | — not built yet |
| Quick access | 4 on Home; fifth tapped; one left (R23) | ![](../screenshots/screens/27-quickaccess-light.png) | ![](../screenshots/screens/27-quickaccess-dark.png) | — not built yet |
| Quick access (fifth tapped) | 4 on Home; fifth tapped; one left (R23) | ![](../screenshots/screens/27-quickaccess-full-light.png) | ![](../screenshots/screens/27-quickaccess-full-dark.png) | — not built yet |
| Quick access (one left) | 4 on Home; fifth tapped; one left (R23) | ![](../screenshots/screens/27-quickaccess-one-light.png) | ![](../screenshots/screens/27-quickaccess-one-dark.png) | — not built yet |
| Friends · late loan | a loan is due or 30 days old (R26) | ![](../screenshots/screens/27-friends-loan-light.png) | ![](../screenshots/screens/27-friends-loan-dark.png) | — not built yet |

## Composition

| Element | Component · tokens |
|---------|--------------------|
| Greeting, bell, PIN reminder | unchanged `HomeHeader`, `NoticeBanner` |
| Main card | new `HomeMainCard` on `ProCard`; plan states have a `tag` border |
| Card labels | new `ProCardLabels`: 32dp pills in 48dp targets, selected `primaryTint` and `onPrimaryTint`; amber dot `tag` |
| Main figure | Prompt; `success` safe to spend, `danger` over, `onSurface` otherwise; the unit is smaller, on the same line |
| Bar | `ProBar` extended to two parts: `primary` spent, `warning` family bills, 8dp high, 2dp gap |
| Card button | `ProButton` with plus |
| Section title and count | `ProSectionHeader`, `ProSectionHeaderCount` (muted, never link-coloured) |
| Shortcut | new `ProShortcutPill`: icon left of the label, 44dp high, `surface`, 1dp `line`; four in a row, or two per row when any label does not fit |
| Bills | `HomeDueCard` rows in the outside-title form, `ProSwipeActionsRow` |
| Voice and photo | two `ProOptionRow`-family rows in one `ProCard`, or one Turn on row |
| Today | `TransactionRow` in one card |
| This week | `HomeWeekCard` without the pace line and "Why?" |
| Customize Home link | `ProTextAction`, centred |
| Sheets | `ProBottomSheetHost` with **See all** as `headerAction`; `ProAvatar` rows; `ProButton` |
| Customize screens | `ProFlatHeader`; `ProSelectRow` (extracted from the current sheet): check or plus · badge · title and line · Edit · handle |
| Main card choice | `ProChoicePill` × 3 |
| Reset question | `ProAlertDialog`: Keep mine, Reset |
| Friends reminder | `ProAlertBanner` (warn) with Remind, moved from the Home Friends card |

## Behaviour

- Home is one scrolling list; each section is one item with a stable key, so order changes and scroll position hold.
- Sections appear only when their own data has settled. Bills and voice/photo leave no gap when hidden.
- A label switch changes the card only. If the chosen plan stops running, the card follows the setting again.
- Holding any shortcut opens Customize Home with a haptic; TalkBack offers "Customize Home" as an action on each.
- Drag starts from the handle at once, or by holding the row. TalkBack: Move up, Move down, Move to top.
- Nothing on this screen or its sheets draws while the app is locked; a sheet closes on lock.
- Every column can grow; the page, sheets and both Customize screens scroll.

## Tokens

Existing `space*`, `cardPadding`, `touchTargetMin`, `selectIndicator`, `reorderHandleWidth`. New: `homeBarHeight` 8dp, `shortcutPillHeight` 44dp, `attentionDot` 9dp.

## Scrolling and stress

| Area | When the content outgrows the space |
|------|-------------------------------------|
| Home, Customize Home, Quick access, Friends | the page scrolls; the last item clears the bottom bar |
| Sheets | height is capped; the total, people and button scroll together |
| Three budget figures | when one does not fit a third of the width, all go one per line, name left and amount right |
| Shortcuts | when one name does not fit a quarter of the width, all go two per row; names are never cut |
| Card labels | one line, at most 200dp, then "…"; labels that do not fit scroll with a faded edge |
| Plan button | the plan name is cut with "…"; "in IDR" stays |
| Row titles | up to 2 lines; amounts never wrap or shrink below the list size |

| Variant | Images |
|---------|--------|
| 360×640 | ![](../screenshots/screens/27-customize-compact.png) ![](../screenshots/screens/27-home-budget-compact.png) ![](../screenshots/screens/27-home-first-compact.png) ![](../screenshots/screens/27-home-trip-compact.png) ![](../screenshots/screens/27-home-wide-compact.png) ![](../screenshots/screens/27-quickaccess-compact.png) ![](../screenshots/screens/27-sheet-debt-both-compact.png) ![](../screenshots/screens/27-sheet-debt-compact.png) |
| Landscape, expanded | ![](../screenshots/screens/27-customize-landscape.png) ![](../screenshots/screens/27-customize-reset-landscape.png) ![](../screenshots/screens/27-home-budget-expanded.png) ![](../screenshots/screens/27-home-budget-landscape.png) ![](../screenshots/screens/27-home-first-landscape.png) ![](../screenshots/screens/27-sheet-debt-landscape.png) |
| Text 130% and 200% | ![](../screenshots/screens/27-customize-font130.png) ![](../screenshots/screens/27-customize-font200.png) ![](../screenshots/screens/27-customize-reset-font200.png) ![](../screenshots/screens/27-friends-loan-font200.png) ![](../screenshots/screens/27-home-budget-font130.png) ![](../screenshots/screens/27-quickaccess-font200.png) ![](../screenshots/screens/27-sheet-debt-font200.png) |
| Longest content | ![](../screenshots/screens/27-friends-loan-long.png) ![](../screenshots/screens/27-home-budget-long.png) ![](../screenshots/screens/27-home-trip-long.png) ![](../screenshots/screens/27-sheet-debt-long.png) |

## Annotations

![](../screenshots/screens/27-customize-changed-annotated.png) ![](../screenshots/screens/27-home-budget-annotated.png) ![](../screenshots/screens/27-home-trip-annotated.png) ![](../screenshots/screens/27-quickaccess-full-annotated.png) ![](../screenshots/screens/27-sheet-debt-annotated.png)

### Home

1. **Main card figure** (rule, state · R10–R12, R27, C1–C9): When any of expenses, budget, bills, plans or rates is not loaded → the placeholder stays. When a bill is logged → the old figures stay until the bill has moved from Bills to Spent. When the day changes while Home is open → everything is worked out again.
2. **Shortcuts** (behaviour · R22, R23, R25): When held → Customize Home, with a haptic. When Debt has a late loan → an orange dot, read out as "Debt, a loan is late". When the Debt sheet opens → the dot clears.
3. **Log** (state · R17): When saved → the bill leaves the list and the card counts it as spent. When Add is closed without saving → nothing changes. When skipped → Undo, as today.
4. **Voice and photo** (edge case · R18): When the phone cannot do it → the section is absent. When it can but is off → one Turn on row. When only one of the two works → only that row.

### Plan card

1. **Labels** (behaviour · R1–R3): When tapped → only the card changes. When the plan ends, is closed or deleted → the card follows the setting. When the app starts again → the choice is forgotten.
2. **Add button** (rule · R7): When tapped → Add opens with the plan and the currency of its latest expense, or the plan's currency. "in IDR" shows only when it differs from the plan's currency.

### Sheets

1. **Total** (rule · R25): When amounts are in several currencies → the home currency is large, others follow in the line below; they are never added. When loading → placeholder, never "None". When the app locks → the sheet closes.
2. **Person** (rule · R25): When someone owes and is owed → one row each way. Rows are ordered by the oldest open item. When tapped → the sheet closes, the person opens, and back returns to Home.
3. **Button** (behaviour · R25): When tapped → a new loan or split opens; closing it returns to Home.

### Customize Home

1. **Main card opens on** (rule · R20): When Current plan is chosen and none is running → the month shows.
2. **Rows** (behaviour · R21, R24): When dropped or tapped → saved at once. When dropped outside the card → it returns. When leaving during a drag → the order from before the drag stays. TalkBack: Move up, Move down, Move to top.
3. **All sections hidden** (edge case · R21): When the last is hidden → the group says "Only the main card shows". The card itself cannot be hidden.

### Quick access

1. **Last shortcut** (rule · R23): When one is left → its check is pale and does nothing.
2. **Fifth shortcut** (rule · R23): When four are on Home and plus is tapped → the message; nothing changes.
