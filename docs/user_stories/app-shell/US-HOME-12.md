# User Story

## Arrange Home my way

> **Priority:** 🟡 Should · **Status:** ✅ Implemented · **Persona:** any persona · **Requirement:** REQ-HOME-4

---

## User Story

**As a** person who opens Home many times a day
**I want to** choose which sections Home shows and in what order
**So that** what I use most is where I look first

---

## Description

### Background

Home works with no setup. The link at its end, or holding a shortcut, opens Customize Home.

### Scope

**In Scope**

* Order and visibility of the four sections, what the main card opens on, shortcuts, reset

**Out of Scope**

* Syncing or exporting the layout

---

## Acceptance Criteria

### Scenario 1 — Reorder (C20)

**Given** Customize Home
**When** I drag Today above Quick access and restart the app
**Then** Home shows Today first

### Scenario 2 — Hide

**Given** Customize Home
**When** I tap a section's check
**Then** it moves to Hidden and leaves Home; its plus brings it back

### Scenario 3 — Everything hidden

**Given** all four sections are hidden
**When** I look at the list
**Then** it says "Only the main card shows"

### Scenario 4 — Back to the same place (C33)

**Given** I scrolled down Home and held a shortcut
**When** I go back from Customize Home
**Then** Home is at the same place with the new order

### Scenario 5 — Reset (C24)

**Given** a changed Home
**When** I tap **Reset to the standard Home** and confirm
**Then** the standard order, sections, shortcuts and My month are back, with This week above Today and the shortcuts Reports, Split, Loans, Friends (REQ-UI-7 C13); entries are untouched

### Scenario 6 — Without dragging

**Given** TalkBack is on
**When** I open a row's actions
**Then** I can move it up, down or to the top

### Scenario 7 — The new standard order after an update (REQ-UI-6 C6–C9)

**Given** I used Home before This week moved above Today
**When** I update the app
**Then** Home takes the new order when mine was still the standard one, with hidden sections still hidden; an order I arranged stays, and Today put back above This week later stays there

### Scenario 8 — What the main card opens on (REQ-UI-6 C3–C5)

**Given** a trip is running
**When** I open Home
**Then** the card shows My month, unless I chose Current plan in Customize Home; a saved Automatic counts as My month

### Scenario 9 — A section that was removed

**Given** my saved Home names the removed voice and photo section
**When** I update the app
**Then** only that section is gone; the others keep their order and stay on or hidden as I left them

---

## Functional Requirements

* [x] Every change is saved at once; dropping a row outside the list, or leaving while dragging, keeps the old order.
* [x] A section or shortcut name this version does not know is ignored, and a missing one gets its standard place.

---

## UI / UX Notes

* **Design / Mockup:** [`27-home-for-each-person.md`](../../../design-system-spec/screens/27-home-for-each-person.md)
