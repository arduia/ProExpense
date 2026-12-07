# Implementation — feature/v2-work

> The why and how for this session. Live progress goes in `status.md`, not here.

## Goal and scope

Remove the blue blink between screens (reported on Home → Journal): no frame of any transition may show the window background (REQ-UI-2 amendment A1, R9, C12–C13).

**Non-goals:** changing the window background colour, transition durations, sheets/dialogs, or adding a dim/scrim under pushed screens.

## Plan

Approved by the user: stage 1 `approved.` (option A); stage 3 `approve` (TD-UI-2 A1, current model continues).

1. Pixel tests first: tab, push, pop and reduce-motion over a coloured window (C12, C13), plus a pop z-order check that is proven to fail with the wrong order.
2. `NavMotion.kt`: tab = fade-in over a held old tab; push = slide over (z +1); pop = leaving screen slides off on top (z −1); reduce motion = fade-over; outgoing screens never fade.
3. Amend TD-UI-2 (exit and z-order rules); `verifyAll`; push; update PR #192 review report.

## Design and decisions

| Decision | Choice | Alternatives rejected and why |
|----------|--------|-------------------------------|
| How to stop the bleed | keep an opaque screen underneath (option A, proposed) | paper background / window colour change: recolours the flash instead of removing it |
| Holding the outgoing screen | `fadeOut(snap(delayMillis = fade))` | `ExitTransition.KeepUntilTransitionsFinished` is internal in Compose 1.9 |

## Files and modules

| Path | Change | Why |
|------|--------|-----|
| `shared/.../ui/theme/NavMotion.kt` | push/pop/tab transitions | root cause |
| `app/.../ui/shell/ShellNavDisplay.kt` | paper backdrop under each `NavEntry` | R9 backstop |
| `app/.../ui/ExpenseApp.kt` | paper backdrop under each tab of the root `AnimatedContent` | R9 backstop |
| `app/src/test/.../ui/shell/ShellNavDisplayTest.kt` | pixel tests | C12, C13 |

## Story and test traceability

| Story / scenario | Test or check |
|------------------|---------------|
| REQ-UI-2 C12 | `ShellNavDisplayTest.c5_tabSwitch_neverShowsTheWindowBehind` |
| REQ-UI-2 C12 (backstop) | `ShellNavDisplayTest.c12_entryWithoutABackground_stillHidesTheWindow` |
| REQ-UI-2 C13 | `ShellNavDisplayTest.c4_pushAndPop_neverShowTheWindowBehind`, `c4_pop_theLeavingScreenSlidesOffAboveTheOneBelow`, `c13_flowStepBack_theLeavingStepSlidesOffAboveTheOneBelow`, `c13_reduceMotion_fadeOver_neverShowsTheWindowBehind` |

## Risks and unverified items

- Resolved in stage 5: `NavDisplay` sets its own z-order (pop and predictive back keep the leaving scene on top), so the shell pop test cannot tell `NavMotion`'s order apart; the new flow-step test does (fails with z = +1). See D1.

## Decision log

| # | Stage | Question | Options | Chosen | Why | Cost to change | Flagged |
|---|-------|----------|---------|--------|-----|----------------|---------|
| D1 | 5 | How to prove the pop draw order when `NavDisplay` overrides `targetContentZIndex` | (a) drop the shell test; (b) keep it as a Navigation 3 guard and add an `AnimatedContent` flow-step test | (b) | Both owners of the order are guarded; the flow test is mutation-proven (fails with z = +1); predictive back uses Nav3's same −1 rule (library bytecode) | one test; TD-UI-2 "As built (A1)" note | manual audit |
| D2 | 6 | Quick Log draft prompt rests on a translucent scrim: with the shell backstop it now dims `paper` instead of the window blue | (a) accept; (b) exempt the route from the backstop | (a) | R9 says no frame shows the window; a dimmed paper backdrop matches every other screen | remove the wrapper for one route (~3 lines) | manual audit |
