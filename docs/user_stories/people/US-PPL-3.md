# User Story

> **ID:** US-PPL-3 · **Service:** `feature:debt` · **Screen:** 18 People
> **Priority:** 🟡 Should · **Status:** ✅ Implemented · **Persona:** 👫 Aiko (Cost Sharer)

## Title

> Do not double-count the same person under two spellings

---

## User Story

**As** Aiko 👫
**I want to** be asked once when a new name looks like an existing person
**So that** Dewi and Dewi A. are one balance only when I say so

---

## Description

### Background

R17: names that are close are likely the same person; the app asks and remembers a "different" answer.

---

## Acceptance Criteria

### Scenario 1 — Close names

**Given**

* "Dewi" exists and "Dewi A." appears

**When**

* People opens

**Then**

* "Same person as Dewi?" shows with **Same person** and **Different people** (C12).

### Scenario 2 — Remembered

**Given**

* I answered Different people

**When**

* I reopen People

**Then**

* The question does not return for that pair.

### Scenario 3 — Same person

**Given**

* I answered Same person

**When**

* I view People

**Then**

* One row carries both names' items.

---

## Functional Requirements

* [x] `SimilarName.isSimilar`: both keys at least 3 characters; one starts with the other, or Levenshtein ≤ 1 for a shorter name under 5 characters, else ≤ 2.
* [x] Answers persist in `person_alias`, keyed by the pair with the smaller key first.

---

## Business Rules

* R17 says "at most 2 letters"; names under 5 characters use 1 so Sam and Tom are not asked about (agent decision, flagged at the audit).

---

## UI / UX Notes

* **Design / Mockup:** [`18-people.md`](../../../design-system-spec/screens/18-people.md)
