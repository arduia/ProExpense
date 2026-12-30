# TD-ONB-6 — One calm splash with an orbit ring

> **Service:** `app` (launch) · **Requirements:** REQ-ONB-1 A9, A10 (R48–R55, C47–C54) · **Screens:** 01
> **Status:** ✅ Implemented · its look and fade are replaced by [TD-ONB-7](TD-ONB-7.md) · replaces the drawing and hand-over of [TD-ONB-4](TD-ONB-4.md)

## Scope

The splash: look, timing and change to the first screen. Not covered: the intro slides and Profile Setup, which stay exactly as they are; where the app goes after the splash.

## External interactions

| Surface | Before → after | App writes or reads it | Existing installs |
|---|---|---|---|
| Android system | launch window: drawn brand mark, 600 ms → plain background, no icon, no drawing time | read by Android when it starts the app | safe: the theme names stay the same, because Android remembers them |
| Database, preferences, files, export and import, network, push | none (`LaunchThemeStore` unchanged) | — | — |

## Solution per requirement

| Requirement | Solution | Where |
|---|---|---|
| R48 | `SplashOrbit` draws circle, ring and dot | `app` `ui/splash` |
| R54 | the intro keeps `drawIlloBackdrop`, untouched | — |
| R49 | `SplashMetrics`: group centred, up by 28 dp with a 24 dp gap to the name, which puts circle and name where the approved picture has them; shift limited by the free space | `app` `ui/splash` |
| R50 | transparent icon in both launch themes | `app` resources |
| R55 | `SplashScreen` has no moving part; it is drawn finished in the app's first frame, below Android's plain window | `app` `SplashScreen.kt` |
| R53, R54 | the first screen is composed below, the splash fades out above it | `app` `ExpenseApp.kt` |
| R52 | a warm start begins at `Done` | `app` `LaunchSplash.kt` |

## New dependencies

No new dependency: `core-splashscreen` 1.2.0 covers it.

## Current state

- `LaunchSplash` has the steps System → Moving → Named → Done. `SystemSplashHandOver` waits for Android's drawing, measures its icon, moves it onto the app's mark and removes Android's view.
- `SplashScreen` uses `IntroHeroLayout`, so its circle stands where Welcome has its own. The tagline `splash_tagline` is used only here.
- `ExpenseApp` swaps the splash for the next screen in one frame (`shellGate`).
- `drawIlloBackdrop` draws the circle and two plain dots for all six slides and the splash.

## Technical challenges

| # | Challenge | Why it is hard here | Requirement |
|---|---|---|---|
| 1 | Start without a still logo | Android always draws its own launch window first, and its view catches touches until it is removed | R50 |
| 2 | Change to the first screen without a cut, a wrong tap or a look at Home behind the PIN | today the two screens never exist at the same time | R51, R54 |
| 3 | A still picture that is not a flash | with the data ready it would be gone after a frame or two | R55 |

## Options

| Challenge | Option A | Option B | Recommended |
|---|---|---|---|
| 1 | transparent icon in the launch theme; the app draws everything | keep Android's icon and hide it when handing over: a still logo is seen first | **A** |
| 2 | first screen below, splash fades out above it (200 ms) and takes no taps | move the circle to its place on Welcome: works for one of the possible first screens only | **A** |
| 3 | keep it for 600 ms, counted from when Android's window is gone | leave as soon as the data is there: a flicker on fast phones | **A** |

Rejected as well: `windowSplashScreenBehavior` "empty" — it exists from Android 13 only and is a wish, not a guarantee; the transparent icon works the same on every version.

## Chosen design

- **Launch window:** `ic_splash_empty` (transparent) as `windowSplashScreenAnimatedIcon`; the animation duration and `values-v33/theme.xml` go. The two mark drawables, their `drawable-v31` versions, nine animators, and the mark colours are deleted. `Theme.Splash.Light` and `.Dark` keep their names.
- **Steps:** `LaunchStep { System, Showing, Done }`. `System`: Android's plain window lies over the finished splash. `Showing`: the splash is seen, 600 ms. `Done`: nothing is held back; the splash stays only while data is missing. Warm start and recreation begin at `Done`.
- **Android's view** is removed at once when it is handed over. The wait of at most 400 ms for a view that never comes stays.
- **First screen:** `shellGate` no longer returns `Splash` once the data is known and the step is `Done`; `SplashOverlay` keeps the finished splash above and fades it in 200 ms. It swallows touches until it is gone. The gate still decides alone what is composed, so with a PIN only the lock screen exists below.
- **Reduce-motion:** no fade.
- **Drawing:** `SplashOrbit`, in `ui/splash` because only the splash uses it: circle r 100, ring r 113 with 1.5 stroke in `primarySoft` at 38 % (dark 32 %), dot r 6, in the 214-unit picture space. The ring opacities get named theme tokens. `drawIlloBackdrop` is not changed; `IntroBackdrop`, used by the splash only, is removed.
- **String removed:** `splash_tagline` in every language. `IntroHeroLayout` stays as it is; the splash has its own small layout.
- **iOS:** Android UI only; no `commonMain` change.
- **Security:** no content below the lock; no data read earlier than today.

### Class relationships

