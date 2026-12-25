# 04 · Add Expense

**Flow:** Quick Log · core  
**Purpose:** Log an expense in under 5 seconds. Two sub-screens: Amount, then Details.

---

## States

| State | Light | Dark | Implementation |
|---|---|---|---|
| Amount · typed | ![](../screenshots/screens/add-amount.png) | — no dark mockup | `AddExpenseScreenshotTest.add_amount` `AddExpenseScreenshotTest.add_amount_dark` |
| Amount · locked (expense recorded for a plan item) | — no mockup | — no mockup | `AddExpenseScreenshotTest.add_amount_locked` |
| Amount · $0 validation | ![](../screenshots/screens/add-zero.png) | — no dark mockup | `AddExpenseScreenshotTest.add_zero` |
| Details · with @ tag | ![](../screenshots/screens/add-details.png) | — no dark mockup | `AddExpenseScreenshotTest.add_details` `AddExpenseScreenshotTest.add_details_dark` |
| Details · event expense left out of the list | — no mockup | — no mockup | `AddExpenseScreenshotTest.add_details_event_only` |
| Link to sheet (@ tag) | ![](../screenshots/screens/edge-tag.png) | — no dark mockup | `AddExpenseScreenshotTest.edge_tag` |

## Behavior & interactions

- Locked entry: an expense recorded for a plan item (Must-have / Nice-to-have) opens for editing with the digit keys dimmed and inert, the currency chip inert and the note read-only; category, date and event stay editable (REQ-PLN-1 E5, C23).

- Sub-screen 1 (Amount): keypad auto-opens; amount is large + centered. The eyebrow row reads
  "AMOUNT" on the left and the currency code + chevron (e.g. "USD ▾") right-aligned on the same
  row — tapping it opens the currency sheet; this replaces a separate currency-selector row
  above the amount, saving a full row of vertical space. Category chips are capped at a fixed
  row count per section (2 rows default categories, 1 row custom categories) and swipe
  horizontally within each section to reveal more — not an unbounded wrap — so the keypad and
  Save/Next always stay pinned at the bottom regardless of category count. "Food" pre-selected.
