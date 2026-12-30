# REQ-UI-7 — Two-shade service icons in every place; new standard shortcut order

> **Service:** `app` (Home, More), `feature:sharedcost`, `feature:loan`, `shared`, `core:domain` · **Screens:** 03 Home, Quick access, 10 Shared costs, 13 More, Friends (empty state), split entries in lists · **Priority:** 🟡 Should
> **Status:** 📝 Proposed

## Summary

Reports, Split, Loans and Friends each get an icon in two shades of its own colour, and the same icon
is used in every place the service is shown, so a person finds it by a glance. On Home the icons are
also bigger. The other options of Quick access and More, such as categories and settings, get icons
drawn in the same way. Home's standard shortcuts become Reports, Split, Loans, Friends.

## Scope

**In scope**
- Home's shortcuts: icon size, no background, the icon above the name.
- The same service icons in Quick access, the tools of More, the rows of Shared costs, the Friends empty state and split entries in lists.
- Two-shade icons for Categories / Category List, Record a loan, Search Journal and every settings row of More.
- The standard shortcut order, for new users and for people who never changed it.
- Light and dark theme.

**Out of scope**
- The order of tools and settings in More.
- Loan entries in lists: green for lent and red for borrowed say which way the money went (REQ-LOAN-1).
- Icons of expense categories, the bottom bar, buttons and headers; colours of tiles, pages, charts and amounts.
- Colours chosen by the user.

## Current behaviour

- Home's shortcuts are 44dp pills with a 16dp grey icon left of the name (`ShortcutPill.kt`, REQ-HOME-4). Four names and a bigger icon do not fit side by side in one row.
- Tools in More and rows in Quick access have a one-colour blue icon on a light blue badge; settings rows a grey icon on a grey badge (`MoreHubScreen.kt`, `SelectRow.kt`, `SettingRowIcon`).
- Split has two looks: blue in Shared costs, orange in entry lists (`rowKindBadgeOverride`).
- Category List in More shows a circle with a plus; the Categories shortcut shows a tag.
- The standard shortcuts are Reports, Loans, Split, Friends (`HomeLayout.standardShortcuts`).
- Any change in Customize Home saves the whole layout, including shortcuts the user never touched (`HomeLayoutStore.save`).

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | Each service shall have **two shades of one colour**, a dark main and a lighter second shade, drawn together in one icon, as in "Colours". The same service shall have the same icon and shades in every place in scope. Dark theme has a matching pair for each. |
| R2 | The colours shall be in the lines of the icon only. On Home there is **no background** behind an icon: it stands straight on the tile. In the other places the icon stands as in the approved option of "Background in other places". |
| R3 | Record a loan shall have the Loans colour. Categories and Category List shall share one icon, a double tag, in their own brown. Search Journal and every settings row of More shall have an icon in two shades of slate, so settings stay quieter than services. |
| R4 | A shortcut on Home shall be a tile with a 28dp icon above its name. Four stand in one row. When a name does not fit a quarter of the width, all go two per row; a name is never cut. Holding a tile still opens Customize Home, and the attention dot still shows. |
| R5 | The name shall always stand with its icon; colour is never the only sign. The main colour shall have a contrast of at least 4.5:1 on the tile and the second colour at least 3:1, in both themes. |
| R6 | Split entries in lists shall have the Split icon on a teal badge, because every entry has a badge there. Loan entries do not change. |
| R7 | The standard shortcuts shall be **Reports, Split, Loans, Friends**, in this order. |
| R8 | A saved Home whose shortcuts are exactly the old standard (Reports, Loans, Split, Friends, in that order) shall move to R7 once. Any other choice or order of shortcuts is kept. Someone who later puts Loans before Split keeps that order. |
| R9 | The update of R8 shall not change the order of Home's sections, hidden sections or what the main card opens on. |
| R10 | Reset to the standard Home shall restore R7. |

### Colours (light theme)

