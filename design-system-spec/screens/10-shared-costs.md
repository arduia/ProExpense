# 10 · Shared Costs

**Flow:** Bill splitting  
**Purpose:** Instant bill splitter — total + people + optional names → per-person share. No group setup.

---

## States

### Input · equal

![Input · equal](../screenshots/screens/shared-input.png)

### Split summary

![Split summary](../screenshots/screens/shared-summary.png)

### History

![History](../screenshots/screens/shared-history.png)

### Edit person (sheet)

_No PNG yet — added with the Flow 08 v2 handoff (`design_handoff_shared_costs/`, JSX-only reference,
`EditPersonSheetV4`). Screen fidelity for this state is verified against the JSX/README description,
not a pixel-matched capture — flagged as the one state without a screenshot gate._

Bottom sheet reached from either edit-icon button on Input (the per-person-card header button, or
each row's own button). Shows a compact roster of every person (avatar/name/amount, active person
highlighted, others checked), a combined name + amount row for the active person, and a
Done/Next footer.

## Behavior & interactions

- Enter total (large, prefixed with the home currency symbol, decimal keypad), people count via stepper (min 2, max 20).
- Per-person rows are **read-only** (avatar, name, amount) with a small edit-icon button — tapping
  it (row or the per-person-card header) opens the **Edit person** sheet scoped to that participant.
  Renaming and (in Custom mode) share editing happen there, not inline.
- In the Edit person sheet: the name field is a real text input (system IME); the amount field is
  editable only in Custom mode, driven by an on-screen keypad (matching the Add Expense pattern)
  rather than the system IME. The first keystroke after opening the amount field overwrites the
  pre-filled value outright rather than appending onto it. Equal-mode amounts show locked with a
  lock icon (computed, not entered). Roster rows are tap targets to jump between people without
  closing the sheet. "Done" closes the sheet without navigating; "Next" advances to the next person,
  or to Split summary after the last one.
- Split mode Equal (default) or Custom — per-person shares update live. Custom shares are **never
  auto-rebalanced**: they need not sum to the total, and editing one share never adjusts the others.
  The total remains the stored source of truth. The per-person-card header shows "Matches total" or
  "vs $X total" in Custom mode as a live hint.
- Split summary sub-screen shows per-person amounts; Back persists all values.
- **Deep-link back navigation (new):** opened via a Split row tap in Journal or Home's Recents
  list → Summary's back button returns in one tap straight to that origin ("Journals" / "Home"
  label), skipping the History list. Opened via History (tap a row) → unchanged, back label reads
  "History" and returns there. Opened from a fresh Input flow (Save not yet tapped) → unchanged,
  back label reads "Split" and returns to Input.
- **Home quick-access "Split" tile (new):** opens directly on the Input (amount-entry) screen
  instead of History — back from there returns straight to Home, skipping History entirely.
- Save stores the TOTAL as a linked expense record — saved splits **do appear in Journal and Reports** (one `FinanceRecord` per split, upserted alongside the split itself).
- History: tap to view full split; swipe-left to delete (confirm) — deleting a split also removes its linked Journal record atomically. Editing a split updates its linked record in place.
- **Viewing a saved split** (History → tap a row) shows the read-only Summary screen with a
  top-bar **More** action opening an actions sheet: **Edit** (routes back into the input screen
  in edit mode, saving applies in place), **Archive** (confirm dialog; hides the split from the
  active History list only — its linked Journal/Reports record is untouched; restored from the
  Archived view, see "Archived splits" below), **Delete** (same confirm-then-remove-atomically behavior as the History
  swipe gesture, now also reachable from the detail view).

## Component composition · M3 mapping

| Component | Role | Compose / M3 |
|---|---|---|
| Total amount input | Large prominent figure | `custom + Inter Text` |
| People stepper | −/+ count, min 2 / max 20 | `custom Row + IconButtons` |
| Split-mode toggle | Equal / Custom | `SegmentedButton` |
| Per-person rows | Read-only share list + edit-icon button | `custom Row` |
| Edit person sheet | Name + amount editor for one participant | `ProBottomSheetHost` |
| People roster (in sheet) | Jump between participants | `custom Column` |
| History list | Past splits | `LazyColumn + SwipeToDismiss` |
| Button (primary) | Save split | `Button` |

## Tokens applied

**Type**

