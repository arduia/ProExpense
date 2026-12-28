# 05 · Journal

**Flow:** Browse history  
**Purpose:** Diary-style spending history, grouped by day, always expanded. All-time, no cutoff.

---

## States

### Date-grouped

![Date-grouped](../screenshots/screens/journal-list.png)

### Week and month from other days (REQ-MORE-4)

| State | Shows when | Light | Dark | Implementation |
|---|---|---|---|---|
| Weeks from Sunday, months from day 15 | another start of the week or month is chosen | ![](../screenshots/screens/calendar-start-journal-day15-light.png) | ![](../screenshots/screens/calendar-start-journal-day15-dark.png) | `CalendarStartScreenshotTest.journal_day15` `CalendarStartScreenshotTest.journal_day15_dark` |

Long dates: ![](../screenshots/screens/calendar-start-journal-day15-long.png)

Built differently from the image: the day spinner keeps the selected day in the centre (REQ-HIS-2 R14), so its seven days are not the seven of the week; the image drew them as Sunday to Saturday. The dates above it are the week.

## Behavior & interactions

- **Start of the week and month (REQ-MORE-4):** the week above the days and the top line's month follow the chosen days; a month that starts on another day is named by its dates.

- Entries grouped by expense date (days always expanded — no collapsing). Within a day, newest-created first.
- Each day header shows a Inter date + mono daily total.
- Search (keyword / note / amount) + category filter chips at the top.
- When search is active the list flattens (no day grouping); rows show amount, category, date, note.
- Tap an entry → Journal Detail. Long-press an entry → Quick-note bottom sheet (type + save without leaving the list).
- Category filter mirrors the category catalogue; “All” default.
- **Mixed row kinds (new, previously undocumented):** Journal is the full history browse, so —
  unlike Home Recents — every kind renders here: Expense, Income, Shared Cost splits, and Loan
  Lent/Owed. A Split or Loan row swaps its badge for a fixed kind icon (not the linked record's
  bookkeeping category) and its title for a type-specific label instead of the category fallback:
  a split reads **"Split · \<name\>"** (or "Shared split" when unnamed), a loan reads **"Lent to
  \<person\>"** / **"Owe \<person\>"**, with the subtitle's leading word matching ("Shared split",
  "Lent", "Owe"). Amount color follows the same cash-flow convention as Expense/Income for both —
  Split and Loan-Lent render in the neutral ink tone, Loan-Owed also renders neutral here (Home
  Recents is the one screen that emphasizes Owe in success green — see `03-home.md`). Tapping a
  Split or Loan row navigates to that feature's own detail (Shared Costs Summary / Loan Detail)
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
| Swipe *(replaced by the date spinner, REQ-HIS-2 Amendment 1)* | A horizontal swipe on the strip card moves one week (toward the start side → previous), mirrored in RTL; no week after the current one; light haptic; the list below keeps scrolling vertically. | R1 · C1–C3 |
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

---

## REQ-HIS-2 — Journal by week (approved)

> Option A4, compact week. Approved. Images are in `design-system-spec/screenshots/screens/`, light and dark. Where this section conflicts with the states above, this section wins.

## States

