# BRN-LOG-1 Recurring expenses — Stage 1 — Requirement understanding  *(worked example)*

> **Brainstorm:** BRN-LOG-1 · Recurring expenses · **Type:** 💡 Product idea  
> **Service:** `feature:logging` · **Stage:** 1 of 4  
> **Reviewed on:** working artifact "Brainstorm review — Pro Expense · feature/recurring-expenses — BRN-LOG-1 Recurring expenses" (tab "Requirement understanding")  
> **Gate:** Light — a short go-ahead such as "next stage" passes it; comments sent with it are applied

## Initial idea

> "I pay rent and Netflix every month and keep re-typing them."

Received as-is from the requester. No analysis yet; stage 1 starts from this line.

---

## Stage 1 — Requirement understanding

| | |
|---|---|
| **IN** | The idea from the user (the initial idea above) |
| **Process** | Get the understanding: restate the idea, find who has the problem and why, check what exists today and how it fits the project, settle scope, ask only what the project cannot answer |
| **OUT** | A **requirement description document** (this section), led by the **problem statement**; reviewed on the brainstorm review page |

### Problem statement
Users with fixed bills (rent, phone, subscriptions) must re-type the same 5–8 expenses every month.
When they forget one, Home and Reports understate the month's spending, so the app they rely on
for an honest picture of their money is quietly wrong. They need repeating bills recorded without
re-typing and without being forgotten, and they still want to confirm each one themselves.

### The idea in our words
People pay the same bills every month: rent, phone, subscriptions, gym. Today they type each one
again every time, or they forget, so the month's total is too low until they notice.

### Problem
| | |
|---|---|
| **Who** | Everyday users who log fixed monthly bills (PRD persona "steady spender") |
| **Pain** | The same 5–8 entries re-typed every month; forgotten ones make Home and Reports understate spending |
| **Why now** | REQ-LOG-1 left "recurring entries" out of scope; Reports (REQ-REP-1) now shows monthly totals that are visibly wrong when a bill is missing |
| **Evidence** | REQ-LOG-1 §Out of scope; PRD "log an expense in under 5 seconds" (a re-typed bill is 5 s × 8 × 12 a year) |

### What exists today
- `feature:logging` — quick log; no template or repeat concept (US-LOG-1…8).
- `feature:notifications` — opt-in push, off by default (REQ-NOTIF-1).
- Home shows "this month"; Reports groups by month (REQ-HOME-2, REQ-REP-1).
- No earlier brainstorm or requirement covers repetition.

### Fit with the project
| Check | Result |
|-------|--------|
| North star — effortless recording | ✅ removes repeated typing |
| Belief 2 — speed beats completeness | ✅ — as long as setup is one step from an existing entry |
| Belief 3 — no bank linking | ✅ entries come from the user, not from bank data |
| Belief 4 — private, on device | ✅ everything stays local; no server scheduling |
| "Never violate" constraints | ✅ none touched; a reminder would need opt-in notifications (REQ-NOTIF-1) |
| MVP vs Phase 2 | ⚠️ not in the MVP list → treated as a 🟡 Should, post-MVP-safe |

### Understood requirement
| | |
|---|---|
| **Must be true afterwards** | A repeating bill can be logged without re-typing it, and the user does not forget it |
| **In scope** | Fixed-amount expenses that repeat on a calendar rule |
| **Out of scope** | Income, variable bills (electricity), bank-detected subscriptions, budgets |

### Questions to the requester
| Question | Answer |
|----------|--------|
| Should the app add the entry by itself, or only suggest it? | "Suggest first; I want to confirm." |
| Weekly as well as monthly? | "Monthly and yearly are enough to start." |

**Requester decision:** "next stage — also mention gym memberships" → passed; the comment was applied (gym added to *Who*) and stage 2 started.