- Total / per-person — Inter 40–64sp
- Eyebrow — Geist Mono 11sp upper
- names — Manrope 14sp

**Color**

- per-person figure = clay #039BE5
- stepper disabled glyph = muted2 #BDBDBD

**Shape · spacing**

- stepper hit target ≥ 44dp
- row pad 12dp

## Edge cases & error states

### $0 total

![$0 total](../screenshots/screens/edge-shared-zero.png)

Total $0 → Save disabled + “Total amount must be greater than $0.”

### Max 20 + custom

![Max 20 + custom](../screenshots/screens/edge-shared-limits.png)

At count = 20 the + button is disabled & greyed (no error). At min 2 the − button is disabled. Custom split lets each share be edited (incl. $0).

---

## Foundations (shared reference)

Applies to every screen. Full source: [`../tokens.md`](../tokens.md) · component specs in [`../components/`](../components/).

### Type — three families, one job each

| Role | Family | Size / Line | Tracking | Weight |
|---|---|---|---|---|
| Display amount | Inter | 64 / 64 | -0.025em | Regular |
| Card amount | Inter | 40 / 40 | -0.02em | Regular |
| Hero greeting | Inter | 30 / 32 | -0.015em | Regular |
| Sheet title | Inter | 22 / 24 | -0.01em | Regular |
| Section / day head | Inter | 18 / 20 | -0.01em | Regular |
| Screen header / app-bar | Inter | 17 / 20 | 0 | Regular |
| Body / emphasis / button | Manrope | 14 / 1.4 | 0 / -0.005em | 400–600 |
| Caption | Manrope | 11.5 / 1.4 | 0 | 400–500 |
| Eyebrow / label | Geist Mono | 11 / 1.3 | 0.10–0.12em (upper) | 500–600 |
| Timestamp / figures | Geist Mono | 11.5–12 | 0.04em | 400–500 |

> Amounts are **always Inter**. Compose: `PlatformTextStyle(includeFontPadding = false)` + `LineHeightStyle(Center, Both)` on every title/amount; Inter amount styles use **Regular only** via bundled variable font. The `$` glyph is ≈0.47× the figure in `clay`; decimals (`.00`) sit in `ink3`.

### Color

**Primary — Material blue**

| Token | Hex | Role |
|---|---|---|
| `blue100` / clayTint | `#B3E5FC` | Tint behind icons, active wash |
| `blue300` / claySoft | `#4FC3F7` | Soft accent |
| `blue500` / **clay** | `#039BE5` | **Primary** — actions, active nav, FAB, links, amount accents |
| `blue700` / clayDeep | `#0288D1` | Pressed / deep primary |

**Signal hues**

| Token | Hex | Role |
|---|---|---|
| `green500` / sage | `#4CAF50` | Success, on-track, **I Lent** |
| `sageTint` | `#C8E6C9` | Success badge tint |
| `red400` / danger | `#EF5350` | Destructive, over-budget, **I Owe** |
| `dangerTint` | `#FFCDD2` | Danger badge tint |
| `tag` | `#FB8C00` | **Event @-tags** — the one warm signal |
| `tagTint` | `#FFE0B2` | Tag tile tint |

**Budget progress system**

| Range | State | Color |
|---|---|---|
| 0–100% | On track | soft blue `#B3D4E8` |
| 101–110% | Over budget | warm yellow `#F5E6A3` |
| 110%+ | Significantly over | soft red `#E07070` |

**Neutrals & semantic**

| Token | Hex | Role |
|---|---|---|
| `paper` | `#F5F5F5` | App background |
| `card` / white | `#FFFFFF` | Cards, sheets, nav, fields |
| `ink` | `#212121` | Primary text |
| `ink2` | `#424242` | Secondary text |
| `ink3` | `#757575` | Captions, labels |
| `muted` | `#9E9E9E` | Placeholders |
| `muted2` | `#BDBDBD` | Disabled glyph / empty amount |
| `lineStrong` | `#E0E0E0` | Outlined borders |
| `line` | `rgba(33,33,33,.10)` | Card & row borders |
| `line2` | `rgba(33,33,33,.06)` | Inner dividers |

### M3 ColorScheme & Typography mapping