| State | Condition | Light | Dark | Implementation |
|---|---|---|---|---|
| This week | opened, or **This week** tapped | ![](../screenshots/screens/journal-spinner-open-light.png) | ![](../screenshots/screens/journal-spinner-open-dark.png) | `JournalScreenshotTest.journal_week` `JournalScreenshotTest.journal_week_dark` |
| Scrolled | list scrolled past the header | ![](../screenshots/screens/journal-spinner-scrolled-light.png) | ![](../screenshots/screens/journal-spinner-scrolled-dark.png) | `JournalScreenshotTest.journal_scrolled` `JournalScreenshotTest.journal_scrolled_dark` |
| Past week | another week shown | ![](../screenshots/screens/journal-spinner-past-light.png) | ![](../screenshots/screens/journal-spinner-past-dark.png) | `JournalScreenshotTest.journal_past_week` `JournalScreenshotTest.journal_past_week_dark` |
| One day | a day tapped | ![](../screenshots/screens/journal-spinner-day-light.png) | ![](../screenshots/screens/journal-spinner-day-dark.png) | `JournalScreenshotTest.journal_one_day` `JournalScreenshotTest.journal_one_day_dark` |
| Empty day | chosen day has no entry | ![](../screenshots/screens/journal-spinner-empty-light.png) | ![](../screenshots/screens/journal-spinner-empty-dark.png) | `JournalScreenshotTest.journal_empty_day` `JournalScreenshotTest.journal_empty_day_dark` |
| Empty week | shown week has no entry | ![](../screenshots/screens/journal-empty-week-light.png) | ![](../screenshots/screens/journal-empty-week-dark.png) | `JournalScreenshotTest.journal_empty_week` `JournalScreenshotTest.journal_empty_week_dark` |
| First use | no entry at all | ![](../screenshots/screens/journal-first-use-light.png) | ![](../screenshots/screens/journal-first-use-dark.png) | `JournalScreenshotTest.journal_first_use` `JournalScreenshotTest.journal_first_use_dark` |
| Filtered | a filter is on | ![](../screenshots/screens/journal-filtered-light.png) | ![](../screenshots/screens/journal-filtered-dark.png) | `JournalScreenshotTest.journal_filtered` `JournalScreenshotTest.journal_filtered_dark` |
| Nothing in the filter | no match this week | ![](../screenshots/screens/journal-filter-empty-light.png) | ![](../screenshots/screens/journal-filter-empty-dark.png) | `JournalScreenshotTest.journal_filter_empty` `JournalScreenshotTest.journal_filter_empty_dark` |
| Date range | dates applied | ![](../screenshots/screens/journal-range-light.png) | ![](../screenshots/screens/journal-range-dark.png) | `JournalScreenshotTest.journal_range` `JournalScreenshotTest.journal_range_dark` |
| Could not be read | first read failed | ![](../screenshots/screens/journal-error-light.png) | ![](../screenshots/screens/journal-error-dark.png) | `JournalScreenshotTest.journal_error` `JournalScreenshotTest.journal_error_dark` |
| Swiped left | plain expense or income row | ![](../screenshots/screens/journal-swipe-left-light.png) | ![](../screenshots/screens/journal-swipe-left-dark.png) | `JournalScreenshotTest.journal_swipe_left` `JournalScreenshotTest.journal_swipe_left_dark` |
| Swiped right | plain expense or income row | ![](../screenshots/screens/journal-swipe-right-light.png) | ![](../screenshots/screens/journal-swipe-right-dark.png) | `JournalScreenshotTest.journal_swipe_right` `JournalScreenshotTest.journal_swipe_right_dark` |
| Deleted | plain entry deleted | ![](../screenshots/screens/journal-undo-light.png) | ![](../screenshots/screens/journal-undo-dark.png) | `JournalScreenshotTest.journal_undo` `JournalScreenshotTest.journal_undo_dark` |
| Asks first | entry repeats or belongs to a plan | ![](../screenshots/screens/journal-ask-light.png) | ![](../screenshots/screens/journal-ask-dark.png) | `JournalScreenshotTest.journal_ask` `JournalScreenshotTest.journal_ask_dark` |
| Filter sheet | filter button | ![](../screenshots/screens/journal-filter-sheet-light.png) | ![](../screenshots/screens/journal-filter-sheet-dark.png) | `JournalScreenshotTest.journal_filter_sheet` `JournalScreenshotTest.journal_filter_sheet_dark` |
| Search, just opened | empty field | ![](../screenshots/screens/journal-search-open-light.png) | ![](../screenshots/screens/journal-search-open-dark.png) | `JournalScreenshotTest.journal_search_start` `JournalScreenshotTest.journal_search_start_dark` |
| Search results | search settled with matches | ![](../screenshots/screens/journal-search-results-light.png) | ![](../screenshots/screens/journal-search-results-dark.png) | `JournalScreenshotTest.journal_search_results` `JournalScreenshotTest.journal_search_results_dark` |
| Search, no matches | search settled with none | ![](../screenshots/screens/journal-search-none-light.png) | ![](../screenshots/screens/journal-search-none-dark.png) | `JournalScreenshotTest.journal_search_none` `JournalScreenshotTest.journal_search_none_dark` |
| Loading | first read not answered | — no separate mockup: the shared thin loading bar (`ProLoadingBar`, as on Home) under the chips; shown after 0.3 seconds | — | `JournalScreenshotTest.journal_loading` `JournalScreenshotTest.journal_loading_dark` |
| Mixed kinds | splits and loans among entries | — no separate mockup: rows as in the state list | — | `JournalScreenshotTest.journal_mixed_kinds` |
| Search could not be read | search failed | — no separate mockup: same message as the list | — | `JournalScreenshotTest.journal_search_failed` `JournalScreenshotTest.journal_search_failed_dark` |
| Search inside a date range | range applied, then search | — no separate mockup: a removable dates pill under the field | — | `JournalScreenshotTest.journal_search_with_dates` |

