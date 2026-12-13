# TD-ONB-1 — Six intro slides with redrawn illustrations

> **Service:** `app` (first launch, `feature:onboarding`, `shared` design) · **Requirements:** REQ-ONB-1 A1 (R10–R14, C8–C11) · **Screens:** 02 Onboarding
> **Status:** ✅ Implemented (approved at stage 3, 2026-12-13)  *(light review: UI-only, one module plus shared illustrations, no data)*

## Scope

Six slides (Welcome, Quick Log, Money with friends, Event Budget, Reports, Journal) with all six illustrations redrawn in one style, copy in three locales, baselines and one story update. Not covered: profile setup, splash, routing, any stored data.

## Current state

- `OnboardingScreen.kt` (`feature/onboarding/.../ui/`) holds `onboardingSlides` (five `OnboardingSlide(illustration, titleRes, bodyRes)`) and `OnboardingScreenContent` (pager, Skip, Back/Next, page indicator, Get started). No `BackHandler`.
- `OnboardingIllustrations.kt` + `OnboardingIllustrationDrawing.kt` (`shared/.../ui/design/`, 560 lines) draw five `Canvas` illustrations from `enum OnboardingIllustration`.
- Strings in `feature/onboarding/src/androidMain/res/values{,-th,-my}/strings.xml`.
- Callers (searched): `OnboardingScreen.kt` is the only user of the enum values; `UiCatalogContent.kt` and `OnboardingScreenshotTest.kt` render welcome, quick log and journal only.

## Options

| | A. Extend the enum, redraw in place | B. Slide data drives a generic illustration | C. Static vector drawables |
|---|---|---|---|
| Fit | Same pattern as today | New abstraction for six drawings | Needs dark variants and token colours by hand |
| Theme | Draws from `ProExpenseTheme.colors` | Same | Dark requires duplicate assets |
| Size | M | L | M |

**Recommendation: A.** It keeps the existing Canvas approach, reads colours from tokens so dark works for free, and touches only the two illustration files. B adds an abstraction for six fixed pictures; C duplicates colours per theme.

## Chosen design

- **Enum:** `OnboardingIllustration { Welcome, QuickLog, MoneyWithFriends, EventBudget, Reports, Journal }` (`SharedCosts` removed; no other caller).
- **Drawing:** shared helpers replace `drawIlloBackdrop`/outline helpers — `drawIlloCard` (white `card` colour, soft shadow via the existing multi-layer card shadow, plus a 1dp `line` border in dark), tint circle, one gold accent. Each illustration is one private composable; sample text ("$842", "Aiko") uses `drawIlloText`.
- **Slides:** `onboardingSlides` becomes six entries; the list stays private to the screen file. Pager, Skip, Back/Next, indicator and Get started are unchanged (`pagerState` size comes from the list).
- **Strings:** add `onboarding_friends_*` and `onboarding_reports_*`; remove `onboarding_shared_costs_*`, in English, Thai and Burmese.
- **Slide layout at large text:** slide content gets `verticalScroll` centred in the viewport and titles wrap (no single-line titles), so 200 % and landscape never clip.
- **Accessibility:** illustrations are decorative (`contentDescription = null`); the indicator exposes "Page n of 6".
- **iOS:** no change; Compose Android only.

## Class relationships

```mermaid
classDiagram
    class OnboardingScreenContent { +onGetStarted() +onSkip() }
    class OnboardingSlide { illustration titleRes bodyRes }
    class OnboardingIllustration { <<enum>> Welcome QuickLog MoneyWithFriends EventBudget Reports Journal }
    class OnboardingPageIndicator
    OnboardingScreenContent --> OnboardingSlide : six
    OnboardingSlide --> OnboardingIllustration
    OnboardingScreenContent --> OnboardingPageIndicator
    FirstLaunchFlow --> OnboardingScreenContent
```

*Changed: `OnboardingIllustration` (enum and drawings), `OnboardingScreenContent` (six slides, scroll). Unchanged: `FirstLaunchFlow`, `OnboardingPageIndicator`.*

## Database schema

No schema change. No new stored state: nothing remembers which slide the user was on beyond the pager's own saved state.

## Navigation stack

| Screen | Entered from | On-screen back | System back | Owner |
|--------|--------------|----------------|-------------|-------|
| Onboarding (6 slides) | Splash (first launch) | Back → previous slide (hidden on slide 1) | **Today: leaves the app.** Proposed: previous slide on slides 2–6, leaves the app on slide 1 | `OnboardingScreenContent` `BackHandler(enabled = page > 0)` — new |
| Profile setup | Skip or Get started | none (unchanged) | unchanged | — |

