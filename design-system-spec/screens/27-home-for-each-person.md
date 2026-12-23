# 27 · Home for each kind of user (draft, REQ-HOME-4)

> Draft from stage 2. Canvas: "Brainstorm — Pro Expense · claude/sweet-turing-a6ej9r — BRN-HOME-1 Home for each kind of user", option D.
> When built, this replaces the layout in `03-home.md` and the sheet in `03a-home-quick-access-customize.md`. Mockups are committed and `## Annotations` added at stage 4.

## States

| State | Condition | Mockup | Implementation |
|-------|-----------|--------|----------------|
| Home · month with a budget | budget set, no plan showing (R8) | home-budget, home-end | — not built yet |
| Home · month without a budget | no budget (R9) | home-nobudget | — not built yet |
| Home · trip | running trip showing (R5) | home-trip, card-trip-limit | — not built yet |
| Home · event | running event showing (R6) | home-event, card-two-plans | — not built yet |
| Home · group cost | running group cost showing (R6) | home-group, card-group-open | — not built yet |
| Home · first day | everything loaded, no entry exists (R16) | home-first | — not built yet |
| Home · nothing today | today loaded and empty; no bill due; phone without voice and photo (R17–R19) | home-quiet | — not built yet |
| Home · many bills | more than 3 due; one in another currency (R14, R17) | home-bills | — not built yet |
| Home · long shortcut names | a label does not fit a quarter of the width (R23) | home-wide | — not built yet |
| Home · loading | main card or section data not ready (R27) | home-loading | — not built yet |
| Home · text 200% | font scale 2.0 (C31) | home-large | — not built yet |
| Card · 80% used | spent ≥ 80% of the budget (R13) | card-warning | — not built yet |
| Card · bills more than what is left | bills > budget − spent (R12) | card-bills-over | — not built yet |
| Card · over budget | spent > budget (R12) | card-over | — not built yet |
| Card · last day | no day left after today (R11) | card-last-day | — not built yet |
| Card · cannot read | reading the month failed (R28) | card-error | — not built yet |
| Debt sheet | open loans (R25) | sheet-debt, sheet-debt-both | — not built yet |
| Debt sheet · empty | loaded, no open loan (R25) | sheet-debt-empty | — not built yet |
| Split sheet | open shares (R25) | sheet-split | — not built yet |
| Split sheet · empty | loaded, no open share (R25) | sheet-split-empty | — not built yet |
| Customize Home | standard; changed while dragging; reset question (R20–R24) | customize, customize-changed, customize-reset | — not built yet |
| Quick access | 4 on Home; fifth tapped; one left (R23) | quickaccess, quickaccess-full, quickaccess-one | — not built yet |
| Friends · late loan | a loan is due or 30 days old (R26) | friends-loan | — not built yet |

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
