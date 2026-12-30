# TD-ONB-6 — One calm splash with an orbit ring

> **Service:** `app` (launch), `shared` design · **Requirements:** REQ-ONB-1 A9 (R48–R54, C46–C52) · **Screens:** 01, 02
> **Status:** 📝 Proposed · replaces the drawing and hand-over of [TD-ONB-4](TD-ONB-4.md)

## Scope

The splash (look, animation, change to the first screen) and the ring behind the six intro pictures. Not covered: slide order, texts and controls; Profile Setup; where the app goes after the splash.

## External interactions

| Surface | Before → after | App writes or reads it | Existing installs |
|---|---|---|---|
| Android system | launch window: drawn brand mark, 600 ms → plain background, no icon, no drawing time | read by Android when it starts the app | safe: the theme names stay the same, because Android remembers them |
| Database, preferences, files, export and import, network, push | none (`LaunchThemeStore` unchanged) | — | — |

## Solution per requirement

| Requirement | Solution | Where |
|---|---|---|
| R48, R54 | `drawIlloBackdrop` draws circle, ring and dot from one `progress` value | `shared` `OnboardingIllustrationDrawing.kt` |
| R49 | `SplashMetrics`: group centred, up by 32 dp, shift limited by the free space | `app` `ui/splash` |
| R50 | transparent icon in both launch themes | `app` resources |
| R51, R53 | one timeline drives mark, circle, name and ring | `app` `SplashScreen.kt` |
| R51, R54 | the first screen is composed below, the splash fades out above it | `app` `ExpenseApp.kt` |
| R52 | a warm start begins at `Done` | `app` `LaunchSplash.kt` |

## New dependencies

No new dependency: `core-splashscreen` 1.2.0 and Compose animation cover it.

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
| 3 | Keep the launch as fast as today | the ring adds a second movement | R51 |

## Options

| Challenge | Option A | Option B | Recommended |
|---|---|---|---|
| 1 | transparent icon in the launch theme; the app draws everything | keep Android's icon and hide it when handing over: a still logo is seen first | **A** |
| 2 | first screen below, splash fades out above it (200 ms) and takes no taps | move the circle to its place on Welcome: works for one of the possible first screens only | **A** |
| 3 | mark and ring overlap: 280 ms and 560 ms, the ring starting 60 ms in | one after the other: 220 ms longer | **A** |

Rejected as well: `windowSplashScreenBehavior` "empty" — it exists from Android 13 only and is a wish, not a guarantee; the transparent icon works the same on every version.

## Chosen design

- **Launch window:** `ic_splash_empty` (transparent) as `windowSplashScreenAnimatedIcon`; the animation duration and `values-v33/theme.xml` go. The two mark drawables, their `drawable-v31` versions, nine animators, and the mark colours are deleted. `Theme.Splash.Light` and `.Dark` keep their names.
- **Steps:** `LaunchStep { System, Showing, Done }`. `System`: Android's window or an empty background. `Showing`: the timeline runs, 620 ms. `Done`: nothing is held back; the splash stays only while data is missing. Warm start and recreation begin at `Done`.
- **Android's view** is removed at once when it is handed over. The wait of at most 400 ms for a view that never comes stays.
- **Timeline** (from `ProMotion` where a value exists): 0–280 ms mark up from the screen centre, circle scale 0.75 → 1, name; mark alpha within 160 ms; 60–620 ms ring, clockwise from the top right. Values are read while drawing, so nothing is composed again per frame.
- **First screen:** `shellGate` no longer returns `Splash` once the data is known and the step is `Done`; `SplashOverlay` keeps the finished splash above and fades it in 200 ms. It swallows touches until it is gone. The gate still decides alone what is composed, so with a PIN only the lock screen exists below.
- **Reduce-motion:** finished splash, no fade.
- **Shared drawing:** `drawIlloBackdrop(colors, ringProgress = 1f)`: circle r 100, ring r 113 with 1.5 stroke in `primarySoft` at 38 % (dark 32 %), dot r 6, in the 214-unit picture space. New named tokens for the ring alphas. The ring reaches 6 units past the picture's edge, which the 64 dp above and the gap below leave room for.
- **String removed:** `splash_tagline` in every language. `IntroHeroLayout` stays as it is; the splash has its own small layout.
- **iOS:** Android UI only; no `commonMain` change.
- **Security:** no content below the lock; no data read earlier than today.

### Class relationships

```mermaid
classDiagram
  class MainActivity { <<changed>> removes Android's view }
  class LaunchSplash { <<changed>> +step LaunchStep +run() }
  class SplashScreen { <<changed>> +progress }
  class SplashOverlay { <<new>> fades out, swallows touches }
  class SplashMetrics { <<new>> +of(width, height, fontScale) }
  class ExpenseApp { <<changed>> }
  class ShellGate { <<existing>> }
  class IlloBackdrop { <<changed>> ringProgress }
  class SystemSplashHandOver { <<changed>> only removes }
  MainActivity --> SystemSplashHandOver
  SystemSplashHandOver --> LaunchSplash
  MainActivity --> ExpenseApp
  ExpenseApp --> LaunchSplash
  ExpenseApp --> ShellGate
  ExpenseApp --> SplashOverlay
  SplashOverlay --> SplashScreen
  SplashScreen --> SplashMetrics
  SplashScreen --> IlloBackdrop
  OnboardingScreen --> IlloBackdrop
```

