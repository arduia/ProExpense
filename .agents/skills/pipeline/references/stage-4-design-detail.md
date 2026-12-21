# Stage 4 — Design detail (auto)

**Goal:** finish the design work on the mockups approved at stage 3: stress variants, component and
content edge cases, and the annotations implementation will follow. It runs right before
implementation and after the review, so a mockup change asked for at stage 3 never makes this work
twice. It also has the approved technical design to hand, so edge cases (validation limits, error
and offline cases, empty and long data) follow the solution that will actually be built.

| | |
|---|---|
| **IN** | The mockups approved at stage 3 (the canvas, the states in light and dark, the screen specs from stage 2), the approved technical design and the approved requirement |
| **OUT** | Stress variants on the canvas and fetched as images; component and content edge cases resolved in the design or written into the spec's behaviour and edge-state sections; the spec's `## Annotations` section with numbered markers on annotated images; the design report completed (stress results, annotations, concerns resolved and open); the final images promoted to `design-system-spec/screenshots/screens/` |
| **Gate** | **None — never pauses.** The result is shown at the manual audit (`audit-final.md`, "Design detail") beside the implemented screens. Skipped together with stage 2 when the change has no UI/UX impact; never skipped when it has one. |
| **Default gates attached** | Step 2.1 (the spec, now with its annotations, is the implementation target; the spec skill is read again in stage 5), Step 3 UI/UX part (the `compose-product-auditor` planning pass on the stress variants, run inside the `design-spec-refinement` skill) |
| **Skill** | [`design-spec-refinement`](../../design-spec-refinement/SKILL.md) — mandatory, its steps 5–10 (stress, audit, resolve, annotate, export, report) |

## Process

1. **Applicability.** Stage 2 was skipped (no UI/UX impact) → record `⏭️ skipped` with the reason.
2. **Start from what was approved.** Re-fetch the canvas if the stage 3 review changed it. Work only
   on the approved mockups; read the technical design for the limits, errors, empty and offline
   cases and the data the screens will show.
3. **Stress-test — `design-spec-refinement` step 5.** Draw the stress variants (compact, expanded,
   landscape, 130% and 200% font, longest content including the maximum amount 999,999,999.99 and
   the empty/zero case, RTL where layout is directional) for every approved state; decide for every
   non-scrolling area what happens when its content outgrows the space.
4. **Component and content edge cases.** For each component and each piece of content: what happens
   with the longest, shortest, empty, missing and invalid value; while loading or failing; offline;
   on the first use and with many items. Settle each in the design or in the spec's behaviour and
   edge-state sections, traced to a requirement, case or technical-design decision. Include the
   navigation edge cases: back while a sheet, keyboard or dialog is open, back during loading or an
   unsaved edit, rotation and process death with the stack intact, back at the root, and the PIN lock
   covering the screen. Each is settled in the spec (and annotated where the picture cannot show it).
5. **Audit and resolve — skill steps 6–7.** Run the `compose-product-auditor` planning pass on the
   stress variants; fix the concerns under control in the design and re-render (at most two
   rounds); the rest become open questions with proposed defaults.
6. **Annotate — skill step 8.** On each component whose behaviour, edge case, state change, failure,
   rule or privacy point the design can't show, write an annotation in the spec's `## Annotations`
   section (`When … → …`, with its requirement or case ID) and its numbered marker on the annotated
   image. Nothing is annotated that the design already shows.
7. **Export and report — skill steps 9–10.** Fetch the stress and annotated images into
   `docs/work/<session>/design/` (`<screen>-<state>-<variant>.png`, `<screen>-<state>-annotated.png`)
   and complete `design/design-report.md` with the stress results, the annotations, the concerns
   resolved and the open questions.
8. **Deviation check.** Fixes inside the approved direction (wrapping, a pinned action, a scroll, a
   truncation rule, a state added) are not deviations. A change to an approved screen's layout
   direction or flow, a case whose outcome differs, or anything the technical design cannot build as
   approved **is**: loop back to the stage that owns it (stage 2 and the stage 3 review for the
   mockups or the solution, stage 1 for a requirement) and re-request approval only if that stage
   is gated.
9. **Promote and hand over.** Promote the final images into `design-system-spec/screenshots/screens/`,
   update the screen specs and the screens index, commit, and continue to stage 5 — no approval is
   asked. Stage row ✅ with the counts (stress variants, annotations, open questions) and the
   deviation check result.

## Definition of ready

- [ ] Built on the mockups approved at stage 3; nothing outside the approved direction.
- [ ] Every approved state has its stress variants drawn and checked; no variant crops, overlaps or
      hides an action; every non-scrolling area has its overflow behaviour written into the spec.
- [ ] Every component and content edge case is settled in the design or the spec, traced to a
      requirement, case or technical-design decision.
- [ ] The planning-mode `compose-product-auditor` pass ran on the stress variants; concerns under
      control fixed and re-rendered; the rest are open questions with defaults.
- [ ] Every behaviour the design can't show is annotated on its component, with a marker on the
      annotated image.
- [ ] Deviation check done; any deviation looped back, not absorbed.
- [ ] Images promoted **and committed** (a spec never references an uncommitted image), specs and the
      screens index updated, design report complete; each spec's `## States` table has the
      `Implementation` column (filled at stage 5 with the Roborazzi test of each state).

## Where the result is reviewed

At the manual audit: `audit-final.md`, section "Design detail" — the annotations and stress results
beside the implemented screens. Stage 5 builds the `## Annotations` behaviours as binding and tests
each one (`design-spec-to-compose`), and stage 6 verifies them.
