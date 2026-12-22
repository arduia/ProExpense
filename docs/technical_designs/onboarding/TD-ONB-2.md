# TD-ONB-2 — Language and theme control in the first-launch intro

> **Service:** `app` (first launch, `feature:onboarding`, `shared` design) · **Requirements:** REQ-ONB-1 A2 (R16–R24, C12–C20) · **Screens:** 02 Onboarding
> **Status:** ✅ Implemented (stage 3 approved by the requester)

## Scope

A pill on every intro slide (🌐 EN │ ◐ ▾) opening a floating card: Theme (Light, Dark, System) on top, Language rows below (scrolls when long). Choices are saved in the stores More already uses and apply at once. Not covered: the Profile Setup screen, following the phone's language, new languages.

## Current state

- `FirstLaunchFlow` (`feature/onboarding/.../ui/`) keeps its state in `rememberSaveable` and swaps `OnboardingScreenContent` and `ProfileSetupScreenContent` with `AnimatedContent`; it has no theme or language input.
- `OnboardingScreenContent(onGetStarted, onSkip, modifier, initialPage)` owns the pager (`rememberPagerState`, saved across recreation).
- `ThemeMode { LIGHT, DARK, SYSTEM }` and `ThemeRepository` (get/set), `LocaleRepository` (`getLanguageTag`/`setLanguageTag`) are in `core:data`; `AppLanguage` (English, Burmese, Thai, default English) is in `shared`.
- `MainActivity.ThemedExpenseApp` holds `themeMode` and wraps `ProExpenseTheme`; `ExpenseApp` gets `onThemeModeChanged` and `onLanguageChanged = { recreate() }`; `attachBaseContext` re-reads the language tag on every new Activity.
- More's language and theme choices are two private row composables in `app/.../ui/more/` (`MoreThemeScreen`, `MoreLanguageRow`), identical in shape.
- Callers (searched): `FirstLaunchFlow` is called only from `ExpenseApp` (`ShellGate.Onboarding`), `OnboardingScreenContent` only from `FirstLaunchFlow`, previews and `OnboardingScreenshotTest`; `AppLanguage` is used by `MainActivity`, `MoreFlow` and `MoreLanguageScreen`.

## Options

| | A. Hoisted control in the onboarding module, app wires the stores *(recommended)* | B. Onboarding module reads and writes the stores itself | C. Only a link to More settings |
|---|---|---|---|
| Fit | Same rule as every feature: no feature-to-feature dependency, stateless composables | Needs the app's `MainActivity` recreate and theme state from inside a feature | Not possible: More does not exist before setup |
| Reuse | Shares the language option row with More | Same | none |
| Risk | Two more parameters on `FirstLaunchFlow` | Feature knows about Activity recreation | — |
| Size | M | M, harder to test | — |

**Recommendation: A.** The intro stays a pure UI module; the app, which already owns theme state and recreation, does the saving.

## Chosen design

- **`shared` (`ui/design/`):**
  - `AppLanguage` gains `shortCode` ("EN", "MY", "TH") so a new language needs no layout change.
  - **Extract** `ProOptionRow` (label, optional second line, selected tint and check, `proClickable`, minimum height 48dp) from the identical rows in `MoreThemeScreen` and `MoreLanguageRow`; both More screens switch to it, so the same role is one component.
  - **New** `ProChoicePill` (leading slot, divider, trailing slot, arrow; 34dp shape inside a 48dp touch area, bounded to its content) and `ProAnchoredCard` (a `Popup` anchored under its parent, full content width, elevated `card` surface, outside tap and system back call `onDismiss`).
