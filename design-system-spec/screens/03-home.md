# 03 · Home

> **Replaced (2026-12, REQ-HOME-4):** Home is built from [`27-home-for-each-person.md`](27-home-for-each-person.md). Only the week card and the swipe actions described here still apply.

**Flow:** Central hub  
**Purpose:** Contextual financial snapshot + fast access to logging. Header adapts to persona.

---

## States

| State | Implementation |
|-------|----------------|
| Fresh user (empty) | — replaced by screen 27, no longer built |
| Casual spender | — replaced by screen 27, no longer built |
| Budget Planner | — replaced by screen 27, no longer built |
| Event Organizer | — replaced by screen 27, no longer built |

### Fresh user (empty)

![Fresh user (empty)](../screenshots/screens/home-empty.png)

### Casual spender

![Casual spender](../screenshots/screens/home-casual.png)

### Budget Planner

![Budget Planner](../screenshots/screens/home-budget.png)

### Event Organizer

![Event Organizer](../screenshots/screens/home-event.png)

### Month and week from other days (REQ-MORE-4)

| State | Shows when | Light | Dark | Implementation |
|---|---|---|---|---|
| Budget | the month starts on another day than the 1st | ![](../screenshots/screens/calendar-start-home-budget-light.png) | ![](../screenshots/screens/calendar-start-home-budget-dark.png) | `CalendarStartScreenshotTest.home_budget` `CalendarStartScreenshotTest.home_budget_dark` |
| No budget | the same without a budget | ![](../screenshots/screens/calendar-start-home-no-budget-light.png) | ![](../screenshots/screens/calendar-start-home-no-budget-dark.png) | `CalendarStartScreenshotTest.home_no_budget` `CalendarStartScreenshotTest.home_no_budget_dark` |
| First day | a new month starts today | ![](../screenshots/screens/calendar-start-home-first-day-light.png) | ![](../screenshots/screens/calendar-start-home-first-day-dark.png) | `CalendarStartScreenshotTest.home_first_day` `CalendarStartScreenshotTest.home_first_day_dark` |

| Stress | Image | Implementation |
|---|---|---|
| Budget · 200% text | ![](../screenshots/screens/calendar-start-home-budget-font200.png) | `CalendarStartScreenshotTest.home_budget_font200` |
| No budget · long dates | ![](../screenshots/screens/calendar-start-home-no-budget-long.png) | `CalendarStartScreenshotTest.home_no_budget_font200` |

## Behavior & interactions

- **Start of the week and month (REQ-MORE-4):** the month card counts from the chosen day and shows its dates ("May 15 – Jun 14") in place of the month's name; from day 1 nothing changes. The bars run from the chosen week day.

- Contextual header switches by persona: Casual → total spent this month; Budget Planner → spent vs. budget ($320 / $500 + progress); Event Organizer → active event name + remaining balance.
- With multiple overlapping active events, the header shows the most recently created one.
- Active Event card appears only when an event is running.
- Recent transactions: last 5–10 entries (badge, note, meta, amount). “See all” → Journal. Income entries render their amount in success green instead of ink (see `04-add-expense.md` / `components/category.md`).
- **Row kinds (new, previously undocumented):** a row can be Expense, Income, a Loan (Lent/Owed), or
  a Shared Cost split — see `components/transaction-row.md` for the shared badge/color/title rules.
  On Home Recents specifically: Loan Lent/Owed rows are always shown here (a loan is a real,
  counted transaction the moment its "record as transaction" toggle is on), but Split rows are
  currently **hidden** from Home Recents pending final mixed-kind UX sign-off — they still show in
  Journal (see `05-journal.md`). Home Recents is also the one place an **Owe** row's amount renders
  in success green instead of the neutral tone Journal uses, matching the persona snapshot's
  optimistic framing; the badge icon color (Lent=green / Owe=red) is unaffected and always follows
  the Loans screen's own convention.