- `primary` = blue500 `#039BE5` · **`onPrimary` = warm white `#FFFDF6`** (not pure white) · `surface` = white · `background` = paper · `onSurface` = ink · `onSurfaceVariant` = ink3 · `outline` = lineStrong · `outlineVariant` = line · `error` = danger · `tertiary` = tag.
- Success / highlight / budget-progress colors have **no M3 slot** — expose via a custom `ProColors` object.
- `displayLarge` → display amount · `headlineMedium` → screen title · `titleMedium` → section head · `bodyMedium` → body · `labelMedium` → eyebrow · `bodySmall` → caption.

### Shape · spacing · elevation · motion

- **Radius:** chip / pill / FAB = full · button sm/md/lg = 10 / 12 / 14 · numeric key = 12 · field / tile = 14 · card = 16–18 · sheet top = 22 · bottom-nav top = 8.
- **Spacing:** 8dp base rhythm (6 / 8 / 10 / 12 / 16 / 26) · card inner pad 18dp · row 12dp v / 8dp h · touch targets ≥ 44dp (FAB 64).
- **Elevation = drop-shadow only (no M3 tonal tint):** card `0 1 0 / 0 6 16 rgba(33,33,33,.03–.04)` · FAB `0 8 20 rgba(3,155,229,.28)` · nav `0 -6 24 rgba(0,0,0,.10)` · sheet `0 -8 24 rgba(0,0,0,.15)`.
- **Motion** (curve `cubic-bezier(.22,.61,.36,1)`): screen forward/back 280ms · sheet-up 340ms · toast 2400ms · new-row pulse 1800ms · validation shake ±4dp 280ms · tap scale 0.97 / 80ms.

### Conventions

- Single **light** theme. Surfaces pure white on warm-grey paper; **1 px = 1 dp**; tracking values in `em`.
- Wire as a custom `ProExpenseTheme` wrapping `MaterialTheme` with overridden `ColorScheme`, `Typography`, and custom `Dimens` / `Shapes`.
- `--sans` = **Manrope** · `--mono` = **Geist Mono** · `--display` = **Inter** (titles + amounts — never body or controls).

---

_Pro Expense · Android screen spec · light theme · 1 px = 1 dp · captured at 414 × 868 dp from the shipped Hi-Fi build._

<!-- v2-redesign:start -->

## v2 redesign (Blue Banking) — final design, stress behaviour and annotations

> Drafted from the stable canvas designs and the requirements in `docs/product_requirements/` (status: draft until approved). Where this section conflicts with the older per-state notes above, **this section wins**; the older images show the previous skin.

### States (light · dark · annotated)

| State | Light | Dark | Annotated |
|---|---|---|---|
| Split a bill | ![](../screenshots/screens/v2/Shared-Costs-light.png) | ![](../screenshots/screens/v2/Shared-Costs-dark.png) | ![](../screenshots/screens/v2/Shared-Costs-annotated.png) |
| Split summary | ![](../screenshots/screens/v2/Shared-Summary-light.png) | ![](../screenshots/screens/v2/Shared-Summary-dark.png) | ![](../screenshots/screens/v2/Shared-Summary-annotated.png) |
| Split · Edit person | ![](../screenshots/screens/v2/Shared-EditPerson-light.png) | ![](../screenshots/screens/v2/Shared-EditPerson-dark.png) | ![](../screenshots/screens/v2/Shared-EditPerson-annotated.png) |
| Shared costs · history | ![](../screenshots/screens/v2/Shared-History-light.png) | ![](../screenshots/screens/v2/Shared-History-dark.png) | — |
| Shared · History · Empty | ![](../screenshots/screens/v2/Shared-History-Empty-light.png) | ![](../screenshots/screens/v2/Shared-History-Empty-dark.png) | ![](../screenshots/screens/v2/Shared-History-Empty-annotated.png) |
| Split · Actions sheet | ![](../screenshots/screens/v2/Shared-Actions-light.png) | ![](../screenshots/screens/v2/Shared-Actions-dark.png) | ![](../screenshots/screens/v2/Shared-Actions-annotated.png) |

### Scrolling and stress behaviour

Areas not listed as scrolling are fixed and must fit in every variant. Stress artboards are **not yet drawn** for this screen: the behaviour below is the contract, and each screen gets a stress screenshot test (compact 360×640, 130% and 200% font, landscape 844×390, long content) when implemented.

