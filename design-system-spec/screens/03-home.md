# 03 · Home

**Flow:** Central hub  
**Purpose:** Contextual financial snapshot + fast access to logging. Header adapts to persona.

---

## States

### Fresh user (empty)

![Fresh user (empty)](../screenshots/screens/home-empty.png)

### Casual spender

![Casual spender](../screenshots/screens/home-casual.png)

### Budget Planner

![Budget Planner](../screenshots/screens/home-budget.png)

### Event Organizer

![Event Organizer](../screenshots/screens/home-event.png)

## Behavior & interactions

- Contextual header switches by persona: Casual → total spent this month; Budget Planner → spent vs. budget ($320 / $500 + progress); Event Organizer → active event name + remaining balance.
- With multiple overlapping active events, the header shows the most recently created one.
- Active Event card appears only when an event is running.
- Recent transactions: last 5–10 entries (badge, note, meta, amount). “See all” → Journal. Income entries render their amount in success green instead of ink (see `04-add-expense.md` / `components/category.md`).
- **Row kinds (new, previously undocumented):** a row can be Expense, Income, a Debt (Lent/Owed), or
  a Shared Cost split — see `components/transaction-row.md` for the shared badge/color/title rules.
  On Home Recents specifically: Debt Lent/Owed rows are always shown here (a debt is a real,
  counted transaction the moment its "record as transaction" toggle is on), but Split rows are
  currently **hidden** from Home Recents pending final mixed-kind UX sign-off — they still show in
  Journal (see `05-journal.md`). Home Recents is also the one place an **Owe** row's amount renders
  in success green instead of the neutral tone Journal uses, matching the persona snapshot's
  optimistic framing; the badge icon color (Lent=green / Owe=red) is unaffected and always follows
  Debt Tracker's own convention.
- Empty state (fresh user): illustrated, “No expenses yet…”, single CTA “Log your first expense”.
- Quick-access tiles deep-link to Reports / Debt / Split / **Goals** (renamed from “Events” — see `components/quick-access.md`). Split now opens directly on Shared Costs' amount-input screen rather than its History list (see `10-shared-costs.md`); Debt still opens its list. **Goals** always lands on the Budget tab's event list, clearing any event previously opened via the Active Event card or a Journal `@` tag — it never reopens a stale event Detail.
- Bottom nav (Home active) + raised center Add are always present on top-level screens.

## Component composition · M3 mapping

| Component | Role | Compose / M3 |
|---|---|---|
| Context header card | Persona-driven summary | `Card (elevation 0, white)` |
| Quick-access tile ×4 | Feature shortcuts | `custom Surface(onClick)` |
| Transaction row + day grouping | Recent list | `custom Row in LazyColumn` |
| Bottom navigation + Add FAB | Top-level nav | `NavigationBar + FAB` |
| Empty state | Fresh-user illustration + CTA | `Column + Image + Button` |

## Tokens applied

**Type**

- Greeting — Inter 30sp, emphasis word italic in clay
- Card amount — Inter 40sp / -0.02em
- Eyebrow — Geist Mono 11sp upper
- Row amount — Inter 18sp

**Color**

- primary clay #039BE5 (amount $, links, active nav, FAB)
- ink #212121 / ink3 #757575
- card #FFFFFF on paper #F5F5F5
- tile tint blue100 #B3E5FC

**Shape · spacing**

- Card radius 16–18dp, padding 18dp
- tile radius 14dp, icon box 36dp
- FAB 64dp raised -24dp
- row pad 12×8dp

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
| Home | ![](../screenshots/screens/v2/Home-B3a2-OverPace-light.png) | ![](../screenshots/screens/v2/Home-B3a2-OverPace-dark.png) | ![](../screenshots/screens/v2/Home-B3a2-OverPace-annotated.png) |
| Home · on pace | ![](../screenshots/screens/v2/Home-B3a2a-OnPace-light.png) | ![](../screenshots/screens/v2/Home-B3a2a-OnPace-dark.png) | — |
| Home · why over | ![](../screenshots/screens/v2/Home-B3a2b-WhyOver-light.png) | ![](../screenshots/screens/v2/Home-B3a2b-WhyOver-dark.png) | ![](../screenshots/screens/v2/Home-B3a2b-WhyOver-annotated.png) |
| Home · over budget | ![](../screenshots/screens/v2/Home-B3a2c-OverBudget-light.png) | ![](../screenshots/screens/v2/Home-B3a2c-OverBudget-dark.png) | ![](../screenshots/screens/v2/Home-B3a2c-OverBudget-annotated.png) |
| Home · fresh user | ![](../screenshots/screens/v2/Home-Empty-light.png) | ![](../screenshots/screens/v2/Home-Empty-dark.png) | — |
| Home · NoBudget | ![](../screenshots/screens/v2/Home-NoBudget-light.png) | ![](../screenshots/screens/v2/Home-NoBudget-dark.png) | ![](../screenshots/screens/v2/Home-NoBudget-annotated.png) |
| Budget · Monthly | ![](../screenshots/screens/v2/Budget-Monthly-light.png) | ![](../screenshots/screens/v2/Budget-Monthly-dark.png) | ![](../screenshots/screens/v2/Budget-Monthly-annotated.png) |

### Scrolling and stress behaviour

Areas not listed as scrolling are fixed and must fit in every variant. Stress artboards are **not yet drawn** for this screen: the behaviour below is the contract, and each screen gets a stress screenshot test (compact 360×640, 130% and 200% font, landscape 844×390, long content) when implemented.

