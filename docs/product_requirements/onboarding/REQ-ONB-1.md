# REQ-ONB-1 — Splash, intro and one-step profile setup

> **Service:** `app` (first launch) · **Screens:** 01 Splash · 02 Onboarding (Welcome, Quick Log) · 02P Profile Setup · **Priority:** 🔴 Must
> **Status:** 📝 Draft — derived from the stable canvas design (2026-12-05); awaiting review · **Amendment A1 (2026-12-13, 📝 Proposed):** intro slides show the features added since the first intro (R10–R12)
> **Builds on:** US-ONB-1…5

## Summary

First launch shows a calm brand splash, a short skippable intro (two slides) and a single profile step
that sets the name and home currency together. The splash is brand-forward (navy, icon mark, wordmark
and tagline "Your private money notebook") and non-interactive.

## Scope

**In scope**
- Splash: icon mark, "Pro Expense", the tagline directly under it, a short accent line at the bottom; light and dark variants.
- Intro slides: Welcome, Quick Log, People & settle up, Event Budget, Reports & categories, Journal (A1; today Shared Costs replaced and one slide added); Skip, Back/Next, Get started.
- Profile Setup: profile name + home currency on one screen with a live identity preview, a quick currency grid, "More currencies" search, **Start tracking**.
- Routing after splash (US-ONB-5).

**Out of scope**
- Accounts or sign-in (none exist); permission prompts; PIN setup (REQ-AUTH-1).

## Current behaviour

US-ONB-1…5 describe the carousel, skip, profile and currency steps and routing; the visual treatment and the
"one step" framing are new.

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | The splash shall show the icon mark, "Pro Expense" and the tagline "Your private money notebook"; it has no buttons, no loading text and no progress that implies waiting for a network. |
| R2 | The splash shall last no longer than needed to route (target ≤ 1 s on a warm start; never blocked on I/O beyond reading local state) and then route per US-ONB-5. |
| R3 | The splash shall follow the system theme (navy in light, deeper navy in dark) and respect reduce-motion (no animation when reduce-motion is on). |
| R4 | The intro shall have a Skip action on every slide but the last (slide count: R10); Get started is shown on every slide; Skip and Get started both lead to Profile Setup (US-ONB-2). |
| R5 | Profile Setup shall hold one name field (optional) and the home currency (default from device locale, else USD) on one screen; **Start tracking** is always enabled once a currency is selected. |
| R6 | The identity card shall update live: "Hi, {name}" (or "Hi" when blank) and "Tracking in {currency name}" with the code. |
| R7 | The quick grid shall show four common currencies; "More currencies" opens the searchable list (US-CUR-3); the chosen currency persists across relaunch (US-ONB-4 S5). |
| R8 | A name longer than 30 characters shall be rejected by the input (counter shown near the limit), never truncated silently. |
| R9 | Finishing setup routes to Home empty state (US-HOME-3) and is never shown again. |
| R10 | **(A1)** The intro shall have six slides in this order: Welcome, Quick Log, People & settle up, Event Budget, Reports & categories, Journal. Each newer feature has its own slide; Journal is unchanged. |
| R11 | **(A1)** The People & settle up slide shall say that one balance is kept per person across splits and loans and that it can be settled: title "People & settle up", body "One balance per person across splits and loans — then settle up." It replaces the Shared Costs slide; splitting a bill stays discoverable from the People empty state (REQ-PRD-1 R14). |
| R12 | **(A1)** The Reports & categories slide shall say that the month's spending is broken down by category: title "Reports & categories", body "See where the month went, by the categories you choose." |
| R13 | **(A1)** Slide illustrations shall use the existing Blue Banking illustration style (outlined cards, tint backdrop) and the shared page indicator and nav row; no new component or token. Slides carry no real balances or amounts of the user. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Cold start, first launch | Splash → intro | R1, R2 |
| C2 | Cold start after setup | Splash → Home (or lock screen if PIN on) | R2 |
| C3 | Tap Skip on slide 1 | Profile Setup | R4 |
| C4 | Blank name, pick EUR, Start tracking | Greeting without a name; EUR persisted | R5, R6, R7 |
| C5 | Type "Maya" | Card reads "Hi, Maya" live | R6 |
| C6 | Draft expense exists on launch | Draft restore takes priority (US-ONB-5 S3) | R2 |
| C7 | Reduce-motion on | Splash static | R3 |
| C8 | **(A1)** Swipe through the intro | Six slides in the R10 order; the page indicator shows six dots; Skip is hidden only on the last | R4, R10 |
| C9 | **(A1)** Open slide 3 | "People & settle up" with its body copy and an illustration of two balances and Settle up | R11, R13 |
| C10 | **(A1)** Open slide 5 | "Reports & categories" with its body copy and a category breakdown illustration; Journal follows as slide 6 and Get started leads to Profile Setup | R12, R4 |
| C11 | **(A1)** Font scale 200 % on slides 3 and 5 | Title and body wrap and stay fully visible; nothing is cut off | R11, R12 |

## Required verification

- Unit/Compose: slide order and count (C8); Skip routing unchanged (`OnboardingSkipRoutingTest`).
- Roborazzi baselines for the People and Journal & reports slides, light and dark, plus 200 % font scale (C9–C11).
- `compose-product-auditor` pass; shared-component check (page indicator, nav row unchanged).
- Story update: US-ONB-1 carousel order (Step 4.5).

## Open questions

- **A1-Q1 Slide set.** Settled by the requester (2026-12-13): six slides, each feature separate (option A); approval still pending.
- **A1-Q2 Shared Costs.** Proposed: the People slide replaces it; the split flow stays reachable from People and Add expense.

- **Q1 Splash progress.** The canvas has a short static accent line at the bottom, not a progress bar. Proposed: it is decoration; animate only when reduce-motion is off.
- **Q2 Locale default currency.** Proposed: map device region to currency, falling back to USD.