PIN lock: nothing draws above it; onboarding runs before any PIN exists. Root rule unchanged.

## Shared components

| Role | Component | Action |
|------|-----------|--------|
| Page indicator | `OnboardingPageIndicator` | reuse (six dots) |
| Nav text actions | `ProTextAction` | reuse |
| Primary button | `ProButton` Lg | reuse |
| Illustration card | `drawIlloCard` | **new inside the illustration file**, used by all six drawings so every card is identical |

## State matrix

| State | Condition |
|-------|-----------|
| Slide n of 6 | pager at page n; Skip visible on 1–5, Back visible on 2–6, Next visible on 1–5 |
| Last slide | page 6: Skip and Next hidden |

| Transition | Before → trigger → after | Forbidden in between | Proof |
|------------|--------------------------|----------------------|-------|
| Swipe or Next/Back | slide n → slide n±1 | a blank page; wrong dot count; Skip flashing on slide 6 | Compose test steps frames with `mainClock.autoAdvance = false` and records indicator count and Skip visibility each frame |
| System back (if approved) | slide n>1 → slide n−1 | leaving the app | `OnboardingBackTest` |

## Engineering trade-offs

| Decision | Options | Recommendation |
|----------|---------|----------------|
| Illustration drawing | in-place Canvas / generic engine / vector assets | in-place Canvas (see Options) |
| Large-text safety | scroll the slide / shrink the illustration | scroll; keeps the illustration at its designed size |
| Translation | machine draft flagged for review / leave English | draft Thai and Burmese, flagged at the manual audit |

## Impact analysis

- `UiCatalogContent.kt` and `OnboardingScreenshotTest.kt`: add entries and tests for the three missing slides; welcome/quick log/journal baselines re-recorded (new art).
- `OnboardingSkipRoutingTest`, `ShellGateTest`: routing unchanged; must stay green.
- detekt baselines in `feature/onboarding` mention `OnboardingSlide(...)` lines; regenerate after the edit.
- Strings: removing `onboarding_shared_costs_*` has no other reference (grep).
- US-ONB-1 states a fixed carousel order — updated to the six slides (Step 4.5).

## Build plan

1. Story update (US-ONB-1 order) and tests first: slide-count/order test, indicator frame test, back test.
2. Strings in three locales.
3. Illustration helpers and six drawings in `shared`.
4. `OnboardingScreen.kt`: six slides, scrolling content, `BackHandler`.
5. Previews per slide, catalog entries, Roborazzi tests and baselines (light, dark, 200 %).

## Test plan

| Required verification | Test |
|----------------------|------|
| Slide order and count (C8) | `OnboardingSlidesTest` (Compose, `@Category(ComposeUiTests)`) |
| Skip routing unchanged | `OnboardingSkipRoutingTest` |
| Six baselines, light and dark, 200 % (C9–C11) | `OnboardingScreenshotTest` |
| Transition frames | `OnboardingTransitionTest` |
| UI audit, shared-role measure | `compose-product-auditor` pass; indicator and nav row bounds equal on all slides |

## Risks and mitigations

- Redrawing approved slides changes them → shown side by side in the review.
- Translation quality (Thai, Burmese) → flagged for a native check at the manual audit.
- Illustration drawing growth → helper reuse keeps both files under the detekt limits.

## Assumptions & sources

Mockups drawn from `design-system-spec/tokens.md`, not a Design canvas (none available in the session).

## Open questions

- **Q1 System back on the slides.** Today it exits the app while on-screen Back goes to the previous slide. Proposed: system back goes to the previous slide (added as R15).
- **Q2 Illustration sample figures.** Proposed: fixed "$" samples as today's art; not localised.

## As built

- Drawing helpers take a 214-unit space and draw the card shadow as three translucent layers (no `setShadowLayer`, which is unreliable below API 28).
- `OnboardingSlideContent` is its own private composable; slide content scrolls inside `BoxWithConstraints` with `heightIn(min = maxHeight)` so it stays centred when it fits.
- `OnboardingPageIndicator` gained an optional `description` parameter used for the "Page n of 6" announcement.
- Detekt baselines for `shared` and `feature:onboarding` were regenerated for the redrawn drawing code.
