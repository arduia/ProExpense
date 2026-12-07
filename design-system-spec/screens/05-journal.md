# 05 · Journal

**Flow:** Browse history  
**Purpose:** Diary-style spending history, grouped by day, always expanded. All-time, no cutoff.

---

## States

### Date-grouped

![Date-grouped](../screenshots/screens/journal-list.png)

## Behavior & interactions

- Entries grouped by expense date (days always expanded — no collapsing). Within a day, newest-created first.
- Each day header shows a Inter date + mono daily total.
- Search (keyword / note / amount) + category filter chips at the top.
- When search is active the list flattens (no day grouping); rows show amount, category, date, note.
- Tap an entry → Journal Detail. Long-press an entry → Quick-note bottom sheet (type + save without leaving the list).
- Category filter mirrors the category catalogue; “All” default.
- **Mixed row kinds (new, previously undocumented):** Journal is the full history browse, so —
  unlike Home Recents — every kind renders here: Expense, Income, Shared Cost splits, and Debt
  Lent/Owed. A Split or Debt row swaps its badge for a fixed kind icon (not the linked record's
  bookkeeping category) and its title for a type-specific label instead of the category fallback:
  a split reads **"Split · \<name\>"** (or "Shared split" when unnamed), a debt reads **"Lent to
  \<person\>"** / **"Owe \<person\>"**, with the subtitle's leading word matching ("Shared split",
  "Lent", "Owe"). Amount color follows the same cash-flow convention as Expense/Income for both —
  Split and Debt-Lent render in the neutral ink tone, Debt-Owed also renders neutral here (Home
  Recents is the one screen that emphasizes Owe in success green — see `03-home.md`). Tapping a
  Split or Debt row navigates to that feature's own detail (Shared Costs Summary / Debt Detail)
  instead of the generic edit sheet. Full rules: `components/transaction-row.md`.

## Component composition · M3 mapping

| Component | Role | Compose / M3 |
|---|---|---|
| Search field | Keyword/amount search, clearable | `BasicTextField` |
| Filter chip row | Category filter (All + cats + More) | `FilterChip` |
| Day group header | Serif date + mono total | `custom Row` |
| Transaction row | Badge · note · meta · amount · tag | `custom Row in LazyColumn` |
| Bottom sheet — Quick note | Long-press inline note | `ModalBottomSheet` |

## Tokens applied

**Type**

- Screen title — Inter 28sp
- Day header — Inter 18sp / -0.01em
- Daily total — Geist Mono 12sp muted
- Row amount — Inter 18sp
- Meta — Manrope 11.5sp muted

**Color**

- filter chip active = ink fill / paper-warm text
- event tag = #FB8C00
- divider line2 rgba(33,33,33,.06)

**Shape · spacing**

- Search field radius 14dp
- filter chip radius 99dp
- row pad 12×8dp, badge 38dp

## Edge cases & error states

### No results

![No results](../screenshots/screens/edge-search.png)

Search with no matches → centered illustration “No matches”, echoes the query, suggests a different keyword/amount/note.

### Long-press quick note

![Long-press quick note](../screenshots/screens/edge-quicknote.png)