- **`feature:onboarding`:** new stateless `IntroLanguageThemeControl(language, themeMode, onThemeModeChange, onLanguageChange)` built from the two pieces above: the pill (globe + `language.shortCode`, theme symbol, arrow), and in the card a theme segmented control (three tiles, ≥48dp) and a scrolling `LazyColumn` of `ProOptionRow` for `AppLanguage.entries` with an edge fade. `OnboardingScreenContent` gains `language`, `themeMode` and the two callbacks and draws the control above the pager at the start edge, opposite Skip; the pager stays full width. The card's open state is `rememberSaveable`.
- **`FirstLaunchFlow`** gets the same four parameters and passes them to the onboarding step only (the profile step is unchanged).
- **`app` (`ExpenseApp`, `ShellGate.Onboarding`):** reads the saved theme (default System) and language (default English, never the phone's) from the existing repositories, passes them in, and on a callback saves with the same calls More uses: theme → `ThemeRepository.setThemeMode` then the existing `onThemeModeChanged`; language → `LocaleRepository.setLanguageTag` then the existing `onLanguageChanged` (recreate).
- **Recreation:** pager page, profile name, currency and sheet flags are already `rememberSaveable`, so the same slide returns; the card is closed on purpose after a language pick (it is dismissed before recreate).
- **Strings:** "Language and appearance" (pill label), "Theme", "Language", pill spoken label with two placeholders; English, Thai, Burmese (drafts flagged for native review). Theme names reuse the More strings.
- **Accessibility:** the pill is one control with role Button, label "Language English, theme System", expanded/collapsed state; card rows are single-select options; the card is announced as a popup; touch targets ≥48dp; heights are minimums so Burmese and Thai never clip; 200 % text wraps rows and the card scrolls.
- **iOS:** no change (Compose Android only; `AppLanguage.shortCode` is a plain property).

## Class relationships

```mermaid
classDiagram
    class ExpenseApp { onboarding gate }
    class FirstLaunchFlow { +language +themeMode +onThemeModeChange() +onLanguageChange() }
    class OnboardingScreenContent
    class IntroLanguageThemeControl { <<new>> }
    class ProChoicePill { <<new>> }
    class ProAnchoredCard { <<new>> }
    class ProOptionRow { <<extracted>> }
    class AppLanguage { <<enum>> +shortCode }
    class ThemeRepository { <<contract>> }
    class LocaleRepository { <<contract>> }
    class MoreThemeScreen
    class MoreLanguageScreen
    ExpenseApp --> FirstLaunchFlow
    ExpenseApp --> ThemeRepository
    ExpenseApp --> LocaleRepository
    FirstLaunchFlow --> OnboardingScreenContent
    OnboardingScreenContent --> IntroLanguageThemeControl
    IntroLanguageThemeControl --> ProChoicePill
    IntroLanguageThemeControl --> ProAnchoredCard
    IntroLanguageThemeControl --> ProOptionRow
    IntroLanguageThemeControl --> AppLanguage
    MoreThemeScreen --> ProOptionRow
    MoreLanguageScreen --> ProOptionRow
```

*New: `IntroLanguageThemeControl`, `ProChoicePill`, `ProAnchoredCard`. Extracted: `ProOptionRow`. Changed: `FirstLaunchFlow`, `OnboardingScreenContent`, `AppLanguage`, the two More screens (use the extracted row), `ExpenseApp` (wiring). Unchanged: repositories and their contracts.*

## Database schema

No schema change and no new stored value: the two existing preferences (theme mode, language tag) are written through their existing contracts.

## Navigation stack

| Screen | Entered from | On-screen back | System back | Owner |
|--------|--------------|----------------|-------------|-------|
| Intro slides | Splash (first launch) | Back → previous slide | card open → closes the card; card shut → previous slide (slides 2–6), leaves the app on slide 1 | card: `Popup` dismiss (composed last, wins); slides: existing `BackHandler` |
| Language/theme card | pill on any slide | tap outside | closes the card | `ProAnchoredCard` |
| Profile setup | Skip / Get started | unchanged | unchanged | — |

PIN lock: none exists before setup, nothing draws above it. Root rule unchanged. After a language pick the screen recreates on the same slide.

## Shared components

| Role | Component | Action |
|------|-----------|--------|
| Language and theme option row | `ProOptionRow` | **extract** from the two More screens, reuse in the card |
| Pill with arrow | `ProChoicePill` | **new** in `ui/design` (no other pill has two parts) |
| Anchored card | `ProAnchoredCard` | **new** in `ui/design` (sheets stay `ProBottomSheetHost`) |
| Theme tiles | segmented tiles inside the control | new, onboarding-local: More keeps full-width rows because it is a full screen; a compact card needs a compact picker |
| Skip | `ProTextAction` | reuse |

## State matrix

| State | Condition |
|-------|-----------|
| Closed | card not open |
| Open | pill tapped; current theme and language marked |
| Many languages | more rows than the card height; the list scrolls, Theme stays |

| Transition | Before → trigger → after | Forbidden in between | Proof |
|------------|--------------------------|----------------------|-------|
| Pick theme | open → tile → open, new theme | card closing, old theme for a frame, slide change | Compose test records every frame/state after the tap with `mainClock.autoAdvance = false` |
| Pick language | open → row → closed, same slide, new language | slide 1 shown, blank slide, name or currency lost, card half-open | `FirstLaunchFlow` recreation test records page, name, currency across `ActivityScenario.recreate()`; flow test with a delayed fake repository |
| Open / close | closed ⇄ open | pager moving, slide change | frame test |
| System back | open → back → closed (not previous slide) | previous slide shown while the card was open | `OnboardingBackTest` extension |

## Engineering trade-offs

| Decision | Options | Recommendation |
|----------|---------|----------------|
| Where the stores are touched | in the feature / in the app | in the app (feature stays pure UI and testable with plain lambdas) |
| Language label on the pill | full name / short code | short code from `AppLanguage.shortCode` (approved Pill 2); the full name is in the card and the spoken label |
| Dismiss before recreate | rely on recreation / close the card first | close first, so a restored card never reopens over a redrawn slide |
| Row reuse | copy the row / extract | extract; the same role is one component |

## Impact analysis

- `MoreThemeScreen`, `MoreLanguageScreen`: row code replaced by `ProOptionRow`; their baselines must not change (pixel check); `JournalListScreenTest.chips_shareOneHeight`-style bounds test for the row.
- `FirstLaunchFlow` and `OnboardingScreenContent` signatures change: callers are `ExpenseApp`, previews, `OnboardingScreenshotTest`, `UiCatalogContent`, `OnboardingSkipRoutingTest`, `ShellGateTest` — all updated; defaults keep old call sites compiling where possible.
- `AppLanguage.shortCode`: new property, no other caller affected.
- Six intro baselines (light and dark) re-recorded: the pill appears on each; new baselines for the open card, many-languages and 200 % text.
- detekt baselines for `shared` and `feature:onboarding` regenerated after the edit.
- Product guards: no network call, no new permission, no new stored data; first-launch behaviour with no tap is unchanged (English, System theme, same routing, Skip and Get started).
- Strings: three new, three locales; no removals.

## Build plan

1. Story update: US-ONB-1 scenarios for C12–C20 first; tests for `shortCode`, the control (open/close, selection, back), the flow recreation and the transitions.
2. `AppLanguage.shortCode`; extract `ProOptionRow` and migrate the two More screens (baselines unchanged).
3. `ProChoicePill`, `ProAnchoredCard`.
4. `IntroLanguageThemeControl`; `OnboardingScreenContent` and `FirstLaunchFlow` parameters.
5. `ExpenseApp` wiring; strings in three locales.
6. Previews per state, catalog entries, Roborazzi baselines (light, dark, 200 %), UI audit, canvas-style compare.

## Test plan

| Required verification | Test |
|----------------------|------|
| R16/C12 reachable on every slide, optional | `IntroLanguageThemeControlTest` |
| R17/C19 order, defaults (System, English), phone language ignored | control test + app wiring test with fake repositories |
| R18/C13 theme applies at once | frame test on a themed host |
| R19/C14 language keeps slide, name, currency | recreation test |
| R20 saved in the More stores | wiring test: fake `ThemeRepository`/`LocaleRepository` receive the calls |
| R21 target ≥48dp, spoken label, 200 % text | bounds test + semantics assertions + stress render |
| R22 back closes the card first | `OnboardingBackTest` |
| R23/C20 many languages scroll, Theme stays, fade | control test with a long list + baseline |
| R24 pill shows both choices, updates at once | control test + three theme-state baselines |
| C18 no tap = unchanged | `OnboardingSkipRoutingTest`, `ShellGateTest` stay green |
| Shared role equal | More rows and the card rows measure the same height and padding |
| `verifyAll` | style, lint, tests, Roborazzi, release, iOS klib compile |

## Risks and mitigations

- A language change recreates the Activity mid-intro → saved state plus a recreation test; the card is closed first.
- Burmese/Thai glyphs clip in tight rows → minimum heights, stress render, native review of the wording.
- Extracting the More row could shift More's look → baselines for both More screens must stay byte-equal.
- Pill plus Skip crowd a narrow screen at 200 % text → short code, stress renders in stage 4.

## Assumptions & sources

Mockups are drawn from `design-system-spec/tokens.md` and the Pro Expense components, not a Design canvas (none available). Language list is the three More languages; adding more only needs an `AppLanguage` entry with a short code.

## Open questions

- **Q1 Profile screen control.** Proposed: none (intro only).
- **Q2 Native-language review** of the Thai and Burmese strings. Proposed: machine drafts, flagged at the manual audit.

## As built

- The pill and card are `ProChoicePill` and `ProAnchoredCard` in `shared`; the intro control composes them with the new shared `ProIconTileRow` (icon tiles, as in the approved mockup) for the theme.
- The language list is a scrolling column with `verticalFadingEdge`, not a lazy list.
- The card's open state lives in `OnboardingScreenContent` so the slide's back handler is off while the card is open.
- Save helpers sit in `app/.../ui/onboarding/IntroChoicePersistence.kt`; a language pick saves first, then restarts the screen.
- Not proven: the card at 200 % text (popup windows ignore the test font scale). Thai and Burmese strings are machine drafts awaiting native review.
