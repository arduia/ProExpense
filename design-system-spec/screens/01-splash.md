# 01 · Splash

**Flow:** First launch  
**Purpose:** Brief launch screen. Routes to the right destination, then gets out of the way.

---

## Launch and splash (REQ-ONB-1 A5, A6)

_Draft: approved in direction, to be built. The images and the test names are added with the build. This section wins over older notes on this page._

| State | Shows when | Implementation |
|---|---|---|
| 1 · Android draws the mark | the system splash is on screen; Android 12 or later | — drawn, not built yet |
| 2 · Mark complete | the drawing ended, or it cannot be animated (older Android, reduce-motion) | — drawn, not built yet |
| 3 · Name and tagline | cold start, after the hand-over, until the data is ready | — drawn, not built yet |

| Element | Form |
|---|---|
| Ground | `paper` of the theme, one colour from the launch window to the first screen; no gradient, glow or accent line |
| Mark | the launcher mark alone, 96dp, no tile: white in dark, `primary` in light |
| Drawing | the frame line runs once clockwise from the top left corner, then the finished mark, 600 ms in all |
| Circle and dots | the `primaryTint` circle (260dp) and two dots of the Welcome illustration, same place |
| Text | "Pro Expense" in `onboardingSlideTitle`, tagline in `onboardingBody`, at the height of the Welcome title and body |

Motion: the mark moves from the centre into the circle in 280 ms (`ProMotion` screen timing) while circle, name and tagline fade in; Welcome then replaces the mark and texts in place. Reduce-motion: no movement. No control, loading text or progress.

## States

### Splash

![Splash](../screenshots/screens/splash.png)

## Behavior & interactions

- Displays ~1.5–2s, no user interaction.
- Routes on dismiss: first launch → Onboarding; returning + PIN on → PIN Entry; returning + PIN off → Home.
- If an unfinished Add-Expense draft exists, the restore prompt is shown before PIN Entry (see Add Expense → Draft restore).
- No tagline, no auth prompt. Logo + wordmark only.

## Component composition · M3 mapping

| Component | Role | Compose / M3 |
|---|---|---|
| App logo | Centered product mark on paper | `Image / painterResource` |
| Wordmark | “Pro Expense” under the mark | `Text · displaySmall-ish` |

## Tokens applied

**Type**

- Wordmark — Inter 30sp / -0.015em (Hero greeting role)

**Color**

- background = paper #F5F5F5
- logo fill = primary #039BE5
- ink #212121

**Shape · spacing**

- Logo tile radius 14dp
- vertical stack gap 18dp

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
| Splash | ![](../screenshots/screens/v2/Splash-light.png) | ![](../screenshots/screens/v2/Splash-dark.png) | ![](../screenshots/screens/v2/Splash-annotated.png) |

### Scrolling and stress behaviour

Areas not listed as scrolling are fixed and must fit in every variant. Stress artboards are **not yet drawn** for this screen: the behaviour below is the contract, and each screen gets a stress screenshot test (compact 360×640, 130% and 200% font, landscape 844×390, long content) when implemented.

| Variant | Behaviour |
|---|---|
| Scroll / pinned | Not scrollable; content is centred in the available height, accent line pinned 56dp from the bottom. |
| Compact 360×640 | Mark (120dp) + title + tagline need ≈ 250dp; stays centred, accent line stays pinned. Holds. |
| Font 200% | Title and tagline wrap to two lines at most; the mark never scales with font size. Holds. |
| Long content / localisation | Tagline may wrap to 2 lines (≈30% longer in other languages); centred, max width 320dp. |
| Expanded / landscape | Content stays centred at its own size (no stretching); landscape 844×390 keeps mark + title + tagline centred, accent line hidden if it would overlap. |

### Annotations

Numbers match the markers on the annotated images. Only product concerns the design cannot show are listed; layout, tokens and sizes live in the sections above and in the images.

#### ① Splash timing and theme

- **State:** Splash
- **Concern:** behaviour · state
- **Requirement:** REQ-ONB-1 R1–R3
- **What happens:**
  - When a cold start finishes reading local state → route immediately; the splash never waits on I/O longer than that (target ≤ 1 s, no minimum hold).
  - When the system theme is dark → the dark splash is used from the first frame (no light flash).
  - When reduce-motion is on → no animation; the accent line is static.
- **Not shown in the design because:** Timing, theme and motion happen over time, not in a still image.

#### ② Accent line is decoration

- **State:** Splash
- **Concern:** rule
- **Requirement:** REQ-ONB-1 Q1
- **What happens:**
  - It is not a progress indicator and never implies a download; it is hidden from accessibility.
- **Not shown in the design because:** A line at the bottom could be read as a loading bar.

<!-- v2-redesign:end -->
