# Audit — Stage 3: Technical solution and mockup review

> Run: refactor/screen-refinements · Requirements: REQ-NAV-1, REQ-UI-1 · Technical design: `docs/technical_designs/app-shell/TD-NAV-1.md` · Review: full · Approved option: single sample (before → after), canvas *Hi-Fi Variant - Blue Banking*

# Part A — Technical solution (for approval)

## 1. Requirement → solution

One shared flat header (canvas geometry, owns its insets and the system-back handler), two shared row surfaces, and an ordered back chain (sheet, step, overlay, tab, Home, exit). UI layer only; no data or contract change.

## 2. Options and recommendation

| Criterion | A. Header owns back + per-flow handlers | B. Navigation 3 / back stack | C. Per-screen handlers |
|---|---|---|---|
| Architecture fit | ok | rewrite | ok |
| iOS compatibility | untouched | untouched | untouched |
| Product principles | ok | ok | ok |
| Blast radius | header + 14 call sites + 5 flows | whole app | 28 screens |
| Risk and reversibility | low | high | medium |
| Testability | good | good | per screen |
| Effort and size | medium | large, new dependency | medium |

**Recommended:** A. **Rejected:** B (dependency and rewrite for a fix), C (repeats today's drift).

## 3. Planned technical design

`ProFlatHeader`: 36dp tile, 24dp inset, bottom rule, `systemBack` handler, built-in 48dp touch target. `ExpenseApp` tab handler before the tab content. Handlers in `MoreFlow` and `QuickLogFlow`. Full detail in the TD.

## 4. Class relationships

See `TD-NAV-1.md` (class diagram: `ProFlatHeader`, `Dimensions`, `Shapes`, row surfaces, `ExpenseApp`, `MoreFlow`, `QuickLogFlow`).

## 5. Database schema

**No schema change:** UI and navigation only.

## 6. Engineering trade-offs

Handler in the header vs per screen; built-in touch target vs `minimumInteractiveComponentSize`; new `headerPadding` token vs changing `screenPadding`; tab back in `ExpenseApp`; shared row surfaces. Table in the TD.

## 7. Impact and side effects

28 header call sites (seven pad header with content), `NotificationsScreen` (round button gone), flows with own handlers (Split, Journal), all header-screen Roborazzi baselines. Caller-search evidence is in the TD's impact table.

## 8. Build plan · Test plan

Five ordered steps (tokens and header, row surfaces, call sites, back handlers, tests and re-record). Every Required-verification item maps to a test in the TD.

## 9. Risks · Assumptions · Open questions

- **Security (for your decision):** the Reports, Debt, Split, Categories and Add-expense overlays are not behind the PIN lock today. Back handlers don't change that. Do you want a separate fix?
- Risk: the built-in touch target may not extend as assumed; a UI test catches it, with a fallback.
- Assumption: header 24dp, content padding unchanged (canvas differs per layer).

| Question | Proposed default |
|----------|------------------|
| Lock-gate the overlays? | separate fix, not in this PR |
| Move `ProTopBar` and `DetailFieldCard` back controls onto the header? | no |

# Part B — Mockup design (for approval)

**Deviations from the approved sample:** none.

Target render of the canvas flat header, light and dark (geometry exact; type falls back because Google Fonts is blocked here):

| Light | Dark |
|-------|------|
| ![](design/canvas-flat-header-light.png) | ![](design/canvas-flat-header-dark.png) |

States: the header has no empty, loading or error states; rows keep each screen's own states. Design-system delta: tokens `backTileSize` 36dp, `headerPadding` 24dp, header vertical paddings, shape `tileSmall`; `roundBackButton` removed. Auditor verdict: planning pass ran; six advisory flags, all folded into the TD (`design/design-report.md`). Open questions: see the report.

# Decision requested

Approve the technical solution (option A) and the mockups, or request changes. Also say whether to lock-gate the overlays separately.
