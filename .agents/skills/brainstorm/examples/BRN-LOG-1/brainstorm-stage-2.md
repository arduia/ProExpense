# BRN-LOG-1 Recurring expenses — Stage 2 — Available options  *(worked example)*

> **Brainstorm:** BRN-LOG-1 · Recurring expenses · **Type:** 💡 Product idea  
> **Service:** `feature:logging` · **Stage:** 2 of 4  
> **Reviewed on:** working artifact "Brainstorm review — Pro Expense · feature/recurring-expenses — BRN-LOG-1 Recurring expenses" (tab "Available options")  
> **Gate:** Manual — name one or more options + `approve`/`approved` (e.g. "Option B & C - approved")

## Stage 2 — Available options

### Option A — Auto-post
Mark an expense "repeat monthly/yearly"; the app adds the entry by itself on the due date.

| | |
|---|---|
| **Pros** | Zero taps after setup · totals are never missing a bill |
| **Cons** | Posts entries the user never saw — breaks the stage 1 answer "suggest first, I confirm" · a changed price is logged wrong silently · needs undo for unwanted posts |
| **Scope** | In: repeat rule on an expense, background posting on open, undo snackbar · Out: variable amounts, weekly rules, reminders |
| **Sample designs** | `design/a-detail-repeat.png` (Repeats row), `design/a-home-autoposted.png` (auto-posted entry with an "Auto" tag) |
| **Project compatibility** | ⚠️ Belief 4 / Integrity: data the user did not enter · ✅ offline (posted at app open, no scheduler) · ✅ fits `feature:logging` · ⚠️ Reports would mix typed and auto entries |
| **Long-term plan** | *Engineering:* repeat rule + posting engine in `feature:logging` `commonMain`; needs idempotent posting (never twice) and a migration for the rule table · *Extensibility:* weekly/custom rules, variable amounts would make silent posting riskier, not safer — the design gets harder as it grows |

```
 Home ─ Recent                      
 ┌──────────────────────────────┐   
 │ 🏠 Rent        −1,200  Auto  │   
 │ 🎬 Netflix       −15   Auto  │   
 └──────────────────────────────┘   
```

### Option B — Templates
Save any expense as a template; Add expense shows template chips, one tap fills the form.

| | |
|---|---|
| **Pros** | Simplest to build · the user is always in control · also speeds up non-repeating frequent entries (coffee, bus) |
| **Cons** | Does not solve forgetting — the user must still remember the date · one more row of chips on the fastest screen |
| **Scope** | In: save-as-template, template chips on Add expense, edit/delete templates · Out: dates, due items, reminders |
| **Sample designs** | `design/b-add-templates.png` (chip row above the keypad), `design/b-detail-save-template.png` |
| **Project compatibility** | ✅ Beliefs 1–4 · ✅ offline · ✅ fits `feature:logging`, reuses the chip component · ⚠️ adds UI to the 5-second logging screen (REQ-LOG-1) |
| **Long-term plan** | *Engineering:* a template table + chip row; no scheduling, lowest maintenance · *Extensibility:* a natural base for later "favourites" and for a due list (option C could reuse templates as its source) |

```
 Add expense
 [🏠 Rent] [🎬 Netflix] [🚌 Bus] →
 ┌──────────────────────────────┐
 │            0.00              │
 └──────────────────────────────┘
```

### Option C — Due list (recommended)
Mark an expense "repeat monthly/yearly"; on its date it shows in a **Due** card on Home — tap
**Log** to open it prefilled, or **Skip this time**. Optional reminder when notifications are on.

| | |
|---|---|
| **Pros** | Solves both re-typing and forgetting · the user confirms every entry · amount editable when the price changes · works with notifications off |
| **Cons** | Home gets one more section · missed months stack up if the app is not opened |
| **Scope** | In: repeat rule (monthly/yearly), Due card on Home, prefilled Add expense, skip, stop repeating, optional reminder (REQ-NOTIF-1) · Out: weekly/custom rules, variable bills, income |
| **Sample designs** | `design/c-home-due.png` (Due card above Recent), `design/c-detail-repeat.png` (Repeats row) |
| **Project compatibility** | ✅ Beliefs 1–4 and Integrity (nothing posted without the user) · ✅ offline — due items computed from the rule at app open · ✅ `feature:logging` owns the rule; `app` composes the Home card; `feature:notifications` only read — no feature→feature dependency · ✅ KMP `commonMain`, iOS-ready |
| **Long-term plan** | *Engineering:* a repeat-rule model and a pure "due items for date" function in `commonMain` (easy to unit-test), one Room table + migration, Home card from shared `ui/design` components · *Extensibility:* weekly/custom rules = new rule kinds; variable bills = "amount: ask each time"; a monthly "fixed costs" figure in Reports; templates (option B) can be added later on the same model |

```
 Home
 ┌ Due ─────────────────────────┐
 │ 🏠 Rent   1,200  Dec 1  [Log]│
 │ 🎬 Netflix   15  Dec 3  [Log]│
 └──────────────── Skip ▾ ──────┘
 Recent …
```

### Comparison
| | A Auto-post | B Templates | **C Due list** |
|---|---|---|---|
| Solves re-typing | ✅ | ✅ | ✅ |
| Solves forgetting | ✅ | ❌ | ✅ |
| User confirms each entry | ❌ | ✅ | ✅ |
| Project compatibility | ⚠️ | ✅ | ✅ |
| Effort | Medium | Low | Medium |
| Room to grow | Narrow | Medium | Wide |

**Recommendation:** C. It is the only option that solves both halves of the stage 1 problem while
keeping the user in control, it fits every belief and module rule, and its model grows into
weekly rules, variable bills and templates without redesign.

## Discussion log

| Round | Requester (verbatim) | What changed |
|-------|----------------------|--------------|
| 1 | "Why not just a reminder? Most apps do that." | Option D *Reminder only* added with all six headings; its main con: useless with notifications off, and the user still types the entry. Comparison updated. |
| 2 | "D can't stand alone. Fold its reminder into C as optional." | D dropped from the body; C's scope gains an optional reminder (only when notifications are on); C's security notes the lock-screen text. |
| 3 | "Is A really that bad? It's the fastest." | A re-checked: kept at ❌ *user confirms each entry* — it contradicts the stage 1 answer "suggest first; I want to confirm". Reason added under A's cons. |
| 4 | "Templates also help with coffee and bus fares, right?" | Yes — added to B's pros and to its long-term plan (favourites). |

**Requester decision:** "Option B & C - approved" → ✅ manual approval; both go to stage 3 (C with the optional reminder).