### Database schema

**No schema change:** nothing is stored.

## UX description

| Action | Where | What happens | Feedback | Reversible? |
|---|---|---|---|---|
| Open the app | phone | background, mark moves up, ring draws once, first screen | movement only | — |
| Tap during the splash | anywhere | nothing, also while it fades | none | — |

- **Inert areas:** the whole splash. While it fades, the overlay swallows touches, so nobody taps something not yet readable.
- **Large text, short window:** the group shift shrinks to 0 first, then the picture shrinks as today (never under 96 dp).
- **Back:** system back leaves the app, as today.

## State matrix

| State | Condition |
|---|---|
| Background | `System` |
| Drawing | `Showing` |
| Finished | `Done` and data missing, or reduce-motion |
| Fading | `Done` and data known |
| Gone | fade ended, warm start, recreation |

| Before | Trigger | Allowed while settling | After | Forbidden in between | Test |
|---|---|---|---|---|---|
| Background | cold start | drawing | finished | still mark in the screen centre, second splash | `LaunchSplashTest`, `SplashScreenTest` |
| Finished | data arrives | splash fading over the first screen | first screen | blank frame, empty Home, Home before the lock | `SplashOverlayTest` |
| — | warm start | first screen only | first screen | any part of the splash | `LaunchSplashTest` |
| any | rotation, language or theme change | same screen | same screen | splash again | `LaunchSplashTest` |

## Navigation stack

Unchanged. The splash is not on the back stack. The PIN lock covers the shell as today; the fading splash is above the lock and shows no data.

## Shared components

| UI role | Reuse / new | Component | Screens |
|---|---|---|---|
| Circle, ring, dot | changed | `drawIlloBackdrop` / `IntroBackdrop` | splash, six slides |

## Engineering report

| Area | The design | When this changes later |
|---|---|---|
| Database, storage, APIs | no change | — |
| Code relationships | the timeline is in one file; the gate does not know about the animation | another look changes `SplashScreen` only |
| Integration | theme names kept | Android keeps finding the saved launch theme after updates |

## Impact analysis

| Changed | Callers found | Must not regress | Protected by |
|---|---|---|---|
| `LaunchStep`, `LaunchSplash` | `ExpenseApp`, `SplashScreen`, `SystemSplashHandOver`, `LaunchSplashTest` | routing, no second splash after recreation | `LaunchSplashTest`, `IntroRecreationTest` |
| `drawIlloBackdrop` | `OnboardingIllustrations` (six slides, `IntroBackdrop`) | pictures not covered | slide baselines, recorded again |
| launch themes and drawables | manifest, `LaunchThemeStore`, `LaunchThemeResourcesTest`, `LaunchMarkTest` | saved theme from the first frame | `LaunchThemeResourcesTest`; `LaunchMarkTest` goes with the drawing it tests |
| `shellGate` use | `ExpenseApp` | nothing above the lock | gate tests, `SplashOverlayTest` |

## Build plan

| # | Step | Files | Verified by |
|---|---|---|---|
| 1 | launch steps and tests | `LaunchSplash.kt` | unit tests |
| 2 | ring drawing, tokens | `shared` design and theme | slide baselines |
| 3 | splash layout and timeline | `SplashScreen.kt`, `SplashMetrics.kt` | baselines, Compose tests |
| 4 | launch window, deletions | resources, `SystemSplashHandOver.kt`, `MainActivity.kt` | resource test |
| 5 | overlay and fade | `ExpenseApp.kt`, `SplashOverlay.kt` | Compose tests |
| 6 | specs 01 and 02, US-ONB-5, US-ONB-1 | docs | design compare |

## Test plan

| Case | Type | Location |
|---|---|---|
| C46, C47, C49, C51 | unit (steps, timeline) | `app/src/test/.../splash/LaunchSplashTest`, `SplashScreenTest` |
| C48, C52 | Roborazzi | `SplashScreenshotTest`, `OnboardingScreenshotTest` |
| C50 | Compose | `SplashOverlayTest` |

**Cannot test in-session:** Android's own first moment and the real launch time: on a phone, light and dark, cold and warm.

## Risks and mitigations

- A slow phone shows the plain background longer than today, because no mark is drawn there — accepted with the approved animation; the app's first frame is not made heavier.
- Some phone makers draw their own launch picture — cannot be changed by an app.

## Assumptions & sources

| Assumption | Source |
|---|---|
| A transparent icon gives an empty launch window on all versions | `core-splashscreen` draws the theme's icon; to be confirmed on a phone |

## Open questions

| Question | Proposed default |
|---|---|
| Ring on Welcome only, or on all six slides | all six: swiping stays calm, and it is one drawing |
