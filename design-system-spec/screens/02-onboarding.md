# 02 · Onboarding

**Flow:** First launch  
**Purpose:** Six swipeable slides introducing the app's main features. First launch only.

---

## States

Requirement: REQ-ONB-1 A1, A4, A5, A7 (R10–R15, R25–R35, R42–R45).

| State | Shows when | Light | Dark | Implementation |
|---|---|---|---|---|
| Welcome | first slide, and the default | ![](../screenshots/screens/intro-welcome-light.png) | ![](../screenshots/screens/intro-welcome-dark.png) | `OnboardingScreenshotTest.onboarding_welcome` `OnboardingScreenshotTest.onboarding_welcome_dark` |
| Language open | the language button was tapped, any slide | ![](../screenshots/screens/intro-language-light.png) | ![](../screenshots/screens/intro-language-dark.png) | `OnboardingScreenshotTest.onboarding_language_open` `OnboardingScreenshotTest.onboarding_language_open_dark` |
| Quick Log | slide 2 | ![](../screenshots/screens/intro-quicklog-light.png) | ![](../screenshots/screens/intro-quicklog-dark.png) | `OnboardingScreenshotTest.onboarding_quick_log` `OnboardingScreenshotTest.onboarding_quick_log_dark` |
| Money with friends | slide 3 | ![](../screenshots/screens/intro-friends-light.png) | ![](../screenshots/screens/intro-friends-dark.png) | `OnboardingScreenshotTest.onboarding_friends` `OnboardingScreenshotTest.onboarding_friends_dark` |
| Event Budget | slide 4 | ![](../screenshots/screens/intro-event-light.png) | ![](../screenshots/screens/intro-event-dark.png) | `OnboardingScreenshotTest.onboarding_event_budget` `OnboardingScreenshotTest.onboarding_event_budget_dark` |
| Reports | slide 5 | ![](../screenshots/screens/intro-reports-light.png) | ![](../screenshots/screens/intro-reports-dark.png) | `OnboardingScreenshotTest.onboarding_reports` `OnboardingScreenshotTest.onboarding_reports_dark` |
| Journal | slide 6 | ![](../screenshots/screens/intro-journal-light.png) | ![](../screenshots/screens/intro-journal-dark.png) | `OnboardingScreenshotTest.onboarding_journal` `OnboardingScreenshotTest.onboarding_journal_dark` |

| Element | Form |
|---|---|
| Language button | top left, 36dp high, radius 10dp, `trackInset` fill, globe 18dp and the full language name in `body` SemiBold; `trackThumb` fill while open |
| Theme switch | top right, one `trackInset` track, radius 10dp, three 36×36dp blocks: screen, sun, moon; the selected block is `trackThumb` over the full height; symbols keep one neutral colour |
| Language popup | card directly under the button, its left edge on the button's, 176dp wide, language rows of at least 48dp, the current one on a neutral fill with a tick; the slide is not dimmed |
| Illustration, title, body | illustration 280dp at one fixed height on all slides, title 33sp, body centred below |
| Lifetime-free list | Welcome only: `primaryTint` card, `weekCard` radius, as wide as the button and at most 420dp (`introCardMaxWidth`), no border or shadow. The statement in `bodySemiBold`, then six names in `navAction`, each with a 16dp tick, row by row: Quick Log, Journal, Budgets and events, Splits and loans, Reports, PIN and backup |
| Reports sample | card with the month's total and a seven-column month in the four `calendarLevel` colours |
| Bottom | Back from slide 2, six dots, Next except on the last slide, Get started on every slide; no Skip |

| # | Title | Body |
|---|-------|------|
| 1 | Welcome | Your personal finance notebook. |
| 2 | Quick Log | Log expenses in seconds — amount, category, done. |
| 3 | Money with friends | One balance per person across splits and loans — then settle up. |
| 4 | Event Budget | Plan and track any event budget — trips, weddings, parties. |
| 5 | Reports | See where the month went, day by day. |
| 6 | Journal | Review your spending like a diary, day by day. |

Illustration style: white `card` surfaces with a soft shadow (1dp `line` border in dark) on a `primaryTint` circle, blue accents and one gold accent. Sample figures only; samples that show a total add up.

## Stress behaviour

The top row and the bottom are pinned. The slide area between them scrolls, with a fade at the cut edge. The picture shrinks first (280dp down to 96dp), by the same amount on every slide and the splash, so titles stay at one height; the free list takes room from it down to 160dp, then the slide scrolls. At 360×640 the whole list is visible. The list has two columns while every name keeps to one line, otherwise one. The language list scrolls inside the popup when it is longer than the window.

