# 28 — Toast messages (cross-screen)

> From REQ-UI-5, option A; technical design TD-UI-5. **Draft** until the design is approved: images and `## Annotations` are added in stage 4, baselines in stage 5.
> Canvas: "Pro Expense — Toast messages (REQ-UI-5)".

**Purpose:** one short message after an action, with one look on every screen.

## States

| State | Shows when | Requirement | Implementation |
|---|---|---|---|
| Expense saved | an expense is saved; "Expense saved · $12.40 · Food" | R2, R4 | — not built yet |
| Largest amount, long category | text wraps, amount stays whole | R4, R5 | — not built yet |
| Deleted with Undo | an entry is deleted | R2 | — not built yet |
| Archived with Undo | a split is archived | R2 | — not built yet |
| Done with an action | an expense is paid from the fund; Change | R2 | — not built yet |
| Problem | delete fails | R3 | — not built yet |
| Problem with an action | entries cannot be opened; Try again | R3 | — not built yet |
| Note | notifications are blocked | R3 | — not built yet |
| Above the keyboard | saving fails with the keyboard open | R10 | — not built yet |

## Layout

- Bar as wide as the screen content, 20dp side margins, at least 52dp tall, radius 16, 16dp above the tab bar, pinned bar, keyboard or screen edge.
- Icon disc 28dp with a 16dp icon, 12dp from the start; 12dp to the text. Text 14sp semibold, 20sp line; amount and detail regular.
- Action 14sp bold at the end, 48dp target.

## Colours

| Role | Light | Dark |
|---|---|---|
| Bar · text | `#212121` · `#F5F5F5` | `#F2F6FB` · `#0D1622` |
| Amount and detail | `#D6D6D6` | `#4A5563` |
| Icon disc | white 12% | `#0D1622` 8% |
| Done | `#81C784` | `#2E7D32` |
| Removed, Note, action | `#4FC3F7` | `#0269A4` |
| Problem | `#E57373` | `#C62828` |

Lowest contrast: text and action 5.44:1, icon on its disc 3.69:1.

## Behaviour

- 3 s for Done without an action, 5 s otherwise; the phone's longer action time wins; holding pauses (R6).
- One toast in the app; a new one takes its place with its full time (R7).
- Rises and leaves the same way with its content; fades with reduced motion (R8). Swipe down or sideways puts it away (R9).
- Never over the PIN lock (R11). Announced once; a Problem is announced as one (R12).

## Components

`ProToast`, `ProToastHost`, `ProTextAction`, `ProIcon` (Check, Trash, Archive, Warning, Info), `Modifier.proToastFloor()`.