| Variant | Behaviour |
|---|---|
| Scroll / pinned | Header band + ring card + week chart scroll with the content (single vertical scroll); bottom nav pinned. Entries list is part of the same scroll, not nested. |
| Compact 360×640 | Ring card stays full; week chart bars shrink to a minimum 36dp column; the entries list is below the fold and reachable by scroll. |
| Font 200% | Ring-card figures wrap under their labels; week day cells stay ≥ 48dp wide by letting the chart scroll horizontally only if 7 × 48dp > width (it is not at ≥ 360dp). |
| Long content / localisation | Maximum amount 999,999,999.99 in the ring card shrinks to fit (min 24sp) then ellipsises; long notes ellipsise on one line; long profile name ellipsises in the greeting. |
| Expanded / landscape | Content max width 640dp centred; landscape stacks ring card and chart side by side. |

### Interactive week card (REQ-HOME-2 R13–R21) — draft

> Draft from pipeline stage 2; refined images, stress variants and `## Annotations` are added in stage 4. Canvas: none created (HTML artboard renders).

| State | Case | Notes |
|---|---|---|
| Current week, selected day | C12, C15 | header: ‹ **THIS WEEK** › and the week total; › disabled; value label above the selected bar |
| Pressing a day | C19, C22 | value label and "hold to add" while the finger is down; opens Quick log at the long-press time |
| Past week | C14, C16, C18 | range label ("MAY 18 – 24"), **This week** pill, no pace line, no "why" |
| Oldest week, empty | C17 | ‹ disabled, stub bars, caption "$0.00 · 0 entries" |

**Components:** week stepper header (shared with Journal's week strip, to be extracted to `ui/design/`), `proIconClickable` controls (48dp), **This week** pill (`shapes.chip`, `primaryTint`, `primaryText`), caption row as a button (`proClickable`, chevron), bars as today with a reserved 16dp label row. **Tokens:** `ProExpenseTheme.colors / typography / dimensions / shapes / motion` only.

**Behaviour:** swipe on the bars moves the selected day (never onto a future day; mirrored in RTL); ‹ › and the pill move weeks; a long-press (system time) on a day opens Quick log dated that day; the caption row opens Journal on that day; bars grow in about 280–300 ms unless reduce-motion is on.

### Annotations

Numbers match the markers on the annotated images. Only product concerns the design cannot show are listed; layout, tokens and sizes live in the sections above and in the images.

#### ① Safe-to-spend figure

- **State:** Home
- **Concern:** rule · edge case
- **Requirement:** REQ-HOME-2 R1, R2, R4
- **What happens:**
  - When budget − spent ≤ 0 → the over-budget variant is shown instead (no negative safe amount).
  - When no days remain after today → it shows the whole amount left.
  - Shown in whole currency units, rounded down; the exact value is spoken to screen readers.
  - When no monthly budget is set → no ring and no safe pace (spent total only).
- **Not shown in the design because:** Formula, rounding and absence are data-dependent.
- **Open question:** Q1 in REQ-HOME-2: formula and re-spreading after an over-pace day.

#### ② Week chart

- **State:** Home
- **Concern:** behaviour · edge case
- **Requirement:** REQ-HOME-2 R5, R6
- **What happens:**
  - When a past or current day is tapped → it becomes selected and the caption, pace line and list update; tapping a future day does nothing.
  - When a week has no entries → bars are empty stubs; the caption reads "Nothing logged".
  - Each day cell has a spoken label ("Wednesday May 25, $62.90, 4 entries") and a 48dp target.
- **Not shown in the design because:** Selection and empty bars cannot be seen in one frame.
- **Open question:** Q2/Q3: week total vs month total; week start by locale.

#### ③ Pace line

- **State:** Home
- **Concern:** state · rule
- **Requirement:** REQ-HOME-2 R7
- **What happens:**
  - When the selected day total > safe pace → amber "over" line; ≤ safe pace → green "on pace" line; the state is always in text, never colour alone.
  - When no safe pace exists (no budget or over budget) → the line is hidden.
- **Not shown in the design because:** Threshold logic is invisible.

#### ④ "Why over" callout

- **State:** Home · why over
- **Concern:** behaviour
- **Requirement:** REQ-HOME-2 R8
- **What happens:**
  - When the callout is opened → the biggest entry of the day is named with its share of the day; the list re-sorts biggest-first; closing restores time order.
  - When the day has a single entry → no callout (it would say 100%).
- **Not shown in the design because:** Interaction and the single-entry exception are not drawn.

#### ⑤ Over-budget ring

- **State:** Home · over budget
- **Concern:** state · rule
- **Requirement:** REQ-HOME-2 R3, C11
- **What happens:**
  - When spent > budget → ring is full in the danger colour, "Over budget" + the overspend amount; safe pace hidden.
  - When spent == budget → 100% and safe to spend $0, not over budget.
- **Not shown in the design because:** Boundary between the two ring states.

#### ⑥ Home without a budget

- **State:** Home · NoBudget
- **Concern:** state · rule
- **Requirement:** REQ-HOME-2 A1
- **What happens:**
  - When no monthly budget is set → Home shows spent-this-month only; no ring, no safe-per-day, no pace line.
  - Set budget opens Monthly budget; saving returns to Home with the ring and pace.
  - The card is not a nag: it never shows a badge or notification.
- **Not shown in the design because:** Budget is optional; the absence of a budget is a normal state, not an error.

#### ⑦ Monthly budget amount

- **State:** Budget · Monthly
- **Concern:** rule
- **Requirement:** REQ-HOME-2 A2, Q7
- **What happens:**
  - Amount follows the home currency's minor units (no decimal key for 0-decimal currencies); max 999,999,999.99.
  - Save is disabled at 0; removing the budget is done by clearing it and saving, which returns Home to the no-budget state.
- **Not shown in the design because:** Currency rules and the remove path are not visible.

<!-- v2-redesign:end -->
