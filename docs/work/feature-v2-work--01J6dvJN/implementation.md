# Implementation — feature/v2-work

> The why and how for this session. Live progress goes in `status.md`, not here.

## Goal and scope

Remove the blue blink between screens (reported on Home → Journal): no frame of any transition may show the window background (REQ-UI-2 amendment A1, R9, C12–C13).

**Non-goals:** changing the window background colour, transition durations, sheets/dialogs, or adding a dim/scrim under pushed screens.

## Plan

Approved by the user: pending (stage 1).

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
| `app/src/test/.../ui/shell/ShellNavDisplayTest.kt` | pixel tests | C12, C13 |

## Story and test traceability

| Story / scenario | Test or check |
|------------------|---------------|
| REQ-UI-2 C12 | `ShellNavDisplayTest.c5_tabSwitch_neverShowsTheWindowBehind` |
| REQ-UI-2 C13 | `ShellNavDisplayTest.c4_pushAndPop_neverShowTheWindowBehind`, `c4_pop_theLeavingScreenSlidesOffAboveTheOneBelow` |

## Risks and unverified items

- The pop z-order test currently passes with either z-order (Nav3 may set the order itself) — to be made discriminating in stage 5.

## Decision log

| # | Stage | Question | Options | Chosen | Why | Cost to change | Flagged |
|---|-------|----------|---------|--------|-----|----------------|---------|
