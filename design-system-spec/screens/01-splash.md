# 01 · Splash

**Flow:** Launch  
**Purpose:** One still picture between the app icon and the first screen. Routes to the right destination, then gets out of the way.

---

## States

Requirement: REQ-ONB-1 A11 (R56–R60). Technical design: TD-ONB-7.

| State | Shows when | Light | Dark | Implementation |
|---|---|---|---|---|
| 1 · Plain colour | Android's launch window; also a warm start until the screen is ready | — | — | — one plain colour; `LaunchThemeResourcesTest` proves it is the colour of the splash and carries no mark |
| 2 · Splash | cold start, for 600 ms, or longer while data is missing | ![](../screenshots/screens/splash-logo-light.png) | ![](../screenshots/screens/splash-logo-dark.png) | `SplashScreenshotTest.splash` `SplashScreenshotTest.splashDark` |

| Element | Form |
|---|---|
| Ground | `splashGround`, one flat colour from the launch window on: `#0277BD` light, `#0D4368` dark; no gradient |
| Logo | the launcher mark alone, 92dp, `onSplash` (white), no tile |
| Name | "Pro Expense" in `splashName` (Prompt SemiBold 38/46, −0.025em), `onSplash`, 22dp under the logo; no tagline |
| Place | logo and name are one group in the exact middle of the screen |
| System bars | white icons while the splash is up |

Motion: none, not even the change to the first screen. No control, loading text or progress.

The intro slides and Profile Setup keep their own look.

## Stress behaviour

In a short window the logo shrinks first (never under 48dp), then the gap. The name wraps with large text and is never cut. These images are of the build.

| Variant | Image | Implementation |
|---|---|---|
| 360×640 | ![](../screenshots/screens/splash-logo-compact.png) | `SplashScreenshotTest.splash_compact` |
| Short window | ![](../screenshots/screens/splash-logo-landscape.png) | `SplashScreenshotTest.splash_landscape` |
| 200% text | ![](../screenshots/screens/splash-logo-font200.png) | `SplashScreenshotTest.splash_font200` |

## Annotations

![](../screenshots/screens/splash-logo-annotated.png)

### ① Logo: when it is left out

- **Concern:** state · **Requirement:** R56, R58, R59 (C55, C57, C58)
- **What happens:** When the app is opened fresh → the plain colour, then the finished picture at once. When the app was still in memory → at most the plain colour, then the screen. When the screen is turned or its language changes → the same screen, no splash colour. When the data takes longer than 0.6 s → the same picture stays, without a loading sign.
- **Not shown in the design because:** it depends on how the app was opened.

### ② Name: the change to the first screen

- **Concern:** state · privacy · **Requirement:** R56, R60 (C55, C59)
- **What happens:** When 0.6 s have passed and the data is ready → the first screen is there at once and the bar icons are as before. When a PIN is set → that screen is the lock, never the content. When the saved theme differs from the phone's → the saved one is used from the first frame on Android 12 and later (R41).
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
