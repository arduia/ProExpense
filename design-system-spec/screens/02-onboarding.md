# 02 · Onboarding

**Flow:** First launch  
**Purpose:** Six swipeable slides introducing the app's main features. First launch only.

---

## Intro slides (REQ-ONB-1 A4, A5)

_Draft: approved in direction, to be built. The images and the test names are added with the build. This section wins over older notes on this page._

| State | Shows when | Implementation |
|---|---|---|
| Welcome | first slide, and the default | — drawn, not built yet |
| Language open | the language button was tapped, any slide | — drawn, not built yet |
| Quick Log | slide 2 | — drawn, not built yet |
| Money with friends | slide 3 | — drawn, not built yet |
| Event Budget | slide 4 | — drawn, not built yet |
| Reports | slide 5 | — drawn, not built yet |
| Journal | slide 6 | — drawn, not built yet |

| Element | Form |
|---|---|
| Language button | top left, 36dp high, radius 10dp, `trackInset` fill, globe 16dp and the full language name in `bodyMedium`; `trackThumb` fill while open |
| Theme switch | top right, one `trackInset` track, radius 10dp, three 36×36dp blocks: screen, sun, moon; the selected block is `trackThumb` over the full height; symbols keep one neutral colour |
| Language popup | card directly under the button, its left edge on the button's, 176dp wide, language rows of at least 48dp, tick on the current one; the slide is not dimmed |
| Illustration, title, body | illustration 260dp at one fixed height on all slides, title 33sp on one line, body centred below |
| Lifetime-free line | Welcome only: `primaryTint` pill, tick, "Core features are lifetime free. No ads." |
| Reports sample | card with the month's total and a seven-column month in the four `calendarLevel` colours |
| Bottom | Back from slide 2, six dots, Next except on the last slide, Get started on every slide; no Skip |

The slide area scrolls when text is large or the window is short; the top row and the bottom stay pinned.

## States

Six slides (REQ-ONB-1 A1). Images: `onb-1.png` … `onb-6.png` (light) and `onb-1-dark.png` … `onb-6-dark.png`; stress renders `onb-3-compact.png`, `onb-3-landscape.png`, `onb-3-font200.png`; annotated `onb-3-annotated.png`. Drawn from the design tokens (no Design canvas).

| # | Slide | Title | Body |
|---|-------|-------|------|
| 1 | Welcome | Welcome | Your personal finance notebook. |
| 2 | Quick Log | Quick Log | Log expenses in seconds — amount, category, done. |
| 3 | Money with friends | Money with friends | One balance per person across splits and loans — then settle up. |
| 4 | Event Budget | Event Budget | Plan and track any event budget — trips, weddings, parties. |
| 5 | Reports | Reports | See where the month went. |
| 6 | Journal | Journal | Review your spending like a diary, day by day. |

Illustration style: white `card` surfaces with a soft shadow (1dp `line` border in dark) on a `primaryTint` circle, blue accents and one gold accent; same size and position on every slide.

## Behavior & interactions

- Horizontally swipeable; the page-dot indicator tracks position (active dot widens to 22dp).
- Slide content scrolls and titles wrap when text is large or the window is short (REQ-ONB-1 C11).
- Skip (top-right) is present on every slide except the last; it jumps straight to Profile Setup → Home.
- “Get started” CTA is bottom-anchored and present on EVERY slide — an eager user can start from anywhere.
- Back appears from slide 2 onward; Next is hidden on the last slide.
- No use-case selection — features are discovered, not chosen.

## Component composition · M3 mapping

| Component | Role | Compose / M3 |
|---|---|---|
| Soft-illustrated hero | One pastel illustration per slide | `Image` |
| Page indicator | 6 dots, active widens | `custom Row + animateDpAsState` |
| Button (primary, lg, fullWidth) | “Get started” CTA | `Button` |
| Text button | Skip / Back / Next | `TextButton` |

## Tokens applied

**Type**

- Slide title — Inter 38sp / -0.02em (white-space: nowrap)
- Body — Manrope 15sp / 1.45 ink2
- Nav labels — Manrope 13sp

**Color**

- active dot = clay #039BE5
- idle dot = rgba(43,31,23,.18)
- illustration palette: blue100 #B3E5FC tints

**Shape · spacing**

- Illustration box 280dp
- CTA = Button lg (radius 14dp)
- nav row marginBottom 48dp clears CTA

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
| Onboarding · Welcome | ![](../screenshots/screens/v2/Onboarding-Welcome-light.png) | ![](../screenshots/screens/v2/Onboarding-Welcome-dark.png) | ![](../screenshots/screens/v2/Onboarding-Welcome-annotated.png) |
| Onboarding · Quick Log | ![](../screenshots/screens/v2/Onboarding-QuickLog-light.png) | ![](../screenshots/screens/v2/Onboarding-QuickLog-dark.png) | — |

### Scrolling and stress behaviour

Areas not listed as scrolling are fixed and must fit in every variant. Stress artboards are **not yet drawn** for this screen: the behaviour below is the contract, and each screen gets a stress screenshot test (compact 360×640, 130% and 200% font, landscape 844×390, long content) when implemented.

| Variant | Behaviour |
|---|---|
| Scroll / pinned | Slides are full-width pages of a pager (pad the content, not the pager); Skip pinned top-right, Back/Next pinned at the bottom. |
| Compact 360×640 | Slide text may scroll inside its page; navigation row stays pinned. |
| Font 200% | Slide title and body wrap; body area scrolls; navigation row never wraps off-screen (labels ≤ 2 lines). |
| Long content / localisation | Titles up to 2 lines, body up to 4 lines before scrolling. |
| Expanded / landscape | Pager content max width 560dp centred; landscape shows illustration left, text right. |

