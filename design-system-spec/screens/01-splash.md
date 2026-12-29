# 01 · Splash

**Flow:** Launch  
**Purpose:** One movement from the app icon to the first screen. Routes to the right destination, then gets out of the way.

---

## States

Requirement: REQ-ONB-1 A5, A6 (R32, R33, R38–R41) and A8 (R46, R47).

| State | Shows when | Light | Dark | Implementation |
|---|---|---|---|---|
| 1 · Android draws the mark | the system splash is on screen; Android 12 or later | ![](../screenshots/screens/splash-drawing-light.png) | ![](../screenshots/screens/splash-drawing-dark.png) | — drawn by Android itself; its frames are checked by `LaunchMarkTest`, the launch itself on a phone |
| 2 · Mark complete | the drawing ended, or it cannot be animated (older Android, reduce-motion) | ![](../screenshots/screens/splash-ready-light.png) | ![](../screenshots/screens/splash-ready-dark.png) | — drawn by Android itself, as above |
| 3 · Name and tagline | cold start, after the hand-over, until the data is ready | ![](../screenshots/screens/splash-name-light.png) | ![](../screenshots/screens/splash-name-dark.png) | `SplashScreenshotTest.splash` `SplashScreenshotTest.splashDark` |

| Element | Form |
|---|---|
| Ground | `paper` of the theme, one colour from the launch window to the first screen; no gradient, glow or accent line |
| Mark | the launcher mark alone, 96dp in both splashes, no tile: white in dark, `primary` in light |
| Drawing | four dots pop in clockwise from the top left (190 ms each, 55 ms apart), from 250 ms lines grow clockwise between them, then the finished mark; 600 ms in all |
| Circle and dots | the `primaryTint` circle (262dp) and two dots of the Welcome illustration, same place |
| Text | "Pro Expense" in `onboardingSlideTitle`, tagline in `onboardingBody`, at the height of the Welcome title and body |

Motion: the mark moves from the centre into the circle in 280 ms (`ProMotion` screen timing) while circle, name and tagline fade in; Welcome then replaces the mark and texts in place. Reduce-motion: no movement. No control, loading text or progress.

## Stress behaviour

Splash and intro slides share `IntroHeroLayout`: between a top band of 64dp and a bottom band of 148dp the picture is 280dp when there is room and shrinks (never under 96dp) when the window is short or the text is large. The mark stays 96dp while the picture is at least 192dp wide; below that it is half as wide as the picture. The splash has no top or bottom controls but keeps the same bands, so nothing moves when Welcome follows.

| Variant | Image | Implementation |
|---|---|---|
| 360×640 | ![](../screenshots/screens/splash-name-compact.png) | `SplashScreenshotTest.splash_compact` |
| Short window | ![](../screenshots/screens/splash-name-landscape.png) | `SplashScreenshotTest.splash_landscape` |
| 200% text | ![](../screenshots/screens/splash-name-font200.png) | `SplashScreenshotTest.splash_font200` |

## Annotations

![](../screenshots/screens/splash-name-annotated.png)

### ① Mark: one mark, never two

- **Concern:** state · edge case · **Requirement:** R38–R40 (C34, C35, C37, C38)
- **What happens:** When Android's drawing ends → its mark moves into the circle and the app's own mark takes its place. When Android shows no mark (opened from a notification, some launchers) → this screen shows at once. When the app was still in memory → name and tagline are left out. When a drawing is still running → it is finished first, never cut.
- **Not shown in the design because:** it depends on how the app was opened.

### ② Name: how long it stays

- **Concern:** state · privacy · **Requirement:** R40, R41 (C1, C2, C36)
- **What happens:** When the data is ready → the first screen follows 500 ms after the name. When it is not → the splash stays, without a loading sign. When a PIN is set → the lock screen follows, never the content. When the saved theme differs from the phone's → the saved one is used from the first frame on Android 12 and later.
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
