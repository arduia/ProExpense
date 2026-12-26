# User Story

> **Replaced by REQ-HOME-4 (2026-12):** Home shows no friends, loans or balances. They are one tap away in the
> the Loans screen and Split.

> **ID:** US-HOME-10 · **Service:** `app` · **Screen:** 03 Home
> **Priority:** 🟡 Should · **Status:** ⛔ Replaced by [US-HOME-11](US-HOME-11.md) · **Persona:** 👫 Aiko (Cost Sharer)

## Title

> See who owes me from Home

---

## User Story

**As** Aiko 👫
**I want to** glance at the people with open balances on Home
**So that** I notice money owed without opening a screen

---

## Description

### Background

R13/R24: the People card shows up to 3 people and **See all**; it is hidden while the app is locked.

---

## Acceptance Criteria

### Scenario 1 — Card shown

**Given**

* At least one open balance

**When**

* Home opens

**Then**

* The card lists up to 3 people, oldest open first, with **See all**.

### Scenario 2 — Card hidden

**Given**

* No open balance

**When**

* Home opens

**Then**

* No People card.

### Scenario 3 — Open a person

**Given**

* The card is shown

**When**

* I tap a person or See all

**Then**

* People opens at that person or at the list.

---

## Functional Requirements

* [x] Home passes `people = null` while loading so the card never flashes in or out.

---

## Business Rules

* While the PIN lock is up nothing draws above it.

---

## UI / UX Notes

* **Design / Mockup:** [`03-home.md`](../../../design-system-spec/screens/03-home.md)
