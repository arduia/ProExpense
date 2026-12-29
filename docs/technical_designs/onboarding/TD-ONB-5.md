# TD-ONB-5 — The lifetime-free features by name on Welcome

> **Service:** `feature:onboarding`, `shared` design · **Requirements:** REQ-ONB-1 A7 (R42–R45, C40–C43) · **Screens:** 02
> **Status:** ✅ Implemented · light review (small change with UI impact)

## Scope

The one-line statement on the Welcome slide becomes a card with the statement and six names. Number and order of slides, controls and saving stay as they are.

## External interactions

None: no database, preference, file, export, network, push or Android system change.

## Current state

- `OnboardingScreen.kt`: `LifetimeFreeLine()` is drawn in the `below` slot of `IntroHeroLayout`, on Welcome only.
- `IntroHeroLayout.kt`: `IntroHeroMetrics.of()` gives one picture size and height to the splash and all slides, from the window and text size only. It leaves 170dp for text before the picture shrinks; title, body and the new card need about 250dp.
- Callers of `IntroHeroMetrics`: `OnboardingScreen.kt`, `SplashScreen.kt`, `IntroHeroLayoutTest.kt`.

## Chosen design

```mermaid
classDiagram
  class OnboardingSlideContent
  class IntroHeroLayout
  class IntroHeroMetrics { <<changed>> +of(width, height, fontScale) }
  class LifetimeFreeCard { <<new, replaces LifetimeFreeLine>> }
  class SplashScreen
  OnboardingSlideContent --> IntroHeroLayout
  OnboardingSlideContent --> LifetimeFreeCard : Welcome only
  IntroHeroLayout --> IntroHeroMetrics
  SplashScreen --> IntroHeroMetrics
```

- **`LifetimeFreeCard`** (own file, internal to the module; no second user): `primaryTint` fill, `weekCard` radius, statement in `bodySemiBold`, then six ticked names. No click, no button role, no elevation.
- **Columns:** a small `Layout` measures the names. Two columns when the longest name of each fits on one line, otherwise one column; a name longer than one column wraps. Names are placed row by row, so a screen reader reads them in the R42 order.
- **Width:** up to 420dp, so it does not stretch on tablets.
- **Picture size:** 264dp are kept for the text before the picture shrinks, but the picture does not go below 160dp for that; below it the rule of today applies. The same value for every slide and the splash, so nothing jumps.
- **Strings:** Quick Log, Journal and Reports reuse the slide titles, so list and slides cannot differ. New: `onboarding_free_budgets`, `onboarding_free_splits`, `onboarding_free_pin_backup` in English, Thai and Burmese.
- **Schema, contracts, iOS:** no change; Android UI only.

## Engineering trade-offs

| Decision | Options | Recommendation |
|----------|---------|----------------|
| Room on small phones | scroll only · picture smaller on all slides · picture smaller on Welcome only | smaller on all slides: the list is seen without scrolling at 360×800, titles stay level |
| Column count | by text size · by measuring | measuring: also right for Thai, Burmese and narrow phones |

## State matrix

| Before | Trigger | Allowed while settling | After | Forbidden in between | Test |
|--------|---------|------------------------|-------|----------------------|------|
| Welcome | theme block | same slide | same slide and list, new theme | popup, slide change | `IntroTopBarTest` (existing) |
| Language open | language picked | popup closed | same slide, list in the new language | slide 1 from elsewhere, splash, popup | `IntroRecreationTest` (existing) |

Navigation stack: unchanged.

## Impact analysis

- The picture is smaller on **every** slide and the splash when the usable height is under about 756dp, or with large text; from there on nothing changes. Their small-window baselines are recorded again and looked at.
- `IntroWordingTest` keeps guarding the statement.

## Build plan

1. Tests · 2. strings · 3. `IntroHeroMetrics` · 4. `LifetimeFreeCard` with previews · 5. baselines, spec, story.

## Test plan

| Covers | Test |
|--------|------|
| C40, R42 | Compose test: six names in order, statement present, on Welcome only |
| C41, R44 | no click action in the card |
| C42, R45 | bounds at 320dp, 200 % text, Thai and Burmese: nothing cut, one or two columns; screenshots |
| C43 | existing theme and language tests, plus the list after a language change |
| R43 | wording test: exactly the six names in each language |
| R34 | metrics test: one size for all slides; 360×640 shows the whole card |

## Built differently from the design

- 264dp instead of 250dp are kept for the text: the real line heights are larger than in the mockup, and at 360×640 the edge of the card was fading.
- Burmese "Splits and loans" uses a comma instead of "and", so a usual phone keeps two columns.

## Risks and mitigations

- Thai and Burmese names need a native reader: listed for the manual audit.

## Open questions

None.
