---
name: design-spec-refinement
description: Refine a raw UI design of a feature (design spec, mockup image, canvas, sketch, or text description — any form) into a final design spec that fits Pro Expense's project context and existing implementation — refined mockup images including stress variants, a final design report, and annotations on the components whose product behaviour and edge cases the mockup and UI spec can't express. In the pipeline it runs in two parts: stage 2 refines the option approved in stage 1 into mockups of every state (steps 1–4), and stage 4 — after the stage 3 review approves those mockups — adds the stress variants, edge cases and annotations (steps 5–10); also usable on its own when a raw design arrives. Resolves the concerns under its control and leaves the rest for the user's final review.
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
| **IN** | A raw design of one or more features, in any form: a `design-system-spec/screens/*.md` draft, mockup images, a Design canvas, a Figma frame, a sketch, a written description. In the pipeline: the stage 1 canvas with the **approved option**, the draft spec(s), and the approved requirement. |
| **OUT** | (1) **Refined mockup images** — every state, light + dark, plus the stress variants; (2) **annotated images** — the state images with numbered markers on the components that carry a product concern; (3) **final design report** (`design-report.md`); (4) **annotations** in the screen spec's `## Annotations` section, one per marker; (5) the refined canvas and updated spec sections. All of it meets the quality bar below. |
| **Ends with** | The final design spec presented to the user for review. In the pipeline: the stage 2 mockups are approved in the UI/UX Design Audit of the stage 3 review (`audit-stage-3-design.md`), beside the technical solution; the stage 4 detail (stress, edge cases, annotations) asks for no approval and is shown at the manual audit (`audit-final.md`). Never self-approve. |

## When it runs

- **Pipeline, in two parts,** on the option approved in stage 1 (the stage 1 sample shows every
  screen in its main state):
  - **Stage 2 — mockups, steps 1–4:** every other state and the dark theme, aligned with the
    project; the `compose-product-auditor` planning pass runs on these states. The mockups are
    reviewed and approved with the technical solution at stage 3.
  - **Stage 4 — design detail, steps 5–10:** after that approval and right before implementation,
    the stress variants, component and content edge cases (using the approved technical design's
    limits and error cases), the audit of the stress variants, the fixes, the annotations, the
    export and the completed report. Doing this after the review means a mockup change asked for
    there never makes it twice.

  Neither part reopens the approved direction — a change to it is a deviation: in stage 2 it is
  listed first for the stage 3 review; in stage 4 it loops back to the stage that owns it. A
  requirement change reopens stage 1.
- **On its own:** whenever a raw design arrives for a feature that will be built (e.g. the user
  hands over a mockup), before `design-spec-to-compose` starts.
- **Skip** only when the change has no UI/UX impact (the same rule as pipeline stages 2 and 4).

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
   **Cross-screen rule:** the same role on different screens is the *same* component with the same
   tokens and sizes (header, back control, trailing action, option and list rows, sheets, pills,
   empty states). For each row, list the other screens that show the same role and confirm they
   match; when two screens draw one role differently, change the design (not the code) so they
   agree, and when a role is drawn a second time, mark it **extract to `ui/design/`** so the
   implementation builds it once.
3a. **Map the navigation.** For every screen: where it is entered from, where the on-screen back
   control goes, where system back goes (the same target), what the back stack holds after each
   transition, how it behaves at the root (tab → Home → exit), what happens with a sheet, keyboard
   or dialog open, and what the PIN lock covers. Compare it with the closest existing flows and
   keep them consistent; a difference needs a reason in the report. This map is the source of the
   technical design's navigation table and of the stage 6 navigation matrix.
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
   edge affordance, layouts that only work at one width, and **elements that disappeared** — list
   the baseline's elements (title, body, primary action, hint, footer) and check each one is still
   there in every variant. For every area that does not scroll, decide in the design how it behaves
   when its content is taller than the space (scrolls, or the primary action is pinned) and write it
   into the spec — a clipped column and a scrolling list look the same in a still image, so the
   picture alone never settles it (see "Clip or scroll?" below).
6. **Audit.** Run the `compose-product-auditor` skill in **planning mode** on the design and the
   stress variants. Treat its findings like any other concern.
7. **Resolve the concerns under control.** Fix in the design every concern that stays inside the
   requirement and the design system and needs no new product decision (the same idea as AGENTS.md
   Step 7.2's auto-resolve: in scope, no new decision, checkable — here by re-rendering — and not a
   security, privacy, PIN/lock or money change). Re-render to confirm each fix. Everything else
   becomes an **open question with a proposed default** in the report. At most two rounds. Inside
   a pipeline run the default is the agent's recommendation, and after the stage 3 approval no
   open question is asked again: the agent applies the default (or a better-justified choice) and
   records it in the pipeline's Decision log, flagged at the manual audit.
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
   `<screen>-<state>-<variant>.png` (variants: `compact`, `expanded`, `landscape`, `font130`,
   `font200`, `long`, `rtl`), plus `<screen>-<state>-annotated.png` for each state that carries annotation
   markers.
