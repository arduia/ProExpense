# Stage 2 — Available options

**Goal:** lay out the genuinely different ways to solve the stage 1 problem, each described the
same way, so the requester can choose on equal terms.

| | |
|---|---|
| **IN** | The stage 1 requirement description (passed) |
| **Process** | Find 2–4 genuinely different options and work out each under the same six headings, then compare them and recommend |
| **OUT** | `brainstorm-stage-2.md` — an **options document**, from [`../templates/stage-2-available-options.md`](../templates/stage-2-available-options.md); tab "Available Options" |
| **Gate** | **Manual** — the requester names **one or more** options with `approve`/`approved` ("Option C - approved", "Option A & B - approved") |

## Every option has the same six headings

| # | Heading | Product idea | Technical solution |
|---|---------|--------------|--------------------|
| 1 | **Pros** | for the user and the product | for correctness, simplicity, performance, maintainability |
| 2 | **Cons** | for the user and the product, incl. what it fails to solve from stage 1 | risks, complexity, what it fails to solve |
| 3 | **Scope** | in / out — features, screens, rules | in / out — modules, contracts, data, platforms |
| 4 | **Sample designs** | main state of each screen it changes: canvas artboards exported to `design/<option>-<screen>.png` (`node scripts/canvas-render/export-artboards.js`), a text wireframe when no canvas exists yet | a diagram per option: a ```mermaid component, sequence or class diagram (the review page draws it) |
| 5 | **Project compatibility** | philosophy beliefs and "never violate" constraints, MVP/phase, existing requirements and screens, design system | module and dependency rules (no `feature:*` → `feature:*`), KMP `commonMain` + iOS targets, offline-first, privacy, existing contracts and data |
| 6 | **Long-term plan** | *Engineering:* where it lives, upkeep, migration · *Extensibility:* the enhancements it makes possible later | same two parts |

Combined type: each option pairs a product direction with its technical approach and fills both
columns.

## Process

1. **Diverge**: list candidates, drop near-duplicates — options differ in approach (flow, model,
   architecture), not in colour or naming. Keep 2–4.
2. **Describe** each under the six headings. Sample designs are deliberately cheap: main state,
   light theme, Blue Banking tokens and existing components, real copy.
3. **Compare** in one table (the criteria that matter for this problem: solves each part of the
   stage 1 problem, user control, compatibility, effort, room to grow, security surface).
4. **Recommend** one option (or a combination) with the reason in two or three sentences.
5. **Present**: document, rebuild and republish the review artifact, its URL, and end with "Reply
   with the option(s) and `approved` to start stage 3."

## Discussion rounds

Stage 2 is expected to go back and forth several times before an approval. Every reply without the
approval keyword opens or continues a **discussion round**:

- **Question** ("why not a widget?", "how would B handle travel?") → answer in the message **and**
  add the answer to the document where it belongs (usually Cons, Project compatibility or a note
  under the option), so the document stays complete without the chat.
- **New or changed option** ("what about a calendar view?", "merge A and C", "drop E") → add,
  change, merge or drop the option with all six headings and its sample design; update the
  comparison and the recommendation. Options are re-lettered only if the requester agrees; a
  dropped option stays in the log, not in the document body.
- **Challenge** to a score, a pro or a con → re-check against the sources; change it or explain why
  it stands.

Each round: record it in the **Discussion log** at the end of the document (round, requester's
words verbatim, what changed), republish the review artifact, and end with the stage 2 line
("Reply with the option(s) and `approved` to start stage 3"). There is no limit on rounds; never
treat a discussion reply as approval.

## On the reply

- Options + keyword: record the reply verbatim under **Requester decision**; every named option
  goes to stage 3. Comments sent with it are applied in stage 3.
- Anything else: a discussion round (above); stage 3 does not start.

## Ready when

- Every option has all six headings filled; none says "n/a" without a reason.
- Every option has at least one sample design (image, wireframe or diagram).
- The comparison covers every option and the recommendation names its reason.
