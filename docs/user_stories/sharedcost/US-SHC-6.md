# User Story

> **ID:** US-SHC-6 · **Service:** `feature:sharedcost` · **Screen:** 10 Shared Costs
> **Priority:** 🟡 Should · **Status:** ✅ Implemented · **Persona:** 👫 Aiko (Cost Sharer)

## Title

> Say who paid the bill and who has paid back

---

## User Story

**As** Aiko 👫
**I want to** mark the payer and the people who already paid me back
**So that** the People balances are right from the start

---

## Description

### Background

R12: a split records who paid (the user by default) and which participants have settled.

---

## Acceptance Criteria

### Scenario 1 — Someone else paid

**Given**

* I am saving a split

**When**

* I pick another participant as payer

**Then**

* Only my share is owed, to that person; the others owe nothing to me.

### Scenario 2 — Already paid back

**Given**

* I paid the bill

**When**

* I mark Aiko as paid back

**Then**

* Her share is closed and does not appear as open.

### Scenario 3 — Edit keeps identity

**Given**

* A saved split with a payer

**When**

* I edit its names or amount

**Then**

* Participants keep their ids by position; payer and settled marks stay valid.

### Scenario 4 — Old splits

**Given**

* A split saved before this change

**When**

* It is read

**Then**

* The user is the payer; archived splits count as settled, others stay open (C21).

---

## Functional Requirements

* [x] `SaveSharedCostInput.payerIndex` 0 or out of range means the user paid (stored as no payer).
* [x] The payer is never in the settled set.
* [x] `UpdateSharedCostUseCase` keeps participant ids by index so payer and settled ids stay valid.

---

## Business Rules

* Migration defaults are computed at read time in the ledger, not by a database migration.

---

## UI / UX Notes

* **Design / Mockup:** [`10-shared-costs.md`](../../../design-system-spec/screens/10-shared-costs.md)
