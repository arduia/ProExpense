# TD-ONB-4 — One opening: Android splash animation, intro controls, Back on the profile step

> **Service:** `app`, `feature:onboarding`, `shared` design, `core:storage` · **Requirements:** REQ-ONB-1 A4–A6 (R25–R41, C21–C39), A8 (R46, R47, C44, C45) · **Screens:** 01, 02, 02P
> **Status:** ✅ Implemented

## Scope

The launch from the app icon to the first screen, the six intro slides and the header of the profile step. Not covered: Google sign-in, fields and saving on the profile step, the More theme and language screens. More groups: [TD-MORE-6](../app-shell/TD-MORE-6.md).

## External interactions

| Surface | Change | App writes or reads it | Existing installs and data |
|---------|--------|------------------------|----------------------------|
| Database schema | none; `theme_mode` stays the source of truth | both | safe |
| Shared preferences & keys | `onboarding_state`: `launch_theme` added (`light`, `dark`, `system`) | both | safe: missing means System, filled at the first start |
| Files, export & import, network, push | none | — | safe |
| Android system | launch theme with an animated icon; the app tells Android 12+ which launch theme to use next (`SplashScreen.setSplashScreenTheme`) | out | safe |

## New dependencies

| Dependency · version | Why it is needed | Stability | Community support | Security | Market feedback |
|----------------------|------------------|-----------|-------------------|----------|-----------------|
| `androidx.core:core-splashscreen` 1.2.0 | the same system splash and hand-over from Android 7 to 16 | stable release (November 2025) | Google, AndroidX | no permission, no network; brings only AndroidX libraries (`appcompat-resources`, `annotation`) | the way the Android documentation describes for apps that support versions before 12 |

## Current state

- `Theme.Splash` paints the launch window `#039BE5`; `SplashScreen()` is navy; Welcome is `paper`: three grounds in a row.
- `ExpenseApp` holds `showSplash` for a fixed 1.8 s; `shellGate` also shows the splash while onboarding or PIN state is unknown.
- `MainActivity` starts with `ThemeMode.SYSTEM` and loads the saved theme later from the encrypted database, so a saved Dark on a light phone starts light.
- `FirstLaunchFlow` keeps the step, name and currency; the pager state is lost when the step changes, and the profile step has no back handling: system back leaves the app.
- `OnboardingScreen` centres each slide, so a longer body moves the title.

## Options

### 1 · Launch

| | A. System splash hands over to the app's splash *(recommended)* | B. System splash only | C. Keep one composed splash, recolour the window |
|---|---|---|---|
| Result | the approved mark, name and tagline as one movement | no name or tagline on older Android and none in the approved place | no native animation, which was asked for |
| Risk | the hand-over must line up on every screen size | low | low |
| Size | M | S | S |

**A**: only it shows the approved design and uses Android's animation.

### 2 · Theme at launch

| | A. Small copy in the plain preferences *(recommended)* | B. Read the database before the first frame | C. Follow the phone |
|---|---|---|---|
| Result | right theme in the first drawn frame | right, but opens the encrypted database on the main thread | a light flash stays |
| Risk | two places hold the theme; the database wins and refreshes the copy at every start | slower start, possible ANR | breaks R41 |

**A**: the language already works this way (`peekLanguageTag`). The copy says only light, dark or system.

### 3 · Back to the same slide

| | A. `SaveableStateHolder` around the two steps *(recommended)* | B. Page number lifted into the flow |
|---|---|---|
| Result | every saved state of both steps survives, scroll included | only the page |
| Risk | none known; the pattern is used in `ExpenseApp` | more parameters |

## Chosen design

**Launch**
- `values/theme.xml`, `values-night/`: `Theme.Splash` (parent `Theme.SplashScreen`) with `windowSplashScreenBackground` = the paper colour, `windowSplashScreenAnimatedIcon`, `windowSplashScreenAnimationDuration` 600, `postSplashScreenTheme` = the app theme; `Theme.Splash.Light` and `Theme.Splash.Dark` fix one side. `windowSplashScreenBehavior` = `icon_preferred` from API 33.
- `drawable/ic_splash_mark.xml` is still; `drawable-v31/ic_splash_mark.xml` is the animated vector (trim path, then the finished mark). One pair per theme, named by the light and dark launch themes: the mark is white in dark and `primary` in light. 288dp canvas; the 96dp mark stays inside the 192dp circle that Android keeps.
- `MainActivity.onCreate`: read the copy with `peekLaunchTheme`, `setTheme` to the matching splash theme, `installSplashScreen()`, then `super.onCreate`. The first Compose frame starts with the same theme.
- New `LaunchSplash` (app, `ui/splash/`): pure state holder with the steps `System → Moving → Named → Done`. The exit listener waits for the rest of the icon animation, makes the system view's ground transparent, moves its icon onto the mark position reported by `SplashScreen`, then removes it; the app's own mark is drawn only from that moment. No icon view, a recreated activity or reduce-motion goes to `Named` at once.
- `showSplash` follows `LaunchSplash`: `Done` 500 ms after `Named` on a cold start, straight after the mark when the process has already shown it. `shellGate` is unchanged and still holds the splash while data is missing.
- `SplashScreen()` is redrawn on `paper` with the Welcome geometry. Splash and slides share one `IntroHeroLayout` (`shared/ui/design`), so circle, title and body cannot drift apart.

