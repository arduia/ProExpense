# REQ-UI-1 — Common components share one alignment

> **Service:** `app` (shell) + shared design system · **Screens:** every screen using the components below · **Priority:** 🔴 Must
> **Status:** ✅ Approved  *(→ ✅ Approved → ✅ Implemented)*

## Summary

Common building blocks — the screen headers (including the back control), list/option rows, card
insets, section headers and banners — must sit at the same insets on every screen, taken from one
shared component and theme tokens, not re-padded per screen. Companion to REQ-NAV-1, which covers
back navigation; the back control's own position is R1 there.

## Scope

**In scope**
- Header family: `ProFlatHeader`, `ProGradientHeader`, `TintHeader`, `ProfileStepHeader`, `ProTopBar`, `PickerScreenShell` header.
- Row and card components: option/settings rows, list rows, `SectionHeader`, `NoticeBanner`, `EmptyState`, detail field cards.
- Call sites that override the shared insets with their own padding.

**Out of scope**
- New visual styles or colour/type changes — owned by the Blue Banking canvas and `tokens.md`.
- Back navigation behaviour — REQ-NAV-1.

## Current behaviour

Read from code only (not yet compared on rendered screens):
- Screen-level horizontal inset is `screenPadding` (22dp) in 77 places, but `EventDetailScreen` header uses `space12`, and the `JournalListScreen` search area uses `space12`.
- Similar rows use different insets: option/settings rows `space14` (More Language/Theme, Debt/Event/Category sheets, PIN setup), list rows `space16` (Debt list/detail, Event detail, Journal detail, Split rows, catalog), `PickerScreenShell` footer `space18`, Home cards `space18`.
- Vertical rhythm differs across the header family: flat header `space14`, gradient header top `space16`, tint header top `space14`, `ProTopBar` `space8`.
- Against the canvas (`VBHeader flat`): the back tile is drawn 48dp instead of 36dp, header inset is 22dp instead of 24px, and the 1px bottom rule is missing. The canvas's own row paddings vary (14/16, 13/16, 12/14), so no single row inset exists yet.
- Several composables use literal `16.dp` instead of tokens (`EmptyState`, `NoticeBanner` previews).

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | The system shall inset every screen header's leading edge by `screenPadding` and use one shared vertical header padding per header type. |
| R1a | The system shall draw the back tile 44dp square (touch target 48dp; the user chose 8dp larger than the canvas 36dp) with the canvas radius, and the flat header's 1px bottom rule, as in the canvas `VBHeader flat`. |
| R2 | The system shall inset equivalent rows (option rows, list rows) by one shared horizontal and vertical value per row type, set by the component, not the call site. |
| R3 | The system shall let a call site change a shared component's inset only through a named parameter; ad-hoc `padding` that moves a header or row off the shared inset shall be removed. |
| R4 | The system shall define each inset as a theme token (`Dimensions.kt`); components shall use no literal `dp` for these insets. |
| R5 | The system shall keep every existing screen's content, order and behaviour unchanged. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Open Event detail, Debt detail, Reports, a More sub-screen | Header leading edge at the same x on all four | R1 |
| C2 | Compare an option row in More Language, Debt add sheet and PIN setup | Same row insets | R2 |
| C3 | Compare a list row in Debt list, Journal detail and Split | Same row insets | R2 |
| C4 | Search for literal `dp` insets in `ui/design` | None for header/row insets | R4 |
| C5 | Run all existing Roborazzi tests | Only intended baselines change, no content change | R5 |

## Non-functional constraints

- Touch targets stay ≥48dp; rows keep their current minimum height.
- Text scales (font scale 1.3) must not clip or misalign the shared insets.

## Required verification

- Compose layout-bounds tests on leading-edge x and row insets across the compared screens (pattern: `JournalListScreenTest.chips_shareOneHeight`).
- Roborazzi re-recorded for touched components; each changed baseline checked at pixel level for sibling consistency.
- Canvas render-and-compare of the header and row components (Step 3.1) — canvas read via design-sync.
- `compose-product-auditor` post-implementation pass; `verifyAll`.

## Impact

- **Screens:** most pushed screens and sheets · **Modules:** `shared`, `app`, all `feature:*` UI
- **Other requirements:** REQ-NAV-1 (back control position, R1 there is satisfied by R1 here); design spec `tokens.md` if tokens are added.
- **Design:** needed — before/after per component · approved option: _filled on approval_
- **Stage 3 (technical design):** needed — shared component contracts change for many callers.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| The right inset per component is the one the canvas draws; where the code values differ (12/14/16/18) the canvas decides | AGENTS.md Step 3.1, `design-system-spec/screens/README.md` |
| 22dp `screenPadding` is the screen edge inset | `Dimensions.kt` |
| The component list above is the starting inventory; stage 2 measures each rendered | grep of `ui/design` and call sites |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Which other components do you see misaligned? | Cover the inventory above first, add yours |
| Row inset: canvas mixes 14/16 | One value per row type: option rows 14, list rows 16 |
