# 12 · Reports

**Flow:** More · insight  
**Purpose:** At-a-glance monthly spending. One chart, one period, the key numbers. Read-only in MVP.

---

## States

### Monthly

![Monthly](../screenshots/screens/reports.png)

## Behavior & interactions

- Monthly period only (MVP). Period selector at top.
- Total spent (large, prominent) is the headline number.
- Donut chart breaks spending down by category; ranked Top-categories list below with name + amount.
- Daily average: current month = total ÷ days elapsed; past months = total ÷ days in month.
- Uncategorized appears in chart/list only if such expenses exist.
- No data (new user) → empty state “No data yet…”. No data this month → auto-switches to last month with data (no empty state).

## Component composition · M3 mapping

| Component | Role | Compose / M3 |
|---|---|---|
| Period selector | Month switcher (pill) | `custom Surface / SegmentedButton` |
| Total card | Headline spent + daily avg | `Card` |
| Donut chart | Category breakdown | `Canvas (drawArc)` |
| Ranked category list | Name + % + amount | `custom Row` |
| Empty state | No-data illustration | `Column` |

## Tokens applied

**Type**

- Total spent — Inter (display/40–64sp)
- ranks — Manrope 14sp + Geist Mono figures
- eyebrow mono 11sp

**Color**

- donut segments use category accents
- uncategorized = muted grey ring

**Shape · spacing**

- donut diameter ~160dp
- rank row pad 12dp

## Edge cases & error states

### All uncategorized

![All uncategorized](../screenshots/screens/edge-reports-unc.png)

If every expense is uncategorized, the donut renders one full-circle grey segment + tip: “categorize your expenses for better insights.”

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
| Reports | ![](../screenshots/screens/v2/Reports-light.png) | ![](../screenshots/screens/v2/Reports-dark.png) | ![](../screenshots/screens/v2/Reports-annotated.png) |
| Reports · Week | ![](../screenshots/screens/v2/Reports-Week-light.png) | ![](../screenshots/screens/v2/Reports-Week-dark.png) | ![](../screenshots/screens/v2/Reports-Week-annotated.png) |
| Reports · MonthPicker | ![](../screenshots/screens/v2/Reports-MonthPicker-light.png) | ![](../screenshots/screens/v2/Reports-MonthPicker-dark.png) | ![](../screenshots/screens/v2/Reports-MonthPicker-annotated.png) |
| Reports · empty | ![](../screenshots/screens/v2/Reports-Empty-light.png) | ![](../screenshots/screens/v2/Reports-Empty-dark.png) | ![](../screenshots/screens/v2/Reports-Empty-annotated.png) |

### Scrolling and stress behaviour

Areas not listed as scrolling are fixed and must fit in every variant. Stress artboards are **not yet drawn** for this screen: the behaviour below is the contract, and each screen gets a stress screenshot test (compact 360×640, 130% and 200% font, landscape 844×390, long content) when implemented.

| Variant | Behaviour |
|---|---|
| Scroll / pinned | Screen scrolls; period selector pinned under the header. |
| Compact 360×640 | Donut shrinks to 160dp; legend below. |
| Font 200% | Legend rows stack amount under name. |
| Long content / localisation | Category names ellipsise at 16 chars; totals up to 999,999,999.99 shrink; more than 6 categories group into Other. |
| Expanded / landscape | Donut left, ranked list right. |

### Annotations

Numbers match the markers on the annotated images. Only product concerns the design cannot show are listed; layout, tokens and sizes live in the sections above and in the images.

#### ① Period

- **State:** Reports
- **Concern:** edge case
- **Requirement:** REQ-REP-1 R3, R4
- **What happens:**
  - Previous/next change month; future months are not offered; the Week switch and daily average exist in US-REP-2/4 but are not drawn yet (open question).
- **Not shown in the design because:** A control is missing in the mockup.
- **Open question:** Q1: week view design.

#### ② Percentages

- **State:** Reports
- **Concern:** rule
- **Requirement:** REQ-REP-1 R2, R7
- **What happens:**
  - Percentages are whole numbers that add to 100 (largest remainder); categories under 3% group into Other when more than 6 exist.
  - Tapping a row opens the Journal filtered by that category and month.
- **Not shown in the design because:** Rounding and navigation.
- **Open question:** Q2.

#### ③ Empty month