| Variant | Behaviour |
|---|---|
| Scroll / pinned | Amount step: keypad pinned; Summary: person list scrolls, **Save split** pinned; Edit person: keypad pinned. |
| Compact 360×640 | People stepper and total stay above the keypad; summary list scrolls with 4+ people. |
| Font 200% | Rows stack name above share; Save split full width. |
| Long content / localisation | Person names ellipsise at 16 chars (30 max); 10 people scroll; titles ellipsise at 28. |
| Expanded / landscape | Two panes: inputs left, summary right. |

### Annotations

Numbers match the markers on the annotated images. Only product concerns the design cannot show are listed; layout, tokens and sizes live in the sections above and in the images.

#### ① People stepper

- **State:** Split a bill
- **Concern:** rule
- **Requirement:** REQ-SHC-1 R1
- **What happens:**
  - Bounds 2–10 including You; − disabled at 2, + disabled at 10; changing people after entering names keeps the names of those who remain.
- **Not shown in the design because:** Bounds and what is kept.
- **Open question:** Q3: limits.

#### ② Equal split rounding

- **State:** Split summary
- **Concern:** rule · edge case
- **Requirement:** REQ-SHC-1 R2
- **What happens:**
  - Shares are rounded down to cents and the leftover cents go to the first person(s), so the shares always add up exactly to the total (e.g. $100 / 3 → 33.34, 33.33, 33.33).
- **Not shown in the design because:** Rounding rule.

#### ③ Also record as an expense

- **State:** Split summary
- **Concern:** behaviour
- **Requirement:** REQ-SHC-1 R6, Q1
- **What happens:**
  - When on → saving also creates one expense for the whole total, linked to the split.
  - It is mutually exclusive with Save to Journal on the same split.
- **Not shown in the design because:** Creates a record behind the scenes.
- **Open question:** Q1: total vs your share.

#### ④ Custom share

- **State:** Split · Edit person
- **Concern:** state · rule
- **Requirement:** REQ-SHC-1 R3, R4
- **What happens:**
  - When any share is edited → the split becomes custom and the other shares do not move; Done is disabled until the shares sum to the total and shows the difference.
  - Names are optional (placeholder "Person 2").
- **Not shown in the design because:** Balancing rule.

#### ⑤ Save to Journal

- **State:** Split · Actions sheet
- **Concern:** behaviour
- **Requirement:** REQ-SHC-1 R9, R10
- **What happens:**
  - Records only **your share** as one expense, once; afterwards the row shows "Saved to Journal" and links to it.
  - Delete split asks for confirmation and keeps already-saved Journal entries.
- **Not shown in the design because:** One-time effect and its aftermath.
- **Open question:** Q1, Q2.

#### ⑥ No splits yet

- **State:** Shared · History · Empty
- **Concern:** state
- **Requirement:** REQ-SHC-1 A1
- **What happens:**
  - Empty history shows one guiding action: New split. History never shows the empty state while a saved split exists.
- **Not shown in the design because:** Empty states are not part of the populated mock.

<!-- v2-redesign:end -->

## Archived splits (REQ-SHC-2 — draft, stage 2; `## Annotations` comes in stage 4)

Canvas: "Pro Expense - Finance Tracker" (Blue Banking); images are promoted into `design-system-spec/screenshots/screens/` at the end of stage 4.

| Screen / state | Shows when | Notes |
|---|---|---|
| History · content / empty / loading | as today | Header trailing slot: **archive icon tile** (same 44dp tile as the back control, glyph `Archive`) then **New split**. No badge, no count. Empty copy unchanged. |
| History · after archive | split archived | Toast "Archived “title”" with **Undo** (5 s) |
| Archive confirm | More → Archive | existing dialog |
| Archived · content | `archived` not empty | `ProFlatHeader` (eyebrow BILL SPLITTER, title Archived), note "Archived splits stay in Journal and Reports.", rows = `SharedCostHistoryRow`, newest first |
| Archived · empty | settled empty | `EmptyStateContent` "Nothing archived" — no action |
| Archived · loading | stream not yet emitted | 3 skeleton rows |
| Archived summary · More | archived split opened | sheet: **Restore** · **Delete forever** (destructive colour + label) |
| Delete forever confirm | More → Delete forever | "“title” and its saved expense will be removed. This can’t be undone." |
| Archived · restored toast | after Restore | "Restored “title”", no action |