### Annotations

Numbers match the markers on the annotated images. Only product concerns the design cannot show are listed; layout, tokens and sizes live in the sections above and in the images.

#### ① Skip leads to setup

- **State:** Onboarding · Welcome
- **Concern:** behaviour
- **Requirement:** REQ-ONB-1 R4
- **What happens:**
  - When Skip is tapped on any slide → Profile Setup opens; the intro is marked seen and never shown again.
  - Skip's touch target is 48dp tall and at least 48dp wide even though the label is short.
- **Not shown in the design because:** Destination and the target size are not visible.

#### ② Get started on the last slide

- **State:** Onboarding · Welcome
- **Concern:** behaviour
- **Requirement:** REQ-ONB-1 R4, R9
- **What happens:**
  - When Get started is tapped → Profile Setup; Back from Profile Setup returns to the last slide once, never to the splash.
- **Not shown in the design because:** Back-stack behaviour is invisible.

<!-- v2-redesign:end -->

## Annotations

Markers on `onb-3-annotated.png`.

1. **Skip** — *rule, REQ-ONB-1 R4.* When the user taps Skip on any slide but the last → Profile setup opens; nothing is saved from the intro, and the intro is not shown again only after setup finishes. The design shows Skip but not that it is absent on slide 6.
2. **Slide content** — *edge case, REQ-ONB-1 C11.* When text is large (130 %, 200 %) or the window is short (landscape, split screen) → the title wraps, the illustration shrinks no further than its designed size and the slide scrolls vertically, centred when it fits. A still image cannot show that it scrolls.
3. **Back** — *navigation, TD-ONB-1.* When the user taps Back or presses system back on slides 2–6 → the previous slide shows; on slide 1 system back leaves the app and Back is not shown.
4. **Page indicator** — *accessibility, REQ-ONB-1 R10.* Six dots; the active dot widens; assistive tech reads "Page 3 of 6".
5. **Next** — *rule, REQ-ONB-1 C8.* When the user taps Next or swipes → the next slide slides in with no blank page; Next is absent on slide 6 and Get started stays on every slide.

## Edge cases

- Longest title "Money with friends": wraps to two lines at 200 % and on a 360×640 phone; never truncated.
- Thai and Burmese titles may be longer than English: same wrapping and scrolling rule; no fixed height.
- Landscape (844×390): illustration shrinks, title and body stay readable, nav row and Get started stay pinned below the scrolling slide.
- Reduce-motion on: the slide change snaps instead of sliding.
- Process death or rotation: the pager restores its slide (`rememberSaveable`).
- RTL: slide order mirrors; Back/Next swap sides.

## v2 amendment A2 — language and theme control (draft, stage 2)

REQ-ONB-1 R16–R24. Every intro slide shows a pill at the top left (opposite Skip): a globe with the language's short code (EN, MY, TH), a divider, the theme symbol (sun Light, moon Dark, half circle System) and a dropdown arrow. Visible height 34dp inside a 48dp touch area; only as wide as the pill.

### States
| State | Condition |
|-------|-----------|
| Closed | card shut; pill shows the saved language code and theme symbol |
| Open | pill tapped; card anchored under the pill, full content width; Theme tiles (Light, Dark, System) on top, Language rows below, current choices marked with tint plus symbol/check |
| Many languages | more language rows than fit; list scrolls inside the card with a bottom fade; Theme stays in view |

### Behaviour
- Theme: picking one applies at once, saved in the same store as More › Theme; default System follows the phone.
- Language: picking one saves in the same store as More › Language, closes the card, and redraws the screen on the same slide with the profile name and currency kept; default English; never follows the phone's language.
- Outside tap and system back close the card first; with it closed, back moves one slide.
- Pill semantics: "Language English, theme System", expanded/collapsed state; card rows are selectable options with their selected state.
- Rows and tiles at least 48dp; heights are minimums so Burmese and Thai text is never clipped.

### Components
New `ProChoicePill` and `ProAnchoredCard` (extract to `ui/design/`); language rows are the More option row (extracted to `ProOptionRow`, shared); theme tiles are a compact onboarding-local segmented control. No new tokens.

### Annotations — amendment A2 (language and theme control)

#### ③ Pill and card behaviour

- **State:** every intro slide, closed and open
- **Concern:** behaviour, state change
- **Requirement:** REQ-ONB-1 R17–R22, R24
- **What happens:**
  - When a theme is picked → the intro recolours at once, the card stays open, the pill shows the sun, moon or half circle.
  - When a language is picked → it is saved before the screen restarts; the card closes and the same slide returns in the new language; the profile name and currency already typed are kept.
  - When system back is pressed with the card open → the card closes first and the slide stays; with it shut, back moves one slide.
  - With no tap the intro stays English with the System theme, even on a phone set to another language.
- **Not shown in the design because:** order, saving and back behaviour are invisible.

#### ④ Pill label and touch target

- **State:** closed
- **Concern:** accessibility
- **Requirement:** REQ-ONB-1 R21, R24
- **What happens:**
  - The pill is one control read as "Language English, theme System" with its expanded or collapsed state; the touch area is 48dp tall though the pill draws 34dp.
  - Language rows and theme options are at least 48dp and never clip Burmese or Thai text.
- **Not shown in the design because:** spoken labels and the invisible touch area cannot be drawn.

#### ⑤ Many languages

- **State:** open
- **Concern:** edge case
- **Requirement:** REQ-ONB-1 R23
- **What happens:**
  - When more languages are added than fit → the language list scrolls inside the card with a fade at the cut edge; Theme stays in view; the card never grows past about 40 % of the screen height for the list.
- **Not shown in the design because:** the list length is open-ended.