- Empty state (fresh user): illustrated, “No expenses yet…”, single CTA “Log your first expense”.
- Quick-access tiles deep-link to Reports / Loan / Split / **Goals** (renamed from “Events” — see `components/quick-access.md`). Split now opens directly on Shared Costs' amount-input screen rather than its History list (see `10-shared-costs.md`); Loan still opens its list. **Goals** always lands on the Budget tab's event list, clearing any event previously opened via the Active Event card or a Journal `@` tag — it never reopens a stale event Detail.
- Bottom nav (Home active) + raised center Add are always present on top-level screens.

## Annotations

![](../screenshots/screens/calendar-start-home-budget-annotated.png)

### ① Dates on the card — the month being counted

- **Concern:** rule · state change · **Requirement:** REQ-MORE-4 R6, R9, R14, C5–C7
- **What happens:** Spent, bills to pay, days to go and a day's amount all cover these dates. On the first day nothing is spent and the full budget is there. After the day is changed the old card stays whole until the new one is ready; dates and figures never mix.
- **Not shown in the design because:** data-dependent.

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
| Home · NoBudget · dismissible card | ![](../screenshots/screens/v2/Home-NoBudget-dismissible-light.png) | ![](../screenshots/screens/v2/Home-NoBudget-dismissible-dark.png) | — |
| Home · NoBudget · dismissed (single line) | ![](../screenshots/screens/v2/Home-NoBudget-dismissed-light.png) | ![](../screenshots/screens/v2/Home-NoBudget-dismissed-dark.png) | — |
| Budget · Monthly | ![](../screenshots/screens/v2/Budget-Monthly-light.png) | ![](../screenshots/screens/v2/Budget-Monthly-dark.png) | ![](../screenshots/screens/v2/Budget-Monthly-annotated.png) |

### Scrolling and stress behaviour

Areas not listed as scrolling are fixed and must fit in every variant. Stress artboards are **not yet drawn** for this screen: the behaviour below is the contract, and each screen gets a stress screenshot test (compact 360×640, 130% and 200% font, landscape 844×390, long content) when implemented.

| Variant | Behaviour |
|---|---|
| Scroll / pinned | Header band + ring card + week chart scroll with the content (single vertical scroll); bottom nav pinned. Entries list is part of the same scroll, not nested. |
| Compact 360×640 | Ring card stays full; week chart bars shrink to a minimum 36dp column; the entries list is below the fold and reachable by scroll. |
| Font 200% | Ring-card figures wrap under their labels; week day cells stay ≥ 48dp wide by letting the chart scroll horizontally only if 7 × 48dp > width (it is not at ≥ 360dp). |
| Long content / localisation | Maximum amount 999,999,999.99 in the ring card shrinks to fit (min 24sp) then ellipsises; long notes ellipsise on one line; long profile name ellipsises in the greeting. |
| No-budget card · font 130% / 200% | The title wraps in its row and never runs under the × (title takes the remaining width); the × keeps its 48dp target; *Set budget* stays full width. |
| Dismissed line · font 200% / long locale | The single line wraps to a second line instead of truncating; the action keeps a ≥ 48dp tall hit area and its ripple hugs the text. |
| Dismiss · motion | The card collapses (and the line appears) with the Home motion tokens; with reduce-motion on, it switches instantly. Content below moves up, never overlaps. |
| No-budget · RTL | The × sits at the top-left, the add glyph leads on the right; layout mirrors. |
| Expanded / landscape | Content max width 640dp centred; landscape stacks ring card and chart side by side. |

### Interactive week card (REQ-HOME-2 R13–R21)

> Final design (pipeline stages 2 and 4, technical design TD-HOME-3). Canvas: none created — HTML artboard renders. Stress variants are drawn on the card, which sits in Home's scrolling list (`LazyColumn`), so its height never clips.

