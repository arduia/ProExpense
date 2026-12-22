# Date range picker

> 📝 Draft for REQ-UI-4 (approved option A; mockups on the canvas "Pro Expense — Date range picker (REQ-UI-4)"). Replaces the range screen in [date-time-picker.md](date-time-picker.md) and the Journal's date sheet once built. The images join this spec with the design detail.

One bottom sheet for choosing a start and an end day, used by plans and the Journal filter.

## Composition

| Element | Component · tokens |
|---|---|
| Sheet, title, close | `ProBottomSheetHost` |
| Clear, only when dates were set | `ProTextAction` in the header · `primaryText` |
| Start / End fields | 58dp high, equal width · `surface`, 1dp `lineStrong`; highlighted: 2dp border and label in `primaryText` |
| Quick choices | `FilterChip` in a scrolling row with a faded edge |
| Month header | title centred, 48dp arrows at the sides |
| Day | number in a 40dp circle; start and end `primaryFill` with white text; days between on a `primaryTint` band; today ringed when not selected |
| Main button | `ProButton`, full width, pinned |

## States

Opened with today · start chosen · both dates · across two months · keyboard shown · opened with saved dates (Clear shown).

## Behaviour

- Selection, quick choices, keyboard and closing: REQ-UI-4 R2–R11.
- The calendar always keeps six rows, so the button does not move between months.
- The chips and calendar scroll when space is short; the title, fields and button stay.
