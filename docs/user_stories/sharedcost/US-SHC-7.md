# User Story

> **ID:** US-SHC-7 · **Service:** `feature:sharedcost` · **Screen:** 40 People of a split
> **Priority:** 🔴 Must · **Status:** ✅ Implemented · **Persona:** 👫 Aiko (Cost Sharer)

## Title

> Split with anybody, and keep only the friends I choose

---

## User Story

**As** Aiko 👫
**I want to** split a bill with people I may never see again, and add the ones I want with one tap
**So that** Friends holds my friends, and nothing anybody owes is lost

---

## Acceptance Criteria

### Scenario 1 — Nobody is added by saving (R1, R2, C1)

**Given** I split $120 with Ben, a friend, Mira and somebody without a name

**When** I save

**Then** my friends are the same as before; Ben has the friend icon, Mira an add icon, and Person 4 one once the split is saved. The icon stands right after the name, away from the amount.

### Scenario 2 — Add with one tap (R3, R20, C2, C25, C26)

**Given** Mira is not a friend and the name is nowhere else

**When** I tap the add icon, also before saving the split

**Then** Mira is a friend at once, the icon changes in place and a message says so; two quick taps add one friend; when it cannot be saved the add icon stays and a message shows.

### Scenario 3 — Somebody without a name (R4, C3, C27)

**Given** Person 4 on a saved split

**When** I tap the add icon and type "Tom"

**Then** the form showed "Person 4" with all of it selected, so "Tom" replaces it; Tom is a friend and the bill says Tom. "Person 4" itself cannot be saved, and "Enter a name." says so.

### Scenario 4 — A friend's name (R5, C4)

**Given** Ben is a friend

**When** I type "ben " in Edit person

**Then** the person is that friend, and a hint says what to do for somebody else.

### Scenario 5 — A name twice (R6, C5)

**Given** Mira is on the split

**When** I type "mira" for another person

**Then** a message shows, Done and Next are off, and closing keeps the name from before.

### Scenario 6 — One name on two bills (R7, R8, C6–C8)

**Given** a Mira on Lunch and a Mira on Taxi, neither a friend

**When** I look at Friends, then add one of them

**Then** there are two rows, never one sum; I am asked which bills are this Mira's, all ticked, and only the ticked ones join.

### Scenario 7 — A friend has the name (R9, R10, C9–C11)

**Given** a friend Mira, and another Mira on a bill

**When** I tap the add icon

**Then** I am asked whether it is my friend: yes joins the bill, no opens New friend with "Mira" selected, to be changed (C29). Typing a friend's name in New friend offers **Use Aiko**; somebody on the bill already is refused.

### Scenario 8 — A friend added in Friends (R11, C12)

**Given** two bills have a Mira

**When** I add Mira with `+`

**Then** I am asked about those bills and can untick both; Mira is a friend either way.

### Scenario 9 — The same-friend question (R12, C13)

**Given** friends Mira and Mirah, and a Mirah on a bill who is not a friend

**When** Friends asks "Same friend as…?"

**Then** it asks about the two friends only.

### Scenario 10 — From splits (R13–R16, C14–C17)

**Given** open shares of people who are not friends

**When** I open Friends, then **See all, by bill**

**Then** at most three show after my friends, newest bill first, and the page lists all by bill; **Paid back** or **Paid** settles one, with Undo; the totals count everybody; "No friends yet" shows only when nobody is open either; a bill opened from there returns there.

### Scenario 11 — After the update (R17, C18–C20)

**Given** friends called "Person 2" from before

**When** the app starts, or a restore or a sync brings one in

**Then** they leave Friends, every total is the same, and one with info, a loan, a plan or an open part payment stays.

### Scenario 12 — Restart, backup and sync (R18, C21–C23)

**Given** a friend Mira and another Mira on a bill

**When** I restart, export and import, or sync a second phone

**Then** they are the same two people; an older backup imports; an older app on a second phone asks for an update and changes nothing.

---

## Functional Requirements

* [x] A friend is found by name; anybody else belongs to one bill, by the ID of their share.
* [x] `AddFriendCheck` decides what to ask; it reads the stored splits and friends, never the screen.
* [x] An existing share keeps its ID when its person changes.
* [x] The clean-up writes nothing when a total would differ, and can run again.

---

## UI / UX Notes

* **Design / Mockup:** [`40-people-of-a-split.md`](../../../design-system-spec/screens/40-people-of-a-split.md)
* **Requirement:** [REQ-SHC-3](../../product_requirements/sharedcost/REQ-SHC-3.md) · **Technical design:** [TD-SHC-3](../../technical_designs/sharedcost/TD-SHC-3.md)