| State | Case | Light | Dark | Annotated |
|---|---|---|---|---|
| Current week, selected day over pace | C12, C15 | ![](../screenshots/screens/v2/Home-WeekCard-current-over-light.png) | ![](../screenshots/screens/v2/Home-WeekCard-current-over-dark.png) | ![](../screenshots/screens/v2/Home-WeekCard-current-over-annotated.png) |
| Current week, selected day on pace | C12 | ![](../screenshots/screens/v2/Home-WeekCard-current-onpace-light.png) | ![](../screenshots/screens/v2/Home-WeekCard-current-onpace-dark.png) | — |
| Pressing a day (label + "hold to add") | C19, C22 | ![](../screenshots/screens/v2/Home-WeekCard-current-pressed-light.png) | ![](../screenshots/screens/v2/Home-WeekCard-current-pressed-dark.png) | ![](../screenshots/screens/v2/Home-WeekCard-current-pressed-annotated.png) |
| Past week | C14, C16, C18 | ![](../screenshots/screens/v2/Home-WeekCard-past-week-light.png) | ![](../screenshots/screens/v2/Home-WeekCard-past-week-dark.png) | ![](../screenshots/screens/v2/Home-WeekCard-past-week-annotated.png) |
| Oldest week, empty | C17, C27 | ![](../screenshots/screens/v2/Home-WeekCard-past-oldest-empty-light.png) | ![](../screenshots/screens/v2/Home-WeekCard-past-oldest-empty-dark.png) | ![](../screenshots/screens/v2/Home-WeekCard-past-oldest-empty-annotated.png) |