### Layout rules

- The whole page is one scrolling list; only the bottom menu and, when scrolled, the week card stay.
- The week card stays at the top only while it takes at most a third of the height above the bottom menu. On a landscape phone or at very large text it scrolls away with the page.
- The filter button stays in place; the chips beside it scroll and fade at the edge. A chosen chip that is out of sight is scrolled into view; chips never change order.
- The week total stays the week's when one day is chosen. A date range replaces the week card.
- At large text the **This week** pill has its own line, kept free on the current week; the week amount stays on one line, and the top line may take two.
- The filter sheet scrolls; its button stays at the bottom.

Stress images:

- Small phone 360×640: [past week](../screenshots/screens/journal-past-compact.png)
- Landscape 844×390: [past week](../screenshots/screens/journal-past-landscape.png)
- Text at 200%: [past week](../screenshots/screens/journal-past-font200.png) · [filter sheet](../screenshots/screens/journal-filter-sheet-font200.png)
- Largest amount, long notes: [past week](../screenshots/screens/journal-past-long.png)

### Differences from the mockups

Shared components keep the form they have on other screens: the delete dialog (left aligned, buttons side by side), **Close** beside **Clear** in the filter sheet, the day header's type, and the repeat icon on **Log again**.

### Shared components

`ProTintHeader`, `ProWeekStepperHeader` (with a summary line), `ProThisWeekPill`, `ProFilterButton` (new), `FilterChip`, `DayHeader` (with income), `TransactionRow`, `ProSwipeActionsRow`, `ProMessageState` (new), `ProFilterChoice` (new), `ProBottomSheetHost`, `ProToastHost` (`bar`), `SearchField`.

## Annotations — Start of the week and month (REQ-MORE-4)

![](../screenshots/screens/calendar-start-journal-day15-annotated.png)

### ① Top line — the month of the week's last shown day

- **Concern:** rule · **Requirement:** REQ-MORE-4 R10, R14
- **What happens:** It is the chosen month that holds that day, so it can change in the middle of a calendar month.
- **Not shown in the design because:** data-dependent.

### ② Week card — a new first day

- **Concern:** state change · **Requirement:** REQ-MORE-4 R8, C15
- **What happens:** The selected day stays. The old week, its total and its entries stay until the new week is read; the empty message never shows in between. If it cannot be read, the old week stays with Try again.
- **Not shown in the design because:** happens in between.

## Annotations

Markers are on [week](../screenshots/screens/journal-week-annotated.png) · [scrolled](../screenshots/screens/journal-scrolled-annotated.png) · [filtered](../screenshots/screens/journal-filtered-annotated.png) · [deleted](../screenshots/screens/journal-undo-annotated.png) · [empty week](../screenshots/screens/journal-empty-week-annotated.png) · [search](../screenshots/screens/journal-search-open-annotated.png) · [results](../screenshots/screens/journal-search-results-annotated.png).

