# Stage 3: UI/UX design

> **Sample document** — shows the filled-in `audit-stage-3-design.md` template, modelled on the Shared
> Costs archive flow. Requirement ID, design option and images are illustrative; the navigation graph
> follows the real flow in `SharedCostsFlow.kt` and `ExpenseApp.kt`.
>
> Requirement: REQ-SHC-SAMPLE · Approved design option: B — "Archive lives inside History" (canvas title; link given in the session, never committed)

*UI/UX Design Audit — the product design, for a non-technical reader: first the screen navigation graph, then what the user sees and does,
the suggestions and alternatives considered. Stage 2 refined every screen of the approved option in
every state, light and dark; stage 4 then adds stress variants, component and content edge cases and
annotations before implementation, so they are not shown here. A change requested here is made in
stage 2 and presented again.*

## 1. Screen navigation graph

*Where the new or updated screens (and dialogs, sheets) sit in the app: who opens them and where they
lead — read before the designs, so every design below is seen in its place. Scope: the screens this
change creates or updates, plus the screens one step away.*

![Screen navigation graph](design/navigation-graph.svg)

*Screens are tall rectangles, sheets and dialogs short ones below the screen that opens them; blue = updated, green = new, grey = unchanged context; dashed arrows open a sheet or dialog. Arrow numbers match the table rows. Generated from `design/navigation-graph.json` with `scripts/nav-graph.py`.*

| # | From | Trigger | To | Kind | Back / dismiss goes to | Changed here |
|---|------|---------|----|------|------------------------|--------------|
| 1 | Home | Quick access: Shared | History | screen | Home | unchanged |
| 2 | Home | New split | Split input | screen | Home (closes the flow) | unchanged |
| 3 | Home / Journal | Tap a linked split | Split summary | deep link | Where the user came from (Home or Journal) | unchanged |
| 4 | History | Archived (n) | Archived | screen | History | **new** |
| 5 | Archived | Tap an archived split | Split summary (read-only) | screen | Archived | **new** |
| 6 | Summary | More | Actions sheet / Archived actions sheet | sheet | Summary | **rerouted** — the sheet depends on archived or not |
| 7 | Archived actions sheet | Delete forever | Delete forever dialog | dialog | Archived actions sheet closes; Summary stays | **new** |

*Actions that end a screen are not drawn as arrows: Archive (from the Actions sheet) and Restore (from the Archived actions sheet) both return to History, and Restore shows a confirmation toast.*

**Root rule:** tab → Home → exit; the Shared costs flow is an overlay above the tab, so system back from History returns to Home. ·
**PIN lock:** covers the whole flow, including the new Archived screen and its dialog; nothing draws above it. ·
**Deep links:** a linked transaction on Home or Journal opens Summary directly; back returns to that origin, never to History.

## 2. Deviations from the approved sample

| # | Screen | Approved sample | Now | Why | Requirement affected? |
|---|--------|-----------------|-----|-----|-----------------------|
| 1 | Archived | Tab inside History | Separate screen opened from History | A tab hid the archived count and made back ambiguous on small phones | No |

## 3. Screens — design, transitions and outcomes

### Archived shared costs — new

Entered from: graph row 4 · On-screen back → History · System back → History

| Design (light · dark) | When it shows · what the user can do · what it affects |
|-----------------------|--------------------------------------------------------|
| **List** (case C1)<br>`design/archived-list-light.png` `design/archived-list-dark.png` | <ul><li>**Shows when:** at least one split is archived</li><li>**Tap a split** → read-only summary; the list stays behind it</li><li>**Affects:** back stack (Archived stays under the summary); nothing is changed by opening</li><li>**Never shows:** the empty state before the archived list has loaded</li><li>**Undo:** not applicable (read-only)</li></ul> |
| **Empty** (case C2)<br>`design/archived-empty-light.png` `design/archived-empty-dark.png` | <ul><li>**Shows when:** the last archived split is restored or deleted, once the list has settled as empty</li><li>**Back arrow** → History</li><li>**Never shows:** while a restore is still being applied</li></ul> |

**Inert areas:** the list header · **Accidental-action check:** no action on a row, only on the summary · **Non-gesture alternative:** every action is in the More sheet.

### Split summary — updated

Entered from: graph rows 3, 5 · On-screen back → History, Archived or the deep-link origin · System back → same target

| Design (light · dark) | When it shows · what the user can do · what it affects |
|-----------------------|--------------------------------------------------------|
| **Archived (read-only)** (case C3)<br>`design/summary-archived-light.png` `design/summary-archived-dark.png` | <ul><li>**Shows when:** the split is archived</li><li>**More** → Archived actions sheet (Restore, Delete forever); while it opens the summary stays visible</li><li>**Restore** → History with a confirmation toast; the split reappears at its place in the list</li><li>**Delete forever** → confirmation dialog; confirming returns to Archived</li><li>**Undo:** restore is the undo for archive; delete forever is not reversible, hence the dialog</li></ul> |

## 4. Navigation notes

Nothing beyond the graph and the screen blocks.

## 5. Suggestions and alternatives

| # | Choice | Alternatives | Suggested | Why (for the user) |
|---|--------|--------------|-----------|--------------------|
| 1 | Where archived splits live | A tab in History · a separate screen · a filter chip | Separate screen | The history list stays short and the archive is one tap away with its count |

## 6. Design-system delta · Auditor verdict · Design open questions

No new components: the dialog uses the shared alert dialog and the sheets the shared bottom sheet. `compose-product-auditor` (planning): clean. Open question: should "Delete forever" ask twice for splits with linked transactions? Proposed default: no, the dialog names the split.

# Decision requested — stage 3

*One decision covers both pages: the Technical Solution Audit and this UI/UX Design Audit.*

☐ **Approve the technical solution and the UI/UX design**  ☐ **Approve a different option:** <…>  ☐ **Changes requested** — on the Technical Solution Audit, the UI/UX Design Audit, or both