**Components:** `ProWeekStepperHeader` (extracted from Journal's week strip into `ui/design/`; ‹ › are 48dp `proIconClickable` controls), **This week** pill (`shapes.chip`, `primaryTint`, `primaryText`), day cells with `proSelectableLongClickable`, the caption row as a 48dp `proClickable` button with a chevron. **Tokens:** `ProExpenseTheme.colors / typography / dimensions / shapes / motion` only.

**Layout rules (stress-tested):**

| Area | Scrolls? | When content outgrows the space |
|---|---|---|
| Header | no | the trailing group (This week pill + week total) wraps under ‹ label ›, aligned to the end (compact + 200% font); the label never truncates |
| Value label row | no | its height follows the label's line height (grows with font scale); the label is centred over its day and moved inward to stay inside the card; when wider than its cell it is abbreviated: full → whole units → short form ("$999.9M") |
| Press bubble | no | centred over the pressed day, kept inside the card, may cover the header while held (transient, F3) |
| Caption row | no | the total and entry count wrap under the date (`FlowRow`) |
| Pace line | no | its text wraps; Why? keeps its 48dp target |
| Card | yes (Home list) | grows in height; Home scrolls |

| Variant | Image | Result |
|---|---|---|
| compact 360 | ![](../screenshots/screens/v2/Home-WeekCard-current-over-compact.png) | clean |
| 130% font | ![](../screenshots/screens/v2/Home-WeekCard-current-over-font130.png) | clean |
| 200% font | ![](../screenshots/screens/v2/Home-WeekCard-current-over-font200.png) | label abbreviated to whole units; pace text wraps |
| 200% font, pressed | ![](../screenshots/screens/v2/Home-WeekCard-current-pressed-font200.png) | bubble over the header while held (accepted) |
| 200% font, compact, past week | ![](../screenshots/screens/v2/Home-WeekCard-past-week-font200-compact.png) | pill + total wrap under the stepper |
| landscape 844 | ![](../screenshots/screens/v2/Home-WeekCard-current-over-landscape.png) | wide cells, clean |
| RTL | ![](../screenshots/screens/v2/Home-WeekCard-past-week-rtl.png) | days, chevrons and caption chevron mirrored |
| longest amount | ![](../screenshots/screens/v2/Home-WeekCard-past-week-long.png) | label "$999.9M"; header total and caption full |
| longest amount, 200% font | ![](../screenshots/screens/v2/Home-WeekCard-past-week-long-font200.png) | header wraps; label stays in the card |
| longest amount, pressed | ![](../screenshots/screens/v2/Home-WeekCard-current-pressed-long.png) | bubble kept inside the card |

**Behaviour:** see annotations ⑧–⑮.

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
  - The card has a × at its top-right (≥ 48 dp target, "Dismiss") — REQ-HOME-2 A3.
  - × hides the card and shows a single-line "+ Set a monthly budget" text action under the month total; tapping it opens Monthly budget (A4). The choice persists on the device and survives setting or clearing a budget (A5).
  - First run (no entries) shows neither the card nor the line (A6).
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

#### ⑧ Week header

- **State:** Home · every week-card state
- **Concern:** behaviour · rule · edge case
- **Requirement:** REQ-HOME-2 R14, C15–C17
- **What happens:**
  - When › is tapped on the current week → nothing (disabled, 38% alpha, announced as disabled).
  - When ‹ is tapped → the previous week shows with the same weekday selected, clamped to the last selectable day; at the week of the oldest record (or with no records) ‹ is disabled.
  - When another week is shown → the label reads the range ("MAY 18 – 24"), the **This week** pill appears; tapping it shows the current week with today selected.
  - The header total is the displayed week's total; a week change is announced ("May 18 – 24") to screen readers.
- **Not shown in the design because:** limits and the clamped selection depend on the data and the date.

#### ⑨ Bars area — swipe and selection

- **State:** Home · current or past week
- **Concern:** behaviour · edge case · state change
- **Requirement:** REQ-HOME-2 R13, R17, R20, R21, C12–C14
- **What happens:**
  - When a horizontal drag on the bars passes the threshold → the selection moves one day (toward the start = earlier; mirrored in RTL), one step per gesture, with a tick haptic; crossing the week start shows the previous week with its last day selected; never onto a day after today.
  - When the drag is mostly vertical → Home scrolls; the selection is unchanged.
  - A drag that starts at the screen edge belongs to the system back gesture (exits from Home); the bars sit inside the card, and ‹ › and tapping a day are the non-gesture routes.
  - Screen readers get "Previous day" / "Next day" actions on the bars.
  - The selection (one date) survives tab switches, rotation and process death, and follows the date: at midnight "today" moves and nothing selected becomes a future day.
- **Not shown in the design because:** gestures and persistence have no still picture.

#### ⑩ Day cell — press and long-press

- **State:** Home · pressing a day
- **Concern:** behaviour · state change · failure
- **Requirement:** REQ-HOME-2 R16, R18, R20, C19, C20, C22
- **What happens:**
  - When a day is held for about 120 ms → the bubble "$8.00 · hold to add" shows above it; a quick tap only selects (Q12).
  - When the hold reaches the system long-press time → long-press haptic, Quick log opens dated that day at the current time of day (today = now); the bubble goes away.
  - When Quick log is saved or cancelled → Home returns to the same week and day; a saved entry updates bars, caption, totals and list; Cancel saves nothing.
  - Days after today ignore press and long-press. Quick log opens only behind the PIN gate; nothing draws above the lock.
  - Screen readers get an "Add entry on {date}" action on each selectable day.
- **Not shown in the design because:** timing, haptics and the opened flow are not visible in one frame.

#### ⑪ Value label

- **State:** Home · selected day
- **Concern:** rule · edge case
- **Requirement:** REQ-HOME-2 R18, C28
- **What happens:**
  - The selected day shows its total above its bar; while another day is pressed, only the pressed day's label shows.
  - When the full amount is wider than the day cell → whole units ("$62"), then the short form ("$1.2K", "$999.9M", rounded down); the full amount stays in the caption.
  - The label stays centred over its day and is moved inward so it never leaves the card; a day with no spend shows no label.
- **Not shown in the design because:** abbreviation depends on the amount, the font scale and the cell width.

#### ⑫ Caption row — open the day in Journal

- **State:** Home · any selected day
- **Concern:** behaviour · navigation
- **Requirement:** REQ-HOME-2 R17, C21
- **What happens:**
  - When tapped → Journal opens filtered to that day (the same state as picking it in Journal's week strip).
  - Back (system or the Home tab) → Home with the same week and day; Home stays the root (tab → Home → exit).
  - When the user leaves Journal for another tab → the day filter is cleared (Q11); a filter the user set in Journal itself is kept as today.
  - Announced as a button "Open {date} in Journal".
- **Not shown in the design because:** it is a navigation outcome.

#### ⑬ Bar motion and haptics

- **State:** Home · week card
- **Concern:** behaviour · accessibility
- **Requirement:** REQ-HOME-2 R19, R20, C23
- **What happens:**
  - When the card first appears or the displayed week changes → bars grow from the baseline over `motion.screenDurationMillis`; the selected fill and cell tint change over `motion.fadeDurationMillis`.
  - When reduce motion is on (animator duration scale 0) → every change applies immediately.
  - Haptics follow the system touch-feedback setting.
- **Not shown in the design because:** motion and haptics are not visible in a still image.

#### ⑭ Empty day — add for that day

- **State:** Home · selected day with no entries
- **Concern:** rule
- **Requirement:** REQ-HOME-2 R9, C27
- **What happens:** When the empty-day **Add** under the card is tapped → Quick log opens dated the selected day (the same date rule as ⑩), not today.
- **Not shown in the design because:** the date the action uses is invisible.

#### ⑮ Pace line and Why? only on the current week

- **State:** Home · current vs past week
- **Concern:** rule
- **Requirement:** REQ-HOME-2 R15, C18
- **What happens:** When a past week is shown → no pace line and no Why? (safe-to-spend is a current-month figure); the card is shorter. Returning to the current week brings them back, collapsed.
- **Not shown in the design because:** the rule is about when the element is absent.

---

## REQ-PRD-1 additions — capture core (phase A final; capture row and People card: phases B, C)

> From the REQ-PRD-1 pipeline run (TD-PRD-1). Images: `../screenshots/screens/prd/` (`<state>-light|dark.png`,
> stress `<state>-font130|font200|compact|landscape|long.png`, `<state>-annotated.png`). The capture row and
> People card are approved designs built in phases B and C; their stress pass runs in those runs.

**Placement (top to bottom):** header → budget banner (80%: warning, 100%+: "used up", R21) → budget ring → **capture row** → **Due card** → week card → active event → **People card** →
quick access → Recent. Existing REQ-HOME-2 sections are unchanged.

### States

| State | Condition | Requirement |
|-------|-----------|-------------|
| Full | budget ≥ 80%, ≥ 1 due item, ≥ 1 open balance, entries exist | R4, R5, R13, R21 |
| Over budget | spent ≥ budget → "used up" banner | R21 |
| Due collapsed | > 3 due items → 3 rows + **Show all (n)**; overdue rows in danger colour | R5 |
| Quiet | no due item, no open balance, budget < 80% → no Due card, People card or banner | R5, R13, R21 |
| AI not downloaded | model absent → one **Turn on Voice & Scan** button with size | R25 |
| No offline capture | phone cannot run the model → no capture row | R9, C4 |
| Due swipe skip | swipe a Due row left → **Skip this time** | R4 |
| Due skip-undo | Skip → row removed, snackbar with **Undo** | R4 |
| Recent swipe right | reveals **Log again** | R3, R3a |
| Recent swipe left | reveals **Edit** and **Delete** | R3a |
| Recent delete confirm | Delete → dialog; nothing deleted until confirmed | R3a, C10a |

### Behaviour

- Capture row holds only **Voice** and **Scan receipt**; no Add button beside the mic (R9a). Adding by
  typing stays on the bottom-bar Add button.
- Due card: oldest first, at most 3 rows then **Show all (n)**; **Log** opens Add expense prefilled with
  the due date; nothing is added without the user (R4, R5).
- Recent swipe: a swipe only reveals its actions; release before the threshold snaps back; tapping
  elsewhere or scrolling closes it; one row open at a time; tap still opens detail; each action is a
  TalkBack custom action (R3a, C10b). Swipe is Home-only; Journal rows stay tap-only.
- People card: up to 3 people sorted by their oldest open item, then **See all**; old-loan nudge on a row (R13, R18).
- While locked, none of the new cards or banners show (R24).

![Home full](../screenshots/screens/prd/home-full-light.png) ![annotated](../screenshots/screens/prd/home-full-annotated.png)
![Due swipe skip](../screenshots/screens/prd/due-swipe-skip-annotated.png) ![Recent swipe left](../screenshots/screens/prd/recent-swipe-left-annotated.png)

### Stress behaviour (phase A)

| Variant | Result | Rule |
|---------|--------|------|
| 130% / 200% font | Home scrolls (lazy list); banner text wraps over several lines | Banner: at ≥ 130% font the **View** action moves under the message instead of squeezing it |
| 200% font, delete dialog | Long entry names make the title tall | Dialog title is the entry note capped at 2 lines with ellipsis; the body scrolls; Cancel/Delete stay visible |
| Compact 360×640 | Due card and Recent stay readable; nothing clipped (list scrolls) | — |
| Landscape 844×390 | Same single column, scrolls | — |
| Longest content (999,999,999.99, long notes) | Amount never truncates; the name wraps | Due and Recent row titles: max 2 lines, ellipsis; amount keeps its full width |
| Revealed row | Actions cover the row's trailing side; the name may be clipped while open | Expected while open; closing restores it |

### Annotations (REQ-PRD-1 phase A)

Numbers match the markers on `home-full-annotated.png`, `due-swipe-skip-annotated.png` and
`recent-swipe-left-annotated.png`.

#### ❶ Budget banner
- **Requirement:** R21 · TD `BudgetAlert`
- When the month's spend is < 80% of the budget, or no budget is set → no banner.
- When 80–99% → warning banner "You've used n% of this month's budget"; at ≥ 100% → danger banner "This month's budget is used up: $spent of $budget".
- **View** opens Monthly budget. The banner never shows before the budget data has loaded.

#### ❷ Due card
- **Requirement:** R4, R5
- When repeat rules have loaded and none is due by the end of today → the card is not drawn (no empty frame). While loading → not drawn either; nothing else on Home moves when it appears.
- Rows: oldest due date first; an overdue date shows "overdue · Nov 1" in the danger colour; at most 3 rows, then **Show all (n)** expands the full list in place.
- **Log** → Add expense prefilled with the rule's amount, currency, category, note and the due date. After save, the item leaves Due and the next date is counted from the due date (a bill 2 months late shows its next missed month).
- Deleting the entry a repeat was set on stops that repeat (the dialog says so); logged copies are ordinary entries.

#### ❸ Due card count
- **Requirement:** R5
- Header count uses plurals ("1 bill", "2 bills") and counts all due items, not only the visible 3.

#### ❹ Skip this time
- **Requirement:** R4 · TD Q4, Q5
- Swipe left on a Due row reveals **Skip this time**; tapping it removes the row at once (others stay) and shows a snackbar "Rent skipped for Dec 1" with **Undo** for 4 s. Undo puts the item back in date order. The card disappears only when no item remains.
- TalkBack: custom action "Skip this time" on the row.

#### ❺ Due row gestures
- **Requirement:** R3a
- Swiping right on a Due row does nothing (only left reveals). A partial drag below the threshold snaps back. Only one row (Due or Recent) is open at a time.

#### ❻ Recent swipe actions
- **Requirement:** R3, R3a · C10a, C10b
- Right → **Log again**: Add expense with a copy dated now; the original is unchanged.
- Left → **Edit** (existing edit screen) and **Delete** → confirm dialog "Delete "<note>"?"; the row is removed only after the delete has finished; a failure keeps the row and shows the error toast. No undo after confirming.
- TalkBack custom actions: Log again, Edit, Delete. A tap still opens the detail; a vertical scroll never opens a row.

#### ❼ Open row and back
- **Requirement:** R3a · navigation
- System back closes an open row first; the next back follows the root rule (exit). Scrolling the list or tapping elsewhere closes it. Rotation and process death close it (not saved).
- While the PIN lock shows, none of the new cards, banners or dialogs draw above it (R24).

### Capture row — phase B annotations

![Turn on Voice & Scan, annotated](../screenshots/screens/prd/home-capture-annotated.png)

| # | Component | Edge case / concern | What happens | Requirement |
|---|-----------|---------------------|--------------|-------------|
| ❶ | Capture row | availability not yet known; large text | the row renders only once availability is known (no flash of **Turn on** before **Voice / Scan receipt**); three states: Voice + Scan receipt (ready), one **Turn on Voice & Scan** button with the size (supported, not downloaded; opens On-device AI, back returns Home), nothing (unsupported); at ≥ 130% text the size moves under the label | R9, R9a, R25, C4, C4a, C28 |
