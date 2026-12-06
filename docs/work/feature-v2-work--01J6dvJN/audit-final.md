# Audit — Stage 7: Working feature (manual audit)

> Run: feature/v2-work · Requirement: REQ-UI-2 · Branch pushed at: `origin/feature/v2-work` (verified at `ea3ab349`, docs after)

## 1. Requirements delivered

| Requirement | Status | Evidence |
|-------------|--------|----------|
| R1 hit area ≥48dp | ✅ | `HitAreaTest` — 65 catalog states × 100/130/200 % text + 360×640 |
| R2 press feedback through shared modifiers | ✅ | `ProSwitch` / `proSwitchRow`, Journal row ripple, sweep (only allowed scrims are rippleless) |
| R3 role, state, label | ✅ | `SwitchRowTest`, walker label check, category tiles labelled + selected |
| R4 push / pop motion | ✅ | `ShellNavDisplayTest.c4_*` |
| R5 tab fade, sheets | ✅ | `c5_tabSwitch_crossFadesInPlace_withoutSliding`; sheets unchanged |
| R6 reduce motion | ✅ | `c7_reduceMotion_fadesWithoutSliding` |
| R7 non-blocking, PIN lock, covered screen keeps input | ✅ | `c8_*`, `ShellGateTest`, `c11_*`, `QuickLogStateRestoreTest` |
| R8 content unchanged | ✅ | Roborazzi baselines verify unchanged (no baseline in the diff) |

## 2. What changed

- **Modules / files:** `:app` shell rebuilt on Navigation 3 (`ui/shell/`: `ShellRoute`, `ShellBackStack`, `ShellNavDisplay`, `ShellGate`; `ExpenseApp` rewired, `OverlayVisibility` removed); `shared` motion helpers (`pushTransition`, `popTransition`, `tabTransition`, RTL mirroring) and new `ProSwitch`; every feature flow passes RTL to its step motion; QuickLog entry state is saveable; switch rows, category tiles and Journal rows fixed.
- **Screens:** rest states are identical to the existing baselines (no screenshot changed). What changed is motion, press feedback and TalkBack output — see §3 and the device check in §7.

## 3. Design detail (stage 4)

*Done after the mockups were approved at stage 3; first shown here.*

- Stress variants: no canvas exists for motion (D7), so the built screens were stressed instead — every catalog state at 130 % and 200 % text and on a 360×640 phone through `HitAreaTest`: all targets ≥48dp and labelled.
- Component and content edge cases: 10 rows in spec 17 "Stress and edge behaviour", all settled in the spec.
- Annotations: 7 — each built and tested in stage 5.

| # | Component | Edge case / concern | What happens | Requirement | Test |
|---|-----------|---------------------|--------------|-------------|------|
| 1 | Shell push/pop | motion | slides in from the end edge; back reverses it | R4 | `c4_*` |
| 2 | Tab bar | state change | cross-fade in place, no slide | R5 | `c5_*` |
| 3 | PIN lock over a pushed screen | privacy | lock replaces the shell in the same frame; stack shown again after unlock | R7 | `ShellGateTest` |
| 4 | Add expense → category → back | edge case | amount, note, category, date kept | R7 | `c11_*`, `QuickLogStateRestoreTest` |
| 5 | Switch rows | rule | tap anywhere toggles; one Switch for TalkBack | R2, R3 | `SwitchRowTest` |
| 6 | Icon-only actions | a11y | label + ≥48dp touch area | R1, R3 | `HitAreaTest` |
| 7 | Reduce motion | rule | every transition is a short fade | R6 | `c7_*` |

## 4. Verification evidence

- Full gate: `./gradlew verifyAll --continue` → **RC=0** at `ea3ab349`
- Required verification: 5/6 proven; the device TalkBack walk is left for you (§7)
- UI audit (`compose-product-auditor`, post-implementation): no Blocker/High/Medium; 2 Low (D10, D12) and 1 pre-existing Nit — deferred, listed in §6
- Design conformance: rest states equal to baselines; no canvas counterpart for motion (⚠️ canvas compare not applicable)
- 5 ⇄ 6 rounds: 2

| Required verification item | How proven | Result |
|----------------------------|------------|--------|
| Hit-area UI test for every screen | `HitAreaTest` | ✅ |
| Transition UI tests | `ShellNavDisplayTest` (9) | ✅ |
| Back-stack tests incl. PIN lock | `ShellBackStackTest` (15), `ShellGateTest` (7) | ✅ |
| Roborazzi unchanged, auditor, canvas | `verifyAll`; auditor clean; canvas n/a | ✅ / ⚠️ |
| iOS compile | `verifyIosCompat` in `verifyAll` | ✅ |
| Device TalkBack walk + feel | not possible in the container | ⏭️ manual |

## 5. Deviations from the approved designs

- `PickerScreenShell` pops with the backward exit (D11). Folded into TD-UI-2 "As built".

## 6. Decisions taken by the agent

*From stage 3 approval to here the agent did not pause; overrule any row under §9.*

| # | Question | Chosen | Why | Cost to change |
|---|----------|--------|-----|----------------|
| D1 | How far Nav3 reaches | shell only | inner steps already animate; `feature:*` stays free of Nav3 | large |
| D2 | Keep a covered screen's input | `rememberSaveable` (QuickLog state, More step) | supported Nav3 path; also survives rotation | medium |
| D3 | Nav3 version | 1.0.1 | keeps Compose 1.9.x | version bump + baselines |
| D4 | Back-stack keys | own sealed routes + id `Saver` | no serialization plugin | small |
| D5 | Tabs on Nav3 | root entry + fade | REQ-NAV-1 tab → Home → exit unchanged | large |
| D6 | REQ said no new dependency | amended to option C | your stage 3 choice | — |
| D7 | Stress without a canvas | stress the built screens | rest layouts unchanged | — |
| D8 | Hit-area measure | Compose touch bounds; skip viewport-cut targets | what a finger actually hits | small |
| D9 | Switch rows | whole row is one `Role.Switch` (`proSwitchRow` + `ProSwitch`) | one target, one TalkBack stop | medium |
| D10 | Category tile labels | "<Name> icon/color" from the catalogue id | no string per icon; English only for now | small |
| D11 | Picker exit motion | backward exit, RTL-mirrored | same direction as system back | trivial |
| D12 | Ripple on three unpadded switch rows runs to the text edge | keep the layout | padding would change rest layout and baselines | small |

### Escalated or waived items

none

## 7. How to review

- **PR review report:** `PR review — feature/v2-work (no PR yet)` — tabs Code changes, Changed screens, Test cases (link in the session message, never here).
- Install `devDebug`; with TalkBack on, walk Home, More (toggles), Categories → New (icon and colour tiles), Debt add; feel push/pop and tab switches; turn animations off and check fades only.
- Lock with a PIN while Reports is open: the lock must cover it, and after unlock Reports is back.

## 8. Navigation and shared components

- Navigation matrix: 7/7 rows proven (on-screen and system back reach the same target; root rule)
- Shared roles: 4 measured; hand-built copies found: 5 switch rows and 1 Journal ripple — fixed

## 9. Decision requested

☐ **Approve — working feature**  ☐ **Changes requested / overrule decision(s):** <D#, …>

*Reply `approved` (or `approve`) to continue. Nothing proceeds without that keyword. After it the agent runs the close-out, deletes the tracker folder, pushes, opens the PR and publishes the report.*
