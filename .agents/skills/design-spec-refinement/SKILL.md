---
name: design-spec-refinement
description: Refine a raw UI design of a feature (design spec, mockup image, canvas, sketch, or text description — any form) into a final design spec that fits Pro Expense's project context and existing implementation — refined mockup images including stress variants, a final design report, and annotations on the components whose product behaviour and edge cases the mockup and UI spec can't express. Runs in pipeline stage 2 after the first screen design is created from the requirement and before the stage-2 review; also usable on its own when a raw design arrives. Resolves the concerns under its control and leaves the rest for the user's final review.
---

# Design spec refinement

Turns a **raw design** into a **final design spec** that matches how the rest of Pro Expense already
looks and behaves and holds up on any screen size, with any content, at any font scale and in
either orientation — plus **annotations** for the product concerns a mockup can't show: behaviour,
edge cases, state changes, failures and rules. The design specification itself (layout, tokens,
sizes) stays in the spec's usual sections; annotations carry only what a picture can't.

**Precedence:** `AGENTS.md` > `docs/project_philosophy.md` > `docs/finance_tracker_product.md` >
the Blue Banking canvas and `design-system-spec/tokens.md` > this skill. Pairs with
`design-spec-to-compose` (which builds from the annotated spec) and `compose-product-auditor`
(run inside step 6 below).

| | |
|---|---|
| **IN** | A raw design of one or more features, in any form: a `design-system-spec/screens/*.md` draft, mockup images, a Design canvas, a Figma frame, a sketch, a written description. In the pipeline: the stage-2 canvas and draft spec(s) plus the approved requirement. |
| **OUT** | (1) **Refined mockup images** — every state, light + dark, plus the stress variants; (2) **annotated images** — the state images with numbered markers on the components that carry a product concern; (3) **final design report** (`design-report.md`); (4) **annotations** in the screen spec's `## Annotations` section, one per marker; (5) the refined canvas and updated spec sections. All of it meets the quality bar below. |
| **Ends with** | The final design spec presented to the user for review — in the pipeline, the stage-2 gate (`audit-stage-2.md`). Never self-approve. |

## When it runs

- **Pipeline:** stage 2, right after the first screen design is created from the requirement
  (canvas + draft spec) and before the stage-2 audit document. It replaces the stand-alone planning
  audit of that stage — the audit runs inside step 6 here.
- **On its own:** whenever a raw design arrives for a feature that will be built (e.g. the user
  hands over a mockup), before `design-spec-to-compose` starts.
- **Skip** only when the change has no UI/UX impact (the same rule as pipeline stage 2).

## Process

1. **Take in the raw design.** Collect every input and list what it shows: screens, states,
   components, copy, interactions. Note anything ambiguous or missing (states not drawn, no dark
   mode, no empty/error state, fixed sizes with no behaviour). If the input is an image, describe
   what you read from it; never invent detail it does not show.
2. **Gather the project context.** Use what the session already knows and look only where needed:
   - product: `docs/project_philosophy.md` (speed, simplicity, privacy), the PRD, the requirement
     and its cases;
   - design system: `design-system-spec/tokens.md`, `design-system-spec/components/`, the Blue
     Banking canvas (adopted visuals win over older spec images), `shared/.../ui/design/` and
     `ui/theme/`;
   - existing implementations: the closest existing screens (spec, Compose code and their
     Roborazzi baselines in `app/src/test/screenshots/`), so the new design behaves like its
     neighbours (headers, back behaviour, lists, empty states, sheets, bottom nav).
3. **Inventory the components.** One row per UI component in the design: what it is, which existing
   `ui/design/` component and tokens it maps to, or that it is new (with why nothing existing fits).
   Reuse before inventing — a new component or token is a proposal the user must see.
4. **Align with the project.** Change the design wherever it departs from the project without a
   reason: off-token colours, type and spacing; a one-off component where one exists; a pattern
   different from neighbouring screens; anything against the product principles (extra taps,
   clutter, data the app does not have). Record every change and why.
5. **Stress-test.** Draw the stress variants (matrix below) on the canvas, each artboard at its own
   size, and look for what breaks. Artboards are **fixed-size**: an artboard shows its layout at one
   width only and does not reflow, and exporting it at another size just crops it or adds blank
   space. So a width, orientation or font scale is only checked if an artboard is drawn for it —
   a variant you skip is a layout nobody has seen, and its behaviour must at least be written into
   the spec's behaviour section. Look for: cropping, overflow, truncation that hides meaning, collisions,
   touch targets under 48dp, contrast under WCAG AA, controls pushed off-screen, scrolling with no
   edge affordance, layouts that only work at one width.
