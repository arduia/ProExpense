# Stage 2 — Mockup refinement

**Goal:** turn the design option approved in stage 1 into refined **mockups** of every screen to
implement, in every state the requirement produces, light and dark, without reopening the direction
the requester already approved and without a separate approval: the mockups are reviewed and
approved with the technical solution at stage 3. Stress variants, component and content edge cases
and annotations are **not** done here: they follow in stage 4 on the mockups stage 3 approves, so a
change asked for at that review never makes them twice. Designs stay on the stage 1 **Design
canvas** (a Claude artifact, one live artboard per screen state) and are **fetched into the
project** so the repo holds the durable record.

| | |
|---|---|
| **IN** | The approved requirement and the **approved design option** (stage 1 canvas and sample images) |
| **OUT** | The canvas extended with every state per case, light and dark; the same screens fetched as images; draft screen specs in `design-system-spec/screens/` (states, behaviour, components, tokens — `## Annotations` comes in stage 4); the **mockup report** (`design/design-report.md`: deviations, component inventory, design-system delta, auditor verdict, open questions) for the stage 3 review |
| **Gate** | **None — never pauses.** The mockups are approved with the technical solution at stage 3. Skipped with the stage 1 sample (and stage 4) when the change has no UI/UX impact. |
| **Default gates attached** | Step 2.1 (the spec is drafted here), Step 3 UI/UX part (the `compose-product-auditor` planning pass on the mockups) |
| **Skill** | [`design-spec-refinement`](../../design-spec-refinement/SKILL.md) — mandatory, its steps 1–4 (take in, context, inventory, align) on every state; steps 5–10 run in stage 4 |

## Process

1. **Applicability.** Stage 1 had no design sample (no UI/UX impact) → record `⏭️ skipped` with the
   reason and move on.
2. **Start from the approved option.** Remove the options that were not chosen from the working
   area of the canvas (keep them in a clearly labelled "rejected options" section, or delete them if
   the requester asked). Collect the as-is spec, images and Compose screen for each updated or
   affected screen; the Blue Banking canvas and `design-system-spec/tokens.md` win over older spec
   visuals.
3. **Complete the states.** For each user-visible requirement and case, design the state it
   produces on its screen: default, empty/first-use, loading, error, validation,
   success/confirmation — **light and dark**. Reuse components and tokens; a new one only when
   nothing fits, listed for the reviewer.
4. **Refine — `design-spec-refinement` steps 1–4** on the canvas and draft spec(s), with the
   requirement as context: take in the design, gather the project context, inventory the components,
   align every state with the project (tokens, neighbouring screens, product principles).
   - **Navigation map (mandatory for every screen).** Draw or list, per screen: where it is entered
     from, where the on-screen back control goes, where system back goes (the same target), what the
     back stack holds after each transition, and the root rule (tab → Home → exit). Compare it with
     the closest existing flows; a screen that behaves differently from its neighbours needs a
     reason. Overlays above the PIN lock and sheets-before-screens ordering are stated explicitly.
   - **State transitions (mandatory for every screen whose data changes on a user action).** List
     each transition (filter, select, search, clear, page or week swipe, add, delete, undo): the
     state before, the trigger, what is shown while it settles (the previous content kept, a loading
     indicator) and the state after — and name the forbidden intermediate states (an empty or "no
     results" state before the new data has settled). Draw the in-between frame when it is visible
     for more than an instant. This is the seed of the technical design's state matrix.
   - **Shared-component alignment (mandatory).** For every element, name the existing `ui/design/`
     component it uses (back tile, flat header, trailing action, option/list row, sheet, pill, empty
     state). The same role on another screen must be the *same* component with the same tokens: if
     two screens draw one role differently, fix the design, do not copy the difference. A component
     the design needs a second time is marked **extract to `ui/design/`**.
5. **Audit the mockups.** Run the `compose-product-auditor` skill in planning mode on the states;
   fix the concerns under control in the design and re-render (at most two rounds); list the rest as
   open questions with proposed defaults.
6. **Draft the screen spec(s)** in the existing `design-system-spec/screens/` format: states,
   behaviour, component composition, applied tokens, edge/error states; every behaviour traced to a
   requirement or case ID. Leave `## Annotations` for stage 4.
7. **Fetch the screens into the session**:
   `node scripts/canvas-render/export-artboards.js <artboard-dir> docs/work/<session>/design/`
   (`<screen>-<state>-<theme>.png`); the mockup report goes to
   `docs/work/<session>/design/design-report.md`.
8. **Deviation check.** Compare the result with the approved sample. A **deviation** is any change to
   what the requester approved: the layout direction or flow of a screen, a screen added or removed,
   a case whose outcome differs from the requirement, or a requirement the design can no longer meet
   as written. Polish inside the approved direction (spacing, states added, copy tightened) is not a
   deviation.
9. **Self-review** against the Definition of ready.
10. **Hand over to stage 3** — no approval is asked here. The mockups and the report (deviations
    first) are presented in the UI/UX Design Audit (`audit-stage-3-design.md`), approved together with the
    technical solution. A deviation that
    changes a requirement is the exception: loop back and reopen stage 1 before stage 3.

## Definition of ready

- [ ] Built on the approved option; nothing from a rejected option leaked in.
- [ ] Every screen to implement is refined; every user-visible requirement and case maps to a
      designed state; empty, error and validation states exist; light and dark.
- [ ] Every transition a user action triggers is listed with its in-between state and its
      forbidden intermediate states.
- [ ] Existing components and tokens reused; each addition justified; styling intent expressed as
      tokens, nothing hardcoded.
- [ ] Updated screens still match the Blue Banking canvas and `tokens.md`; affected screens checked
      for regressions; navigation in and out defined.
- [ ] Navigation map complete: entry, on-screen back, system back (same target), back stack and root
      rule for every screen, consistent with neighbouring flows.
- [ ] Every element names its shared component; the same role is drawn identically across screens;
      repeats are marked extract-to-`ui/design/`.
- [ ] The planning-mode `compose-product-auditor` pass ran on the states; concerns under control
      fixed and re-rendered, the rest listed with defaults.
- [ ] Deviation check done and recorded.
- [ ] Draft specs written; assumptions sourced; open questions have defaults.

## Where the result is reviewed

At the stage 3 review (the UI/UX Design Audit, `audit-stage-3-design.md`): deviations from the approved
sample before → after, every state in both themes, the design-system delta, the auditor verdict and
the open questions. Its approval covers the mockups and the technical solution together; a design
change requested there is made here and presented again.

On approval: stage row ✅ with the canvas title and the deviation check result ("no deviation" or the
list). The images are promoted into `design-system-spec/screenshots/screens/` at the end of stage 4,
together with the stress and annotated images; name the canvas by its title in the spec — **never
commit its link** (public repository).
