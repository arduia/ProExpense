# REQ-NAV-1 — Consistent back control and back navigation

> **Service:** `app` (shell) + shared design system · **Screens:** every pushed sub-screen and overlay · **Priority:** 🔴 Must
> **Status:** ✅ Approved  *(→ ✅ Approved → ✅ Implemented)*

## Summary

Every pushed screen shows the same back control in the same place, and back — the on-screen control
and the system back gesture/button alike — always returns one level up: nested screen → its parent
screen → the main tab → Home → exit. Today the back control is drawn at slightly different offsets,
and system back is wired on only a few overlays, so it can skip a level or leave the app.

## Scope

**In scope**
- The shared flat header's back control (`ProFlatHeader`) and the call sites that position it.
- System back for every overlay and nested step opened from a main tab (Reports, Debt, Split,
  Categories, Add expense, Home budget, PIN setup, More sub-screens, Journal/Budget detail).
- Back from a non-Home main tab.

**Out of scope**
- PIN entry (no back by design, US-AUTH-4) and onboarding steps.
- Predictive-back animation polish — owned by a later motion pass.
- Redesigning the header (title/eyebrow/trailing slot stay as is).

## Current behaviour

- `ProFlatHeader` wraps the 48dp tile in `minimumInteractiveComponentSize()`; call sites pad it
  with `screenPadding` (22dp) except `EventDetailScreen` (`space12`, 12dp) — the back tile sits 10dp
  further left than on every other pushed screen. `NotificationsScreen` uses `roundBackButton` (circle)
  while all others use the rounded tile. Other back controls (`ProTopBar` chevron, `DetailFieldCard`,
  onboarding, catalog) are separate implementations.
- `BackHandler` exists only in `NotificationsScreen`, `JournalFlow` (row selected), `JournalListScreen`
  (search), `SharedCostsFlow`, `UiCatalogScreen`. No `BackHandler` was found for the Reports, Debt,
  Categories, Add-expense, Home-budget and PIN-setup overlays, the More sub-steps
  (`MoreFlow`, `step = Hub`), or a non-Home tab (`ExpenseApp` overlays are boolean flags). Device
  behaviour not yet observed — to confirm in stage 6.

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | The system shall draw the back control of every pushed screen at the same position: tile left edge 24dp from the screen edge (header inset, canvas `VBHeader flat`), same size (48dp target), same shape, vertically centred on the title block. |
| R2 | The system shall provide the back control from one shared component; screens shall not draw their own back control. |
| R3 | The system shall treat system back exactly as the on-screen back control on every screen that shows one. |
| R4 | The system shall return from a nested step (e.g. More sub-screen, Debt/Split detail, Journal detail) to its parent step, not to Home or out of the app. |
| R5 | The system shall return from an overlay opened on a main tab to that tab with its prior state intact. |
| R6 | The system shall return from Budget, Journal and More to Home on system back, and exit the app only from Home with no overlay open. |
| R7 | The system shall keep the PIN-entry screen free of back navigation. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Open any pushed screen from the list in Scope | Back tile left edge = 24dp from the screen edge, same size/shape as the others | R1, R2 |
| C2 | More → Language → system back | Returns to More hub, not Home | R3, R4 |
| C3 | Journal tab → row detail → back (control or system) | Returns to the Journal list, then to Home on the second back | R4, R6 |
| C4 | Home → Reports → system back | Returns to Home, scroll/state intact | R3, R5 |
| C5 | Budget tab → system back | Returns to Home; second system back exits | R6 |
| C6 | Deep-linked Debt/Split detail → back | Returns to its origin (Journal or Home) — unchanged | R4, R5 |
| C7 | Locked app (PIN entry) → system back | No navigation; app exits as today | R7 |

## Non-functional constraints

- Back target ≥48dp; content description "Back" (or the destination label where one is set).
- No new dependency in this requirement; the navigation model chosen is a stage 3 decision.

## Required verification

- Unit/UI tests per case C2–C7 (system back dispatch) in `app`.
- Roborazzi baselines for the shared header, plus a Compose layout-bounds test asserting equal back-tile offsets across the pushed screens (R1).
- `compose-product-auditor` post-implementation pass; canvas render-and-compare of the flat header (Step 3.1).
- Device check of C2–C5 on an emulator.

## Impact

- **Screens:** 03 Home, 13 More + sub-screens, 09 Debt, 10 Split, 16 Notifications, Reports, Categories, Journal detail, Event detail, PIN setup/recovery · **Modules:** `shared`, `app`, `feature:*` (header call sites)
- **Other requirements:** REQ-HOME-1 R2 (Notifications back) stays valid; US-AUTH-4 (no back from PIN entry).
- **Design:** needed — see stage 1 sample · approved option: _filled on approval_
- **Stage 3 (technical design):** needed — navigation model for overlays touches `ExpenseApp` and every feature flow (behaviour shared across screens).

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| Round Notifications back (spec 16) is an exception, not the norm; R1 unifies it to the tile unless the requester keeps it | `design-system-spec/screens/16-notifications.md`, `ProFlatHeader.roundBackButton` |
| Back from non-Home tab goes to Home before exit | Android convention; `JournalFlow.BackHandler` already returns to Home |
| Symptoms seen by the requester match the as-is gaps above | code read only, not reproduced on device |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Keep the round Notifications back button? | No — one shape everywhere (R1) |
| Which concrete screens misbehave on back today? | Fix all per R3–R6; requester may list specifics |
