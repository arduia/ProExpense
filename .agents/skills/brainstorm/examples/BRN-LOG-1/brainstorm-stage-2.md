# BRN-LOG-1 Recurring expenses — Stage 2: Available options  *(worked example)*

## Option A — Auto-post

Mark an expense "repeat monthly/yearly"; the app adds the entry by itself on the due date.

**Sample design** *(text wireframe; a real run embeds an image)*

```
 Home ─ Recent
 ┌──────────────────────────────┐
 │ Rent        −1,200   Auto    │
 │ Netflix        −15   Auto    │
 └──────────────────────────────┘
```

**Flow**

```mermaid
%%{init: {"flowchart": {"nodeSpacing": 20, "rankSpacing": 22, "padding": 6}}}%%
flowchart LR
  a[Expense detail: repeat monthly] --> b[Due date reached]
  b --> c[[System posts the entry]] --> d[Home shows it with an Auto tag]
  d -->|unwanted| e[Undo]
```

| Pros | Cons |
|------|------|
| Zero taps after setup | Posts entries the user never saw — **fails G3** ("suggest first; I want to confirm") |
| Totals never miss a bill | A changed price is logged wrong, silently |
| | Needs undo and a guard against posting twice |

## Option B — Templates

Save any expense as a template; Add expense shows template chips, and one tap fills the form.

**Sample design** *(text wireframe; a real run embeds an image)*

```
 Add expense
 [Rent] [Netflix] [Bus] →
 ┌──────────────────────────────┐
 │            0.00              │
 └──────────────────────────────┘
```

**Flow**

```mermaid
%%{init: {"flowchart": {"nodeSpacing": 20, "rankSpacing": 22, "padding": 6}}}%%
flowchart LR
  a[Expense detail: save as template] --> b[Add expense]
  b --> c[Tap a template chip] --> d[Form filled in] --> e[Save]
```

| Pros | Cons |
|------|------|
| Simplest to build | **Does not solve forgetting (G2)** — the user must remember the date |
| The user is always in control | One more row on the fastest screen (REQ-LOG-1) |
| Also speeds up coffee and bus fares | |

## Option C — Due list (recommended)

Mark an expense "repeat monthly/yearly"; on its date it shows in a **Due** card on Home. Tap **Log**
to open it prefilled, or skip it. An optional reminder when notifications are on.

**Sample design** *(text wireframe; a real run embeds an image)*

```
 Home
 ┌ Due ─────────────────────────┐
 │ Rent      1,200  Dec 1  [Log]│
 │ Netflix      15  Dec 3  [Log]│
 └──────────────────────────────┘
 Recent …
```

**Flow**

```mermaid
%%{init: {"flowchart": {"nodeSpacing": 20, "rankSpacing": 22, "padding": 6}}}%%
flowchart LR
  a[Expense detail: repeat monthly] --> b[Due date reached]
  b --> c[Due card on Home] --> d{Log or skip}
  d -->|Log| e[Add expense, filled in] --> f[Save]
  d -->|Skip| g[Hidden until next month]
```

| Pros | Cons |
|------|------|
| Solves both re-typing and forgetting | Home gets one more section |
| The user confirms every entry and can edit the amount | Missed months stack up if the app is not opened |
| Works with notifications off | Date rules have edge cases (month ends) |

## Weighted comparison

Score 1 (poor) – 5 (excellent); total = sum of weight × score, out of 5.

| Criterion | Weight | A Auto-post | B Templates | C Due list |
|-----------|-------:|--:|--:|--:|
| G1 — no re-typing | 20% | 5 | 5 | 5 |
| G2 — not forgotten | 25% | 5 | 1 | 5 |
| G3 — user confirms | 20% | 1 | 5 | 5 |
| Project fit | 15% | 2 | 5 | 5 |
| Effort (less = higher) | 10% | 3 | 5 | 3 |
| Room to grow | 10% | 2 | 3 | 5 |
| **Total** | **100%** | **3.25** | **3.80** | **4.80** |

**Why these weights:** the three stage 1 goals carry 65%; not forgetting weighs most because it is what makes the totals wrong.

**Recommendation:** C. It is the only option that meets all three goals, it fits every belief and
module rule, and it can grow into weekly rules, variable bills and templates. B is the cheaper
fallback, but leaves forgetting unsolved.

## Discussion log

| Round | Requester (verbatim) | What changed |
|-------|----------------------|--------------|
| 1 | "Why not just a reminder? Most apps do that." | Option D *Reminder only* added and scored; its main con: useless with notifications off, and the user still types the entry. |
| 2 | "D can't stand alone. Fold its reminder into C as optional." | D dropped from the body; C gains an optional reminder. |
| 3 | "Is A really that bad? It's the fastest." | Re-checked: G3 stays at 1, because A contradicts the stage 1 answer. Reason added to A's cons. |
| 4 | "Templates also help with coffee and bus fares, right?" | Yes — added to B's pros. Ranking unchanged. |

**Requester decision:** "Option B & C - approved" → ✅ approved; both go to stage 3 (C with the optional reminder).
