# User Story

> **Updated by REQ-HOME-4 (2026-12):** shortcuts are pills the user picks and orders; the picker sheet became the Quick access screen. REQ-HOME-3 is replaced where it differs.
>
> **Updated by REQ-UI-7 (2026-12):** a shortcut is a tile with a two-shade icon above its name; the standard order is Reports, Split, Loans, Friends.

> **ID:** US-HOME-4 · **Service:** `app` (Home) · **Screen:** 03 Home
> **Priority:** 🟡 Should · **Status:** ✅ Implemented · **Persona:** any user

## Title

> Reach features quickly

---

## User Story

**As** any user
**I want to** jump straight to key features from Home
**So that** I don't have to dig through More to reach the things I use often

---

## Description

### Background

Reports, Loans, Shared Costs, and Events are all reachable through More, but for users who
use them regularly, that's an extra hop every time. Quick-access tiles on Home, plus the persistent
bottom navigation and raised `Add` button, keep every top-level destination within one tap.

### Scope

**In Scope**

* Quick-access tiles deep-linking to Reports / Loan / Split / Friends; Plans is in the bottom bar.
* Persistent bottom nav (Home active) + raised center `Add` across top-level screens.

**Out of Scope**

* The destination screens themselves — covered by their own feature story sets.

---

## Acceptance Criteria

### Scenario 1 — Shortcuts

**Given** Home
**When** I tap a shortcut
**Then** Reports, Friends, Record a loan, Categories or Search Journal open directly; Split opens a new split and Loans opens its screen ([US-HOME-11](US-HOME-11.md))

### Scenario 2 — Persistent navigation

**Given** any top-level screen
**When** I view it
**Then** the bottom navigation bar and the raised **Add** button are always present

### Scenario 3 — Choose up to four (C22, C23)

**Given** the Quick access screen
**When** I add a fifth shortcut, or remove the last one
**Then** "Up to 4 shortcuts fit on Home" shows and nothing changes; the last one stays

### Scenario 4 — My order is kept (C25)

**Given** I ordered Split, Reports in an earlier version
**When** I update the app
**Then** Home shows Split, Reports

### Scenario 5 — Friends in place of Plans (REQ-HOME-4 R23)

**Given** I had Plans among my shortcuts in an earlier version
**When** I update the app
**Then** Friends is in the same place and opens my friends; back returns to Home

### Scenario 6 — The standard shortcuts (REQ-UI-7 C1, C14)

**Given** I never chose my shortcuts, or a very old version saved them without an order
**When** I open Home
**Then** they stand in the order Reports, Split, Loans, Friends

### Scenario 7 — The new order after an update (REQ-UI-7 C8–C12)

**Given** my shortcuts are still Reports, Loans, Split, Friends from an earlier version
**When** I update the app
**Then** they become Reports, Split, Loans, Friends at the first look; any other choice or order stays, my sections do not move, and Loans put before Split later stays there

### Scenario 8 — One look per service (REQ-UI-7 C1–C5, C15, C16)

**Given** a service is shown on Home, in Quick access, in More, in Shared costs, in Friends or as a split entry
**When** I look for it, in light or dark theme
**Then** it has the same icon in the same two shades, always with its name

---

## Functional Requirements

* [ ] Home renders quick-access tiles for Reports, Loans, Shared Costs, and Friends.
* [ ] Each tile navigates directly to its feature's entry screen.
* [ ] Bottom navigation and the raised `Add` action are rendered on every top-level screen, not
  just Home.

---

## Non-Functional Requirements

* [ ] **Usability** — every MVP feature is reachable within at most two taps from any top-level
  screen.

---

## Business Rules

* None beyond the tile-to-feature mapping above.

---

## UI / UX Notes

* **Design / Mockup:** [`03-home.md`](../../../design-system-spec/screens/03-home.md) → quick-access tiles, bottom nav.

---

## Dependencies

* **Story/Task:** [US-HOME-1](US-HOME-1.md), [US-MORE-1](US-MORE-1.md).

---

## Definition of Done

* [ ] Acceptance criteria met
* [ ] Code reviewed
* [ ] Unit tests completed
* [ ] Screenshot (Roborazzi) test for the quick-access tile row passes
* [ ] Documentation updated
* [ ] Product Owner accepted

---

## Notes

None.
