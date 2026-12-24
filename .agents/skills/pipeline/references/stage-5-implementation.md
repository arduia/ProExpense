# Stage 5 — Implementation (auto)

**Goal:** build exactly what the approved designs specify, test-first, in small verified steps.

| | |
|---|---|
| **IN** | Approved technical design (or, if stage 3 was skipped, the approved requirement) and the screen designs approved at stage 3 and detailed in stage 4 (states, stress behaviour, `## Annotations`) — on re-entry, the **findings** returned by stage 6 |
| **OUT** | Working code on the branch: implementation, tests, `@Preview`s, Roborazzi baselines, and `implementation.md` (progress and deviations) |
| **Gate** | none — automatic |
| **Default gates attached** | Steps 2.25 (toolchain), 2.1 (spec skill, UI work), 4 (tests first), 5 (implement) |

Stage 5 is carried out by the **default workflow**: its gate checks run here. Steps 1, 2, 2.5 and 3
were checked in the earlier stages they belong to, if those stages ran.

## Process

1. **Prepare.** Make the toolchain ready (default Step 2.25: `bash scripts/setup-android-toolchain.sh`
   when needed) and read `.agents/skills/kotlin-lint-style/SKILL.md` before touching any `.kt`
   file. For UI work, read `.agents/skills/design-spec-to-compose/SKILL.md` in full and open the state
   images (Step 2.1). Re-read the approved inputs and confirm the build plan. If stage 3 was
   skipped there is no build plan and no Step 2/2.5/3 gate check: work from the requirement and the
   caller search that justified the skip, and log the files touched in `implementation.md`.
2. **Build in plan order** (contracts and domain → storage → repository → ViewModel → UI →
   wiring). For each build-plan step: write the tests first, each traced to a requirement or case
   ID; implement to make them pass, following project patterns; run the narrowest meaningful check;
   commit at the checkpoint with a why-focused message and update the local `status.md` (never committed).
3. **UI work.** The approved screen images are the target, and every `## Annotations` behaviour from
   stage 4 is binding: build it and give it a test traced to its annotation number. Reuse design-system components and tokens
   (no hardcoded styling; add a missing token first), add a `@Preview` for every distinct state of
   every touched UI composable file, and pair each designed state with a Roborazzi screenshot test.
   - **Reuse, never re-build.** Build each UI role through the shared component the technical
     design names. Before writing a header, back control, trailing action, row, sheet or pill, search
     `ui/design/` for it; a pattern needed a second time is extracted into `ui/design/` first (with
     its `@Preview`s and a bounds test), then both screens use it. A hand-built copy of an existing
     component is a defect, not a shortcut.
   - **Navigation.** Build the navigation table as designed: one owner per `BackHandler`, on-screen
     back and system back call the same code, flows that order back themselves opt the header out
     (`systemBack = false`), and each table row gets a test (on-screen back and system back reach
     the same target; the root rule).
   - **States and transitions.** Build the state model the technical design's state matrix names,
     and give each transition row a test that records every intermediate state between the trigger
     and the settled result (`AGENTS.md` Testing Contract rule 10) and fails on a forbidden one. Give
     the fake repository a controllable delay so the in-between state exists in the test; a fake
     that answers instantly cannot catch an empty-state flash.
4. **Build the design exactly.** The approved mockups and the **Final design** tables of the UI/UX
   Design Audit are a contract, not a sketch: every element is built as drawn (the same component
   form, icons, shapes, states and copy) — never swapped for a simpler existing component because it is
   quicker (a text toggle for drawn icon tiles, a plain list for a drawn card). When no existing
   component draws it, build the new shared one. Before the first push of a screen, render it and
   compare it side by side with the approved mockup of each state, light and dark; a visible
   difference is fixed, not logged. A difference the code truly cannot produce is the only exception:
   it is a **design deviation**, listed with a rendered comparison at the manual audit, and never
   decided for convenience or speed.
5. **Handle deviations.** *Minor* (internal structure, naming): log in `implementation.md` with the
   reason; stage 7 folds it into the technical design. *Material* (a contract, data model, an external
   interaction the approved diagram does not show,
   behaviour, scope or screen design differing from the approved ones): **decide and continue** —
   take the agent's recommended option, update the owning approved document first, and add a row to
   the Decision log ([`../templates/decision-log.md`](../templates/decision-log.md)). Never wait for
   an answer; the requester sees it at the manual audit. Only a hard blocker stops the run.
6. **Hand to verification** when every build-plan step is done and the project compiles and its unit
   tests pass locally.
7. **Re-entry from verification.** For each returned finding: write a failing test that reproduces
   it, fix, commit, hand back to stage 6. Only the findings are in scope; change nothing else.

## Requirements for the output

- Every build-plan step implemented; nothing outside the approved scope added.
- Every requirement and case has a test (or a documented manual check where a test is infeasible),
  named so it can be traced.
- Every touched UI composable file has `@Preview`s; every designed state has a screenshot test and
  recorded baseline.
- Every transition in the state matrix has a test that records its intermediate states.
- Lint, formatting and detekt rules respected (`kotlin-lint-style`).
- `implementation.md` lists steps done, commits, and every deviation with its reason.
- No pull request opened.

Not gated, including under `audit: none`. Only a hard blocker stops the run; every other decision is
taken, logged and flagged (`SKILL.md`, "No interruptions after stage 3").
