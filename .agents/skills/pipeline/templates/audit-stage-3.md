# <Feature name in plain words> — technical solution

*A review page for the technical challenges, the solutions available and the recommendation, plus the
engineering report. No requirement or case codes here — the detail lives in the technical design
document, linked once in section 2. Plain words, short lines; a section with nothing to say is dropped.
Approved together with the UI/UX design page by one decision, at the end of that page.*

## 1. External interactions

*The first thing the reviewer sees: what this change does to everything outside the app itself — stored
data, preferences, files, the backup format, network requests and responses, push messages, the Android
system — and what that means for people who already use the app.*

<!-- interaction-graph
{
  "app": "<what changes inside the app, in a few words>",
  "changes": [
    {
      "surface": "database",
      "name": "<which one, e.g. Encrypted database, version 3 → 4>",
      "direction": "both",
      "compatibility": "migration",
      "note": "<what happens to existing installs and data>",
      "items": [
        {"change": "added", "text": "<table, column, key, file, field or permission>"},
        {"change": "changed", "text": "<name: before → after>"}
      ]
    },
    {
      "surface": "network",
      "name": "<method and path>",
      "direction": "both",
      "compatibility": "safe",
      "note": "<what happens to existing installs and data>",
      "items": [
        {"change": "added", "part": "request", "text": "<field, type, required or optional>"},
        {"change": "changed", "part": "response", "text": "<field: before → after>"}
      ]
    }
  ],
  "unchanged": ["preferences", "files", "backup", "push", "system"]
}
-->

*Fill the comment above (invisible in the review page; format in the header of
`scripts/interaction-graph.py`), then run `python3 scripts/interaction-graph.py --embed audit-stage-3.md`:
it draws the diagram right below the comment. Every surface is listed under `changes` or `unchanged`,
each one checked in the code first. No outside change → `"changes": []`, and the diagram says so. Keep
items to names and before → after; the reasons and full tables stay in the technical design. Delete this
note.*

## 2. Description

<Two short sentences: how it will be built and the main reason this approach fits the project and its
goal (simple, fast, offline, private).>

Full technical design: `<path to the technical design document>`

## 3. Technical challenges

*What makes the approved requirements hard to build, in plain words — one row per real challenge (a data
rule, a storage need, a motion, an algorithm, a model that must stay correct), not a list of tasks.*

| # | Challenge | Why it is hard here | Requirement it serves |
|---|-----------|---------------------|-----------------------|
| C1 | <e.g. "Keep the chosen language across a restart without losing the slide">| <the project constraint or risk behind it> | <requirement, in words> |

## 4. Available solutions and recommendation

*For each challenge: the realistic solutions (two, three at most — always "extend what exists" where it
applies), and the one the agent recommends with the idea behind it, judged against the project and its
goal. Group by kind when it helps: data saving, animation, algorithm, entity, state.*

### C1 — <challenge>

| | Solution A | Solution B | Solution C (only if real) |
|---|------------|------------|---------------------------|
| **Idea** | | | |
| **Good** | | | |
| **Watch out** | | | |
| **Fits the project** (architecture, iOS, offline, private, simple) | | | |
| **Size** | | | |

**Recommended: Solution <X>** — <the idea in a line and why it suits this project and its goal>. **Not chosen:** <solution → the reason, a few words each>.

*Next challenge block.* A single viable solution is stated as such, with why the others were rejected.

## 5. Engineering report

*How the recommended solution is built to survive the next change: what the structure is, and what a
future update would touch. One short block per area the solution has; an area it does not touch says
"no change". Full tables and diagrams are in the technical design.*

| Area | The design | When this changes later |
|------|------------|-------------------------|
| **Database schema** | <entities and columns added or changed, migration — or "no schema change"> | <how a new column, table or version is added without breaking stored data> |
| **Code relationships** | <one small diagram or line: who calls whom, which contract sits between> | <what can be swapped or extended without touching its callers; dependency rules kept> |
| **Data storage** | <where each piece is kept: database, preferences, files; encrypted or not; in export/import or not> | <how the format can grow, be migrated or be moved> |
| **APIs and contracts** | <repository contracts and public functions added or changed> | <what stays stable for callers; how a new field or function is added compatibly> |
| **Integration** | <how it connects to other modules, screens, platform services, iOS> | <what a new screen, platform or feature needs to plug in> |

## 6. What it touches

- **Modules and other work:** <modules, callers and features affected, and what protects them>
- **Shared components:** <reuse / extract / new, in a line>
- **New dependency:** <name and why — or "none">

## 7. Other things to know

- **Privacy and security:** <what leaves the device, what is stored, who can see it>
- **Risks:** <risk → how it is handled or accepted>
- **How we will check it:** <the main scenarios by area, in a few words each>
- **Cannot be checked here:** <what needs a device or a real account, and the manual check — or "nothing">
- **Assumptions:** <including those taken without asking>

## 8. Open questions

| Question | Proposed answer |
|----------|-----------------|

*Approving stage 3 approves every proposed answer; after approval the agent applies them and any later
decision without asking, and lists them at the manual audit.*

*The decision for stage 3 is at the end of the UI/UX design page.*
