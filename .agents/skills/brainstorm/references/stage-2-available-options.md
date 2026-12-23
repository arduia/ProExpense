# Stage 2 — Available options

**Goal:** show the genuinely different ways to solve the stage 1 problem **briefly**, compared by
weight, so the requester can find the most suitable one quickly. Detail belongs to stage 3.

| | |
|---|---|
| **IN** | The approved stage 1 problem and goal |
| **Process** | Find 2–4 different options, summarise each, score them against weighted criteria, recommend; discuss until a suitable option is found |
| **OUT** | `brainstorm-stage-2.md`, from [`../templates/stage-2-available-options.md`](../templates/stage-2-available-options.md); tab "Available Options" |
| **Gate** | **Manual** — the requester names **one or more** options with `approve`/`approved` ("Option C - approved", "Option A & B - approved") |

## Every option is a short summary

| Part | Length | Content |
|------|--------|---------|
| **How it works** | 1–3 sentences | the approach; for outcome c, the product direction and its technical approach |
| **Sample design** | 1 image | the option's key screens side by side (2–4, main state, light theme), in flow order, with a short caption per screen |
| **Flow** | 1 diagram | entry to exit as a small ```mermaid flowchart (about 4–9 steps), with the main branches and the system calls that set the option apart |
| **Pros** | 2–4 short points | what it does well against the goals |
| **Cons** | 2–4 short points | what it costs, risks or **fails to solve** from stage 1 |

The sample design and the flow exist to **highlight what makes the option different**: draw the screens
and steps that change, not the ones every option shares, and use the same example data in all options so
they compare at a glance.

- *Product:* sample design + user flow.
- *Technical:* the sample design is an architecture sketch (```mermaid component diagram), the flow a
  ```mermaid sequence diagram.
- *Both (default):* sample screens + a user flow that marks the system calls. When every option shares
  the same technical flow, draw it once under **Common to every option**; otherwise add one per option.

**Making the images.** Draw the screens as static artboards from the current look — the screen's own
Roborazzi baseline, `design-system-spec/tokens.md`, existing components, real copy — and export them
with `node scripts/canvas-render/export-artboards.js <dir> <session>/design` as
`design/option-<x>.png`. Look at every exported image before presenting it. Third-party screens (a
Google prompt, a system dialog) are shown as a labelled step, not imitated. A text wireframe is
acceptable only when images cannot be rendered.

Main state only: no empty, error or dark variants, class designs or full scope tables here; those belong
to stage 3. Note a detail that matters for the choice as a pro or a con.

## Weighted comparison

One table compares every option:

1. **Criteria** — 4 to 8: each stage 1 goal (G1, G2, …), then project fit, effort and, where they
   matter, room to grow, risk or security. Effort is scored so that **less effort scores higher**.
2. **Weight** — how much each criterion matters for *this* problem, in percent, **100 in total**. The
   stage 1 goals together normally carry at least half. Say in one line why the heaviest ones are heavy.
3. **Score** — 1 (poor) to 5 (excellent) per option. A score that is not obvious from the pros and
   cons gets a reason there.
4. **Total** — the sum of weight × score, out of 5. Compute it with a command, never by eye, again
   after every change.

The total supports the decision; it does not make it. An option that breaks a "never violate"
constraint is marked ❌ and cannot be recommended whatever its total. When the recommendation is not
the highest total, or two totals are within 0.3, say so and explain.

## Process

1. **Diverge**: list candidates, drop near-duplicates — options differ in approach (flow, model,
   architecture), not in colour or naming. Keep 2–4.
2. **Summarise** each, draw its sample design and flow, **weigh and score**, then **recommend** one
   (or a combination) in two or three sentences.
3. **Present**: publish the review artifact, give its URL, name the options with their totals in the
   message, and end with "Reply with the option(s) and `approved` to start stage 3."

## Discussion rounds

Every reply without the approval keyword is a **discussion round**:

- **Question** ("why not a widget?") → answer in the message **and** in the document, usually as a
  pro or a con, so it stays complete without the chat.
- **New or changed option** ("what about a calendar view?", "merge A and C", "drop E") → add,
  change, merge or drop it, with its sample design and flow, then rescore. Options are re-lettered only if the requester agrees; a
  dropped option stays in the log, not in the document body.
- **Changed weight** ("effort matters more") → change the weights, keep 100 in total, recompute, and
  say whether the ranking changed.
- **Challenge** to a score → re-check against the sources; change it or explain why it stands. Never
  adjust a score only to make the recommendation win.
- **None fits** → look for new options; when the problem itself turns out different, offer to reopen
  stage 1 (`🔁 reopened`).

Each round: add it to the **Discussion log**, republish, end with the stage 2 line. No limit on
rounds; never treat a discussion reply as approval.

## On the reply

- Options + keyword: record the reply verbatim under **Requester decision**; every named option goes
  to stage 3 with any comments sent. Options not chosen stay in the decision history.
- Anything else: a discussion round; stage 3 does not start.

## Ready when

- Every option has how it works, a sample design, a flow, pros and cons, and names what it fails to solve (or "nothing").
- The weights add up to 100, every stage 1 goal is a criterion, and the totals were computed.
- The recommendation names its reason.
