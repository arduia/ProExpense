# REQ-UI-7 — Bigger service icons, each in its own colour; new standard shortcut order

> **Service:** `app` (Home, More), `feature:sharedcost`, `shared`, `core:domain` · **Screens:** 03 Home, Quick access, 03a Customize Home, 10 Shared costs, 13 More, entry lists (Home, Journal, Reports) · **Priority:** 🟡 Should
> **Status:** 📝 Proposed

## Summary

Reports, Split, Loans and Friends each get one colour, used on their icon wherever the service is
offered, and those icons become bigger, so a person finds the service by a glance. The colours are
deep and calm, from blue to plum, to feel trustworthy. The colour is on the icon and the badge
behind it only. Home's standard shortcuts become Reports, Split, Loans, Friends.

## Scope

**In scope**
- One icon colour and badge tint per service, in light and dark theme.
- Bigger service icons; on Home the icon moves from beside the name to above it.
- Icons on Home's shortcuts, Quick access, the tools in More, the rows of Shared costs, and split entries in lists.
- The standard shortcut order, for new users and for people who never changed it.

**Out of scope**
- Colours of shortcut tiles, page backgrounds, headers, buttons, charts and amounts.
- The look inside Reports, Loans and Friends.
- Loan entries in lists: green for lent and red for borrowed say which way the money went (REQ-LOAN-1).
- Colours chosen by the user.

## Current behaviour

- Home's shortcuts are 44dp pills with a 16dp icon left of the name (REQ-HOME-4). Four names and a bigger icon do not fit side by side in one row.
- Shortcut icons on Home are one grey (`ShortcutPill.kt`); badges in Quick access and More are one blue (`SelectRow.kt`, `MoreHubScreen.kt`).
- Split has two looks: blue in Shared costs (`SharedCostComponents.kt`), orange in entry lists (`rowKindBadgeOverride`). Orange is also the colour of event tags.
- The standard shortcuts are Reports, Loans, Split, Friends (`HomeLayout.standardShortcuts`). More lists Reports, Loans, Shared Costs, Friends, Category List.
- Any change in Customize Home saves the whole layout, including shortcuts the user never touched (`HomeLayoutStore.save`).

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | Each service shall have one icon colour and one badge tint. Light theme: **Reports** blue `#0269A4` on `#E1F5FE`; **Split / Shared Costs** teal `#00695C` on `#DDF2EF`; **Loans** indigo `#303F9F` on `#E8EAF6`; **Friends** plum `#6A3A8C` on `#F1E8F7`. Dark theme has a matching pair for each. |
| R2 | The colour shall be applied to the icon and the badge behind it only. Tiles, cards, pages, headers and buttons keep their colours. |
| R3 | The same service shall have the same colour on Home's shortcuts, in Quick access and in the tools of More. Record a loan has the Loans colour. |
| R4 | Shortcuts and tools that are not one of the four services (Categories, Search Journal, Category List) shall have a neutral grey icon, `#616161` on `#EEEEEE` in light theme. |
| R5 | Rows in Shared costs, and split entries in every list, shall have the Split colour. Loan entries keep green for lent and red for borrowed. |
| R6 | The service's name shall always stand with its icon; colour is never the only sign. An icon shall have a contrast of at least 4.5:1 on its badge and on the surface it stands on, in both themes. |
| R7 | The standard shortcuts shall be **Reports, Split, Loans, Friends**, in this order. |
| R8 | A saved Home whose shortcuts are exactly the old standard (Reports, Loans, Split, Friends, in that order) shall move to R7 once. Any other choice or order of shortcuts is kept. Someone who later puts Loans before Split keeps that order. |
| R9 | The update of R8 shall not change the order of Home's sections, hidden sections or what the main card opens on. |
| R10 | Reset to the standard Home shall restore R7. |
| R11 | The tools in More shall stand in the same order: Reports, Shared Costs, Loans, Friends, then Category List. |
| R12 | A shortcut on Home shall be a tile with a 26dp icon on a 44dp badge above its name. Four stand in one row. When a name does not fit a quarter of the width, all go two per row; a name is never cut. Holding a tile still opens Customize Home, and the attention dot still shows. |
| R13 | Quick access and the rows of Shared costs shall have a 26dp icon on a 44dp badge, and the tools of More a 28dp icon on a 48dp badge. Icons of entries in lists keep their size, in line with category icons. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | New install, Home | Reports, Split, Loans, Friends; blue, teal, indigo and plum icons above the names, on white tiles | R1, R2, R7, R12 |
| C2 | Quick access opened | The same colours on the badges; Record a loan indigo; Categories and Search Journal grey | R3, R4 |
| C3 | More opened | Tools in the order of R11, with the same colours; Category List grey | R3, R4, R11 |
| C4 | Shared costs with splits | Teal badge on every row | R5 |
| C5 | A split and a loan on the same day in Home, Journal or Reports | Split teal; loan green (lent) or red (borrowed) | R5 |
| C6 | Dark theme, each screen above | The dark pair for each service; contrast at least 4.5:1 | R1, R6 |
| C7 | Saved Reports, Loans, Split, Friends before the update | Reports, Split, Loans, Friends | R8 |
| C8 | Saved Loans, Reports, Split, Friends before the update | Order unchanged | R8 |
| C9 | Saved three shortcuts: Reports, Loans, Split | Unchanged | R8 |
| C10 | After the update the user moves Loans before Split, then restarts | Order kept | R8 |
| C11 | Today placed above This week before this update | Section order unchanged | R9 |
| C12 | Reset, then confirm | Reports, Split, Loans, Friends | R10 |
| C13 | A shortcut set saved without an order by a very old version | Shown in the standard order of R7 | R7 |
| C14 | Text at 200% | Shortcuts two per row, icon and name both visible | R6, R12 |
| C15 | Home, Quick access, Shared costs and More | Badges of 44, 44, 44 and 48dp | R12, R13 |
| C16 | A loan is late | The attention dot shows on the Loans tile and is read aloud | R12 |
| C17 | A shortcut is held | Customize Home opens | R12 |

