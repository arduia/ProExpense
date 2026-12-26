# User Story

> **ID:** US-PPL-2 · **Service:** `feature:loan` · **Screen:** 18 People
> **Priority:** 🔴 Must · **Status:** ✅ Implemented · **Persona:** 👫 Aiko (Cost Sharer)

## Title

> Settle up with someone, in part or in full

---

## User Story

**As** Aiko 👫
**I want to** record that someone paid me back (or that I paid them)
**So that** their balance closes and my records stay honest

---

## Description

### Background

R15/R16: a person's detail lists open items oldest first; Settle up prefills the open total and closes items oldest first.

---

## Acceptance Criteria

### Scenario 1 — Full settlement

**Given**

* Aiko owes me $45.00

**When**

* I settle $45.00

**Then**

* All her items close and she is listed as settled, no longer under Owes you (C13).

### Scenario 2 — Part payment

**Given**

* Aiko owes me $45.00

**When**

* I settle $20.00

**Then**

* The oldest item closes first and $25.00 stays open (C14).

### Scenario 3 — Too much

**Given**

* Aiko owes me $45.00

**When**

* I enter $60.00

**Then**

* "More than is open. The most you can record is $45.00." shows and Record payment is disabled (C15).

### Scenario 4 — Invalid amounts

**Given**

* Settle up is open

**When**

* I enter zero, a negative or above 999,999,999.99

**Then**

* The amount is refused (C25).

---

## Functional Requirements

* [x] `PersonLedger.checkSettle` returns Ok, NotPositive or TooMuch.
* [x] `RecordSettlementUseCase` stores the settlement only on Ok.
* [x] `RecordSettlementUseCase` refuses a payment dated in the future (`SettleCheck.InFuture`) — REQ-PRD-2 R6.
* [x] Allocation is oldest first over items dated at or before the settlement and of the matching direction; an excess is ignored.

---

## Business Rules

* A settlement is dated by the **Paid on** field, which defaults to today and cannot be a future day (REQ-PRD-2 R6); a payment dated today is recorded at the current time. A future date is refused (`SettleCheck.InFuture`).

---

## UI / UX Notes

* **Design / Mockup:** [`18-people.md`](../../../design-system-spec/screens/18-people.md)
