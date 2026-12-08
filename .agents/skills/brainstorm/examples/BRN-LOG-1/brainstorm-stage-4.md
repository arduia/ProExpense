# BRN-LOG-1 Recurring expenses — Stage 4 — Final approval  *(worked example)*

> **Brainstorm:** BRN-LOG-1 · Recurring expenses · **Type:** 💡 Product idea  
> **Service:** `feature:logging` · **Stage:** 4 of 4  
> **Reviewed on:** working artifact "Brainstorm review — Pro Expense · feature/recurring-expenses — BRN-LOG-1 Recurring expenses" (tab "Final approval")  
> **Gate:** Manual — `approved` makes the solution final; `approved` + "/pipeline" also starts the pipeline at its stage 2

*Illustrative only: REQ-LOG-2 is not a requirement of the project.*

## Stage 4 — Final approval

| | |
|---|---|
| **IN** | The option(s) approved at stage 3 |
| **Process** | Consolidate everything into one **complete final document** and the **complete designs**, check them against stages 1–3, and present both together before asking for approval |
| **OUT** | The final solution package below — document + designs — on the review page (tab "Final Approval") |
| **Gate** | **Manual approval** — `approve` / `approved` in the requester's own message, given only after the complete document and designs have been presented. Approval makes the solution final |

### Final solution package

**1. Complete document — REQ-LOG-2 Recurring expenses** (pipeline requirement template, filled in)

| Section | Content |
|---------|---------|
| Problem statement | From stage 1 |
| Summary | Repeating bills (monthly/yearly) appear as Due items on Home; the user logs each with one tap or skips it; optional reminder |
| Scope | In/out from stage 3, option C |
| Current behaviour | No repeat concept (REQ-LOG-1 §Out of scope) |
| Requirements | R1–R6 (repeat rule, Due card, prefilled log, skip, stop, reminder) |
| Cases | C1 month end · C2 missed months · C3 amount changed · C4 nothing due · C5 app locked · C6 notifications off |
| Design | Full description from stage 3 + the design set below |
| Technical notes | Repeat-rule model + `dueItems(rules, today)` in `feature:logging` `commonMain`; Home card in `app`; no feature→feature dependency |
| Security | PIN lock hides Due items; reminder shows name only; opt-in only; local storage; included in export |
| Non-functional | Offline; iOS-ready (KMP); 48dp targets; 200% font scale |
| Required verification | Unit tests R1–R6 / C1–C6; Roborazzi per designed state; state matrix for the Due card (log, skip, undo); iOS compile |
| Decision history | Stage 2 options A/B/C; stage 3 B vs C; **C chosen**, **B recorded for later** |
| Open questions | none |

**2. Complete designs** (every screen of the final solution, every state, light and dark)

| Screen | States | Images |
|--------|--------|--------|
| Home — Due card | 1 item · 3+ collapsed · expanded · overdue · nothing due (no card) | `design/final-home-due-{one,collapsed,expanded,overdue,none}-{light,dark}.png` |
| Due row actions | menu open · skipped + undo snackbar | `design/final-due-{menu,skip-undo}-{light,dark}.png` |
| Expense detail | Repeats Off · Monthly (next date shown) · sheet open | `design/final-detail-repeat-{off,monthly,sheet}-{light,dark}.png` |
| Add expense | prefilled from a due item | `design/final-add-prefilled-{light,dark}.png` |
| Reminder | notification (name only) | `design/final-reminder.png` |
| Flow | Detail → Due card → Add expense → Home | `design/final-flow.png` |

### Final check before presenting
| Check | Result |
|-------|--------|
| Every stage 1 "must be true afterwards" point is met | ✅ |
| Every requirement R has a case and a design state | ✅ |
| Every screen in the document has its designs | ✅ |
| Matches the option approved at stage 3 (no drift) | ✅ |

**Requester decision:** `approved` — **solution final.** REQ-LOG-2 recorded as ✅ Approved.

---

## Delivery *(optional — only when the requester names the pipeline)*

The brainstorm ends at stage 4, with the solution final. Nothing is built unless the requester
**names the pipeline skill in the final approval itself**:

| Requester's stage 4 reply | What happens |
|---------------------------|--------------|
| "approved" | Solution final. The brainstorm ends; nothing is built. |
| "approved — /pipeline" (or "approve, run the pipeline") | Solution final **and** `/pipeline` starts in the same run, **after its requirement audit**: pipeline stage 1 (Requirement Audit) counts as done — the agent commits REQ-LOG-2 from the artifact into `docs/product_requirements/logging/` as ✅ Approved and the final designs become its approved input — and the run begins at **stage 2 — mockup refinement**, leading to **stage 3 — technical solution & mockup review** (its next manual gate). |
| "/pipeline from: BRN-LOG-1" later, in a new message | Same entry point, started later. |

The pipeline then follows its own rules (gates, approval keyword, run to completion). For a
technical or combined brainstorm the approved technical design is the starting draft of the
pipeline's stage 3.

*This sample:* the requester replied "approved", so nothing was built.