```mermaid
classDiagram
  class MainActivity { <<changed>> removes Android's view }
  class LaunchSplash { <<changed>> +step LaunchStep +run() }
  class SplashScreen { <<changed>> still picture }
  class SplashOverlay { <<new>> fades out, swallows touches }
  class SplashMetrics { <<new>> +of(width, height, titleHeight, titleGap) }
  class ExpenseApp { <<changed>> }
  class ShellGate { <<existing>> }
  class SplashOrbit { <<new>> }
  class SystemSplashHandOver { <<changed>> only removes }
  MainActivity --> SystemSplashHandOver
  SystemSplashHandOver --> LaunchSplash
  MainActivity --> ExpenseApp
  ExpenseApp --> LaunchSplash
  ExpenseApp --> ShellGate
  ExpenseApp --> SplashOverlay
  SplashOverlay --> SplashScreen
  SplashScreen --> SplashMetrics
  SplashScreen --> SplashOrbit
```

### Database schema

**No schema change:** nothing is stored.

## UX description

| Action | Where | What happens | Feedback | Reversible? |
|---|---|---|---|---|
| Open the app | phone | background, still splash, first screen | the picture | — |
| Tap during the splash | anywhere | nothing, also while it fades | none | — |

- **Inert areas:** the whole splash. While it fades, the overlay swallows touches, so nobody taps something not yet readable.
- **Large text, short window:** the group shift shrinks to 0 first, then the picture shrinks as today (never under 96 dp).
- **Back:** system back leaves the app, as today.

## State matrix

| State | Condition |
|---|---|
| Background | `System` |
| Splash | `Showing`, or `Done` and data missing |
| Fading | `Done` and data known |
| Gone | fade ended, warm start, recreation |

| Before | Trigger | Allowed while settling | After | Forbidden in between | Test |
|---|---|---|---|---|---|
| Background | cold start | — | splash | any part that moves, a second splash | `LaunchSplashTest`, `SplashScreenTest` |
| Splash | data arrives | splash fading over the first screen | first screen | blank frame, empty Home, Home before the lock | `SplashScreenTest` |
| — | warm start | first screen only | first screen | any part of the splash | `LaunchSplashTest` |
| any | rotation, language or theme change | same screen | same screen | splash again | `LaunchSplashTest` |

## Navigation stack

Unchanged. The splash is not on the back stack. The PIN lock covers the shell as today; the fading splash is above the lock and shows no data.

## Shared components

| UI role | Reuse / new | Component | Screens |
|---|---|---|---|
| Circle, ring, dot | new, not shared | `SplashOrbit` | splash only |

## Engineering report

| Area | The design | When this changes later |
|---|---|---|
| Database, storage, APIs | no change | — |
| Code relationships | the gate does not know how the splash looks | another look changes `SplashScreen` only |
| Integration | theme names kept | Android keeps finding the saved launch theme after updates |

## Impact analysis

| Changed | Callers found | Must not regress | Protected by |
|---|---|---|---|
| `LaunchStep`, `LaunchSplash` | `ExpenseApp`, `SplashScreen`, `SystemSplashHandOver`, `LaunchSplashTest` | routing, no second splash after recreation | `LaunchSplashTest`, `IntroRecreationTest` |
| `IntroBackdrop` (removed) | `SplashScreen` only | the six slides | slide baselines, which must not change |
| launch themes and drawables | manifest, `LaunchThemeStore`, `LaunchThemeResourcesTest`, `LaunchMarkTest` | saved theme from the first frame | `LaunchThemeResourcesTest`; `LaunchMarkTest` goes with the drawing it tests |
| `shellGate` use | `ExpenseApp` | nothing above the lock | gate tests, `SplashScreenTest` |

## Build plan

| # | Step | Files | Verified by |
|---|---|---|---|
| 1 | launch steps and tests | `LaunchSplash.kt` | unit tests |
| 2 | ring drawing, opacity tokens | `SplashOrbit.kt`, theme | splash baselines, unchanged slide baselines |
| 3 | splash layout | `SplashScreen.kt`, `SplashMetrics.kt` | baselines, Compose tests |
| 4 | launch window, deletions | resources, `SystemSplashHandOver.kt`, `MainActivity.kt` | resource test |
| 5 | overlay and fade | `ExpenseApp.kt`, `SplashOverlay.kt` | Compose tests |
| 6 | spec 01, US-ONB-5 | docs | design compare |

## Test plan

| Case | Type | Location |
|---|---|---|
| C47, C49, C53, C54 | unit (steps), Compose (frame by frame) | `app/src/test/.../splash/LaunchSplashTest`, `SplashScreenTest` |
| C48 | Roborazzi | `SplashScreenshotTest` |
| C52 | Roborazzi, baselines unchanged | `OnboardingScreenshotTest` |
| C50 | Compose | `SplashScreenTest` |

**Cannot test in-session:** Android's own first moment and the real launch time: on a phone, light and dark, cold and warm.

## Risks and mitigations

- A slow phone shows the plain background longer than today, because no mark is drawn there — accepted with the approved plain window; the app's first frame is not made heavier.
- Some phone makers draw their own launch picture — cannot be changed by an app.

## Assumptions & sources

| Assumption | Source |
|---|---|
| A transparent icon gives an empty launch window on all versions | `core-splashscreen` draws the theme's icon; to be confirmed on a phone |

## Open questions

None. Decided by the requester: the intro is not changed.