- Category chips include **Income** categories (Income / Salary / Gift) alongside Expense categories in the same single-select row — there is no separate expense/income toggle. Direction (`RecordType.EXPENSE` vs `INCOME`) is derived purely from the selected category.
- Income entries render their amount in **success green** wherever they surface (this screen's read-back, Home recent list, Journal) instead of `ink` — see Color tokens below.
- Input rules: whole part ≤ 7 digits, fraction ≤ 2; single decimal; leading zeros stripped (except “0.”); commas grouped live.
- canProceed = value > 0. Save (quick-commit) and Next are disabled until amount > $0.
- Tapping a disabled action shakes the field (±4dp) and shows “Amount must be greater than $0”.
- Save → quick-commits with default category, slides back to Home, fires success toast.
- Next → Details. Details amount is read-only at top, tap to return and edit (value persists).
- Sub-screen 2 (Details): category required; date defaults to today (future allowed); note optional ≤ 200 chars; @ tag optional.
- @ tag field is hidden when there are no active events or loans; otherwise optional. One link only (Event OR Loan).
- Link-to sheet: each plan row shows its own type icon — Calendar (Event), Plane (Trip), People (Group) — the same glyphs the Plans hub uses; loans keep the loan icon (requester, 2026-12). Baseline: `AddExpenseScreenshotTest.edge_tag`.
- Event tag on an expense: an **Include in expense list** switch row (on by default) sits under the tag field. Off keeps the expense in the event's Spent only — out of Journal, Home, Reports and the monthly budget (REQ-PLN-1 E12). Baseline: `AddExpenseScreenshotTest.add_details_event_only`.
- Back from Amount with no value: silent navigation, no save, no prompt.

## Component composition · M3 mapping

| Component | Role | Compose / M3 |
|---|---|---|
| Amount entry (keypad + validation) | Numeric input, Inter keys, Save/Next | `custom (no M3 keypad)` |
| Category chip group | Single-select, fixed rows (2 default / 1 custom) + per-section horizontal swipe | `FilterChip (shape = CircleShape)` |
| Full-screen — Date & time | Month calendar + time spinner, future notice | see [date-time-picker.md](../components/date-time-picker.md) |
| Bottom sheet — Tag picker | Events/Loans, mutually exclusive | `ModalBottomSheet` |
| Toast | “Expense saved” confirmation | `Snackbar` |
| Button (primary, lg) | Save on Details | `Button` |

## Tokens applied

**Type**

- Display amount — Inter 64sp / -0.025em
- Keypad keys — Inter 22sp
- $ glyph ≈0.47× figure in clay
- decimal .00 in ink3
- Read-only amount (Details) — Inter 26sp

**Color**

- empty figure = muted2 #BDBDBD, $ stays clay
- helper / shake text = clay (error affordance)
- tag = #FB8C00
- income amount = success `#4CAF50` (light) / `#81C784` (dark) · expense amount = `ink`

**Shape · spacing**

- Keypad 3-col grid, gap 8dp, key radius 12dp
- Save/Next radius 14dp
- FAB shadow 0 8 20 rgba(3,155,229,.28)

## Edge cases & error states

### Draft restore

![Draft restore](../screenshots/screens/edge-draft.png)

App force-closed mid-entry → draft auto-saved. On relaunch, before PIN: Continue / Discard (no auth required).

### Note at 200 cap

![Note at 200 cap](../screenshots/screens/edge-note.png)

Note hard-capped at 200 chars; counter turns to error color at the limit; further input ignored.

### @ tag mutual exclusion

![@ tag mutual exclusion](../screenshots/screens/edge-tag.png)

Picking an Event greys out & disables the Loans group (and vice-versa). Clear resets both.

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
| Add · Amount | ![](../screenshots/screens/v2/Add-Amount-light.png) | ![](../screenshots/screens/v2/Add-Amount-dark.png) | ![](../screenshots/screens/v2/Add-Amount-annotated.png) |
| Add · $0 validation | ![](../screenshots/screens/v2/Add-Zero-light.png) | ![](../screenshots/screens/v2/Add-Zero-dark.png) | ![](../screenshots/screens/v2/Add-Zero-annotated.png) |
| Add · Details | ![](../screenshots/screens/v2/Add-Details-light.png) | ![](../screenshots/screens/v2/Add-Details-dark.png) | ![](../screenshots/screens/v2/Add-Details-annotated.png) |
| Add · Date & time | ![](../screenshots/screens/v2/Add-DateTime-light.png) | ![](../screenshots/screens/v2/Add-DateTime-dark.png) | ![](../screenshots/screens/v2/Add-DateTime-annotated.png) |
| Add · Many categories | ![](../screenshots/screens/v2/Add-ManyCategories-light.png) | ![](../screenshots/screens/v2/Add-ManyCategories-dark.png) | ![](../screenshots/screens/v2/Add-ManyCategories-annotated.png) |
| Add · Foreign currency | ![](../screenshots/screens/v2/Add-Foreign-light.png) | ![](../screenshots/screens/v2/Add-Foreign-dark.png) | ![](../screenshots/screens/v2/Add-Foreign-annotated.png) |

### Scrolling and stress behaviour

Areas not listed as scrolling are fixed and must fit in every variant. Stress artboards are **not yet drawn** for this screen: the behaviour below is the contract, and each screen gets a stress screenshot test (compact 360×640, 130% and 200% font, landscape 844×390, long content) when implemented.

| Variant | Behaviour |
|---|---|
| Scroll / pinned | Amount step: keypad pinned at the bottom, everything above it scrolls. Details: the form scrolls, **Save expense** is pinned above the system bar. |
| Compact 360×640 | Keypad keys shrink to a 48dp minimum; the category chip row stays visible; the amount area shrinks (amount font scales down) before anything is pushed off. |
| Font 200% | Keypad digits stay 48dp-high; labels above wrap; Save/Next never wrap below 1 line (shortened to icons with labels in a tooltip only as a last resort). |
| Long content / localisation | Amount 999,999,999.99 scales the amount text down (min 28sp); notes cap at 200; category names ellipsise at 14 chars in chips with a full name on long-press. |
| Expanded / landscape | Landscape: amount + chips left, keypad right; tablet: sheet-style centred column, max width 480dp. |

### Annotations

Numbers match the markers on the annotated images. Only product concerns the design cannot show are listed; layout, tokens and sizes live in the sections above and in the images.

#### ① Amount entry rules

- **State:** Add · Amount
- **Concern:** rule · edge case
- **Requirement:** REQ-LOG-1 R4
- **What happens:**
  - When a third decimal is typed → ignored.
  - When the value would exceed 999,999,999.99 → the last digit is ignored.
  - When the amount is wider than the area → the font scales down to 28sp, then clips from the left with the decimals kept visible.
  - When the home currency has no decimals (e.g. JPY) → the decimal key is hidden.
- **Not shown in the design because:** Limits depend on input.
- **Open question:** Q: JPY/0-decimal currencies vs the two-decimals rule.

#### ② Quick commit

- **State:** Add · Amount
- **Concern:** behaviour
- **Requirement:** REQ-LOG-1 R2, R12
- **What happens:**
  - When Save is tapped with a valid amount → the expense is saved with the highlighted category and the screen returns to where Add was opened; the new entry shows without refresh.
  - Save and Next are disabled at 0 and announce why to screen readers.
- **Not shown in the design because:** Result and destination happen after the tap.
- **Open question:** Q2: default category = last used.

#### ③ Zero validation

- **State:** Add · $0 validation
- **Concern:** rule
- **Requirement:** REQ-LOG-1 R3
- **What happens:**
  - When the amount is 0 and Save/Next is tapped → this message shows and is announced; it clears as soon as the amount > 0.
- **Not shown in the design because:** Shown here, but the trigger (tapping a disabled action) is not.

#### ④ Date and time

- **State:** Add · Date & time
- **Concern:** rule · edge case
- **Requirement:** REQ-LOG-1 R8
- **What happens:**
  - When Apply is tapped → Details shows the date/time and the entry regroups under that day.
  - Future dates are not selectable; times follow the device 12/24-hour setting; midnight is 12:00 AM.
- **Not shown in the design because:** Defaults, future-date rule and locale format are not drawn.
- **Open question:** Q1: block future dates.

#### ⑤ Many categories

- **State:** Add · Many categories
- **Concern:** behaviour
- **Requirement:** REQ-LOG-1 R6
- **What happens:**
  - When there are more categories than fit → the row scrolls horizontally with an edge fade; the count and "Swipe for more" hint stay visible; the selected chip scrolls into view.
  - With TalkBack the row exposes each chip as a radio in a group.
- **Not shown in the design because:** Scrolling and fade are motion.

#### ⑥ Manual exchange rate

- **State:** Add · Foreign currency
- **Concern:** rule · privacy
- **Requirement:** REQ-LOG-1 R9, R10
- **What happens:**
  - When the rate is edited → "Counts as" updates live: amount × rate, rounded half-up to 2 decimals; rate must be > 0, max 4 decimals; Save is disabled otherwise.
  - The rate is stored with the entry and is never fetched online.
- **Not shown in the design because:** Validation and rounding are not visible.

#### ⑦ Note cap

- **State:** Add · Details
- **Concern:** rule
- **Requirement:** REQ-LOG-1 R7
- **What happens:**
  - When 200 characters are reached → input stops; the counter turns to the warning colour from 180.
  - The event tag field appears only when an active event exists; leaving Details with edits keeps a draft restored on next launch.
- **Not shown in the design because:** Cap, tag visibility and drafts happen over time.

<!-- v2-redesign:end -->
