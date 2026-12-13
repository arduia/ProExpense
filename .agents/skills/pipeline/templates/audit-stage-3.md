# <Feature name in plain words> — technical solution

*A review page for the approach, the options and the trade-offs. No requirement or case codes here — the
detail lives in the technical design document, linked once in section 2. Keep every line short enough
to read at a glance; a section with nothing to say is dropped. Approved together with the UI/UX design
page by one decision, at the end of that page.*

## 1. Description

<Two short sentences: how it will be built, and the main reason this approach was chosen. It reflects what the agent found in the code and project rules, and says in a clause what the solution covers.>

## 2. Key points

*The few decisions that shape the build, in plain language — what the research showed and what the solution handles, not a list of sources.*

- <e.g. "Sync reuses the export file format, so nothing new to learn or maintain.">
- <point>
- <point>

Full technical design: `<path to the technical design document>`

## 3. Options

| | Option A | Option B | Option C |
|---|----------|----------|----------|
| **How it works** | | | |
| **Good** | | | |
| **Watch out** | | | |
| **Fits the rules** (architecture, iOS, offline, private) | | | |
| **Size** | | | |

**Recommendation:** Option <X> — <one line why>, shown with the chosen shape in one small diagram when it helps. <Rejected options: a few words each.> *Light review: write "single viable approach" and why.*

## 4. What it touches

- **Modules and data:** <modules, storage, schema change in a line — "no schema change" when none>
- **Other work it can affect:** <callers, screens or features, and what protects them>
- **Shared components:** <reuse / extract / new, in a line>
- **New dependency:** <name and why — or "none">

*A schema change or a non-trivial class structure gets one small diagram here; the full tables live in the technical design.*

## 5. Other things to know

- **Privacy and security:** <what leaves the device, what is stored, who can see it>
- **Risks:** <risk → how it is handled or accepted>
- **How we will check it:** <the main scenarios by area, in a few words each>
- **Cannot be checked here:** <what needs a device or a real account, and the manual check — or "nothing">
- **Assumptions:** <including those taken without asking>

## 6. Open questions

| Question | Proposed answer |
|----------|-----------------|

*Approving stage 3 approves every proposed answer; after approval the agent applies them and any later
decision without asking, and lists them at the manual audit.*

*The decision for stage 3 is at the end of the UI/UX design page.*
