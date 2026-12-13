# <Feature name in plain words> — technical solution

*A review page for the approach, the options and the trade-offs. No requirement or case codes here — the
detail lives in the technical design document, linked once in section 2. Keep every line short enough
to read at a glance; a section with nothing to say is dropped (never "How we researched", "What the solution covers" or "What was considered" — they are what the reviewer checks). Approved together with the UI/UX design
page by one decision, at the end of that page.*

## 1. Description

<Two short sentences: how it will be built, and the main reason this approach was chosen.>

## 2. Key points

*The few decisions that shape the build, in plain language.*

- <e.g. "Sync reuses the export file format, so nothing new to learn or maintain.">
- <point>
- <point>

Full technical design: `<path to the technical design document>`

## 3. How we researched

*What the agent actually looked at before proposing anything, so the reviewer can judge whether the
solution rests on the real code and the real project rules — not on assumptions. One line each, with
the file or document named; a row with nothing found says so.*

| Looked at | What was found | What it changed in the plan |
|-----------|----------------|-----------------------------|
| **Project rules** — philosophy, product scope, architecture and dependency rules | <the rules that limit this feature> | <…> |
| **Existing code in this area** — contracts, models, screens, wiring (paths) | <how it works today> | <reuse / extend / avoid> |
| **Similar features and neighbouring screens** | <what they already do the same way> | <kept consistent / deliberate difference and why> |
| **Callers and consumers of what changes** (searched, not remembered) | <who depends on it> | <what must stay protected> |
| **Earlier decisions and documents** — related designs, user stories, past runs | <what was already decided> | <…> |
| **Outside sources** — library docs, platform behaviour (only if used) | <what was confirmed, version> | <…> |

**Could not find or confirm:** <gaps, and the assumption taken instead — or "nothing">

## 4. What the solution covers

*Every thing the feature must do or show, in plain words (no codes), with how the solution handles it and
where it lives. A row the solution does not cover is listed as such under "Not covered" — never left out.*

| What the user needs | How the solution handles it | Where |
|---------------------|-----------------------------|-------|
| <behaviour, screen state or limit> | <the mechanism in a line> | <module / class / screen> |

**Not covered (and why):** <item → out of scope, deferred, or needs a decision — or "nothing left out">

## 5. What was considered

*Every realistic way the agent weighed, including "do the minimum" and "extend what exists", scored on the
same questions, so the choice can be checked rather than trusted.*

| | Option A | Option B | Option C |
|---|----------|----------|----------|
| **How it works** | | | |
| **Fits the architecture and iOS rules** | ✅ / ⚠️ / ❌ <few words> | | |
| **Keeps the product principles** (offline, private, simple) | | | |
| **Blast radius** (what else changes) | | | |
| **Risk and undo** | | | |
| **Testable with fakes** | | | |
| **Size** | | | |
| **Good** | | | |
| **Watch out** | | | |

**Recommendation:** Option <X> — <one line why>. **Rejected:** <option → the criterion it failed, a few words each>. *Light review: write "single viable approach" and why.*

## 6. The chosen solution

*The recommended option shown, not only named: one small diagram (classes and who calls whom, or the
data flow) and the decisions that need an engineering trade-off, one line each. Everything on a
screen is described in the UI/UX Design Audit and must match its Final design; the full tables live in the
technical design.*

<diagram — classes added/changed/existing and their neighbours, or the flow of data>

| Decision | Chosen | Instead of | Why |
|----------|--------|------------|-----|

## 7. What it touches

- **Modules and data:** <modules, storage, schema change in a line — "no schema change" when none>
- **Other work it can affect:** <callers, screens or features, and what protects them>
- **Shared components:** <reuse / extract / new, in a line>
- **New dependency:** <name and why — or "none">

*A schema change or a non-trivial class structure gets one small diagram here; the full tables live in the technical design.*

## 8. Other things to know

- **Privacy and security:** <what leaves the device, what is stored, who can see it>
- **Risks:** <risk → how it is handled or accepted>
- **How we will check it:** <the main scenarios by area, in a few words each>
- **Cannot be checked here:** <what needs a device or a real account, and the manual check — or "nothing">
- **Assumptions:** <including those taken without asking>

## 9. Open questions

| Question | Proposed answer |
|----------|-----------------|

*Approving stage 3 approves every proposed answer; after approval the agent applies them and any later
decision without asking, and lists them at the manual audit.*

*The decision for stage 3 is at the end of the UI/UX design page.*