10. **Write the final design report** from [`templates/design-report.md`](templates/design-report.md)
    and hand over for the user's final review. In the pipeline the report file lives in the session
    folder (`design/design-report.md`): stage 2 writes the mockup part (shown in the UI/UX Design Audit,
    `audit-stage-3-design.md`), stage 4 completes it with the stress results, edge cases and annotations
    (shown in `audit-final.md`, "Design detail").

## Stress matrix

Every screen is checked against these; draw an artboard for each that can change the layout, and
write how the design behaves for the rest in the spec's behaviour and edge-state sections. Stress
findings are design fixes; they become annotations only when they raise a product concern.

| Variant | Size / setting | What to look for |
|---------|----------------|------------------|
| Baseline | 390×844 portrait, font 100%, light + dark | the reference design |
| `compact` | 360×640 (small phone) — **both** width and height; narrowing only the width proves nothing about height | cropping, wrapping, buttons and headers that no longer fit, actions squeezed or missing at the bottom |
| `expanded` | 800×1280 (tablet / unfolded) | stretched rows and cards, max content width, empty space |
| `landscape` | 844×390 — required even when the app is portrait-locked: it stands in for split screen, pop-up windows and tall system bars | anything below the fold, fixed-height areas, keyboards over inputs, whole blocks hidden behind the bottom bar |
| `font130` | 130% font scale (where most users with larger text sit) | the first fixed layouts to break: buttons cut mid-glyph, hints and footers squeezed to nothing |
| `font200` | 200% font scale (text sizes doubled) | clipped text, overlapping lines, fixed-height containers |
| `long` | longest realistic content: long names and notes, the maximum amount `999,999,999.99`, many list items, and the empty/zero case | truncation rules, number formatting, scrolling |
| `rtl` | right-to-left layout (when the screen has directional layout) | mirrored icons and alignment |

### Clip or scroll?

A still image can't tell a clipped container from a scrolling one, so for every stress render where
content meets an edge (the bottom of the screen, the top of a bottom bar, the edge of a card):

- **Design input:** the spec must say which areas scroll. An area the spec doesn't mark as scrolling
  is fixed, and its content must fit in every variant — or the design changes.
- **Implemented screen:** find the scroll modifier (`verticalScroll`, `LazyColumn`, a scrolling sheet)
  in the code. No scroll modifier means the content is clipped, whatever the picture suggests.
- **Missing beats cut:** an element absent from a stress render (a hint, a footer button) is a defect
  even when nothing looks cut — Compose squeezes the last children of a full `Column` to zero height.

Real miss: Home's empty state was a fixed `Column` with `weight(1f)`. The 200% render cut the
subtitle and dropped the "Log your first expense" pill, and the landscape render hid the whole block;
both were read as scrollable overflow, and the compact render kept the 952dp height, so the defect
shipped and showed up on a real phone at about 115% text.

### Stress-rendering an implemented screen

When the input is a built screen rather than a canvas, render its Roborazzi tests under each variant
instead of drawing artboards:

- **Size:** override both `ProArtboard.PIXEL_9_PRO_WIDTH_DP` and `PIXEL_9_PRO_HEIGHT_DP` (360×640,
  844×390, 800×1280) — never one dimension alone.
- **Font scale:** `fontScale=1.3` and `fontScale=2.0` in `app/src/test/resources/robolectric.properties`
  (create the folder; remove it afterwards).
- **Every state of the screen**, the empty, loading and error states included — not only the
  populated one that most tests capture.
- Revert the overrides and restore the baselines after rendering; keep the renders in the scratchpad.
- Screens whose stress renders reveal a defect get a permanent stress screenshot test once fixed.

## Quality bar (all must hold before hand-over)

- Every requirement and case maps to a designed state; empty, loading, error and validation states
  exist where they can occur.
- Only design-system tokens and components, or proposals listed for the user.
- Consistent with neighbouring screens: header, navigation, spacing rhythm, list and empty-state
  patterns.
- Navigation map complete for every screen (entry, on-screen back, system back, stack, root rule,
  open sheet/keyboard/dialog, PIN lock) and consistent with the neighbouring flows.
- Every element names its shared component; the same role is identical on every screen that shows
  it; any role drawn a second time is marked extract-to-`ui/design/`.
- Touch targets ≥ 48dp, text contrast ≥ 4.5:1 (3:1 for large text), state never shown by colour
  alone, every icon-only control has a label.
- No stress variant crops, overlaps or hides an action; scrollable overflow has an edge affordance.
- Every element of the baseline is present in every stress variant, and every area whose content can
  outgrow its space is marked in the spec as scrolling (or its primary action as pinned).
- Every behaviour, edge case, state change, failure, rule or privacy point the design can't show is
  annotated on its component, with a numbered marker on the annotated image; each annotation says
  exactly what happens (`When … → …`) and traces to a requirement or an open question. Nothing is
  annotated that the design already shows.
- The report lists every change from the raw design with its reason, and every open question has a
  proposed default.

## Hand-over

Present the refined images (light + dark per state, then the stress variants), the annotated images
with their annotations, the report summary and the open questions. On its own, the user's approval
makes the spec the implementation target. In the pipeline there is no separate approval: the
mockups were approved at stage 3, and the stage 4 detail becomes the target as soon as it is done; `design-spec-to-compose` implements the `## Annotations` behaviours
as binding and tests them.
