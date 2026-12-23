# Stage 1 — Problem & goal

**Goal:** agree on the right point before any solution is drawn: what the idea is, what problem it
solves, and what this brainstorm must produce.

| | |
|---|---|
| **IN** | The idea from the requester (prompt, note or document), recorded verbatim |
| **Process** | Restate the idea, find the problem behind it, settle the session goal, check it against the project; discuss until it is right |
| **OUT** | `brainstorm-stage-1.md`, from [`../templates/stage-1-problem-and-goal.md`](../templates/stage-1-problem-and-goal.md); tab "Problem & Goal" |
| **Gate** | **Manual** — `approve`/`approved` in the requester's own message |

## The three outcomes

The document opens with these; everything after them is supporting context, kept short.

1. **Idea** — the requester's words verbatim, then the idea in our words (2–3 sentences).
2. **Problem statement** — 3–5 sentences: who has the problem, what the pain is, what it causes, what
   they need. Technical goal: what is wrong or missing in the system, what it causes, what the system
   needs. No solution in it.
3. **Session goal** — what this brainstorm must produce, exactly one of:
   - **a. 💡 Product solution** — what the user gets;
   - **b. ⚙️ Technical solution** — how the system does it;
   - **c. 🔗 Both** — decided together;

   plus one sentence on what we are trying to achieve and the outcomes that **must be true
   afterwards**. Stages 2 and 3 are measured against these outcomes, so number them (G1, G2, …) and
   make each one checkable.

## Process

1. **Record the idea** verbatim (or the document path); take the next `BRN-<SERVICE>-<n>`
   (`SKILL.md`, "Start and resume").
2. **Read the project** in the source order of `SKILL.md` ("Sources and decisions"):
   - *Product:* PRD use case and MVP/phase, philosophy beliefs and Decision Framework, requirements
     and stories of the service, the screens involved today.
   - *Technical:* the modules, contracts and data involved, existing technical designs, constraints
     (offline-first, KMP + iOS targets, privacy, performance), how it works today in code.
   - *Both:* both.
3. **Write the three outcomes.** When the requester did not say a, b or c, propose one with the
   reason and ask them to confirm or change it.
4. **Add the context**: what exists today (IDs and paths) · fit with the project (relevant beliefs
   and constraints ✅/⚠️/❌) · in/out of scope · assumptions with sources · questions (only what the
   project cannot answer, each with a proposed default).
5. A ❌ against a "never violate" constraint stops here: present it and wait for the requester.
6. **Present**: publish the review artifact, give its URL, state the problem in one sentence and the
   session goal (a, b or c) in the message, list the questions, and end with "Reply `approved` to
   start stage 2, or tell me what is off."

## Discussion rounds

Getting the point right usually takes a few exchanges. Every reply without the approval keyword is a
**discussion round**: apply the correction or answer to the document, keep the three outcomes
consistent with each other (a new problem usually changes the goal), log the round, republish, and
end with the stage 1 line. If the replies show the problem itself is still unclear, ask one focused
question at a time instead of a new full draft.

## On the reply

- `approved`, with or without comments: apply the comments, record the reply verbatim under
  **Requester decision**, set stage 1 `✅ approved`, start stage 2 in the same turn. Questions left
  unanswered take their proposed default, recorded as an assumption.
- Anything else: a discussion round.

## Ready when

- The problem statement names who, the pain, the consequence and the need — and no solution.
- The session goal is one of a, b, c, and its outcomes are numbered and checkable.
- Every "exists today" point carries an ID or path; every assumption has a source.
