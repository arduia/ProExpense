# Audit — Stage 2: Screen design

> Run: refactor/v2-refinement · Requirement: REQ-HOME-1 · Canvas: "Pro Expense — Notifications screen (REQ-HOME-1)"

## 1. Requirement → screens

| Requirement / case | Screen | State |
|--------------------|--------|-------|
| R1, C1 (bell opens screen), R3 | 16 Notifications (new) | header + title |
| R2, C2 (back returns, Home intact) | 03 Home (unchanged) → 16 | navigation |
| R4, C3 (no items) | 16 Notifications | Empty |
| R5, C4 (items, newest first) | 16 Notifications | Populated |
| R6, C5 (offline), C6 (screen reader) | 16 Notifications | all states (no network; labels) |

## 2. Change summary

| Screen | Created / Updated / Affected | Before → after |
|--------|------------------------------|----------------|
| 16 Notifications | Created | does not exist → empty + populated, light + dark |
| 03 Home | Affected | bell does nothing → bell opens 16 (no visual change) |

## 3. The screen designs

### Notifications — Empty (shows C3)

| Light | Dark |
|-------|------|
| ![light](design/notifications-empty-light.png) | ![dark](design/notifications-empty-dark.png) |

### Notifications — Populated (shows C4; sample data)

| Light | Dark |
|-------|------|
| ![light](design/notifications-populated-light.png) | ![dark](design/notifications-populated-dark.png) |

Populated shows two day groups, a short row, a title that truncates at two lines, a body-less row and a body that truncates at three lines.

**Navigation:** Home bell → Notifications (push, `ProNavTransitions` forward slide, honouring reduce-motion). Back control or system back → Home, state intact. Bottom nav hidden.

## 4. Canvas

"Pro Expense — Notifications screen (REQ-HOME-1)" (link shared in the session) — four artboards (390×844). Comments there count as change requests.

## 5. Design-system delta

None. Reuses `ProFlatHeader`, `DayHeader`, card surface and existing tokens. One possible small addition: an empty-state variant with a tinted icon disc (today's `EmptyStateContent` uses an illustration) — stage 3 decides whether to extend that component or compose the disc locally.

## 6. Auditor verdict (`compose-product-auditor`, planning mode)

0 blockers · 1 high · 4 medium · 2 low — all folded into the design; full table in `auditor-stage-2.md`. Tooling caveat: the `Skill` tool loaded the stale `.claude` copy of the auditor (single-mode); planning-mode semantics were applied from AGENTS.md Step 3 and the `.agents` copy.

## 7. Assumptions & sources · Open questions

| Assumption | Source |
|------------|--------|
| Canvas built from `tokens.md`; no Blue Banking `variant-blue-*.jsx` counterpart exists for this screen, so Step 3.1's render-and-compare will compare Roborazzi against these artboards | `design-system-spec/tokens.md`, AGENTS.md Step 3.1 |
| Sample row copy is placeholder, not product copy | REQ-HOME-1 |
| Header reuses the flat sub-screen header with eyebrow "Home" | `FlatHeader.kt`, Debt deep-link pattern |
| Design files were also copied into `design-system-spec/` ahead of approval (spec `16-notifications.md`, 4 PNGs, index row); revert them if the design changes | stage 2 "After approval" |

| Question | Proposed default |
|----------|------------------|
| Is the empty-state line "Anything that needs your attention will show up here." acceptable given nothing produces notifications yet? | Keep; it names no feature. Alternative: title only. |
| Show sample timestamps as 24h (as drawn) or follow the device's 12/24h setting? | Follow the device setting in implementation. |

## 8. Implementation notes for stage 3

- New `app` destination and ViewModel; single-top navigation from the bell (guards the double-tap defect).
- Decide whether items come from a repository contract (`core:data`) or a plain UI model fed by a fake in previews/tests; proposed: no contract in this change.
- `LazyColumn` with stable keys; Roborazzi per state; `@Preview` per state in the same file.
- Home needs `onNotificationsClick` wired where `HomeScreen` is hosted.

## 9. Decision requested

☐ **Approve**  ☐ **Changes requested** — comment on the canvas or reply here.
