# Stage 1 — Requirement understanding

**Goal:** understand the idea well enough that everyone agrees on *what problem is being solved*
before any option is drawn.

| | |
|---|---|
| **IN** | The idea from the requester (prompt, note or document), recorded verbatim as the **Initial idea** |
| **Process** | Get the understanding: restate the idea, find who has the problem and why, check what exists today and how it fits the project, settle the scope, ask only what the project cannot answer |
| **OUT** | `brainstorm-stage-1.md` — a **requirement description document** led by the **problem statement**, from [`../templates/stage-1-requirement-understanding.md`](../templates/stage-1-requirement-understanding.md); published on the working review artifact (tab "Requirement Understanding") |
| **Gate** | **Light** — a short go-ahead ("next stage", "go on", "continue", `approve`) passes it; comments sent with it are applied before stage 2 |

## Process

1. **Record the initial idea** verbatim (or the document path). Set the **type** (product idea /
   technical solution / combined) and the owning **service**; take the next `BRN-<SERVICE>-<n>`
   (`SKILL.md`, "Start and resume").
2. **Read the project** in the source order of `SKILL.md` ("Sources and decisions"):
   - *Product idea:* PRD use case and MVP/phase, philosophy beliefs and Decision Framework,
     requirements and stories of the service, the screens involved today.
   - *Technical solution:* the modules, contracts and data involved (`docs/module_structure.md`,
     `feature:*`, `core:*`), existing technical designs, constraints (offline-first, KMP + iOS
     targets, privacy, performance, the amount limit), how it works today in code.
   - *Combined:* both.
3. **Write the problem statement first** — 3–5 sentences: who has the problem, what the pain is,
   what it causes, what they need. Technical type: what is wrong or missing in the system, what it
   causes (for users or engineers), what the system needs. No solution in it.
4. **Fill the rest**: the idea in our words · the problem table (who, pain, why now, evidence) ·
   what exists today (with IDs and paths) · fit with the project (each relevant belief and
   constraint ✅/⚠️/❌) · the understood requirement ("must be true afterwards", in/out of scope) ·
   assumptions with sources · questions to the requester (only what the project cannot answer,
   each with a proposed default).
5. A ❌ against a "never violate" constraint stops here: present it and wait for the requester.
6. **Present**: write the document, build and publish the working review artifact, give its URL,
   list the questions in the message, and end with "Reply `next stage` (with any comments) to start
   stage 2."

## On the reply

- Go-ahead (with or without comments): apply the comments and the answers to the questions to the
  document, record the reply verbatim under **Requester decision**, set stage 1 `✅ passed`, start
  stage 2 in the same turn.
- Answers or changes without a go-ahead: revise, republish, present again.

## Ready when

- The problem statement names who, the pain, the consequence and the need — and no solution.
- Every "exists today" point carries an ID or path; every assumption has a source.
- Scope in and out are both stated.
- The type and service are stated in *Understood requirement*, and the requester has seen them.
