# 08 · Event Detail

**Flow:** Events  
**Purpose:** Drill-down for one event: budget status + all linked expenses. Edit / close via sheet.

---

## States

### Bali Trip · on track

![Bali Trip · on track](../screenshots/screens/event-detail.png)

## Behavior & interactions

- Header: event name, date range, budget summary (total / spent / remaining), progress bar.
- Linked expense list (all @-tagged entries) + a **+ Add Expense** shortcut that pre-tags this event; closed events (inside or outside the 24h window) show no add action (REQ-EVT-1 R16).
- Progress color system — 0–100% soft blue (on track); 101–110% warm yellow + “Over budget by $X”; 110%+ soft red + bold warning.
- Edit (bottom sheet): name, dates, budget — all editable; budget must stay > $0.
- States: Active (fully editable, linkable); Closed < 24h (archived but editable — grace period); Closed > 24h (read-only).
- End date passing does NOT auto-close — manual close only; end date is reference.
- Deleting a linked expense from Journal recalculates remaining immediately.

## Component composition · M3 mapping

| Component | Role | Compose / M3 |
|---|---|---|
| Budget summary card | Total / spent / remaining + bar | `Card + LinearProgressIndicator` |
| Transaction row | Linked expenses list | `custom Row` |
| Add-expense shortcut (**+ Add Expense**, active events only) | Pre-tagged Add Expense | `Button / FAB` |
| Bottom sheet — Edit / Close | Edit fields, close event | `ModalBottomSheet` |

## Tokens applied

**Type**

- Event title — Inter (hero)
- Remaining — Inter 40sp
- Warning text — Manrope 14sp / 600

**Color**

- bar states #B3D4E8 / #F5E6A3 / #E07070
- warning copy in amber #b26a00 / danger #EF5350

**Shape · spacing**

- bar h 8dp
- card radius 16dp pad 18dp

## Edge cases & error states

### Over budget (105%)

![Over budget (105%)](../screenshots/screens/edge-event-warn.png)

101–110% → amber bar, remaining flips negative, “Over budget by $22 (105%)” notice below the bar.

### Closed (read-only)

![Closed (read-only)](../screenshots/screens/edge-event-closed.png)

After the 24h grace period the event is archived: fields locked, no edit, no new links — read-only.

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
| Event detail · hero ring | ![](../screenshots/screens/v2/Event-D1-HeroRing-light.png) | ![](../screenshots/screens/v2/Event-D1-HeroRing-dark.png) | ![](../screenshots/screens/v2/Event-D1-HeroRing-annotated.png) |
| Event detail · daily bars | ![](../screenshots/screens/v2/Event-D2-DailyBars-light.png) | ![](../screenshots/screens/v2/Event-D2-DailyBars-dark.png) | ![](../screenshots/screens/v2/Event-D2-DailyBars-annotated.png) |
| Event · over budget, ring | ![](../screenshots/screens/v2/Event-O1-OverRing-light.png) | ![](../screenshots/screens/v2/Event-O1-OverRing-dark.png) | ![](../screenshots/screens/v2/Event-O1-OverRing-annotated.png) |
| Event · over budget, bars | ![](../screenshots/screens/v2/Event-O2-OverBars-light.png) | ![](../screenshots/screens/v2/Event-O2-OverBars-dark.png) | — |
| Event · closed, recap | ![](../screenshots/screens/v2/Event-X1-ClosedRecap-light.png) | ![](../screenshots/screens/v2/Event-X1-ClosedRecap-dark.png) | ![](../screenshots/screens/v2/Event-X1-ClosedRecap-annotated.png) |
| Event · closed, bars | ![](../screenshots/screens/v2/Event-X2-ClosedBars-light.png) | ![](../screenshots/screens/v2/Event-X2-ClosedBars-dark.png) | — |

### Scrolling and stress behaviour

Areas not listed as scrolling are fixed and must fit in every variant. Stress artboards are **not yet drawn** for this screen: the behaviour below is the contract, and each screen gets a stress screenshot test (compact 360×640, 130% and 200% font, landscape 844×390, long content) when implemented.

| Variant | Behaviour |
|---|---|
| Scroll / pinned | Whole detail scrolls under a pinned header; expense list is part of the page. |
| Compact 360×640 | Ring 160dp → 128dp; bars chart scrolls horizontally if > 14 days with edge fade. |
| Font 200% | Left/Spent/Budget stack vertically; ring percent stays inside. |
| Long content / localisation | Event name wraps to 2 lines; 30+ day events scroll the bars; amounts up to 999,999,999.99 wrap onto their own line. |
| Expanded / landscape | Two columns: visual left, list right. |

### Annotations

Numbers match the markers on the annotated images. Only product concerns the design cannot show are listed; layout, tokens and sizes live in the sections above and in the images.

#### ① Left per day

- **State:** Event detail · hero ring
- **Concern:** rule · edge case
- **Requirement:** REQ-EVT-1 R4
- **What happens:**
  - "$138/day for 9 days" = Left ÷ days remaining including today; after the end date it is hidden.
  - Your pace = Spent ÷ days elapsed; hidden on day 1.
- **Not shown in the design because:** Formulas and hide rules.
- **Open question:** Q2: days remaining includes today.

#### ② Daily bars

- **State:** Event detail · daily bars
- **Concern:** state · rule
- **Requirement:** REQ-EVT-1 R5
- **What happens:**
  - Bars over the daily budget use the danger colour AND a top marker, and the summary counts them in text (never colour alone).
  - Tapping a bar shows that day's total and entries; today is outlined.
- **Not shown in the design because:** Non-colour cue and tapping.
- **Open question:** Q1: D1 vs D2.

#### ③ Over budget

- **State:** Event · over budget, ring
- **Concern:** behaviour
- **Requirement:** REQ-EVT-1 R10
- **What happens:**
  - When Raise budget is tapped → edit opens with the budget focused; saving to a value ≥ spent returns the event to normal.
  - New expenses still save and increase the overspend; nothing blocks logging.
- **Not shown in the design because:** Result of the action.

#### ④ Closed event

- **State:** Event · closed, recap
- **Concern:** state · rule
- **Requirement:** REQ-EVT-1 R11, R12
- **What happens:**
  - A closed event is read-only: no expenses can be tagged to it, and its expenses can still be edited from the Journal.
  - When Reopen is tapped → it becomes active again with all data; closing is manual or by confirming after the end date.
- **Not shown in the design because:** Lifecycle rules.

<!-- v2-redesign:end -->