Long-press opens a Quick-note sheet pinned to that entry; Save writes the note and dismisses without navigating.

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
| Journal | ![](../screenshots/screens/v2/Journal-B-WeekStrip-light.png) | ![](../screenshots/screens/v2/Journal-B-WeekStrip-dark.png) | ![](../screenshots/screens/v2/Journal-B-WeekStrip-annotated.png) |
| Journal · filtered | ![](../screenshots/screens/v2/Journal-B4-Filtered-light.png) | ![](../screenshots/screens/v2/Journal-B4-Filtered-dark.png) | ![](../screenshots/screens/v2/Journal-B4-Filtered-annotated.png) |
| Journal · search results | ![](../screenshots/screens/v2/Journal-F2-Search-light.png) | ![](../screenshots/screens/v2/Journal-F2-Search-dark.png) | ![](../screenshots/screens/v2/Journal-F2-Search-annotated.png) |
| Journal · search recent | ![](../screenshots/screens/v2/Journal-F2a-Recent-light.png) | ![](../screenshots/screens/v2/Journal-F2a-Recent-dark.png) | ![](../screenshots/screens/v2/Journal-F2a-Recent-annotated.png) |
| Journal · search no results | ![](../screenshots/screens/v2/Journal-F2b-NoResults-light.png) | ![](../screenshots/screens/v2/Journal-F2b-NoResults-dark.png) | — |
| Journal · filter, no matches | ![](../screenshots/screens/v2/Journal-F1-NoMatches-light.png) | ![](../screenshots/screens/v2/Journal-F1-NoMatches-dark.png) | — |
| Journal · empty day | ![](../screenshots/screens/v2/Journal-B2-EmptyDay-light.png) | ![](../screenshots/screens/v2/Journal-B2-EmptyDay-dark.png) | — |
| Journal · empty today | ![](../screenshots/screens/v2/Journal-E1-EmptyToday-light.png) | ![](../screenshots/screens/v2/Journal-E1-EmptyToday-dark.png) | ![](../screenshots/screens/v2/Journal-E1-EmptyToday-annotated.png) |
| Journal · empty week | ![](../screenshots/screens/v2/Journal-E2-EmptyWeek-light.png) | ![](../screenshots/screens/v2/Journal-E2-EmptyWeek-dark.png) | — |
| Journal · Date range | ![](../screenshots/screens/v2/Journal-DateRange-light.png) | ![](../screenshots/screens/v2/Journal-DateRange-dark.png) | ![](../screenshots/screens/v2/Journal-DateRange-annotated.png) |

### Scrolling and stress behaviour

Areas not listed as scrolling are fixed and must fit in every variant. Stress artboards are **not yet drawn** for this screen: the behaviour below is the contract, and each screen gets a stress screenshot test (compact 360×640, 130% and 200% font, landscape 844×390, long content) when implemented.

| Variant | Behaviour |
|---|---|
| Scroll / pinned | Header band, week strip and chip row scroll away with the list on small heights (strip stays pinned on ≥ 640dp heights); search field and bottom nav pinned. |
| Compact 360×640 | Week strip cells 44dp → 48dp touch targets with 0 gap; chip row stays one line with fade. |
| Font 200% | Week strip digits stay one line (date digits only), weekday initials may hide; entry rows wrap notes to 2 lines; amounts never wrap. |
| Long content / localisation | Long notes ellipsise on 1 line in rows (2 in detail); highlight keeps the matched part visible by centring the ellipsis around it; 999,999,999.99 amounts shrink or move to their own line. |
| Expanded / landscape | Tablet: list max width 640dp; landscape: week strip above, list scrolls beneath. |

### Annotations

Numbers match the markers on the annotated images. Only product concerns the design cannot show are listed; layout, tokens and sizes live in the sections above and in the images.

#### ① Week strip

- **State:** Journal
- **Concern:** behaviour · edge case
- **Requirement:** REQ-HIS-1 R2
- **What happens:**
  - When prev/next is tapped → the week changes by 7 days; next is disabled for the current week.
  - When a day cell is tapped → it is selected and the list scrolls to that day header.
  - The dot means at least one entry exists (respects the active filter); the dot never encodes an amount.
- **Not shown in the design because:** Navigation limits and what the dot means are behaviours.

#### ② Day totals

- **State:** Journal
- **Concern:** rule
- **Requirement:** REQ-HIS-1 R3, R16
- **What happens:**
  - A day total always equals the sum of the listed entries (after the filter) in the home currency, to two decimals.
  - After an edit or delete elsewhere → totals update without leaving the screen.
- **Not shown in the design because:** Consistency invariant (the old design showed a wrong Today total).

#### ③ Category filter

- **State:** Journal · filtered
- **Concern:** state
- **Requirement:** REQ-HIS-1 R4, R9
- **What happens:**
  - When a category is selected → list, header total and strip dots all follow it; Clear filter resets to All.
  - The chosen filter survives going to detail and back but not leaving the Journal tab.
- **Not shown in the design because:** What survives navigation is not visible.

#### ④ Search field

- **State:** Journal · search results
- **Concern:** behaviour · privacy
- **Requirement:** REQ-HIS-1 R5, R6, R8
- **What happens:**
  - When typing → results update after 250 ms of no input; matching covers note, category, amount and date text.
  - When submitted (keyboard Search) → the term is saved to Recents (max 5, newest first, deduped); stored on this device only and cleared by Clear data.
  - Cancel closes search and restores the previous list and scroll position.
- **Not shown in the design because:** Debounce, storage and restoration are not visible.
- **Open question:** Q1: search within the active category as a removable tag.

