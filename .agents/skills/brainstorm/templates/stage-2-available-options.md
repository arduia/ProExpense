# <BRN-ID> <topic> — Stage 2: Available options

## Option A — <name>

<How it works, 1–3 sentences.>

**Sample design**

![Option A — <screens, in flow order>](design/option-a.png)

**Flow**

```mermaid
%%{init: {"flowchart": {"nodeSpacing": 20, "rankSpacing": 22, "padding": 6}}}%%
flowchart LR
  a[<entry>] --> b[<step>] --> c{<choice>}
  c -->|<branch>| d[<step>] --> e[<exit>]
```

| Pros | Cons |
|------|------|
| <point> | <point — incl. what it fails to solve> |
| <point> | <point> |

## Option B — <name>

<same parts>

## Option C — <name>

<same parts — 2 to 4 options in total>

## Weighted comparison

Score 1 (poor) – 5 (excellent); total = sum of weight × score, out of 5.

| Criterion | Weight | A | B | C |
|-----------|-------:|--:|--:|--:|
| G1 — <stage 1 goal> | <n>% | | | |
| G2 — <stage 1 goal> | <n>% | | | |
| Project fit | <n>% | | | |
| Effort (less = higher) | <n>% | | | |
| <room to grow / risk / security> | <n>% | | | |
| **Total** | **100%** | | | |

**Why these weights:** <one line on the heaviest criteria>.

**Recommendation:** <option(s)> — <reason in 2–3 sentences>.

## Common to every option

<what holds whichever option is chosen; the shared technical flow as a mermaid sequence diagram, for outcome b or c>

## Discussion log

| Round | Requester (verbatim) | What changed |
|-------|----------------------|--------------|
| 1 | <question / new option / changed weight / challenge> | <option, score or weight updated; ranking changed or not> |

**Requester decision:** <verbatim reply, e.g. "Option B & C - approved"> → <options going to stage 3>