6. **Audit.** Run the `compose-product-auditor` skill in **planning mode** on the design and the
   stress variants. Treat its findings like any other concern.
7. **Resolve the concerns under control.** Fix in the design every concern that stays inside the
   requirement and the design system and needs no new product decision (the same idea as AGENTS.md
   Step 7.2's auto-resolve: in scope, no new decision, checkable — here by re-rendering — and not a
   security, privacy, PIN/lock or money change). Re-render to confirm each fix. Everything else
   becomes an **open question with a proposed default** in the report. At most two rounds.
8. **Annotate the product concerns.** Go through the components and ask, for each: *is there
   behaviour, an edge case, a state change, a failure, a rule or a privacy point here that the
   mockup and the UI spec can't show?* Only where the answer is yes, write an annotation in the
   spec's `## Annotations` section using [`templates/annotations.md`](templates/annotations.md):
   concern type, the requirement it comes from, what happens (`When … → …`), and why the design
   can't show it. Number each one and add the number as a marker next to that component on an
   **annotated** copy of the state artboard. Components whose look says everything get no
   annotation; don't restate layout, tokens or sizes — fix those in the spec's own sections. A
   concern the requirement doesn't settle becomes an open question with a proposed default.
9. **Export the refined images.** Export every state and stress artboard with
   `node scripts/canvas-render/export-artboards.js <artboard-dir> <out-dir>` (static artboards;
   each renders at its declared `$preview` size, 2x). Name them `<screen>-<state>-<theme>.png` and
   `<screen>-<state>-<variant>.png` (variants: `compact`, `expanded`, `landscape`, `font200`,
   `long`, `rtl`), plus `<screen>-<state>-annotated.png` for each state that carries annotation
   markers.
10. **Write the final design report** from [`templates/design-report.md`](templates/design-report.md)
    and hand over for the user's final review. In the pipeline this content goes into
    `audit-stage-2.md`; the report file lives in the session folder (`design/design-report.md`).

## Stress matrix

Every screen is checked against these; draw an artboard for each that can change the layout, and
write how the design behaves for the rest in the spec's behaviour and edge-state sections. Stress
findings are design fixes; they become annotations only when they raise a product concern.

| Variant | Size / setting | What to look for |
|---------|----------------|------------------|
| Baseline | 390×844 portrait, font 100%, light + dark | the reference design |
| `compact` | 360×640 (small phone) | cropping, wrapping, buttons and headers that no longer fit |
| `expanded` | 800×1280 (tablet / unfolded) | stretched rows and cards, max content width, empty space |
| `landscape` | 844×390 | anything below the fold, fixed-height areas, keyboards over inputs |
| `font200` | 200% font scale (text sizes doubled) | clipped text, overlapping lines, fixed-height containers |
| `long` | longest realistic content: long names and notes, the maximum amount `999,999,999.99`, many list items, and the empty/zero case | truncation rules, number formatting, scrolling |
| `rtl` | right-to-left layout (when the screen has directional layout) | mirrored icons and alignment |

## Quality bar (all must hold before hand-over)

- Every requirement and case maps to a designed state; empty, loading, error and validation states
  exist where they can occur.
- Only design-system tokens and components, or proposals listed for the user.
- Consistent with neighbouring screens: header, navigation, spacing rhythm, list and empty-state
  patterns.
- Touch targets ≥ 48dp, text contrast ≥ 4.5:1 (3:1 for large text), state never shown by colour
  alone, every icon-only control has a label.
- No stress variant crops, overlaps or hides an action; scrollable overflow has an edge affordance.
- Every behaviour, edge case, state change, failure, rule or privacy point the design can't show is
  annotated on its component, with a numbered marker on the annotated image; each annotation says
  exactly what happens (`When … → …`) and traces to a requirement or an open question. Nothing is
  annotated that the design already shows.
- The report lists every change from the raw design with its reason, and every open question has a
  proposed default.

## Hand-over

Present the refined images (light + dark per state, then the stress variants), the annotated images
with their annotations, the report summary and the open questions. The user's approval makes the
spec the implementation target; `design-spec-to-compose` implements the `## Annotations` behaviours
as binding and tests them.