#### ⑤ Recents

- **State:** Journal · search recent
- **Concern:** behaviour
- **Requirement:** REQ-HIS-1 R5
- **What happens:**
  - When a recent is tapped → it fills the field and searches; the × removes only that item; Clear all removes all with no confirm (low risk).
  - With no recents → the section is hidden; only category suggestions show.
- **Not shown in the design because:** Empty and delete behaviours.

#### ⑥ Log again chips

- **State:** Journal · empty today
- **Concern:** rule
- **Requirement:** REQ-HIS-1 R10
- **What happens:**
  - Chips are the most frequent (note or category) entries from the last 7 days, max 3, with their last amount; one tap logs that entry dated today and shows an Undo toast (5 s).
  - With no entries in the last 7 days → the chips row is hidden.
- **Not shown in the design because:** Selection rule and the undo are not drawn.
- **Open question:** Q3: amount used for a repeated entry.

#### ⑦ Date range

- **State:** Journal · Date range
- **Concern:** rule
- **Requirement:** REQ-HIS-1 R13
- **What happens:**
  - Apply is disabled until both From and To are set and From ≤ To; presets set both; Clear returns to the week view.
  - An applied range shows "May 04 – May 18 · Clear" in place of the week strip.
- **Not shown in the design because:** Validation and the applied state.
- **Open question:** Q2: where the applied range is shown.

<!-- v2-redesign:end -->

### REQ-UI-3 — week strip gestures (draft, stage 2)

> Stage 2 draft for the approved option A. States and behaviour only; annotations, stress variants and the promoted images come in stage 4. Canvas: none (drawn over the Roborazzi baselines).

| State | Behaviour | Requirement |
|-------|-----------|-------------|
| Past week | A **This week** pill (`ProThisWeekPill`) sits at the end of the header row; tap returns to the current week with today selected. Absent on the current week. | R2 · C4 |
| Swipe | A horizontal swipe on the strip card moves one week (toward the start side → previous), mirrored in RTL; no week after the current one; light haptic; the list below keeps scrolling vertically. | R1 · C1–C3 |
| Held day | Holding a day (not after today) highlights its cell and shows the hold bubble "Hold to add · Wed, May 20"; releasing after the long-press time opens Quick log dated that day (that date at the current time of day; today = now). Days after today are inert. | R3 · C5 · C6 |

Components: `ProWeekStepperHeader`, `ProThisWeekPill` (extract), `Modifier.weekSwipe` (extract), `proSelectableLongClickable`, `ProHoldBubble` (extract). Tokens: as Home's week card (`primary`, `primaryTint`, `shapes.chip`, `motion`).


#### REQ-UI-3 annotations (stage 4)

Images: `requi3-journal-pastweek-{light,dark}.png`, `requi3-journal-held-{light,dark}.png`, `requi3-journal-held-annotated.png`, stress `requi3-journal-pastweek-fs200-light.png` (200% font) and `requi3-journal-pastweek-rtl-light.png` (RTL).

**① Week strip card — swipe** (R1 · C1–C3)
- When the user swipes toward the start side → previous week; toward the end side → next week; mirrored in RTL.
- When the shown week is the current week and the user swipes to the future → nothing, no haptic.
- A drag that is mostly vertical is not claimed: the list keeps scrolling. A swipe never changes the day filter beyond what a week change does today.
- Stress: nothing in the strip is cropped at 200% — the pill wraps under the label and the cells grow (see `fs200`).

**② Day cell — long-press** (R3 · C5 · C6)
- When a day up to today is held past the long-press time → the day is selected and Quick log opens dated that day (that date at the current time of day; today = now). Back or Save returns to Journal on the same week with the day selected.
- When a day after today is held or tapped → nothing.
- Quick log never saves by itself; dismissing it saves nothing.
- Accessibility: every selectable day exposes the custom action "Add entry on {date}"; a tap still toggles the filter.

**③ This week pill** (R2 · C4)
- When the shown week is not the current week → the pill is visible; tap → current week, today selected.
- When it is the current week → no pill (the header does not reserve its space).

**④ Empty day Add entry** (Q5 default)
- When a day with no entries is open and the user taps Add entry → Quick log opens dated that day (same callback as ②).

**Motion / reduce motion** (R7): week change cross-fades in about 150 ms; with reduce-motion it is immediate. The step haptic fires only when the week actually changes.