| Variant | Image | Implementation |
|---|---|---|
| Welcome · 360×640 | ![](../screenshots/screens/intro-welcome-compact.png) | `OnboardingScreenshotTest.onboarding_welcome_compact` |
| Welcome · short window | ![](../screenshots/screens/intro-welcome-landscape.png) | `OnboardingScreenshotTest.onboarding_welcome_landscape` |
| Welcome · 200% text | ![](../screenshots/screens/intro-welcome-font200.png) | `OnboardingScreenshotTest.onboarding_welcome_font200` |
| Welcome · Thai | ![](../screenshots/screens/intro-welcome-long.png) | `OnboardingScreenshotTest.onboarding_welcome_thai` |
| Welcome · Burmese | — no mockup, rendered from the build | `OnboardingScreenshotTest.onboarding_welcome_burmese` |
| Welcome · tablet | — no mockup, rendered from the build | `OnboardingScreenshotTest.onboarding_welcome_tablet` |
| Money with friends · 360×640 | ![](../screenshots/screens/intro-friends-compact.png) | `OnboardingScreenshotTest.onboarding_friends_compact` |
| Money with friends · 200% text | ![](../screenshots/screens/intro-friends-font200.png) | `OnboardingScreenshotTest.onboarding_friends_font200` |
| Money with friends · Burmese | ![](../screenshots/screens/intro-friends-long.png) | `OnboardingScreenshotTest.onboarding_friends_burmese` |
| Language open · short window | — no mockup, rendered from the build | `OnboardingScreenshotTest.onboarding_language_open_landscape` |
| Top row · 320dp wide, 200% text | — no mockup, rendered from the build | `OnboardingScreenshotTest.onboarding_welcome_narrow_font200` |

## Annotations

![](../screenshots/screens/intro-language-annotated.png)

### ① Language button

- **Concern:** behaviour · accessibility · **Requirement:** R26, R31 (C22)
- **What happens:** When tapped → the popup opens, tapped again → it closes. The touch area is 48dp high though it is drawn 36dp. It is read as "Language English", open or closed. When the name is long or the text large → the button grows, and the theme switch keeps its size.
- **Not shown in the design because:** the touch area and the spoken label cannot be drawn.

### ② Language popup

- **Concern:** state · edge case · **Requirement:** R19, R22, R26 (C16, C20, C23, C24)
- **What happens:** When a language is picked → it is saved, the popup closes and the same slide returns in that language; the splash and slide 1 are not shown in between, and the popup does not open again. When back is pressed or the slide is tapped → only the popup closes. When there are more languages than fit → the list scrolls inside the popup.
- **Not shown in the design because:** order, saving and back happen after the tap.

### ③ Theme switch

- **Concern:** behaviour · accessibility · **Requirement:** R18, R20, R25, R31 (C14, C21)
- **What happens:** When a symbol is tapped → the theme changes at once and is saved; slide and popup stay as they are. Until then System is selected and follows the phone. Read as "Dark theme", selected or not.
- **Not shown in the design because:** the picture shows one choice.

### ④ Slide content

- **Concern:** edge case · **Requirement:** R34 (C11, C30)
- **What happens:** When the text is large or the window short → the picture shrinks, then the slide scrolls; nothing is cut off or left out. When reduce-motion is on → slides change without sliding.
- **Not shown in the design because:** a still picture does not show scrolling.

### ⑤ Lifetime-free list

- **Concern:** rule · accessibility · **Requirement:** R28, R42–R45 (C26, C40–C43)
- **What happens:** When it is tapped → nothing. When read aloud → the statement, then the names row by row; the ticks are silent. The names are a promise: only what the app offers without payment today, a name may be added and never taken away. When theme or language changes → the same slide with the list in the new one.
- **Not shown in the design because:** order of reading and the promise cannot be drawn.

### ⑥ Get started, Next and Back

- **Concern:** behaviour · **Requirement:** R15, R27 (C3, C8, C25)
- **What happens:** When Get started is tapped on any slide → Profile setup; the intro counts as seen only after setup is finished. Next is missing on slide 6 and Back on slide 1. System back goes to the previous slide; on slide 1 it leaves the app. The dots are read as "Page 3 of 6".
- **Not shown in the design because:** targets are invisible.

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