| # | Component | Requirement | What happens |
|---|---|---|---|
| ① | Top line | R8 | When another week is shown → the month of that week's last shown day. When a filter is on → the filtered amount and "filtered". Income is never part of it. |
| ② | Week card | R7, R8 · C9 | When the week changes by arrow, days or pill → the old card and list stay until the new week is read, then change together. No week after the current one. When the read fails → the shown week stays and a short message says so. |
| ③ | Day | R2, R8 | See the date spinner below. A dot means entries match the filter. Days after today do nothing. |
| ④ | Day header | R3 · C6 | When a day has income → "+" and green beside the spending, never added to it. |
| ⑤ | Row | R9 | When tapped → the entry. When held → quick note. When swiped → Edit and Delete, or Log again. Splits and loans do not swipe. TalkBack offers the same actions. |
| ⑥ | Card at the top | R7 | When a day, week or filter is chosen here → the list starts at its first entry. |
| ⑦ | Previous week | R7 | When tapped → that week from the top of the page. Hidden with one day chosen, in a range, or when no earlier entry exists. |
| ⑧ | Filter button | R11 · C13 | When choices change in the sheet → its button counts the matches; nothing changes on the list until it is tapped. When Splits or Loans is chosen → categories are hidden. |
| ⑨ | Chips | R11 | When tapped → that category alone; the only chosen one lets go. When another tab is opened → the filter ends. |
| ⑩ | Undo | R10 · C11, C12 | When Undo is tapped within 5 seconds → the same entry returns with its links. When another entry is deleted → its own Undo replaces this one. An entry that repeats or belongs to a plan asks first and has no Undo. |
| ⑪ | Go to date | R12 · C14 | When tapped → the week of the last entry before this one. When there is none → **Add entry** is the main button. |
| ⑫ | Search field | R1 · C15 | When typing stops for a moment → the whole Journal is searched; earlier results stay until then. "No matches" appears only after that. |
| ⑬ | Recent searches | R5 · C8 | When a result is opened or search is pressed → the words are remembered: five at most, newest first, on this phone only, never exported or synced. Clear data removes them. |
| ⑭ | Count and total | R4, R6 | Cover every match, not only those loaded. |

## REQ-HIS-2 Amendment 1 — date spinner

> Approved, option A (sideways). Replaces the seven fixed days and the week swipe of the week card; its images show the week card of every state above.

- Seven days across the card under a fixed centre pill of the same size as a chosen day before. The card keeps its height.
- Pale centre (`primaryTint`, `primaryText`): the whole week is listed, or the days run ahead of the list. Solid centre (`primary`, `onPrimary`): only that day is listed.
- The centre day is drawn at 18 sp, the others at 14 sp, 5% smaller per step toward the edges. The outermost number is `onSurfaceMuted`.
- Days after today are grey at half strength and cannot reach the centre.
- While days move, those cut at an edge fade out.

| State | Condition | Light | Dark | Implementation |
|---|---|---|---|---|
| Days moving | a finger or a roll moves them | ![](../screenshots/screens/journal-spinner-spinning-light.png) | ![](../screenshots/screens/journal-spinner-spinning-dark.png) | `JournalScreenshotTest.journal_spinning` `JournalScreenshotTest.journal_spinning_dark` |
| Being read | the spinner stopped in a week not read yet | — as "Days moving", at rest | — | `JournalScreenshotTest.journal_waiting` |

**Stress images** (rendered from the build): [360×640, longest dates](../screenshots/screens/journal-spinner-stress-compact.png) · [130% text](../screenshots/screens/journal-spinner-stress-font130.png) · [200% text](../screenshots/screens/journal-spinner-stress-font200.png) · [landscape](../screenshots/screens/journal-spinner-stress-landscape.png) · [right-to-left](../screenshots/screens/journal-spinner-stress-rtl.png)

- On a small phone the dates reach into the empty edge of the arrows' tap areas, so dates and **This week** share one line.
- Where they cannot share a line, **This week** has its own line. That line, and the second line of long dates, stay reserved on every week, so the days never move under the finger.

**Annotations** — markers on [days moving](../screenshots/screens/journal-spinner-annotated.png):

| # | Component | Requirement | What happens |
|---|---|---|---|
| ① | Centre | R14, R15 · C16, C23 | When the days stop → the one in the centre is listed. When it is tapped → its whole week, and again the day. When a drag ends on the day it began → nothing changes. |
| ② | Dates and total | R17 · C19–C21, C24 | When the centre enters another week → its dates at once and "–" until it is read; the list stays. When the read fails → the days roll back to the listed day, with the usual message. When the days are spun again first → only the last stop is read. |
| ③ | This week | R18 · C22 | When tapped, also in the middle of a roll → today in the centre and the whole current week. Hidden only there. |
| ④ | Days | R14, R16 · C17, C18 | When flicked → they roll on through months and years, one light tick per day, back to 1900. After today → they roll back. When one beside the centre is tapped → it rolls there. When held → it rolls there and an entry is added on it. |
| ⑤ | Arrows | R18 · C25 | When tapped → the same weekday a week away and its whole week, counted from the days in view. A far jump rolls only its last seven days; with reduce-motion nothing rolls. |
