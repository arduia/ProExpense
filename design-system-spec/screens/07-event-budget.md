# 07 · Event Budget

**Flow:** Events  
**Purpose:** Create budgets for specific events and track spending live via @-tagged expenses.

---

## States

### Empty (fresh)

![Empty (fresh)](../screenshots/screens/event-empty.png)

### Create event · valid

![Create event · valid](../screenshots/screens/event-create.png)

### 3 active (1 over)

![3 active (1 over)](../screenshots/screens/event-list.png)

## Behavior & interactions

> **Naming note:** the Home quick-access tile and its create CTA now read “Goals” / “New goal” (renamed from “Events” / “New event”); this screen's own title (“Budget”) and back-label (“Events”) were not part of that rename — flag this inconsistency when updating Hi-Fi mockups.

- Empty state: piggy/jar illustration, “No active events…”, single CTA “Create event”.
- Create (bottom sheet): name (req, ≤ 30), start date (today default, past allowed), end date (≥ start), total budget (req, > $0).
- Save is disabled until budget > $0; duplicate names are blocked inline.
- Multiple events can be active at once (e.g. Bali Trip + John’s Wedding).
- Each card: name, date range, live remaining balance, mini progress bar (budget color system).
- Over-budget cards show the bar in red + “Over budget” chip.
- Tap a card → Event Detail. Expenses link via @ tag in Add Expense; balances update in real time.
- **Category picker is expense-only when tagged to an event (new, previously undocumented):** an
  event budget only makes sense as spend, so the Add Expense category chip row hides Income
  categories the moment an expense carries an @ tag to an event — checked live, so switching the
  tag on/off via the in-flow "@" picker narrows/restores the choices too, not just the "Add
  tagged" deep-link entry point that starts pre-tagged. See `04-add-expense.md` for the base
  category chip layout.

## Component composition · M3 mapping

| Component | Role | Compose / M3 |
|---|---|---|
| Event card | Name · range · remaining · mini bar | `Card` |
| Mini progress bar | Spend vs. budget | `LinearProgressIndicator (custom color)` |
| Bottom sheet — Create event | Name/date/budget form | `ModalBottomSheet` |
| Date field ×2 | Start / end pickers | `DatePicker` |
| Amount field | Total budget | `OutlinedTextField` |
| Empty state + Button | Fresh-user CTA | `Column + Button` |

## Tokens applied

**Type**

- Screen title — Inter 30sp
- Card amount — Inter 40sp
- Eyebrow — Geist Mono 11sp upper

**Color**

- on-track bar = soft blue #B3D4E8
- over = warm yellow #F5E6A3 → soft red #E07070
- tag accent #FB8C00

**Shape · spacing**

- Card radius 16dp, padding 18dp
- progress bar h 8dp radius 99dp
- sheet corners 22dp

## Edge cases & error states

### $0 budget + duplicate name

![$0 budget + duplicate name](../screenshots/screens/edge-event-errors.png)

Budget $0 → Save disabled + “Budget must be greater than $0”. Existing name → “An event with this name already exists.” Name capped at 30 chars with counter.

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
| Events · ring grid | ![](../screenshots/screens/v2/Event-L2-RingGrid-light.png) | ![](../screenshots/screens/v2/Event-L2-RingGrid-dark.png) | ![](../screenshots/screens/v2/Event-L2-RingGrid-annotated.png) |
| New event · sheet | ![](../screenshots/screens/v2/Event-C1-Sheet-light.png) | ![](../screenshots/screens/v2/Event-C1-Sheet-dark.png) | ![](../screenshots/screens/v2/Event-C1-Sheet-annotated.png) |
| New event · form | ![](../screenshots/screens/v2/Event-C2-Form-light.png) | ![](../screenshots/screens/v2/Event-C2-Form-dark.png) | — |
| Event · Create with errors | ![](../screenshots/screens/v2/Event-Errors-light.png) | ![](../screenshots/screens/v2/Event-Errors-dark.png) | — |
| Events · empty, templates | ![](../screenshots/screens/v2/Event-E1-Templates-light.png) | ![](../screenshots/screens/v2/Event-E1-Templates-dark.png) | ![](../screenshots/screens/v2/Event-E1-Templates-annotated.png) |
| Events · empty, ghost ring | ![](../screenshots/screens/v2/Event-E2-GhostRing-light.png) | ![](../screenshots/screens/v2/Event-E2-GhostRing-dark.png) | — |

### Scrolling and stress behaviour

Areas not listed as scrolling are fixed and must fit in every variant. Stress artboards are **not yet drawn** for this screen: the behaviour below is the contract, and each screen gets a stress screenshot test (compact 360×640, 130% and 200% font, landscape 844×390, long content) when implemented.

| Variant | Behaviour |
|---|---|
| Scroll / pinned | Grid scrolls vertically; segmented filter pinned under the header; the create sheet scrolls and keeps **Create event** pinned. |
| Compact 360×640 | Grid stays 2 columns (each ≥ 150dp); the create sheet becomes full-height. |
| Font 200% | Grid drops to 1 column below 150dp card width; ring percent stays inside the ring. |
| Long content / localisation | Event name 2 lines then ellipsis on cards; dates abbreviate; amounts above 99,999 abbreviate (99.9K) only inside the ring card, full on detail. |
| Expanded / landscape | Grid adapts to 3–5 columns by width. |

### Annotations

Numbers match the markers on the annotated images. Only product concerns the design cannot show are listed; layout, tokens and sizes live in the sections above and in the images.

#### ① Ring cards

- **State:** Events · ring grid
- **Concern:** state · edge case
- **Requirement:** REQ-EVT-1 R1, R2
- **What happens:**
  - Ring fills to 100%; above 100% it shows the over state with the real percent (111%) and "$N over".
  - A card with no budget used shows an empty ring (0%); a closed event shows "Closed".
  - Cards are in start-date order, active first; each card exposes "Bali Trip, 38 percent spent, $1,240 left".
- **Not shown in the design because:** Ordering, over state and speech.

#### ② Active / Closed / All

- **State:** Events · ring grid
- **Concern:** rule
- **Requirement:** REQ-EVT-1 R2
- **What happens:**
  - Default is Active; Closed = closed events; All = both; the choice is remembered per session only.
- **Not shown in the design because:** Definition of Closed is a rule.

#### ③ Create validation

- **State:** New event · sheet
- **Concern:** rule · failure
- **Requirement:** REQ-EVT-1 R7, R8
- **What happens:**
  - When the name is empty/duplicate (case-insensitive) or the budget is 0 → Create is disabled and the inline message shows; the first invalid field takes focus on tap.
  - The ≈ $/day line = budget ÷ days, rounded to whole units; hidden while the budget is empty.
- **Not shown in the design because:** Validation is behaviour.

#### ④ Templates

- **State:** Events · empty, templates
- **Concern:** behaviour
- **Requirement:** REQ-EVT-1 R9
- **What happens:**
  - Trip/Wedding/Party pre-fill the name and length (7/3/1 days) and open the full form; Custom opens it blank. No template creates an event until Create is tapped.
- **Not shown in the design because:** What the templates fill is not drawn.
- **Open question:** Q3: sheet vs full form.

<!-- v2-redesign:end -->