**Theme copy**
- `core:storage` androidMain: `peekLaunchTheme(context)` beside `peekLanguageTag`; `LaunchThemeStore` writes it. `ThemedExpenseApp` calls it after loading the saved theme and on every change, and on API 31+ passes the matching theme to `SplashScreen.setSplashScreenTheme` (System resets it).

**Intro**
- `shared/ui/design`: new `ProTrackSwitch` (icons in a sunken track, one choice) and `ProTrackButton` (icon and label, same track); new colour tokens `trackInset`, `trackThumb`; new icon `Monitor`. `onboardingSlideTitle` 38 → 33sp.
- `IntroLanguageThemeControl` becomes `IntroTopBar`: `ProTrackButton`, `ProAnchoredCard(width, anchorHeight = 36dp)` with `ProOptionRow`s, `ProTrackSwitch`.
- `OnboardingScreenContent`: `onSkip` removed; illustration at a fixed offset, page content scrolls; the Welcome line; samples redrawn with the existing card and category icons; Reports sample draws `ProCalendarDays` colours at small size.
- Removed because nothing else uses them: `ProChoicePill`, `ProIconTileRow`, `ProfileStepHeader`, `ProIconGlyph.HalfCircle`, `brandBackground` (once `GradientHeader`'s documentation no longer names it), string `skip`.

**Profile step**
- `ProFlatHeader(onBack)` replaces `ProfileStepHeader`. It is composed before the sheets and the crop page, so their back handlers win. `FirstLaunchFlow` returns to `Onboarding` inside the state holder.

**iOS:** `launch_theme` and the splash are Android only; nothing in `commonMain` changes.
**Privacy:** no network call, permission or personal data. `FLAG_SECURE` is still set before the content.

### Class relationships

```mermaid
classDiagram
  class MainActivity
  class LaunchSplash { <<new>> +step +onSystemExit() +onNamedShown() }
  class LaunchThemeStore { <<new>> +peek() +save(mode) }
  class ThemeRepository { <<contract>> }
  class ExpenseApp
  class SplashScreen
  class IntroHeroLayout { <<new>> }
  class FirstLaunchFlow
  class OnboardingScreenContent
  class IntroTopBar { <<new>> }
  class ProTrackSwitch { <<new>> }
  class ProTrackButton { <<new>> }
  class ProfileSetupScreenContent
  MainActivity --> LaunchSplash
  MainActivity --> LaunchThemeStore
  MainActivity --> ThemeRepository
  MainActivity --> ExpenseApp
  ExpenseApp --> SplashScreen
  ExpenseApp --> LaunchSplash
  ExpenseApp --> FirstLaunchFlow
  SplashScreen --> IntroHeroLayout
  FirstLaunchFlow --> OnboardingScreenContent
  FirstLaunchFlow --> ProfileSetupScreenContent
  OnboardingScreenContent --> IntroHeroLayout
  OnboardingScreenContent --> IntroTopBar
  IntroTopBar --> ProTrackSwitch
  IntroTopBar --> ProTrackButton
```

**No schema change:** the theme stays in its column; the copy is a preference.

## State matrix

| Screen | State | Condition |
|--------|-------|-----------|
| Launch | System | from the launch until the icon animation ended |
| Launch | Moving | hand-over running |
| Launch | Named | cold start after the hand-over, no mark shown, or data not ready |
| Intro | Closed / Language open | button tapped or not |
| Profile | Start / Filled in | nothing or something typed or picked |

| Before | Trigger | Allowed while settling | After | Forbidden in between | Test |
|--------|---------|------------------------|-------|----------------------|------|
| System | animation ended, first frame drawn | Moving | Named | two marks, blank frame, another ground | `LaunchSplashTest`; device |
| Named | 500 ms and data ready | Named | first screen | Home before the PIN lock; the intro for a returning user | `LaunchSplashTest`, `ShellGateTest` |
| System | warm start | — | first screen | Named | `LaunchSplashTest` |
| Any slide | theme block | same slide | same slide, new theme | popup, slide change | `IntroTopBarTest` frames |
| Language open | language picked | popup closed | same slide, new language | slide 1, splash, popup again | `IntroRecreationTest` |
| Profile, filled in | Back | step transition | the same slide | slide 1, app closed | `ProfileBackTest` |
| The same slide | Get started | step transition | Profile, still filled in | empty fields | `ProfileBackTest` |

## Navigation stack

| Screen | Entered from | On-screen back → | System back → | Owner · order |
|--------|--------------|------------------|---------------|----------------|
| Splash | launch | none | leaves the app | system |
| Intro slides 2–6 | Next, swipe | previous slide | popup first, then previous slide | popup, pager handler |
| Intro slide 1 | splash | none | popup first, then leaves the app | popup |
| Profile step | Get started on any slide | that slide | crop page, open sheet, then that slide | crop, sheets, `ProFlatHeader` |

Root rule unchanged. No PIN exists before setup; for a returning user the PIN lock follows the splash as today.

## Shared components

| Role | Action | Component | Screens |
|------|--------|-----------|---------|
| Sunken track controls | new | `ProTrackSwitch`, `ProTrackButton` | intro |
| Popup under its anchor | reuse | `ProAnchoredCard` | intro, Home week menu |
| Language row | reuse | `ProOptionRow` | intro, More › Language |
| Header with back | reuse | `ProFlatHeader` | profile step and all pushed screens |
| Circle, title, body | extract | `IntroHeroLayout` | splash, slides |

## Engineering report

| Area | The design | When this changes later |
|------|------------|-------------------------|
| Database schema | no change | — |
| Code relationships | launch steps in one testable class; Android's view only touched in `MainActivity` | a new logo or timing changes one drawable or one constant |
| Data storage | one preference copy, refreshed at every start | a new theme mode needs one more launch theme |
| APIs and contracts | `ThemeRepository`, `LocaleRepository` unchanged; `onSkip` removed from two composables | a further intro choice joins `IntroTopBar` |
| Integration | the launch theme names must stay the same across versions, because Android remembers them by name | rename only with a reset |

## Engineering trade-offs

| # | Decision | Options and their cost | Recommended | Why |
|---|----------|------------------------|-------------|-----|
| 1 | Name frame on every cold start | always: about 0.8 s more than the mark; first launch only: faster, but the name is rarely seen | every cold start, not on a warm one | the approved splash stays visible and is still shorter than today |
| 2 | Mark on Android before 12 | own animation in Compose: a second splash; still mark | still mark | the system cannot animate there |
| 3 | Old pill and tiles | keep unused; remove | remove | no other screen uses them |

## Impact analysis

| Changed | Consumers found | Must not regress | Protected by |
|---------|-----------------|------------------|--------------|
| `OnboardingScreenContent`, `FirstLaunchFlow` | `ExpenseApp`, `UiCatalogContent`, six test classes | routing, language restart | updated tests |
| `SplashScreen` | `ExpenseApp` (gate, start over), catalog | start over still shows it until the new start | `ShellGateTest`, `SplashScreenshotTest` |
| `onboardingSlideTitle` | intro only | — | `ProDesignTokensTest` |
| `ProAnchoredCard` | Home week menu | unchanged defaults | its baselines |
| `Theme.Splash` | manifest only | the widget and notification entries still open the right screen | device check |

## Build plan

1. Stories US-ONB-1, 2, 3, 5 first (US-ONB-2 becomes "Leave the intro with Get started"), then failing tests.
2. Tokens, icon, `ProTrackSwitch`, `ProTrackButton`, `IntroHeroLayout`.
3. Intro slides and top bar; strings in English, Thai and Burmese.
4. Profile header, Back, kept state.
5. Launch theme copy, themes, drawables, `LaunchSplash`, `MainActivity`, `SplashScreen`.
6. Removals, catalog, previews, baselines, committed mockups, design comparison.

## Test plan

| Requirement | Test |
|-------------|------|
| R25–R27, R31 | `IntroTopBarTest`, `OnboardingRoutingTest`, touch-target check |
| R28 | wording test in three languages |
| R29, R30, R35 | `OnboardingScreenshotTest`, sample sums test |
| R32, R34 | `SplashScreenshotTest`, bounds test over all slides and the splash |
| R36, R37 | `ProfileBackTest`, `ProfileSetupScreenshotTest` |
| R38–R41 | `LaunchSplashTest`, `LaunchThemeStoreTest`, resource test (themes, ground equals `paper`, icon animated from API 31) |
| R46, R47 | `LaunchMarkTest` (the animation frame by frame, size per window) |

**Cannot test in-session:** what Android itself draws (C28, C34–C38). Check by hand on one phone with Android 12 or later and one before it, light and dark.

## Risks and mitigations

- The mark may land a few pixels off on unusual screens: the target is measured from the drawn mark, not calculated.
- Some launchers skip the icon: the splash of R32 is shown directly.
- Thai and Burmese texts need a native reader.

## Built differently from the design

- The logo is 96dp in both splashes (`markImageSize`): Android's icon is 288dp with the mark's 192dp image in it, and the app draws the same image at 192dp. Below a 192dp picture it takes the picture's size, and Android's icon is scaled to it during the move. The move also measures Android's real icon, so a phone that draws it differently still ends in the right place.
- The drawing is four dots and four lines instead of one outline (A8). The finished mark covers them in the last 40 ms.
- When Android shows no splash of its own, the wait ends after 400 ms; the complete splash is already on screen meanwhile.
- A recreated activity registers no exit listener: before Android 12 that alone would show the icon again.
- The identity card on the profile step lost its "YOUR PROFILE" line, as in the approved mockup.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| Animation at most 1 s; 288dp icon inside a 192dp circle; launch theme remembered by name | Android documentation, "Splash screens" and `android.window.SplashScreen` |
| Icon cannot be animated before API 31 | AndroidX `core-splashscreen` reference |

## Open questions

None.
