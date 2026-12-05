# REQ-ONB-1 — Splash, intro and one-step profile setup

> **Service:** `app` (first launch) · **Screens:** 01 Splash · 02 Onboarding (Welcome, Quick Log) · 02P Profile Setup · **Priority:** 🔴 Must
> **Status:** 📝 Draft — derived from the stable canvas design (2026-12-05); awaiting review
> **Builds on:** US-ONB-1…5

## Summary

First launch shows a calm brand splash, a short skippable intro (two slides) and a single profile step
that sets the name and home currency together. The splash is brand-forward (navy, icon mark, wordmark
and tagline "Your private money notebook") and non-interactive.

## Scope

**In scope**
- Splash: icon mark, "Pro Expense", the tagline directly under it, a short accent line at the bottom; light and dark variants.
- Intro slides: "Welcome — Your personal finance notebook." and "Quick Log — Log expenses in seconds — amount, category, done."; Skip, Back/Next, Get started.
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
| R4 | The intro shall have two slides, a Skip action on every slide and Get started on the last; Skip and Get started both lead to Profile Setup (US-ONB-2). |
| R5 | Profile Setup shall hold one name field (optional) and the home currency (default from device locale, else USD) on one screen; **Start tracking** is always enabled once a currency is selected. |
| R6 | The identity card shall update live: "Hi, {name}" (or "Hi" when blank) and "Tracking in {currency name}" with the code. |
| R7 | The quick grid shall show four common currencies; "More currencies" opens the searchable list (US-CUR-3); the chosen currency persists across relaunch (US-ONB-4 S5). |
| R8 | A name longer than 30 characters shall be rejected by the input (counter shown near the limit), never truncated silently. |
| R9 | Finishing setup routes to Home empty state (US-HOME-3) and is never shown again. |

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

## Open questions

- **Q1 Splash progress.** The canvas has a short static accent line at the bottom, not a progress bar. Proposed: it is decoration; animate only when reduce-motion is off.
- **Q2 Locale default currency.** Proposed: map device region to currency, falling back to USD.
