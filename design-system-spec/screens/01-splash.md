# 01 · Splash

**Flow:** Launch  
**Purpose:** One still picture between the app icon and the first screen. Routes to the right destination, then gets out of the way.

---

## States

Requirement: REQ-ONB-1 A9, A10 (R48–R55). Technical design: TD-ONB-6.

| State | Shows when | Light | Dark | Implementation |
|---|---|---|---|---|
| 1 · Background | Android's launch window, before the app draws | — | — | — one plain colour, drawn by Android; `LaunchThemeResourcesTest` proves it carries no mark |
| 2 · Splash | cold start, for 600 ms, or longer while data is missing | ![](../screenshots/screens/splash-complete-light.png) | ![](../screenshots/screens/splash-complete-dark.png) | `SplashScreenshotTest.splash` `SplashScreenshotTest.splashDark` |

| Element | Form |
|---|---|
| Ground | `paper` of the theme, one colour from the launch window to the first screen; no gradient or glow |
| Mark | the launcher mark alone, 96dp, no tile: white in dark, `primary` in light |
| Circle | plain `primaryTint` circle, 262dp |
| Orbit ring | `splashRing`, 2dp wide, 17dp outside the circle, one `primarySoft` dot at the top right |
| Text | "Pro Expense" in `onboardingSlideTitle`, 24dp under the picture; no tagline |
| Place | circle, ring and name are one group in the middle of the screen, moved up a little (28dp) |

Motion: none on the splash itself. The first screen shows as the splash fades out in 200 ms. Reduce-motion: no fade. No control, loading text or progress.

The ring is on the splash only. The intro slides and Profile Setup keep their circle and two plain dots.

## Stress behaviour

In a short window the group first gives up its way up, then the picture shrinks (never under 96dp). The mark is 96dp until the picture is narrower than 192dp, then half the picture's width. The name wraps with large text. These images are of the build.

| Variant | Image | Implementation |
|---|---|---|
| 360×640 | ![](../screenshots/screens/splash-complete-compact.png) | `SplashScreenshotTest.splash_compact` |
| Short window | ![](../screenshots/screens/splash-complete-landscape.png) | `SplashScreenshotTest.splash_landscape` |
| 200% text | ![](../screenshots/screens/splash-complete-font200.png) | `SplashScreenshotTest.splash_font200` |

## Annotations

![](../screenshots/screens/splash-complete-annotated.png)

### ① Mark: when the splash is left out

- **Concern:** state · **Requirement:** R50, R52, R55 (C47, C53, C54)
- **What happens:** When the app is opened fresh → the plain background, then the finished picture at once. When the app was still in memory, or the screen is turned or its language changes → its screen directly, no part of the splash. When the data takes longer than 0.6 s → the same picture stays, without a loading sign.
- **Not shown in the design because:** it depends on how the app was opened.

### ② Ring: the change to the first screen

- **Concern:** state · privacy · **Requirement:** R53–R55 (C49, C50)
- **What happens:** When 0.6 s have passed and the data is ready → the first screen shows through the fading splash. When a PIN is set → that screen is the lock, never the content. When someone taps during the fade → nothing happens. When the saved theme differs from the phone's → the saved one is used from the first frame on Android 12 and later (R41).
- **Not shown in the design because:** it happens over time.

## Behavior & interactions

- No user interaction.
- First launch → intro; returning with PIN → PIN entry; returning without PIN → Home. An unfinished entry is offered before the PIN (see Add Expense).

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
