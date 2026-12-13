# <Feature name in plain words> — UI/UX design

*A review page for the screens, for a non-technical reader: where they sit in the app, what the user
sees and does, and the alternatives. No requirement or case codes here — the detail lives in the screen
specs and the design report. Every screen of the approved option is shown in every state, light and
dark; stress variants and edge cases follow after approval. A change requested here is made and
presented again. "No UI/UX impact" when there is no design. Keep every line short; drop a section with
nothing to say.*

> Approved design option: <A/B/C — canvas title, link given in the session, never committed>

## 1. Screen navigation graph

*Where the new or updated screens (and dialogs, sheets) sit in the app: who opens them and where they
lead — read before the designs, so every design below is seen in its place. Drawn from the real
navigation code (`ExpenseApp.kt`, the feature `*Flow.kt` files) and the screen specs, never from
memory. Scope: every screen, dialog and sheet this change creates, updates or removes, plus the screens
**one step away** that open it or that it opens (entry points, destinations, the PIN lock). Not the
whole app. "No navigation impact" when no screen is added or reached differently.*

<!-- nav-graph
{
  "title": "<Feature> — screen navigation",
  "screens": [
    {
      "id": "entry",
      "title": "<Entry screen>",
      "status": "context",
      "col": 0,
      "row": 0
    },
    {
      "id": "screen",
      "title": "<Screen>",
      "status": "updated",
      "col": 1,
      "row": 0
    }
  ],
  "popups": [
    {
      "id": "sheet",
      "title": "<Sheet or dialog>",
      "kind": "sheet",
      "status": "new",
      "parent": "screen"
    }
  ],
  "edges": [
    {
      "from": "entry",
      "to": "screen",
      "label": "1 · <trigger>"
    },
    {
      "from": "screen",
      "to": "sheet",
      "label": "2 · <trigger>"
    }
  ]
}
-->

*The graph lives **in this document**: fill the `nav-graph` comment above (invisible in the review page;
format in the header of `scripts/nav-graph.py`), then run
`python3 scripts/nav-graph.py --embed audit-stage-3-design.md` — it draws the SVG right below the
comment and rewrites it on every run. **Screens are tall, phone-shaped rectangles on a column/row
grid; sheets and dialogs are short rectangles stacked directly below the screen that opens them**, so
positions line up. Colour = change (blue updated, green new, red dashed removed, grey unchanged
context); dashed arrows open a sheet or dialog. Number each arrow like its table row below. Draw back
arrows only where back does not simply return to the opener.*

| # | From | Trigger | To | Kind | Back / dismiss goes to | Changed here |
|---|------|---------|----|------|------------------------|--------------|

*One row per arrow in the graph: kind is screen, sheet, dialog or deep link; "Changed here" says whether
the arrow is new, rerouted, removed or unchanged. Then one line each on: **Root rule** (tab → Home →
exit) · **PIN lock** (what covers what) · **Deep links / entry points** that reach these screens from
outside the normal flow.*

## 2. What changed from the approved sample

<One line per difference and why — or "Nothing: the refinement stayed inside the approved direction.">

## 3. Screens — design, transitions and outcomes

*One block per new or updated screen: its mockups, then right beside them what the user can do there,
where it leads and what it changes — so each outcome is visible with the design it belongs to. An
empty, error or "no results" state shows only once the data for the current selection has settled as
empty.*

### <Screen> — new / updated

Entered from: <graph row #…> · On-screen back → <…> · System back → <…>

| Design (light · dark) | When it shows · what the user can do · what it affects |
|-----------------------|--------------------------------------------------------|
| **{State}**<br>![light](design/{screen}-{state}-light.png) ![dark](design/{screen}-{state}-dark.png) | <ul><li>**Shows when:** {condition}</li><li>**{Action} ({where})** → {goes to / becomes}; while it settles: {what stays on screen}; {motion · feedback}</li><li>**Affects:** {back stack · state kept or reset · other screens}</li><li>**Never shows:** {forbidden in-between state}</li><li>**Undo:** {how, or "not reversible"}</li></ul> |

*One row per state of this screen.*

**Final design (what will be built — approving this approves exactly this):**

| Element | Exact form in the final design |
|---------|--------------------------------|
| {each control, row, tile, icon, label, container} | {component (existing `ui/design/` name, or "new") · shape and size · icon glyph · colours/tokens in each state · text style · what the mockup draws, in words} |

*Written so a reader can picture the screen without the image: name every component the mockup shows
(icon tiles, not a text toggle; a pill, not a drop-down), its selected, unselected and pressed look, and
anything the implementation could be tempted to simplify. A component with no existing match is listed as
new, with its reason. What is listed here is the **design contract** stage 5 builds and stage 6 checks.*

**Inert areas:** <…> · **Accidental-action check:** <…> · **Non-gesture alternative:** <…>

*Next screen block.*

## 4. Alternatives

| Choice | Alternatives | Suggested | Why |
|--------|--------------|-----------|-----|

## 5. Other things to know

- **Navigation notes:** <anything that spans screens, or drop the line>
- **New components or tokens:** <or "none">
- **UX audit:** <planning-audit findings and what was done, or "clean">
- **Open questions:** <question → proposed answer>

Full design report: `design/design-report.md`

## 6. Your decision

*One decision covers both pages: the technical solution and this UI/UX design.*

☐ **Approve the technical solution and the UI/UX design**  ☐ **Approve a different option:** <…>  ☐ **Changes requested** — on the Technical Solution Audit, the UI/UX Design Audit, or both