Components: `ProFlatHeader`, `ProHeaderIconButton` (extract), `SharedCostHistoryRow`, `EmptyStateContent`, `ProBottomSheetHost`, `ProToastHost` + action. Tokens: existing only (`colors.surface/line/onSurfaceVariant/error`, `typography.eyebrow/sheetTitle`, `dimensions.backTileSize/backTileIcon/screenPadding`); new motion token `undoToastDurationMillis`.

Behaviour: every row opens the read-only summary (no swipe actions on the Archived list). Back: summary → Archived → History → More.

Images: `../screenshots/screens/shared-archive-<screen>-<state>-<light|dark>.png`, stress variants `…-<compact|font130|font200|landscape|long|rtl>.png`, annotated `…-annotated.png`.

### Stress and edge decisions (stage 4)

| Variant | Result | Rule written into the spec |
|---|---|---|
| compact 360×640 | History and Archived fit; empty states centred | Lists scroll (`verticalScroll`); header and bottom nav fixed |
| font 130% | Title wraps to 2 lines, header holds | trailing slot never shrinks |
| font 200% | Header would leave the title ~64dp | **At `fontScale ≥ 1.5` New split shows the "+" only** (label kept for TalkBack); both tiles stay 44dp with a 48dp target |
| landscape 844×390 | empty states fit; content scrolls | empty states are in a scrolling column with `heightIn(min = viewport)` centring, never a fixed `weight(1f)` column |
| long content | title ≤ 2 lines then ellipsis; meta and amount single line; the amount (up to $999,999,999.99) is never truncated — the title yields | |
| RTL | tiles and chevrons mirror; amount stays at the end | back glyph mirrors |

Navigation edges: back with the More sheet or a dialog open closes that first; the Archived step and the open split survive rotation and process death (`rememberSaveable`); the PIN lock covers the whole flow, with no back control or handler under it.

## Annotations

1. **Archive tile** (History header) — When tapped → opens the Archived list, whether or not anything is archived; it never shows a count, badge or dot; screen-reader label "Archived splits" (REQ-SHC-2 R4, C3).
2. **New split** (History header) — When the font scale is 1.5 or more → it shows only "+" (label stays as its accessibility label) so the title keeps its width; at lower scales it keeps its label (stage 4 decision).
3. **Undo toast** — When a split is archived → the toast stays 5 s with Undo; Undo restores the split at its original date position; archiving another split replaces the toast (the earlier Undo is gone); leaving the screen or process death drops the toast, the split stays archived and can still be restored from Archived (R3, C2).
4. **Archived list skeleton** — When the list has not arrived yet → three skeleton rows; "Nothing archived" appears only after the list has arrived empty, and never while other archived splits exist (R9, C11).
5. **Archived row** — When tapped → opens the read-only summary; the row has no swipe or long-press action, so a stray drag changes nothing (R5, R6).
6. **Restore** — When tapped → the split returns to History at its date; the user lands on Archived, or on History if it was the last archived split; toast "Restored “title”"; if saving fails nothing moves and no toast shows (R7, C7).
7. **Delete forever** — When confirmed → the split and its saved expense are removed together and cannot be recovered; Cancel or back closes the dialog first; the confirm button is red *and* labelled, not colour alone (R8, C8).
8. **Row text** — When a title is long or the amount is large → the title wraps to at most 2 lines then ellipsis, the meta line stays on one line, the amount never truncates up to 999,999,999.99 (REQ-SHC-1 R8).
9. **Archived split from Journal or Home** — When opened from a Journal/Home row → Back returns to that origin, not to Archived; its title shows on that row even though the split is archived (R12, C12).

## REQ-PRD-2 additions (built)

### New split — Event (R7)

- An **Event** row (the Category picker row pattern, value "None" in the muted colour) opens a bottom sheet "Log to an event": a **None** row first, then open events (name, dates, spent), the chosen one marked with a check; empty state "No open events — Create an event in Events to group splits and see balances."
- Images: `split-event-{none,selected,picker,picker-empty}-*.png`.

### REQ-PRD-2 annotations

1. **Event row** — When tapped → the Event picker sheet opens with None first, then active events newest first; the choice is kept in the draft across rotation and shown on the row; with no active event the sheet says "No open events" and offers only None (R7; `FollowUpInteractionTest`).
2. **Edit** — When an existing split is edited → payer, settled people and event are kept (they were dropped before).
3. **Stress** — The picker list scrolls; its rows keep two lines at 200% font.