| Service | Main | Second |
|---------|------|--------|
| Reports | `#01579B` | `#0397E0` |
| Split | `#00695C` | `#1C9C88` |
| Loans | `#303F9F` | `#7584D6` |
| Friends | `#6A3A8C` | `#AE72C9` |
| Categories | `#6D4C41` | `#A1857A` |
| Settings, Search Journal | `#455A64` | `#7A909B` |

### Background in other places (Quick access, More, Shared costs)

| Option | Look |
|--------|------|
| **A** *(recommended)* | No background, as on Home. Icon 28dp; settings rows 24dp. |
| **B** | Today's light blue or grey badge is kept. Icon 24dp; settings rows 21dp. The second shade is made slightly darker on a badge to meet R5. |


## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | New install, Home | Reports, Split, Loans, Friends; 28dp two-colour icons above the names, nothing coloured behind them | R1, R2, R4, R7 |
| C2 | Record a loan, Categories or Search Journal, on Home and in Quick access | Loans colour; brown double tag; slate | R3 |
| C3 | More opened | Tools and settings in the same order as before; service icons as on Home; Category List a brown double tag; settings slate | R1, R3 |
| C4 | Dark theme, every place in scope | The dark pair for each service; contrast as in R5 | R1, R5 |
| C5 | Text at 200% | Shortcuts two per row, icon and name both visible | R4, R5 |
| C6 | A loan is late | The attention dot shows on the Loans tile and is read aloud | R4 |
| C7 | A shortcut is held | Customize Home opens | R4 |
| C8 | Saved Reports, Loans, Split, Friends before the update | Reports, Split, Loans, Friends | R8 |
| C9 | Saved Loans, Reports, Split, Friends before the update | Order unchanged | R8 |
| C10 | Saved three shortcuts: Reports, Loans, Split | Unchanged | R8 |
| C11 | After the update the user moves Loans before Split, then restarts | Order kept | R8 |
| C12 | Today placed above This week before this update | Section order unchanged | R9 |
| C13 | Reset, then confirm | Reports, Split, Loans, Friends | R10 |
| C15 | Shared costs with splits; Friends with nobody yet | The Split icon on every row; the Friends icon in the empty state | R1 |
| C16 | A split and a loan on the same day in Home, Journal or Reports | Split teal; loan green (lent) or red (borrowed) as before | R6 |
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
- A test that a service has the same icon and shades in every place in scope.
- Roborazzi baselines for every changed screen, light and dark, and 200% text for Home and More.
- iOS compile (`verifyIosCompat`), `verifyAll`.

## Impact

- **Screens:** 03, Quick access, 10, 13, Friends, entry lists · **Modules:** `core:domain`, `shared`, `app`, `feature:sharedcost`, `feature:loan`
- **Other requirements:** on approval, amends REQ-HOME-4 (shortcut pills become tiles; R23, R24) REQ-UI-6 (R6) and REQ-MORE-1 (icons)
- **Design:** needed — dark theme and the remaining states · chosen by the requester: two shades of one colour (option C of four), icon 28dp
- **Stage 3 (technical design):** needed — `HomeLayout` and its saved values are shared, and two-colour icons are new to the design system

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| "Not one color but the combination" means two colours inside each icon; "no background" means no badge behind it, while the white tile stays | Requester's feedback |
| Taking the background away was asked for Home only; the new icons go to every place of the services, so the background elsewhere is a choice (options A and B) | Requester's feedback |
| "More options, such as tool, category" means the tools, Category List and settings rows of More, and the other shortcuts of Quick access | Requester's feedback |
| "Integrity" is shown by deep main colours | Requester's feedback; belief 7 in `docs/project_philosophy.md` |
| Green and red are not used for a service: they already mean lent or fine, and borrowed or danger | `Color.kt`, `design-system-spec/tokens.md` |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Background behind icons outside Home? | A: none, as on Home |
| Should split entries in lists change from orange to teal? | Yes, so split looks the same everywhere (R6) |
| Should people who already use the app get the new order? | Yes, once, unless they arranged the shortcuts themselves (R8) |
