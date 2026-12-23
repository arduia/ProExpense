# BRN-LOG-1 Recurring expenses — Stage 1: Problem & goal  *(worked example)*

## Summary

| | |
|---|---|
| **Idea** | Bills that repeat every month should not have to be typed again each time. |
| **Problem statement** | People with fixed bills (rent, subscriptions, gym) re-type them every month, and when they forget one, the month looks cheaper than it was. They need those bills recorded without re-typing, without forgetting, and still confirmed by them. |
| **Final outcome** | **a. 💡 Product solution** — the easiest way to keep repeating bills complete in the notebook. |
| **Documents you will get** | 📄 Business requirement — how repeating bills work<br>🎨 Screen designs — Home, expense detail, Add expense |

## Details

**Requester's words:** "I pay rent and Netflix every month and keep re-typing them."

**Goals**

| Goal | Must be true afterwards |
|------|-------------------------|
| G1 | A repeating bill can be logged without re-typing it |
| G2 | The user does not forget a repeating bill |
| G3 | Nothing is recorded without the user confirming it |

**Questions to the requester**

| Question | Proposed default | Answer |
|----------|------------------|--------|
| Should the app add the entry by itself, or only suggest it? | Suggest | "Suggest first; I want to confirm." |
| Weekly as well as monthly? | Monthly only | "Monthly and yearly are enough to start." |

**Service:** `feature:logging`

| | |
|---|---|
| **Document IDs** | REQ-LOG-2 (new; illustrative) |
| **In scope** | Fixed-amount expenses that repeat on a calendar rule |
| **Out of scope** | Income, variable bills (electricity), bank-detected subscriptions, budgets |

**What exists today**

- `feature:logging` — quick log; no template or repeat concept (US-LOG-1…8).
- `feature:notifications` — opt-in push, off by default (REQ-NOTIF-1).
- Home shows "this month"; Reports groups by month (REQ-HOME-2, REQ-REP-1).
- No earlier brainstorm or requirement covers repetition.

**Fit with the project**

| Check | Result |
|-------|--------|
| North star — effortless recording | ✅ removes repeated typing |
| Belief 2 — speed beats completeness | ✅ — as long as setup is one step from an existing entry |
| Belief 3 — no bank linking | ✅ entries come from the user, not from bank data |
| Belief 4 — private, on device | ✅ everything stays local; no server scheduling |
| "Never violate" constraints | ✅ none touched; a reminder would need opt-in notifications (REQ-NOTIF-1) |
| MVP vs Phase 2 | ⚠️ not in the MVP list → treated as a 🟡 Should, post-MVP-safe |

**Assumptions & sources**

| Assumption | Source |
|------------|--------|
| Repetition was left out on purpose, not forgotten | REQ-LOG-1 §Out of scope |
| A re-typed bill costs about 5 seconds, 5–8 times a month | PRD "log an expense in under 5 seconds" |

## Discussion log

| Round | Requester (verbatim) | What changed |
|-------|----------------------|--------------|
| 1 | "It's not only the typing. When I forget one, the month looks cheaper than it was." | Problem statement: forgetting and the wrong totals added; G2 added. |
| 2 | "Suggest first; I want to confirm. Monthly and yearly are enough to start." | Questions answered; G3 added; weekly rules out of the first version. |

**Requester decision:** "approved — also mention gym memberships" → ✅ approved; the comment was applied (gym added to the idea) and stage 2 started.
