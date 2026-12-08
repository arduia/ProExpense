# Stage 3 — Selected option details

**Goal:** work out every option approved at stage 2 in full, side by side, so the option to
finalize is chosen on complete information — including its design and security.

| | |
|---|---|
| **IN** | The option(s) approved at stage 2, with any comments sent with the approval |
| **Process** | Detail every approved option to the same depth under six fixed headings, compare them side by side, recommend |
| **OUT** | `brainstorm-stage-3.md` — a **details document**, from [`../templates/stage-3-option-details.md`](../templates/stage-3-option-details.md); tab "Option Details" |
| **Gate** | **Manual** — the requester names the option(s) to finalize with `approve`/`approved` ("Option A - approved"); several named = a combination, consolidated in stage 4 |

## Every approved option has the same six headings

| # | Heading | Product idea | Technical solution |
|---|---------|--------------|--------------------|
| 1 | **Detail** | how it works end to end, in the user's words | how it works end to end: components, data flow, lifecycle |
| 2 | **Scope** | in / out table | in / out table |
| 3 | **Trade-off description** | what it solves, what it costs, what it leaves unsolved — in prose, against the other approved options | same, for engineering cost, risk and reversibility |
| 4 | **Design — full description** | every screen and state it touches, every action and where it leads, empty/loading/error states, light and dark, accessibility (48dp, font scale, contrast), copy | full architecture: classes and contracts (```mermaid class diagram), data model / schema, sequence of the main flows, migration |
| 5 | **Technical flexibility** | where the code lives (modules, `commonMain`), how it respects module rules and iOS, what can be added later without redesign | extension points, replaceability, what changes for a likely next requirement |
| 6 | **Security considerations** | PIN lock (nothing shown while locked), local storage, export/import, network (none unless opted in), permissions, personal data in logs and notifications | same, plus secrets, dependency risk, injection |

Combined type: headings 4–6 cover both the product and the technical side.

## Process

1. Take each approved option from stage 2 and deepen it — never silently change it. A change of
   direction is stated as such under **Detail** and in the side-by-side table.
2. Write the six headings for every approved option at the same depth.
3. Side-by-side table across the approved options (one option: a short summary table instead) and
   a recommendation.
4. **Present**: document, republish the review artifact, its URL, and end with "Reply with the
   option(s) to finalize and `approved` to start stage 4."

## Refinement rounds

Stage 3 is where the approved option(s) get refined. Every reply without the approval keyword is a
**refinement round**:

- **Refinement** ("collapse after 2, not 3", "show the amount in the reminder after all", "add
  weekly") → change the option's six headings consistently (a scope change also updates Design,
  Technical flexibility and Security), and the side-by-side table.
- **Question** → answer in the message and in the document.
- **Change of direction** that no longer fits the stage 2 approval (a different option, a dropped
  core part) → say so, and offer to reopen stage 2 (`🔁 reopened`) instead of drifting.
- A refinement that touches a "never violate" constraint, the PIN lock, privacy or money handling
  is flagged under Security considerations with what it changes.

Each round: record it in the **Refinement log** at the end of the document (round, requester's
words verbatim, what changed, on which option), republish the review artifact, and end with the
stage 3 line. No limit on rounds; never treat a refinement reply as approval.

## On the reply

- Option(s) + keyword: record the reply verbatim under **Requester decision**; options not chosen
  are recorded as **future enhancements** (they appear in the final document's decision history).
  Refinements sent with the approval are applied before stage 4 starts.
- Anything else: a refinement round (above).

## Ready when

- All six headings are filled for every approved option.
- The security heading answers PIN lock, storage, export, network, permissions and personal data
  explicitly (✅ / ⚠️ with the mitigation), not with a general statement.
- Every screen named under Detail is described under Design.
