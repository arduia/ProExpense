# 16 · Notifications

**Flow:** Home → Notifications (REQ-HOME-1) · **Entry:** Home header bell · **Exit:** back → Home
**Purpose:** A local, read-only list of in-app notifications. Nothing produces notifications in the MVP, so real users see the empty state; the populated state is defined so a future producer needs no redesign.

> Design canvas: "Pro Expense — Notifications screen (REQ-HOME-1)" (artboards: empty/populated × light/dark; link held by its owner, not committed — public repo).

---

## States

### Empty (C3) — the state every MVP user sees

| Light | Dark |
|---|---|
| ![Empty · light](../screenshots/screens/notifications-empty-light.png) | ![Empty · dark](../screenshots/screens/notifications-empty-dark.png) |

### Populated (C4)

| Light | Dark |
|---|---|
| ![Populated · light](../screenshots/screens/notifications-populated-light.png) | ![Populated · dark](../screenshots/screens/notifications-populated-dark.png) |

## Behavior & interactions

- Opened by tapping the Home header bell (R1). Single-top: a rapid double tap never stacks two copies (R2).
- Back control (shared 44dp tile, ≥48dp target, label "Back to Home"; REQ-UI-1) and system back return to Home with its prior state intact (R2). Bottom nav is hidden, as on other pushed screens.
- Header: `ProFlatHeader` — mono eyebrow "Home", title "Notifications" (R3).
- Empty: tinted 96dp bell disc, title "No notifications yet", one line "Anything that needs your attention will show up here." No button (R4).
- Populated: day-grouped lazy list, newest first (R5). Row = 38dp tinted bell tile · title (≤ 2 lines) · optional body (≤ 3 lines) · mono timestamp. Rows are display-only: no chevron, no ripple, no pressed state.
- No network, no analytics (R6). No unread dot on the bell (post-MVP).

## Component composition · M3 mapping

| Component | Role | Compose |
|---|---|---|
| Sub-screen header | Back + eyebrow + title | `ProFlatHeader` |
| Empty state | Disc + title + line | `EmptyStateContent`-style column (new disc variant; reuse before adding) |
| Day header | "Today" / "Yesterday" | `DayHeader` (without running total) |
| Notification row | Tile · text · time | custom `Row` in `LazyColumn`, stable keys |
| List card | Grouped surface | existing card surface, `line` border |

## Tokens applied

Colors `paper`, `card`, `ink`, `ink3`, `muted`, `line`, `line2`, `primary`, `primaryTint`. Type: title Prompt 17/600; day head Prompt 15/600; row title Manrope 14/600; body Manrope 12.5; eyebrow and timestamp Geist Mono 10.5. Radii: card 16, tile 11. Row body uses `bodyCompact` (Manrope 12.5/1.4), added for this screen; day headers sit flush with the card edge (`DayHeader(horizontalInset = 0.dp)`).

## Edge & error states

Long title/body truncate with an ellipsis (shown in Populated). A single-item list renders one card. Timestamps are locale-aware (24h shown in the canvas as sample data). Text scales to 200% without clipping.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| Sample row copy is placeholder data for previews and tests, not product copy | REQ-HOME-1 |
| Empty-state line makes no promise of a specific feature | auditor finding 2 |
| Canvas is built from `tokens.md` (no design-system artifact exists in the account) | `design-system-spec/tokens.md` |
| The header is the shared `ProFlatHeader`: the common 44dp rounded back tile (REQ-UI-1, decided 2026-12; the round button in the PNGs is superseded). Eyebrow case and title size follow the shared header (mixed-case eyebrow, 22sp title), not the PNGs' uppercase eyebrow and 17sp title | `design-system-spec/screens/README.md`, design-spec-to-compose audit |
