# Stage 2 — Design refinement

**Goal:** turn the design option approved in stage 1 into the final design spec implementation will
follow — every state, both themes, stress-tested and annotated — without reopening the direction the
requester already approved. Designs stay on the stage 1 **Design canvas** (a Claude artifact, one live
artboard per screen state) and are **fetched into the project** so the repo holds the durable record.

| | |
|---|---|
| **IN** | The approved requirement and the **approved design option** (stage 1 canvas and sample images) |
| **OUT** | The **final design spec**: the canvas extended with every state per case, light and dark, plus stress variants; the same screens fetched as images; screen specs in `design-system-spec/screens/` whose `## Annotations` section covers the product concerns the design can't show (numbered markers on annotated images); the design report; any component/token additions; `audit-stage-2.md` when paused |
| **Gate** | **Pauses only** when the audit configuration names `design` (or `all`), or when refinement **deviates** from what stage 1 approved. Otherwise it runs through. **Skipped** with the stage 1 sample when the change has no UI/UX impact. |
| **Default gates attached** | Step 2.1 (spec skill), Step 3 UI/UX part (`compose-product-auditor` planning pass — run inside the `design-spec-refinement` skill) |
| **Skill** | [`design-spec-refinement`](../../design-spec-refinement/SKILL.md) — mandatory, step 4 below |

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
4. **Refine and annotate — invoke the `design-spec-refinement` skill** (mandatory) on the canvas and
   draft spec(s), with the requirement as context. Follow it in full: stress-test (compact, expanded,
   landscape, 200% font, long content, RTL), run the `compose-product-auditor` planning pass,
   **resolve the concerns under control** in the design (re-rendering each fix; at most two
   rounds), annotate the components whose behaviour, edge cases, state changes, failures or rules
   the design can't show, and write the design report.
5. **Write or update the screen spec(s)** in the existing `design-system-spec/screens/` format:
   states, behaviour, component composition, applied tokens, edge/error states, `## Annotations`;
   every behaviour traced to a requirement or case ID.
6. **Fetch the screens into the session**:
   `node scripts/canvas-render/export-artboards.js <artboard-dir> docs/work/<session>/design/`
   (`<screen>-<state>-<theme>.png`, `<screen>-<state>-<variant>.png`,
   `<screen>-<state>-annotated.png`); the design report goes to
   `docs/work/<session>/design/design-report.md`.
7. **Deviation check.** Compare the result with the approved sample. A **deviation** is any change to
   what the requester approved: the layout direction or flow of a screen, a screen added or removed,
   a case whose outcome differs from the requirement, or a requirement the design can no longer meet
   as written. Polish inside the approved direction (spacing, states added, copy tightened, a stress
   fix) is not a deviation.
8. **Self-review** against the Definition of ready and the skill's quality bar.
9. **Present or proceed.**
   - **Paused** (`audit: design` / `all`, or a deviation): write `audit-stage-2.md`, publish the
     review artifact (`SKILL.md`, "Review artifact") and stop; delete it after approval. With a
     deviation, it leads with the deviations — before → after against the approved sample — and why.
     A deviation that changes a requirement loops back to stage 1 (reopen it).
   - **Otherwise:** promote the images (After approval below), record "no deviation from the
     approved sample" in `status.md`, and continue. The stage 3 audit document (or the final audit,
     when stage 3 is skipped) lists the refinement summary so it can still be challenged.

## Requirements for the output

Coverage map (every user-visible requirement and case → the state that shows it); state images named
by screen, state and theme, each traceable to the case(s) it shows; **stress variants** and their
results; **annotations** for the product concerns the design can't show (`## Annotations` in the
spec, numbered markers on annotated images, from the skill's template); screen specs + the screens
index row; design-system delta (or "none"); behaviour and content (interactions, validation rules
and messages, empty states, copy, accessibility notes); the **design report** (changes from the
approved sample, component inventory, concerns resolved and open); the deviation check result;
Assumptions & sources; Open questions with proposed defaults.

## Definition of ready

- [ ] Built on the approved option; nothing from a rejected option leaked in.
- [ ] Every user-visible requirement and case maps to a designed state; empty, error and
      validation states exist; light and dark.
- [ ] Existing components and tokens reused; each addition justified; styling intent expressed as
      tokens, nothing hardcoded.
- [ ] Updated screens still match the Blue Banking canvas and `tokens.md`; affected screens checked
      for regressions; navigation in and out defined.
- [ ] The `design-spec-refinement` skill ran in full: stress variants drawn and checked, the
      planning-mode `compose-product-auditor` pass ran, concerns under control resolved and
      re-rendered, the rest listed as open questions with defaults.
- [ ] Every behaviour and edge case the design can't show is annotated on its component.
- [ ] Deviation check done and recorded.
- [ ] Specs and the screens index updated; assumptions sourced; open questions have defaults.

## Audit document — `audit-stage-2.md` (only when paused)

Use [`../templates/audit-stage-2.md`](../templates/audit-stage-2.md). It leads with the
**deviations** from the approved sample (if any), then embeds the final states (both themes), stress
variants, annotations, design-system delta, auditor verdict, assumptions and open questions,
implementation notes for stage 3, and the decision requested.

## After approval (or when running through)

1. Re-fetch the artboards if the canvas changed during review.
2. Promote the images (states and stress variants) into `design-system-spec/screenshots/screens/`;
   write or update the screen specs and the screens index; name the canvas by its title in the spec
   — **never commit its link** (public repository).
3. Stage row ✅ with the canvas title and either the approval reference or "ran through — no
   deviation". If review changes a requirement, loop back and reopen stage 1.
