# Stage 3 — Option details & final approval

**Goal:** work out the approved option in full, align it with the stage 1 requirement together with
the requester, and get the **final approval** of the complete solution.

| | |
|---|---|
| **IN** | The option(s) approved at stage 2, with any comments sent with the approval |
| **Process** | Detail the option(s), check them against the stage 1 goals, refine in rounds, then complete the document and designs of the final one |
| **OUT** | `brainstorm-stage-3.md`, from [`../templates/stage-3-details-and-approval.md`](../templates/stage-3-details-and-approval.md); tab "Details & Final Approval" |
| **Gate** | **Manual, final** — `approve`/`approved`, valid only after the **final solution package** was presented. With the pipeline named in the same reply, the pipeline hand-off follows (`SKILL.md`) |

## Part 1 — Option details

Every option approved at stage 2 gets the same six headings, at the same depth:

| # | Heading | Product solution | Technical solution |
|---|---------|------------------|--------------------|
| 1 | **Detail** | how it works end to end, in the user's words | how it works end to end: components, data flow, lifecycle |
| 2 | **Scope** | in / out table | in / out table |
| 3 | **Trade-offs** | what it solves, what it costs, what it leaves unsolved | same, for engineering cost, risk and reversibility |
| 4 | **Design** | every screen and state it touches, every action and where it leads, empty/loading/error states, light and dark, accessibility (48dp, font scale, contrast), copy | full architecture: classes and contracts (```mermaid class diagram), data model / schema, sequence of the main flows, migration |
| 5 | **Technical flexibility** | where the code lives (modules, `commonMain`), module rules and iOS, what can be added later without redesign | extension points, replaceability, what changes for a likely next requirement |
| 6 | **Security considerations** | PIN lock (nothing shown while locked), local storage, export/import, network (none unless opted in), permissions, personal data in logs and notifications | same, plus secrets, dependency risk, injection |

Outcome c: headings 4–6 cover both sides.

**Alignment with stage 1** follows: one row per goal (G1, G2, …) and scope boundary, showing how the
option meets it (✅ / ⚠️ / ❌). A ⚠️ or ❌ is raised in the message, never left for the requester to find.

## Part 2 — Final solution package

Completed for the **one** solution to finalize:

1. **Complete document** — the full text, not a link:
   - *Product:* the business requirement on `.agents/skills/pipeline/templates/requirement.md`;
   - *Technical:* the technical design on `.agents/skills/pipeline/templates/technical-design.md`;
   - *Both:* both, cross-referenced.
   - Plus the problem statement (stage 1), the security considerations and the **decision history**
     (options considered, the one chosen, the ones kept as future enhancements).
   - Status `📝 Proposed` until the final approval. IDs: the next free `REQ-`/`TD-` number of the
     service.
   - Text already in Part 1 is not repeated: the section names the Part 1 heading that holds it. The
     pipeline hand-off writes it out in full in the local session folder.
2. **Complete designs** — every screen in **every state** (main, empty, loading, error, validation,
   overflow where relevant), **light and dark**, plus the **flow** from entry to exit; exported from
   the canvas (`node scripts/canvas-render/export-artboards.js`) to
   `design/final-<screen>-<state>-<theme>.png` and embedded. Technical: the final class, schema and
   sequence diagrams as ```mermaid blocks. A design that cannot be produced blocks the final
   approval; it is not left out.
3. **Final check**: every stage 1 goal is met · every document listed in the stage 1 summary is there · every requirement has a case and (UI) a design state ·
   every screen in the document has its designs · nothing drifted from what was agreed in the rounds.

## Process

1. Write Part 1 for every approved option — deepen it, never silently change it. A change of
   direction from stage 2 is stated under **Detail**.
2. **One option approved at stage 2:** complete Part 2 too and present everything together.
   **Several approved:** present Part 1 with a side-by-side table and a recommendation, and ask which
   one (or which combination) to finalize; complete Part 2 once the requester has chosen.
3. Run the final check; fix any ❌ before presenting the package.
4. **Present**: publish the review artifact, give its URL, and end with
   - while the option is still open: "Reply with the option to finalize, or the change needed.";
   - with the package: "Reply `approved` to make the solution final, or `approved` with `/pipeline`
     to also start building it."

## Refinement rounds

Every reply without the approval keyword is a **refinement round**:

- **Refinement** ("collapse after 2, not 3", "add weekly") → change all affected headings together (a
  scope change also updates Design, Technical flexibility and Security), the alignment table, and
  Part 2 when it exists.
- **Question** → answer in the message and in the document.
- **Choice between options** ("let's go with C") → C is the one to finalize; the others are recorded
  as future enhancements; complete Part 2. This is also what "Option C - approved" means when the
  package has not been presented yet: a choice, not the final approval.
- **No longer aligned** — a change that fits another option or changes the goal → say so and offer to
  reopen stage 2 or stage 1 (`🔁 reopened`) instead of drifting.
- A refinement that touches a "never violate" constraint, the PIN lock, privacy or money handling is
  flagged under Security considerations with what it changes.

Each round: add it to the **Refinement log**, republish, end with the stage 3 line. No limit on
rounds; never treat a refinement reply as approval.

## On the final approval

- `approved` after the package: set the document's status to `✅ Approved`, record the reply verbatim,
  rebuild with `--final` and republish the artifact under its kept title (`SKILL.md`, "Review
  artifact"), give the URL, close out. Nothing is committed.
- `approved` + the pipeline named: as above, then the pipeline hand-off (`SKILL.md`).
- `approved, but change X`: apply X, update the final check, then finalize as above.

## Ready when

- All six headings are filled for every approved option, and every stage 1 goal is in the alignment table.
- Security answers PIN lock, storage, export, network, permissions and personal data explicitly
  (✅ / ⚠️ with the mitigation).
- Every screen named under Detail is described under Design and has its images in Part 2.
