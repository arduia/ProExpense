# Stage 3: UI/UX design

> Requirement: <REQ-ID> · Approved design option: <A/B/C, canvas title — link given in the session, never committed>

*UI/UX Design Audit — the product design, for a non-technical reader: what the user sees and does,
the suggestions and alternatives considered. Stage 2 refined every screen of the approved option in
every state, light and dark; stage 4 then adds stress variants, component and content edge cases and
annotations before implementation, so they are not shown here. A change requested here is made in
stage 2 and presented again. "No UI/UX impact" when there is no design.*

## 1. Deviations from the approved sample

| # | Screen | Approved sample | Now | Why | Requirement affected? |
|---|--------|-----------------|-----|-----|-----------------------|

<"None" when the refinement stayed inside the approved direction.>

## 2. Screens — design, transitions and outcomes

*One block per new or updated screen: its mockups, then right beside them what the user can do there,
where it leads and what it changes — so each outcome is visible with the design it belongs to. An
empty, error or "no results" state shows only once the data for the current selection has settled as
empty.*

### <Screen> — new / updated

Entered from: <…> · On-screen back → <…> · System back → <…>

| Design (light · dark) | When it shows · what the user can do · what it affects |
|-----------------------|--------------------------------------------------------|
| **{State}** (case {C#})<br>![light](design/{screen}-{state}-light.png) ![dark](design/{screen}-{state}-dark.png) | <ul><li>**Shows when:** {condition}</li><li>**{Action} ({where})** → {goes to / becomes}; while it settles: {what stays on screen}; {motion · feedback}</li><li>**Affects:** {back stack · state kept or reset · other screens}</li><li>**Never shows:** {forbidden in-between state}</li><li>**Undo:** {how, or "not reversible"}</li></ul> |

*One row per state of this screen.*

**Inert areas:** <…> · **Accidental-action check:** <…> · **Non-gesture alternative:** <…>

*Next screen block.*

## 3. Navigation overview

Root rule: tab → Home → exit. PIN lock: <what covers what>. <Anything that spans several screens and
does not belong to one block, or "Nothing beyond the screen blocks above.">

## 4. Suggestions and alternatives

*Design choices that were open, the alternatives, and what the agent suggests — in product terms.*

| # | Choice | Alternatives | Suggested | Why (for the user) |
|---|--------|--------------|-----------|--------------------|

## 5. Design-system delta · Auditor verdict · Design open questions

<New or changed components and tokens, or "none". `compose-product-auditor` (planning) findings on the mockups and what was done, or "clean". Open questions with proposed defaults. Full report: `design/design-report.md`.>

# Decision requested — stage 3

*One decision covers both pages: the Technical Solution Audit and this UI/UX Design Audit.*

☐ **Approve the technical solution and the UI/UX design**  ☐ **Approve a different option:** <…>  ☐ **Changes requested** — on the Technical Solution Audit, the UI/UX Design Audit, or both
