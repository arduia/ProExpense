# REQ-UI-7 — Home: bigger two-colour service icons; new standard shortcut order

> **Service:** `app` (Home), `shared`, `core:domain` · **Screens:** 03 Home · **Priority:** 🟡 Should
> **Status:** 📝 Proposed

## Summary

On Home, Reports, Split, Loans and Friends each get a bigger icon in two colours, so a person finds
the service by a glance. The main colours are deep and calm, to feel trustworthy. The colour is in the
icon itself; nothing coloured stands behind it. Home's standard shortcuts become Reports, Split,
Loans, Friends.

## Scope

**In scope**
- The shortcuts on Home: icon size, two-colour icons without a background, the icon above the name, light and dark theme.
- The standard shortcut order, for new users and for people who never changed it.

**Out of scope**
- The look of every other screen: Quick access, Customize Home, More, Shared costs, Reports, Loans, Friends and the entry lists keep their icons, badges and colours. More keeps its order of tools.
- Colours of tiles, pages, headers, buttons, charts and amounts.
- Colours chosen by the user.

## Current behaviour

- Home's shortcuts are 44dp pills with a 16dp grey icon left of the name (`ShortcutPill.kt`, REQ-HOME-4). Four names and a bigger icon do not fit side by side in one row.
- The standard shortcuts are Reports, Loans, Split, Friends (`HomeLayout.standardShortcuts`).
- Any change in Customize Home saves the whole layout, including shortcuts the user never touched (`HomeLayoutStore.save`).

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | On Home, each service shall have its own **pair of colours**, a main and a second colour, drawn together in one icon, from the approved option in "Colour options". Dark theme has a matching pair for each. |
| R2 | The colours shall be in the lines of the icon only, with **no coloured background** behind it: the icon stands straight on the white (dark theme: surface) tile. |
| R3 | On Home, Record a loan shall have the Loans colours. Categories and Search Journal, which are not one of the four services, shall have two greys, `#424242` + `#858585` in light theme. |
| R4 | A shortcut on Home shall be a tile with a 32dp icon above its name. Four stand in one row. When a name does not fit a quarter of the width, all go two per row; a name is never cut. Holding a tile still opens Customize Home, and the attention dot still shows. |
| R5 | The name shall always stand with its icon; colour is never the only sign. The main colour shall have a contrast of at least 4.5:1 on the tile and the second colour at least 3:1, in both themes. |
| R6 | No screen other than Home shall change its look. |
| R7 | The standard shortcuts shall be **Reports, Split, Loans, Friends**, in this order. |
| R8 | A saved Home whose shortcuts are exactly the old standard (Reports, Loans, Split, Friends, in that order) shall move to R7 once. Any other choice or order of shortcuts is kept. Someone who later puts Loans before Split keeps that order. |
| R9 | The update of R8 shall not change the order of Home's sections, hidden sections or what the main card opens on. |
| R10 | Reset to the standard Home shall restore R7. |

### Colour options (light theme, main + second)

| Option | Reports | Split | Loans | Friends |
|--------|---------|-------|-------|---------|
| **A** Own pair for each | `#01579B` + `#0397E0` | `#00695C` + `#0288D1` | `#303F9F` + `#8E5CD9` | `#6A3A8C` + `#C2528F` |
| **B** Navy in every icon, one service colour *(recommended)* | `#0B3C6F` + `#0397E0` | `#0B3C6F` + `#00937F` | `#0B3C6F` + `#8E5CD9` | `#0B3C6F` + `#C2528F` |
| **C** Two shades of one colour | `#01579B` + `#0397E0` | `#00695C` + `#1C9C88` | `#303F9F` + `#7584D6` | `#6A3A8C` + `#AE72C9` |
| **D** Deep colour, one warm accent | `#01579B` + `#DB6B1D` | `#00695C` + `#DB6B1D` | `#303F9F` + `#DB6B1D` | `#6A3A8C` + `#DB6B1D` |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | New install, Home | Reports, Split, Loans, Friends; 32dp two-colour icons above the names, nothing coloured behind them | R1, R2, R4, R7 |
| C2 | Record a loan, Categories and Search Journal chosen for Home | Loans colours for the first, greys for the others | R3 |
| C3 | Quick access, More, Shared costs and entry lists | Icons and badges look as before this change | R6 |
| C4 | Dark theme, Home | The dark pair for each service; contrast as in R5 | R1, R5 |
| C5 | Text at 200% | Shortcuts two per row, icon and name both visible | R4, R5 |
| C6 | A loan is late | The attention dot shows on the Loans tile and is read aloud | R4 |
| C7 | A shortcut is held | Customize Home opens | R4 |
| C8 | Saved Reports, Loans, Split, Friends before the update | Reports, Split, Loans, Friends | R8 |
| C9 | Saved Loans, Reports, Split, Friends before the update | Order unchanged | R8 |
| C10 | Saved three shortcuts: Reports, Loans, Split | Unchanged | R8 |
| C11 | After the update the user moves Loans before Split, then restarts | Order kept | R8 |
| C12 | Today placed above This week before this update | Section order unchanged | R9 |
| C13 | Reset, then confirm | Reports, Split, Loans, Friends | R10 |
| C14 | A shortcut set saved without an order by a very old version | Shown in the standard order of R7 | R7 |

## Wording

No new or changed text.

## Non-functional constraints

- Offline, no new permission. One local mark that the shortcut order was updated.
- The colours are named theme values, defined once.

## Required verification

- Unit tests for R7–R10 (standard order, saved values, one-time update).
- A test that every pair meets R5 in light and dark theme.
- Bounds test for the icon size and equal tile heights of R4.
- State matrix for Home; no flash of the old order after the update.
- Roborazzi baselines for Home, light and dark, and 200% text; the baselines of other screens show no change in look (R6). The list order on Quick access may change where a test uses the standard shortcuts.
- iOS compile (`verifyIosCompat`), `verifyAll`.

## Impact

- **Screens:** 03 · **Modules:** `core:domain`, `shared`, `app`
- **Other requirements:** on approval, amends REQ-HOME-4 (shortcut pills become tiles; R23, R24) and REQ-UI-6 (R6)
- **Design:** needed — dark theme and the remaining states · approved option: —
- **Stage 3 (technical design):** needed — `HomeLayout` and its saved values are shared, and two-colour icons are new to the design system

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| "Not one color but the combination" means two colours inside each icon; "no background" means no badge behind it, while the white tile stays | Requester's feedback |
| "Only in Home Screen, other will keep as they are" means no other screen changes its look, colours or order of tools | Requester's feedback |
| "Integrity" is shown by deep main colours | Requester's feedback; belief 7 in `docs/project_philosophy.md` |
| Green and red are not used for a service: they already mean lent or fine, and borrowed or danger | `Color.kt`, `design-system-spec/tokens.md` |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Which colour option? | B: one shared navy, one colour per service |
| Should people who already use the app get the new order? | Yes, once, unless they arranged the shortcuts themselves (R8) |
