# REQ-<SERVICE>-<n> — <Title>

> **Service:** `feature:<service>` · **Screens:** <ids or none> · **Priority:** 🔴 Must / 🟡 Should / 🔵 Phase 2
> **Status:** 📝 Proposed  *(→ ✅ Approved → ✅ Implemented)*

## Summary

<2–4 sentences, business terms: what the product must do and why.>

## Scope

**In scope**
- <item>

**Out of scope**
- <item> — owned by <REQ-ID> / post-MVP

## Current behaviour

<As-is facts relevant to the change, with file or requirement references. "None" for a new capability.>

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | The system shall <behaviour with exact values: limits, formats, messages, defaults>. |
| R2 | The system shall … |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | <main success path> | <outcome> | R1 |
| C2 | <business-rule boundary> | <outcome> | R2 |
| C3 | <primary failure mode> | <outcome> | R1 |
| C4 | <empty / first-use state> | <outcome> | R2 |

## Non-functional constraints

- <offline / privacy / performance / accessibility — only those that apply>

## Required verification

- <one line per item: what must be proven before this requirement is done — e.g. unit tests for R1–R3; Roborazzi per designed state; state matrix — every transition tested with its intermediate states (UI changes); iOS compile; device check of <flow>>

## Impact

- **Screens:** <ids>  · **Modules:** <list>  · **Other requirements:** <IDs>
- **Design (stage 1 sample + stage 2 mockups + stage 4 detail):** needed / skip — <reason> · approved option: <A / B / C, canvas title — filled on approval>
- **Stage 3 (technical design):** needed / skip — <reason, incl. caller-search result>

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| <inferred decision> | <philosophy / PRD / requirement ID / file path> |

## Open questions

| Question | Proposed default |
|----------|------------------|
| <question> | <default> |
