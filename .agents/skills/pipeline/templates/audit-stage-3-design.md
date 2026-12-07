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

## 2. Mockups — every screen and state

### <Screen> — <state> (shows case <C#>)

| Light | Dark |
|-------|------|
| ![light](design/<screen>-<state>-light.png) | ![dark](design/<screen>-<state>-dark.png) |

## 3. Navigation and screen transitions

*Every new or updated screen: where it is entered from and where back goes, then each meaningful
transition and what it affects.*

| Screen | New / updated | Entered from | On-screen back → | System back → |
|--------|---------------|--------------|------------------|---------------|

| Transition (from → to) | Trigger | Motion | What it affects (back stack · state kept or reset · other screens) |
|------------------------|---------|--------|--------------------------------------------------------------------|

Root rule: tab → Home → exit. PIN lock: <what covers what>.

## 4. States and what the user sees

*Every state of the changed screens with when it shows, and every change the user triggers with what
is on screen while it settles. An empty, error or "no results" state shows only once the data for the
current selection has settled as empty.*

| Screen | State | Shows when |
|--------|-------|------------|

| User action | Before | While it settles | After | Must never show |
|-------------|--------|------------------|-------|-----------------|

## 5. UX description

*Goal and entry points; every action (where, what happens, feedback, reversible); inert areas that
must not react; touch targets; non-gesture alternatives; back and exit; the accidental-action check.*

| Action | Where | What happens | Feedback | Reversible? |
|--------|-------|--------------|----------|-------------|

**Inert areas:** <…> · **Accidental-action check:** <…>

## 6. Suggestions and alternatives

*Design choices that were open, the alternatives, and what the agent suggests — in product terms.*

| # | Choice | Alternatives | Suggested | Why (for the user) |
|---|--------|--------------|-----------|--------------------|

## 7. Design-system delta · Auditor verdict · Design open questions

<New or changed components and tokens, or "none". `compose-product-auditor` (planning) findings on the mockups and what was done, or "clean". Open questions with proposed defaults. Full report: `design/design-report.md`.>

# Decision requested — stage 3

*One decision covers both pages: the Technical Solution Audit and this UI/UX Design Audit.*

☐ **Approve the technical solution and the UI/UX design**  ☐ **Approve a different option:** <…>  ☐ **Changes requested** — on the Technical Solution Audit, the UI/UX Design Audit, or both