## Wording

No new or changed text.

## Non-functional constraints

- Offline, no new permission. One local mark that the shortcut order was updated.
- The colours are named theme values, defined once and read by every screen.

## Required verification

- Unit tests for R7–R10 (standard order, saved values, one-time update).
- A test that every service colour meets R6 in light and dark theme.
- Bounds test for the icon and badge sizes of R12 and R13, and equal tile heights.
- A test that each service has the same colour on Home, Quick access and More.
- State matrix for Home and Quick access; no flash of the old order after the update.
- Roborazzi baselines for every changed screen, light and dark, and 200% text for Home.
- iOS compile (`verifyIosCompat`), `verifyAll`.

## Impact

- **Screens:** 03, 03a, Quick access, 10, 13, entry lists · **Modules:** `core:domain`, `shared`, `app`, `feature:sharedcost`
- **Other requirements:** on approval, amends REQ-HOME-4 (shortcut pills become tiles; R23, R24), REQ-UI-6 (R6) and REQ-MORE-1 (tool order)
- **Design:** needed — dark theme and the remaining states · approved option: —
- **Stage 3 (technical design):** needed — `HomeLayout` and its saved values are shared, and shared components change for every caller

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| "Color of the services" is the colour of the icons, not of pills or pages | Clarified by the requester |
| "Integrity" is shown by deep, cool colours (blue, teal, indigo, plum), and the four stay different from each other | Requester's feedback; belief 7 in `docs/project_philosophy.md` |
| Split and Shared Costs are one service with two names | `HomeShortcut.Split` opens Shared costs |
| Green, red and amber are not used for a service: they already mean lent or fine, borrowed or danger, and attention | `Color.kt`, `design-system-spec/tokens.md` |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Should people who already use the app get the new order? | Yes, once, unless they arranged the shortcuts themselves (R8) |
| Should More follow the same order? | Yes (R11) |
| Should split entries in lists change from orange to teal? | Yes, so split has one colour everywhere (R5) |
