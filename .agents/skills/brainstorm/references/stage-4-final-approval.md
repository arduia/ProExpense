# Stage 4 — Final approval

**Goal:** present the **complete** final solution — the full document and the full designs — and
get the requester's final approval. The approved package is kept as the brainstorm's artifact.

| | |
|---|---|
| **IN** | The option(s) approved at stage 3 |
| **Process** | Consolidate everything into one complete document and one complete design set, check them against stages 1–3, present both together |
| **OUT** | `brainstorm-stage-4.md` — the **final solution package**, from [`../templates/stage-4-final-approval.md`](../templates/stage-4-final-approval.md); tab "Final Approval" |
| **Gate** | **Manual** — `approve`/`approved`, valid only after the package was presented. With the pipeline named in the same reply, the pipeline hand-off follows (`SKILL.md`) |

## The package

1. **Complete document** — the full text, not a summary or a link:
   - *Product idea:* the business requirement on the pipeline template
     (`.agents/skills/pipeline/templates/requirement.md`) — summary, scope, current behaviour,
     requirements R…, cases C…, non-functional constraints, **required verification**, impact,
     assumptions & sources, open questions — **plus** the problem statement (stage 1), the security
     considerations (stage 3) and the **decision history** (options considered at stages 2 and 3,
     the one chosen, the ones kept as future enhancements).
   - *Technical solution:* the technical design on the pipeline template
     (`.agents/skills/pipeline/templates/technical-design.md`) with the same three additions.
   - *Combined:* both, cross-referenced.
   - Status `📝 Proposed`; it becomes `✅ Approved` with the final approval. IDs: the next free
     `REQ-`/`TD-` number of the service at the time of writing.
2. **Complete designs** — every screen of the final solution in **every state** (main, empty,
   loading, error, validation, overflow where relevant), **light and dark**, plus the **flow** from
   entry to exit; exported from the canvas to `design/final-<screen>-<state>-<theme>.png` and
   embedded in the document. Technical type: the final diagrams (class, schema, sequence) as
   ```mermaid blocks. A design that cannot be produced is a blocker for this stage, not an omission.
3. **Final check**, shown with the package:
   - every stage 1 "must be true afterwards" point is met;
   - every requirement has a case and (UI) a design state;
   - every screen in the document has its designs;
   - nothing drifted from the stage 3 approval (a deliberate change is listed and explained).

## Process

1. Consolidate (combination approved at stage 3: merge into one coherent solution and say how).
2. Produce the designs, export and embed them.
3. Run the final check; fix any ❌ before presenting.
4. **Present**: document, republish the working review artifact, its URL, and end with "Reply
   `approved` to make the solution final, or `approved` with `/pipeline` to also start building it."

## On the reply

- `approved`: set the document's status to `✅ Approved`, record the reply verbatim, rebuild with
  `--final` and republish the artifact under its kept title (`SKILL.md`, "Review artifact"),
  give the URL, close out. Nothing is committed.
- `approved` + the pipeline named: as above, then the pipeline hand-off (`SKILL.md`).
- Changes requested: apply them (to stage 3's document too when the change belongs there), present
  the package again.
