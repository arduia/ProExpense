# Stage 3: UI/UX design

> Requirement: <REQ-ID> · Approved design option: <A/B/C, canvas title — link given in the session, never committed>

*UI/UX Design Audit — the product design, for a non-technical reader: first the screen navigation graph, then what the user sees and does,
the suggestions and alternatives considered. Stage 2 refined every screen of the approved option in
every state, light and dark; stage 4 then adds stress variants, component and content edge cases and
annotations before implementation, so they are not shown here. A change requested here is made in
stage 2 and presented again. "No UI/UX impact" when there is no design.*

## 1. Screen navigation graph

*Where the new or updated screens (and dialogs, sheets) sit in the app: who opens them and where they
lead — read before the designs, so every design below is seen in its place. Drawn from the real
navigation code (`ExpenseApp.kt`, the feature `*Flow.kt` files) and the screen specs, never from
memory. Scope: every screen, dialog and sheet this change creates, updates or removes, plus the screens
**one step away** that open it or that it opens (entry points, destinations, the PIN lock). Not the
whole app. "No navigation impact" when no screen is added or reached differently.*

```mermaid
flowchart LR
    classDef changed fill:#dbeafe,stroke:#1d4ed8,stroke-width:2px,color:#0f172a
    classDef newer fill:#dcfce7,stroke:#15803d,stroke-width:2px,color:#0f172a
    classDef context fill:#f1f5f9,stroke:#94a3b8,color:#475569
    classDef overlay fill:#fff7ed,stroke:#c2410c,color:#0f172a

    Entry["{Entry screen}"]:::context -->|"{trigger}"| Screen["{Screen} — updated"]:::changed
    Screen -->|"{trigger}"| NewScreen["{New screen} — new"]:::newer
    Screen -.->|"{trigger}"| Sheet(["{Sheet or dialog}"]):::overlay
    NewScreen -->|"back"| Screen
```

*Legend — blue: updated screen · green: new screen · grey: unchanged screen shown for context · orange,
rounded: sheet or dialog · solid arrow: opens a screen · dotted arrow: opens a sheet or dialog.
Mark a removed screen with `— removed` and a dashed grey outline. Draw back arrows only where back does
not simply return to the opener.*

| # | From | Trigger | To | Kind | Back / dismiss goes to | Changed here |
|---|------|---------|----|------|------------------------|--------------|

*One row per arrow in the graph: kind is screen, sheet, dialog or deep link; "Changed here" says whether
the arrow is new, rerouted, removed or unchanged. Then one line each on: **Root rule** (tab → Home →
exit) · **PIN lock** (what covers what) · **Deep links / entry points** that reach these screens from
outside the normal flow.*

## 2. Deviations from the approved sample

| # | Screen | Approved sample | Now | Why | Requirement affected? |
|---|--------|-----------------|-----|-----|-----------------------|

<"None" when the refinement stayed inside the approved direction.>

## 3. Screens — design, transitions and outcomes

*One block per new or updated screen: its mockups, then right beside them what the user can do there,
where it leads and what it changes — so each outcome is visible with the design it belongs to. An
empty, error or "no results" state shows only once the data for the current selection has settled as
empty.*

### <Screen> — new / updated

Entered from: <graph row #…> · On-screen back → <…> · System back → <…>

| Design (light · dark) | When it shows · what the user can do · what it affects |
|-----------------------|--------------------------------------------------------|
| **{State}** (case {C#})<br>![light](design/{screen}-{state}-light.png) ![dark](design/{screen}-{state}-dark.png) | <ul><li>**Shows when:** {condition}</li><li>**{Action} ({where})** → {goes to / becomes}; while it settles: {what stays on screen}; {motion · feedback}</li><li>**Affects:** {back stack · state kept or reset · other screens}</li><li>**Never shows:** {forbidden in-between state}</li><li>**Undo:** {how, or "not reversible"}</li></ul> |

*One row per state of this screen.*

**Inert areas:** <…> · **Accidental-action check:** <…> · **Non-gesture alternative:** <…>

*Next screen block.*

## 4. Navigation notes

<Anything that spans several screens and does not belong to one block or to the graph above, or "Nothing beyond the graph and the screen blocks.">

## 5. Suggestions and alternatives

*Design choices that were open, the alternatives, and what the agent suggests — in product terms.*

| # | Choice | Alternatives | Suggested | Why (for the user) |
|---|--------|--------------|-----------|--------------------|

## 6. Design-system delta · Auditor verdict · Design open questions

<New or changed components and tokens, or "none". `compose-product-auditor` (planning) findings on the mockups and what was done, or "clean". Open questions with proposed defaults. Full report: `design/design-report.md`.>

# Decision requested — stage 3

*One decision covers both pages: the Technical Solution Audit and this UI/UX Design Audit.*

☐ **Approve the technical solution and the UI/UX design**  ☐ **Approve a different option:** <…>  ☐ **Changes requested** — on the Technical Solution Audit, the UI/UX Design Audit, or both