- **State:** Reports · empty
- **Concern:** state
- **Requirement:** REQ-REP-1 R6
- **What happens:**
  - When other months have data → the message names the month and offers the previous month instead of the first-expense CTA.
- **Not shown in the design because:** Data-dependent variant.

#### ④ Week view

- **State:** Reports · Week
- **Concern:** state
- **Requirement:** REQ-REP-1 A1
- **What happens:**
  - Week and Month are one segmented control; the selected range is remembered for the session.
  - Week starts on the user's locale week start; a week crossing two months is one range.
  - The empty week shows the same empty state as Reports-Empty.
- **Not shown in the design because:** Range logic and locale are invisible in a still image.

#### ⑤ Month selector

- **State:** Reports · MonthPicker
- **Concern:** behaviour
- **Requirement:** REQ-REP-1 A2
- **What happens:**
  - Only months with data (and the current month) are listed, newest first; the list scrolls and the current selection has a check mark.
  - Choosing a month closes the sheet and updates totals without a reload flicker; swipe-down and Back dismiss without changing the selection.
- **Not shown in the design because:** A sheet's dismissal and data rules are not visible.

<!-- v2-redesign:end -->

### REQ-UI-3 — Week view day selection (draft, stage 2)

> Stage 2 draft for the approved option A. States and behaviour only; annotations, stress variants and the promoted images come in stage 4. Canvas: none (drawn over the Roborazzi baselines).

| State | Behaviour | Requirement |
|-------|-----------|-------------|
| Current week | Today selected on open: its bar emphasised, the others muted, its amount above the bar, a caption row "Mon · May 25 ›" with "$38 · 2 entries" below the bars. Days after today are stubs and inert. No **This week** pill. | R4 · C7 |
| Past week | Last day selected on open; a **This week** pill (`ProThisWeekPill`) sits in the card header at the end; tap returns to the current week. | R2 · R4 · C10 |
| Tap a bar | Selects that day (hit area is the whole day cell, ≥ 48dp wide); bars do not respond to horizontal drag, so the period swipe keeps working. | R4 · C7 · C8 |
| Empty day | Stub bar, "$0" above it, caption "Sat · May 23 ›" with "$0 · No entries". | C11 |
| Caption row | A button (`ProDayCaptionRow`) opening Journal on that day only; back returns to Home (Reports closes). | R5 · C9 |

Components: `ReportsPeriodPill` (unchanged), `ProThisWeekPill` (extract), `ProDayCaptionRow` (extract), the bar value label (shared with Home, extract). Tokens: as Home's week card.


#### REQ-UI-3 annotations (stage 4)

Images: `requi3-reports-current-{light,dark}.png`, `requi3-reports-pastweek-{light,dark}.png`, `requi3-reports-emptyday-{light,dark}.png`, `requi3-reports-pastweek-annotated.png`, stress `requi3-reports-pastweek-rtl-light.png`.

**① Week bars — tap selects a day** (R4 · C7 · C8 · C11)
- When a bar cell is tapped (day up to today) → that day is selected: the bar is emphasised, its amount shows above it, the caption row shows "Thu · May 21" with the day's total and entry count.
- When the day has no spending → "$0 · No entries" and the bar is a stub; the caption row still opens that day.
- When a day after today is tapped → nothing (inert, muted).
- Selection is per period and resets on leaving Reports. Default: today (current week) or the last day (past week) — Q2.
- Bars carry no drag modifier: a horizontal drag that starts on a bar moves the period (pager wins). The hit area is the full day column (≥ 48 dp wide), not the 41 dp bar.

**② Caption row — open the day in Journal** (R5 · C9)
- When the row is tapped → Reports closes and Journal opens with only that day shown. Back goes to Home (Q3). The day filter clears when the user leaves Journal for another tab.
- Row label: "Open {date} in Journal".

**③ This week pill** (R2 · C10)
- When the shown period is not the current week → the pill sits in the card header; tap → pager returns to the current week. Hidden on the current week; at 200% it wraps under the eyebrow.

**④ Entry count** (new data, no schema change)
- The count is the expense entries of that local day (income excluded, same rule as the day totals); computed in memory from the loaded records.
- Maximum value: a 999,999,999.99 day total shortens like Home's bar labels and must not touch the headline total.

**RTL:** bars order, chevrons and the pill mirror (see `rtl` image); the amount labels stay left-to-right.
**Motion / reduce motion** (R7): selection change cross-fades in about 150 ms; immediate with reduce-motion.
