# Stage 2 — Screen design

**Goal:** turn the approved requirement into the screen design implementation will follow — creating
the designs it needs and refining the existing ones it changes — so the UI is decided, reviewable
and consistent with the design system before any code is written. Designs are made on a **Design
canvas** (a Claude artifact, one live artboard per screen state) and then **fetched into the
project** so the repo holds the durable record.

| | |
|---|---|
| **IN** | The approved business requirement |
| **OUT** | The **final design spec**: refined Design canvas (artboard per state/theme plus stress variants), the same screens fetched as images, screen specs in `design-system-spec/screens/` whose `## Annotations` section covers the product concerns the design can't show (numbered markers on annotated images), the design report, any component/token additions; `audit-stage-2.md` when gated |
| **Gate** | audit → approval unless bypassed. **Skippable** when the change has no UI/UX impact. |
| **Default gates attached** | Step 2.1 (spec skill), Step 3 UI/UX part (UX lens, `compose-product-auditor` planning pass — run inside the `design-spec-refinement` skill) |
| **Skill** | [`design-spec-refinement`](../../design-spec-refinement/SKILL.md) — mandatory, steps 7–9 below |

## Process

1. **Applicability.** Confirm UI/UX impact (see the skip rules in `SKILL.md`). If none, record
   `⏭️ skipped` with the reason and move on.
2. **Map requirements to screens.** For each user-visible requirement and case, name the screen and
   the state it produces. List screens to **create**, **update**, and **unchanged-but-affected**.
   Include navigation in and out of the changed flow.
3. **Collect the as-is design.** For each screen to update or affected: its spec in
   `design-system-spec/screens/`, its state images, and the implemented Compose screen. Note where
   spec and implementation disagree; the Blue Banking canvas and `design-system-spec/tokens.md`
   win over older spec visuals.
4. **Reuse before inventing.** Search `design-system-spec/components/`, `ui/design/` and the tokens.
   A new component or token is proposed only when nothing fits, and is listed for the reviewer.
5. **Design each state on the canvas.** Create or update the feature's Design canvas (phone
   artboards 390×844, light and dark); reuse an earlier canvas for the same area when one exists.
   One design per distinct state: default, empty/first-use, loading, error, validation,
   success/confirmation. Apply the Product UX lens: anticipate the next action; minimize taps,
   typing and waiting (auto-focus the primary input, most likely choice first).
6. **Write or update the screen spec(s)** in the existing `design-system-spec/screens/` format:
   states, behaviour, component composition, applied tokens, edge/error states; every behaviour
   traced to a requirement or case ID.
7. **Refine and annotate — invoke the `design-spec-refinement` skill** (mandatory) on the canvas and
   draft spec(s) from steps 5–6, with the requirement as context. Follow it in full: align the
   design with the project context and existing implementations, stress-test it (compact,
   expanded, landscape, 200% font, long content, RTL), run the `compose-product-auditor` planning
   pass, **resolve the concerns under control** in the design (re-rendering each fix; at most two
   rounds), annotate the components whose behaviour, edge cases, state changes, failures or rules
   the design can't show (spec's `## Annotations` section, numbered markers on annotated images),
   and write the design report. Concerns that need the requester stay open as questions with proposed defaults.
8. **Fetch the screens into the project.** Export every state and stress artboard with
   `node scripts/canvas-render/export-artboards.js <artboard-dir> docs/work/<session>/design/`
   (named `<screen>-<state>-<theme>.png`, `<screen>-<state>-<variant>.png` and
   `<screen>-<state>-annotated.png`) so the audit
   document can embed them; the design report goes to `docs/work/<session>/design/design-report.md`.
9. **Self-review** against the Definition of ready and the skill's quality bar.
10. **Present or proceed.** Gated: write `audit-stage-2.md` and stop. Bypassed: continue, keeping the
    same content in the screen spec's Assumptions & sources. Either way, once the designs are final,
    promote the images (see After approval).

## Requirements for the output

Screen inventory (created/updated/unchanged-but-affected, with requirement IDs); navigation; the
Design canvas, named by its title (an artboard per state per theme — its link is given in the
Claude session, never committed, because this repository is public); state images named by screen, state and theme,
each traceable to the case(s) it shows; screen specs + the screens index row; design-system delta
(new/changed components and tokens with justification, or "none"); behaviour and content
(interactions, validation rules and messages, empty states, copy, accessibility notes); a **coverage
map** (every user-visible requirement and case → the state that shows it); **stress variants** and
their results; **annotations** for the product concerns the design can't show — behaviour, edge
cases, state changes, failures, rules, privacy — on the components that have them (`## Annotations`
in the spec, numbered markers on annotated images, from the skill's template); the **design report** (changes from the raw design, component inventory, concerns
resolved and open); Assumptions & sources; Open questions with proposed defaults.

## Definition of ready

- [ ] Every user-visible requirement and case maps to a designed state.
- [ ] Every implied state exists, including empty, error and validation.
- [ ] Existing components and tokens reused; each addition justified.
- [ ] Updated screens still match the Blue Banking canvas and `tokens.md`; affected screens checked
      for regressions.
- [ ] Navigation in and out is defined.
- [ ] Styling intent is expressed as tokens, nothing hardcoded.
- [ ] The `design-spec-refinement` skill ran in full: stress variants drawn and checked, the
      planning-mode `compose-product-auditor` pass ran, concerns under control resolved and
      re-rendered, the rest listed as open questions with defaults.
- [ ] Every behaviour and edge case the design can't show is annotated on its component (marker on
      the annotated image, `When … → …`, traced to a requirement or an open question).
- [ ] Specs and the screens index updated; assumptions sourced; open questions have defaults.

## Audit document — `audit-stage-2.md`

Use [`../templates/audit-stage-2.md`](../templates/audit-stage-2.md). It **embeds the relevant
screen designs** (every relevant state image, both themes, captioned with the case it shows; the
as-is image beside the new one for updated screens) and names the live canvas by title (the agent's
message at the gate carries its link), so the requester can approve from the document alone. Sections: requirement → screens; change summary; the screen designs
and navigation; canvas (title); design-system delta; auditor verdict; assumptions and open questions;
implementation notes for stage 3; decision requested. Changes can be requested in the document or
as comments on the canvas.

## After approval

1. Re-fetch the artboards if the canvas changed during review.
2. Promote the images (states and stress variants) into `design-system-spec/screenshots/screens/`; write or update the screen
   specs and the screens index in `design-system-spec/screens/`; name the canvas by its title in the
   spec — **never commit its link** (public repository; AGENTS.md keeps claude.ai links out of the
   repo). The link lives in the Claude session and the canvas owner's artifact list.
3. Stage row ✅ with the canvas title and approval reference. If review changes a requirement, loop
   back and reopen stage 1.
