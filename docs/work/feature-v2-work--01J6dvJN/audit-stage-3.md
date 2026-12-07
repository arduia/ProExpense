# Audit — Stage 3: Technical solution and mockup review

> Run: feature/v2-work · Requirement: REQ-UI-2 amendment A1 · Technical design: TD-UI-2 "Amendment A1" · Approved option: A (stage 1) · Size: small, light review

# Part A — Technical solution (for approval)

## 1. Requirement → solution

R9 (no frame shows the window) → every transition keeps one opaque, full-viewport screen underneath and moves or fades the other on top of it; the outgoing screen never fades. C12 → tab fade-over. C13 → pure-slide push/pop with the leaving screen on top on back, fade-over under reduce motion.

## 2. Options and recommendation

| Option | How | Cost | Verdict |
|--------|-----|------|---------|
| **A1-1 (recommended)** | Change the four transforms in `NavMotion.kt` (z-order + no outgoing fade) and add a `paper` backstop in the shell | 1 shared file + 2 small shell edits | fixes the cause everywhere (tabs, shell routes, 10 flows) |
| A1-2 | Keep the transforms, add only the `paper` backstop | 2 small edits | the blink turns into a white/grey dip — still a flash |

## 3. Planned technical design

See TD-UI-2 "Amendment A1": transition table (incoming / outgoing / z-order), `fadeOut(snap(delay))` to hold the outgoing screen (Compose 1.9 keeps `KeepUntilTransitionsFinished` internal), and the shell `paper` backstop.

## 4. Class relationships

Unchanged. `ShellNavDisplay` → `pushTransition` / `popTransition`; root tabs `AnimatedContent` → `tabTransition`; every flow → `stepTransition` → push/pop.

## 5. Database schema

No change.

## 5a. Navigation stack and shared components

Navigation stack unchanged (TD-UI-2 table). Shared component: the motion helpers in `NavMotion.kt` — one change, every screen inherits it.

## 5b. UX description

Tabs: the new tab fades in over the old one; the bottom bar stays steady. Forward: the new screen slides over the old one, which eases back a quarter. Back: the top screen slides off and reveals the one below easing into place. Animations off: the new screen fades in over the old one. No colour flash in light or dark.

## 6. Engineering trade-offs

| # | Decision | Chosen | Why |
|---|----------|--------|-----|
| 1 | Hold the outgoing screen | `fadeOut(snap(delayMillis = 200))` | public API equivalent of `KeepUntilTransitionsFinished` |
| 2 | Draw order on back | `targetContentZIndex = -1` | the leaving screen must cover the one below |
| 3 | Backstop | `paper` behind tab children and Nav entries | guards future transparent roots; no pixel change today |

## 7. Impact and side effects

Every tab, shell route and flow step (via `stepTransition`); `PickerScreenShell` slides without a fade (overlay over content, no gap). Sheets/dialogs unchanged. Open PR #192 receives the fix.

## 8. Build plan · Test plan

1. Tests first (parked patch): tab, push, pop, reduce-motion pixel tests (C12, C13); make the pop draw-order test fail with the wrong order.
2. `NavMotion.kt` transforms. 3. Shell `paper` backstop. 4. `verifyAll`; Roborazzi unchanged. 5. Update PR #192 and its review report.

## 9. Risks · Assumptions · Open questions

| Item | Note |
|------|------|
| Predictive back draw order | covered by the same z-index; confirmed by the pop test |
| Screen below no longer "dims" | it never visibly did — the dim was the window bleeding through |
| Open: dim the screen below during a push? | proposed default: no (a scrim is a separate change) |

# Part B — Mockup design (for approval)

## 10. Deviations from the approved sample

None.

## 11. Mockups — every screen and state

### Back from Reports to Home (C13)

| Before | After |
|--------|-------|
| ![](design/asis-reports-back-to-home.png) | ![](design/a-reports-back-to-home.png) |

### Animations off, Home → Reports (C13, R6)

![](design/a-home-to-reports-reduce-motion.png)

### Dark theme, Home → Journal (C12)

![](design/a-home-to-journal-dark.png)

(Home → Journal and Home → Reports in light theme: stage 1.)

## 12. Design-system delta · Auditor verdict · Design open questions

- Design-system delta: none (motion helpers change behaviour, no new token).
- `compose-product-auditor` (planning): approach right; flag — screens must paint an opaque root → all four tab roots already paint `paper`, and the shell backstop is added (TD §Backstop); checks — pop draw order incl. predictive back, back during a push — both in the test plan.

# Decision requested

☐ **Approve the technical solution and mockups**  ☐ **Changes requested**

*Reply `approved` (or `approve`) to start implementation. The implementation model can be named in the same message; none named = the current model continues.*
