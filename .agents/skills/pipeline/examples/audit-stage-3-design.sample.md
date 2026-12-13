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

<!-- nav-graph
{
  "title": "Shared costs — screen navigation",
  "screens": [
    {
      "id": "home",
      "title": "Home\n(Quick access, recent list)",
      "status": "context",
      "col": 0,
      "row": 0
    },
    {
      "id": "journal",
      "title": "Journal\n(record detail)",
      "status": "context",
      "col": 1,
      "row": 1
    },
    {
      "id": "history",
      "title": "Shared costs history",
      "status": "updated",
      "col": 1,
      "row": 0
    },
    {
      "id": "archived",
      "title": "Archived shared costs",
      "status": "new",
      "col": 2,
      "row": 0
    },
    {
      "id": "input",
      "title": "Split input",
      "status": "context",
      "col": 0,
      "row": 1
    },
    {
      "id": "summary",
      "title": "Split summary",
      "status": "updated",
      "col": 2,
      "row": 1
    }
  ],
  "popups": [
    {
      "id": "actions",
      "title": "Split actions",
      "kind": "sheet",
      "status": "updated",
      "parent": "summary"
    },
    {
      "id": "archivedActions",
      "title": "Archived actions",
      "kind": "sheet",
      "status": "new",
      "parent": "summary"
    },
    {
      "id": "deleteDlg",
      "title": "Delete forever?",
      "kind": "dialog",
      "status": "new",
      "parent": "summary"
    }
  ],
  "edges": [
    {
      "from": "home",
      "to": "history",
      "label": "1 · Quick access: Shared"
    },
    {
      "from": "home",
      "to": "input",
      "label": "2 · New split"
    },
    {
      "from": "journal",
      "to": "summary",
      "label": "3 · Tap the split link"
    },
    {
      "from": "history",
      "to": "archived",
      "label": "4 · Archived (n)"
    },
    {
      "from": "archived",
      "to": "summary",
      "label": "5 · Tap an archived split"
    },
    {
      "from": "summary",
      "to": "actions",
      "label": "6 · More"
    },
    {
      "from": "summary",
      "to": "archivedActions",
      "label": "6 · More (archived)"
    },
    {
      "from": "archivedActions",
      "to": "deleteDlg",
      "label": "7 · Delete forever"
    }
  ]
}
-->
<!-- nav-graph:begin -->
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 958 854" width="958" height="854" style="max-width:100%;height:auto" font-family="Inter, Helvetica, Arial, sans-serif" role="img" aria-label="Shared costs — screen navigation">
<defs><marker id="arrow" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto-start-reverse"><path d="M0 0L10 5L0 10z" fill="#334155"/></marker></defs>
<rect width="958" height="854" fill="#ffffff"/>
<text x="36" y="28" font-size="16" font-weight="700" fill="#0f172a">Shared costs — screen navigation</text>
<rect x="36" y="48" width="14" height="22" rx="3" fill="#dbeafe" stroke="#1d4ed8" stroke-width="1.5"/><text x="56" y="63" font-size="12" fill="#334155">Updated</text>
<rect x="127" y="48" width="14" height="22" rx="3" fill="#dcfce7" stroke="#15803d" stroke-width="1.5"/><text x="147" y="63" font-size="12" fill="#334155">New</text>
<rect x="190" y="48" width="14" height="22" rx="3" fill="#fee2e2" stroke="#b91c1c" stroke-width="1.5"/><text x="210" y="63" font-size="12" fill="#334155">Removed</text>
<rect x="281" y="48" width="14" height="22" rx="3" fill="#f1f5f9" stroke="#94a3b8" stroke-width="1.5"/><text x="301" y="63" font-size="12" fill="#334155">Unchanged (context)</text>
<rect x="456" y="56" width="30" height="12" rx="3" fill="#fff7ed" stroke="#c2410c" stroke-width="1.5"/><text x="492" y="65" font-size="12" fill="#334155">Sheet / dialog (below the screen that opens it)</text>
<path d="M168.0 195.0 C243.0 195.0 243.0 195.0 318.0 195.0" fill="none" stroke="#334155" stroke-width="1.6" marker-end="url(#arrow)"/>
<rect x="188.7" y="178.0" width="108.6" height="34" rx="4" fill="#ffffff" fill-opacity="0.92"/>
<text x="243.0" y="192.0" text-anchor="middle" font-size="11" font-weight="500" fill="#334155"><tspan x="243.0" dy="0.0">1 · Quick access:</tspan><tspan x="243.0" dy="13.8">Shared</tspan></text>
<path d="M102.0 300.0 C102.0 328.0 102.0 328.0 102.0 356.0" fill="none" stroke="#334155" stroke-width="1.6" marker-end="url(#arrow)"/>
<rect x="112.1" y="318.5" width="85.39999999999999" height="19" rx="4" fill="#ffffff" fill-opacity="0.92"/>
<text x="154.8" y="332.5" text-anchor="middle" font-size="11" font-weight="500" fill="#334155"><tspan x="154.8" dy="0.0">2 · New split</tspan></text>
<path d="M450.0 461.0 C525.0 461.0 525.0 461.0 600.0 461.0" fill="none" stroke="#334155" stroke-width="1.6" marker-end="url(#arrow)"/>
<rect x="456.2" y="451.5" width="137.6" height="19" rx="4" fill="#ffffff" fill-opacity="0.92"/>
<text x="525.0" y="465.5" text-anchor="middle" font-size="11" font-weight="500" fill="#334155"><tspan x="525.0" dy="0.0">3 · Tap the split link</tspan></text>
<path d="M450.0 195.0 C525.0 195.0 525.0 195.0 600.0 195.0" fill="none" stroke="#334155" stroke-width="1.6" marker-end="url(#arrow)"/>
<rect x="473.6" y="185.5" width="102.8" height="19" rx="4" fill="#ffffff" fill-opacity="0.92"/>
<text x="525.0" y="199.5" text-anchor="middle" font-size="11" font-weight="500" fill="#334155"><tspan x="525.0" dy="0.0">4 · Archived (n)</tspan></text>
<path d="M666.0 300.0 C666.0 328.0 666.0 328.0 666.0 356.0" fill="none" stroke="#334155" stroke-width="1.6" marker-end="url(#arrow)"/>
<rect x="691.1" y="311.0" width="120.2" height="34" rx="4" fill="#ffffff" fill-opacity="0.92"/>
<text x="751.2" y="325.0" text-anchor="middle" font-size="11" font-weight="500" fill="#334155"><tspan x="751.2" dy="0.0">5 · Tap an archived</tspan><tspan x="751.2" dy="13.8">split</tspan></text>
<path d="M732.0 426.0 H768.0 V621.0 H733.0" fill="none" stroke="#334155" stroke-width="1.6" stroke-dasharray="5 4" marker-end="url(#arrow)"/>
<text x="808.0" y="625.0" text-anchor="start" font-size="11" font-weight="500" fill="#334155"><tspan x="808.0" dy="0.0">6 · More</tspan></text>
<path d="M732.0 496.0 H782.0 V705.0 H733.0" fill="none" stroke="#334155" stroke-width="1.6" stroke-dasharray="5 4" marker-end="url(#arrow)"/>
<text x="808.0" y="709.0" text-anchor="start" font-size="11" font-weight="500" fill="#334155"><tspan x="808.0" dy="0.0">6 · More</tspan><tspan x="808.0" dy="13.8">(archived)</tspan></text>
<path d="M666.0 734.0 C666.0 747.0 666.0 747.0 666.0 760.0" fill="none" stroke="#334155" stroke-width="1.6" stroke-dasharray="5 4" marker-end="url(#arrow)"/>
<rect x="679.6" y="737.5" width="114.39999999999999" height="19" rx="4" fill="#ffffff" fill-opacity="0.92"/>
<text x="736.8" y="751.5" text-anchor="middle" font-size="11" font-weight="500" fill="#334155"><tspan x="736.8" dy="0.0">7 · Delete forever</tspan></text>
<rect x="36.0" y="90.0" width="132" height="210" rx="14" fill="#f1f5f9" stroke="#94a3b8" stroke-width="2"/>
<rect x="46.0" y="100.0" width="112" height="6" rx="3" fill="#94a3b8" fill-opacity="0.25"/>
<text x="102.0" y="134.0" text-anchor="middle" font-size="14" font-weight="600" fill="#0f172a"><tspan x="102.0" dy="0.0">Home</tspan><tspan x="102.0" dy="17.5">(Quick access,</tspan><tspan x="102.0" dy="17.5">recent list)</tspan></text>
<rect x="318.0" y="356.0" width="132" height="210" rx="14" fill="#f1f5f9" stroke="#94a3b8" stroke-width="2"/>
<rect x="328.0" y="366.0" width="112" height="6" rx="3" fill="#94a3b8" fill-opacity="0.25"/>
<text x="384.0" y="400.0" text-anchor="middle" font-size="14" font-weight="600" fill="#0f172a"><tspan x="384.0" dy="0.0">Journal</tspan><tspan x="384.0" dy="17.5">(record detail)</tspan></text>
<rect x="318.0" y="90.0" width="132" height="210" rx="14" fill="#dbeafe" stroke="#1d4ed8" stroke-width="2"/>
<rect x="328.0" y="100.0" width="112" height="6" rx="3" fill="#1d4ed8" fill-opacity="0.25"/>
<text x="384.0" y="134.0" text-anchor="middle" font-size="14" font-weight="600" fill="#0f172a"><tspan x="384.0" dy="0.0">Shared costs</tspan><tspan x="384.0" dy="17.5">history</tspan></text>
<text x="384.0" y="288.0" text-anchor="middle" font-size="10" font-weight="700" fill="#1d4ed8">UPDATED</text>
<rect x="600.0" y="90.0" width="132" height="210" rx="14" fill="#dcfce7" stroke="#15803d" stroke-width="2"/>
<rect x="610.0" y="100.0" width="112" height="6" rx="3" fill="#15803d" fill-opacity="0.25"/>
<text x="666.0" y="134.0" text-anchor="middle" font-size="14" font-weight="600" fill="#0f172a"><tspan x="666.0" dy="0.0">Archived shared</tspan><tspan x="666.0" dy="17.5">costs</tspan></text>
<text x="666.0" y="288.0" text-anchor="middle" font-size="10" font-weight="700" fill="#15803d">NEW</text>
<rect x="36.0" y="356.0" width="132" height="210" rx="14" fill="#f1f5f9" stroke="#94a3b8" stroke-width="2"/>
<rect x="46.0" y="366.0" width="112" height="6" rx="3" fill="#94a3b8" fill-opacity="0.25"/>
<text x="102.0" y="400.0" text-anchor="middle" font-size="14" font-weight="600" fill="#0f172a"><tspan x="102.0" dy="0.0">Split input</tspan></text>
<rect x="600.0" y="356.0" width="132" height="210" rx="14" fill="#dbeafe" stroke="#1d4ed8" stroke-width="2"/>
<rect x="610.0" y="366.0" width="112" height="6" rx="3" fill="#1d4ed8" fill-opacity="0.25"/>
<text x="666.0" y="400.0" text-anchor="middle" font-size="14" font-weight="600" fill="#0f172a"><tspan x="666.0" dy="0.0">Split summary</tspan></text>
<text x="666.0" y="554.0" text-anchor="middle" font-size="10" font-weight="700" fill="#1d4ed8">UPDATED</text>
<rect x="600.0" y="592.0" width="132" height="58" rx="8" fill="#dbeafe" stroke="#1d4ed8" stroke-width="2"/>
<text x="666.0" y="607.0" text-anchor="middle" font-size="10" fill="#9a3412">SHEET</text>
<text x="666.0" y="624.0" text-anchor="middle" font-size="12" font-weight="600" fill="#0f172a"><tspan x="666.0" dy="0.0">Split actions</tspan></text>
<text x="666.0" y="638.0" text-anchor="middle" font-size="10" font-weight="700" fill="#1d4ed8">UPDATED</text>
<rect x="600.0" y="676.0" width="132" height="58" rx="8" fill="#dcfce7" stroke="#15803d" stroke-width="2"/>
<text x="666.0" y="691.0" text-anchor="middle" font-size="10" fill="#9a3412">SHEET</text>
<text x="666.0" y="708.0" text-anchor="middle" font-size="12" font-weight="600" fill="#0f172a"><tspan x="666.0" dy="0.0">Archived actions</tspan></text>
<text x="666.0" y="722.0" text-anchor="middle" font-size="10" font-weight="700" fill="#15803d">NEW</text>
<rect x="612.0" y="760.0" width="108" height="58" rx="8" fill="#dcfce7" stroke="#15803d" stroke-width="2"/>
<text x="666.0" y="775.0" text-anchor="middle" font-size="10" fill="#9a3412">DIALOG</text>
<text x="666.0" y="792.0" text-anchor="middle" font-size="12" font-weight="600" fill="#0f172a"><tspan x="666.0" dy="0.0">Delete forever?</tspan></text>
<text x="666.0" y="806.0" text-anchor="middle" font-size="10" font-weight="700" fill="#15803d">NEW</text>
</svg>
<!-- nav-graph:end -->

*Screens are tall rectangles, sheets and dialogs short ones below the screen that opens them; blue = updated, green = new, grey = unchanged context; dashed arrows open a sheet or dialog. Arrow numbers match the table rows. The drawing is generated into this document from the spec comment above with `python3 scripts/nav-graph.py --embed audit-stage-3-design.md`.*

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

**Final design (what will be built):**

| Element | Exact form in the final design |
|---------|--------------------------------|
| Summary card | New shared card · 16dp radius · card shadow · amount in the summary type style, currency symbol smaller · light and dark from the theme |
| Row | Existing list row · category tile left, name and note, amount right · pressed: ripple bounded to the row |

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
