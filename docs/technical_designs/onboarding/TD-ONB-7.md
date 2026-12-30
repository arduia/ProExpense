# TD-ONB-7 — A flat blue splash with logo and name

> **Service:** `app` (launch) · **Requirements:** REQ-ONB-1 A11 (R56–R60, C55–C59) · **Screens:** 01
> **Status:** 📝 Proposed · replaces the drawing of [TD-ONB-6](TD-ONB-6.md); its launch steps and timing stay

## External interactions

| Surface | Before → after | Existing installs |
|---|---|---|
| Android system | launch window colour: `paper` → splash blue, light and dark; light bar icons in both | safe: `Theme.Splash.Light` and `.Dark` keep their names, which Android remembers |
| Database, preferences, files, export and import, network, push | none | — |

No new dependency.

## Technical challenges and options

| # | Challenge | Option A | Option B | Recommended |
|---|---|---|---|---|
| 1 | From Android 12 a warm start shows the launch window too; blue would cut hard to a light screen | the overlay keeps the plain blue and fades it out (200 ms), without the logo | keep the window near-white and paint blue later: white flash on every cold start | **A** |
| 2 | A recreated screen has no launch window, so blue would flash | the overlay takes `paper` for a recreation | blue everywhere: flashes on every rotation | **A** |
| 3 | Bar icons are dark in the light theme, hard to read on blue | the overlay turns them white while it covers and puts back what it found | leave them: poor contrast for 0.6 s | **A** |
| 4 | Android cannot draw the approved picture itself | its icon is always centred, while the logo stands above the name: plain window, the app draws | logo by Android, name by the app: the logo would jump up | **A** |

## Chosen design

- **Tokens:** `ProColors.splashGround` (`#0277BD` / `#0D4368`) and `onSplash` (white); typography `splashName` (Prompt SemiBold 38/46 sp, −0.025 em). `splashRing` and `brandMark` go, as only the old splash used them.
- **Launch window:** `splash_ground_light` and `_dark` take the values of `splashGround`; `windowLightStatusBar` is false in both themes. `LaunchThemeResourcesTest` keeps resource and token equal.
- **`SplashScreen`:** one `Layout` with mark and name. `SplashOrbit` is deleted.
- **`SplashMetrics.of(width, height, titleHeight, titleGap)`:** mark 92 dp, gap 22 dp, group centred. Too little height: the mark shrinks to 48 dp at least, then the gap.
- **`LaunchSplash`:** `showsSplash: Boolean` becomes `kind: Cold, Warm, Recreated`. Steps and the 600 ms stay.
- **`SplashOverlay`:** Cold: the splash. Warm: the plain blue. Recreated: `paper`. Cold and Warm fade in 200 ms, except with reduce-motion. It takes every tap until it is gone.
- **Bar icons:** an effect in `SplashOverlay` sets both bars to light icons and restores the earlier values when the fade starts or the overlay leaves.
- **iOS:** Android UI only, no `commonMain` change. **Security:** the gate still decides what exists below; with a PIN only the lock screen does.

### Class relationships

```mermaid
classDiagram
  class MainActivity { <<existing>> }
  class LaunchSplash { <<changed>> +kind +step +run() }
  class SplashOverlay { <<changed>> ground per kind, bar icons }
  class SplashScreen { <<changed>> mark and name }
  class SplashMetrics { <<changed>> +of(width, height, titleHeight, titleGap) }
  class SplashOrbit { <<removed>> }
  MainActivity --> LaunchSplash
  SplashOverlay --> LaunchSplash
  SplashOverlay --> SplashScreen
  SplashScreen --> SplashMetrics
```

### Database schema

**No schema change.**

## State matrix

| State | Condition |
|---|---|
| Plain blue | Android's window; or warm start while data is missing |
| Splash | cold start, 600 ms or until the data is there |
| Fading | data known, cold or warm |
| Gone | fade ended; recreation once data is known |

| Before | Trigger | Allowed while settling | After | Forbidden in between | Test |
|---|---|---|---|---|---|
| Plain blue | cold start | — | splash | near-white frame, another blue | `LaunchThemeResourcesTest`, `SplashScreenTest` |
| Splash | data arrives | splash fading over the first screen | first screen | blank frame, empty Home, Home before the lock | `SplashScreenTest` |
| Plain blue | warm start | blue fading | screen | logo, near-white frame | `LaunchSplashTest`, `SplashScreenTest` |
| any | rotation, language | `paper` | same screen | any blue | `SplashScreenTest` |

## Navigation stack

Unchanged: the splash is not on the back stack, and system back leaves the app.

## Impact analysis

| Changed | Used by | Protected by |
|---|---|---|
| `LaunchSplash.showsSplash` | `SplashOverlay`, `LaunchSplashTest` | `LaunchSplashTest`, `IntroRecreationTest` |
| `SplashScreen` | `SplashOverlay`, start-over in `ExpenseApp`, UI catalogue | `SplashScreenshotTest` |
| `brandMark`, `splashRing` | old splash only | compiler |
| launch colours | launch themes | `LaunchThemeResourcesTest` |

The intro slides do not use any of it; their baselines must not change.

## Build plan and tests

| # | Step | Verified by |
|---|---|---|
| 1 | tokens, launch colours | `LaunchThemeResourcesTest` (C55) |
| 2 | layout and size rule | `SplashMetricsTest`, baselines light, dark, compact, landscape, 200 % (C55, C56) |
| 3 | launch kinds, fade, bar icons | `LaunchSplashTest`, `SplashScreenTest` (C57–C59) |
| 4 | spec 01, US-ONB-5 | design compare |

**Cannot test in-session:** Android's first moment and the bar icons on a real phone.

## Risks

- A warm start shows a short blue on Android 12 and later. Accepted with a coloured launch window; the fade softens it.
- Some phone makers draw their own launch picture; an app cannot change that.
