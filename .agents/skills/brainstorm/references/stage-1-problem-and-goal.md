# Stage 1 — Problem & goal

**Goal:** agree on the right point before any solution is drawn: what the idea is, what problem it
solves, and what this brainstorm must produce.

| | |
|---|---|
| **IN** | The idea from the requester (prompt, note or document), recorded verbatim |
| **Process** | Restate the idea, find the problem behind it, settle the final outcome and its documents, check it against the project; discuss until it is right |
| **OUT** | `brainstorm-stage-1.md`, from [`../templates/stage-1-problem-and-goal.md`](../templates/stage-1-problem-and-goal.md); tab "Problem & Goal" |
| **Gate** | **Manual** — `approve`/`approved` in the requester's own message |

## The summary comes first

The document opens with a **Summary** the requester can read in under half a minute and approve on its
own: four titled parts, each a title with a short description under it, about 100 words in total.
**No table**, plain language, no file or class names.

- **Idea** — 1 sentence: the idea restated formally.
- **Problem statement** — 1–2 sentences: who has the problem, what goes wrong, what is needed — no
  solution. Technical outcome: what is wrong in the system and what it causes.
- **Final outcome** — 1 sentence, starting with **a. Product solution** (what the user gets),
  **b. Technical solution** (how the system does it) or **c. Both**. Default: **c**, unless the requester
  explicitly names a or b.
- **Expected documents** — a bullet list, one bullet per document: its **ID and name**, then its kind,
  e.g. "**REQ-LOG-2 Recurring expenses** — business requirement". An existing document that will change
  is listed with "(amended)".

Documents per outcome:

| Outcome | Documents |
|---------|-----------|
| a. Product | business requirement (`REQ-<SERVICE>-<n>`) + screen designs (every state, light and dark) |
| b. Technical | technical design (`TD-<SERVICE>-<n>`) with its class, data and sequence diagrams |
| c. Both | business requirement + technical design + screen designs |

IDs are the next free numbers and may change until stage 3. Stage 3 delivers exactly this list; a
later change to it is a stage 1 change.

Everything else goes under **Details**, below the summary: the requester's words verbatim, the
**goals** (G1, G2, …: checkable outcomes that must be true afterwards — stages 2 and 3 are measured
against them), the questions, and the context. Do not repeat the summary there.

## Process

1. **Record the idea** verbatim (or the document path); take the next `BRN-<SERVICE>-<n>`
   (`SKILL.md`, "Start and resume").
2. **Read the project** in the source order of `SKILL.md` ("Sources and decisions"):
   - *Product:* PRD use case and MVP/phase, philosophy beliefs and Decision Framework, requirements
     and stories of the service, the screens involved today.
   - *Technical:* the modules, contracts and data involved, existing technical designs, constraints
     (offline-first, KMP + iOS targets, privacy, performance), how it works today in code.
   - *Both:* both.
3. **Write the summary and the goals.** The final outcome is **c. Both by
   default**; it is a or b only when the requester explicitly names a product or a technical solution.
   Do not ask which one is meant.
4. **Add the details**: questions first (only what the project cannot answer, each with a proposed
   default) · in/out of scope · what exists today (IDs and paths) · fit with the project (relevant
   beliefs and constraints ✅/⚠️/❌) · assumptions with sources. Keep to what affects the decision.
5. A ❌ against a "never violate" constraint stops here: present it and wait for the requester.
6. **Present**: publish the review artifact, give its URL, repeat the summary in the message
   as it stands in the document, list the questions, and end with "Reply `approved` to
   start stage 2, or state the correction needed."

## Discussion rounds

Getting the point right usually takes a few exchanges. Every reply without the approval keyword is a
**discussion round**: apply the correction or answer to the document, keep the summary and
the goals consistent (a new problem usually changes the outcome and the documents), log the round, republish, and
end with the stage 1 line. If the replies show the problem itself is still unclear, ask one focused
question at a time instead of a new full draft.

## On the reply

- `approved`, with or without comments: apply the comments, record the reply verbatim under
  **Requester decision**, set stage 1 `✅ approved`, start stage 2 in the same turn. Questions left
  unanswered take their proposed default, recorded as an assumption.
- Anything else: a discussion round.

## Ready when

- The summary has its four titled parts and no table, stays near 100 words and reads without the details.
- The problem statement names who, the pain and the need — and no solution.
- The final outcome is one of a, b, c, its documents are listed by name, and the goals are numbered and checkable.
- Every "exists today" point carries an ID or path; every assumption has a source.
