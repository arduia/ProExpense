# <Feature name in plain words>

*A review page for the idea, the options and the trade-offs. No requirement or case codes here — the
detail lives in the requirement document, linked once in section 2. Keep every line short enough to
read at a glance; a section with nothing to say is dropped, not filled.*

## 1. What and why

- **What:** <one sentence: what the user will be able to do>
- **Why:** <one sentence: why it matters to them>
- **Changes for the user:** <new · different · gone — a few words each>
- **Not in this change:** <what is left out, in a few words>

**Type:** new capability / change / removal / bug fix · **Size:** small / wider

## 2. Key points

*The few rules that shape the design, in plain language — not a copy of the requirement.*

- <rule, e.g. "The newest edit wins; if two phones edit the same loan, the later change is kept.">
- <rule>
- <rule>

Full requirement: `<path to the requirement document>`

## 3. Options

*Main screens, light theme. Two screens per row at most, so nothing is cut off. The remaining states, dark theme and stress cases follow after approval.*

| Today | Option A |
|-------|----------|
| ![](design/asis-<screen>.png) | ![](design/a-<screen>.png) |

### Option A — <one-line idea> *(recommended)*

| | |
|---|---|
| **How it works** | <one or two lines> |
| **Good** | <…> |
| **Watch out** | <…> |
| **Size** | S / M / L · <what it costs: modules, new background work, tests> |

### Option B — <one-line idea>

<same table; its own images>

### Option C — <one-line idea> *(optional)*

<same table>

**Recommendation:** <which option, and the reason in one or two lines, tied to the product's beliefs — simple, fast, private.>

## 4. How it moves

- **Getting there and back:** <entry → screen → back; what system back does>
- **What the screen can show:** <the states in a few words: loading, empty, content, error…>
- **Must never flash:** <the in-between state the user must never see, e.g. an empty list while new data loads>

## 5. What it touches

- **Screens:** <changed · affected>
- **Modules and data:** <services, stored data>
- **Related work:** <other requirements or stories it extends or replaces — names, not codes>
- **Shared components:** <reused · changed · new — or "none new">

## 6. Other things to know

*Only what applies; each is one line.*

- **Privacy and security:** <what data leaves the phone or is stored, and why it is safe — or "nothing changes">
- **Risks:** <risk → how it is handled, or "accepted">
- **How we will check it:** <the main proof, and anything only a device or a real account can show>
- **Assumptions:** <what was assumed and where it came from>

## 7. Open questions

| Question | Proposed answer |
|----------|-----------------|

## 8. Your decision

☐ **Approve** — option ☐ A ☐ B ☐ C  ☐ **Changes requested** (say what, here or as canvas comments)

*Next steps if approved: <mockups and detail needed or skipped · technical design needed or skipped, one line each>.*
