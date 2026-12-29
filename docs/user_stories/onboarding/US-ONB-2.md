# User Story

> **ID:** US-ONB-2 · **Service:** `feature:onboarding` · **Screen:** 02 Onboarding
> **Priority:** 🟡 Should · **Status:** ✅ Implemented · **Persona:** any impatient user

## Title

> Leave the intro with Get started

---

## User Story

**As an** impatient user
**I want to** leave the intro on any slide
**So that** I can start tracking immediately

---

## Description

### Background

Not every user needs the feature tour. `Get started` is on every slide, so the intro can be left at any
point; a second action for the same thing (`Skip`) only added a choice and was removed (REQ-ONB-1 R27).

### Scope

**In Scope**

* Bottom-anchored `Get started` on every slide.
* Jump straight to Profile Setup, then Home.

**Out of Scope**

* The carousel content itself — covered by [US-ONB-1](US-ONB-1.md).

---

## Acceptance Criteria

### Scenario 1 — No Skip on any slide (R27, C25)

**Given**

* I am on any of the six slides.

**When**

* I look at the screen.

**Then**

* There is no `Skip`; `Get started` is present.

### Scenario 2 — Get started leads to setup (R27, C3)

**Given**

* I am on any slide.

**When**

* I tap `Get started`.

**Then**

* Profile Setup opens — no remaining slides are shown.

---

## Functional Requirements

* [ ] No `Skip` action exists in the intro.
* [ ] Tapping `Get started` routes to Profile Setup, bypassing remaining slides.

---

## Non-Functional Requirements

* [ ] **Accessibility** — `Get started` meets the 48dp minimum touch target.

---

## Business Rules

* Leaving the intro never skips Profile Setup — currency/name selection always happens once before Home.

---

## UI / UX Notes

* **Design / Mockup:** [`02-onboarding.md`](../../../design-system-spec/screens/02-onboarding.md).
* **User Flow:** Onboarding (any slide) → `Get started` → Profile Setup → Home.

---

## Dependencies

* **Story/Task:** [US-ONB-1](US-ONB-1.md) (carousel), [US-ONB-3](US-ONB-3.md) (Profile Setup).

---

## Definition of Done

* [ ] Acceptance criteria met
* [ ] Code reviewed
* [ ] Unit tests completed
* [ ] Documentation updated
* [ ] Product Owner accepted

---

## Notes

There is no "fully skip setup" path, since currency selection is mandatory once.
