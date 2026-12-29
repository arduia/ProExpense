# User Story

> **ID:** US-ONB-1 · **Service:** `feature:onboarding` · **Screen:** 01 Splash · 02 Onboarding
> **Priority:** 🔴 Must · **Status:** ✅ Implemented · **Persona:** any first-time user

## Title

> Discover what the app does (swipeable intro)

---

## User Story

**As a** first-time user
**I want to** see a short swipeable intro to the app's features
**So that** I understand the value before committing to setup

---

## Description

### Background

A cold-open straight into setup forms gives a new user no sense of what the app actually does.
The intro carousel sets expectations — quick logging, shared costs, event budgets, the journal —
before asking for any input, without forcing a use-case choice that would add friction.

### Scope

**In Scope**

* Splash → Onboarding carousel transition.
* Slides: Welcome → Quick Log → Money with friends → Event Budget → Reports → Journal.
* Page-dot progress indicator, `Back`/`Next` navigation.
* A theme switch and a language button on every slide (REQ-ONB-1 A4, Scenarios 5–8).
* What the slides say and show: the lifetime-free line, the month calendar, real-looking samples (Scenarios 9–11).

**Out of Scope**

* Leaving the intro early — covered by [US-ONB-2](US-ONB-2.md).
* Profile/currency setup that follows — covered by [US-ONB-3](US-ONB-3.md), [US-ONB-4](US-ONB-4.md).
* Launch routing logic — covered by [US-ONB-5](US-ONB-5.md).

---

## Acceptance Criteria

### Scenario 1 — Carousel shows on first launch

**Given**

* It is the first launch.

**When**

* Splash dismisses.

**Then**

* A horizontally swipeable carousel opens showing Welcome → Quick Log → Money with friends → Event Budget → Reports → Journal, in that order.

### Scenario 2 — Swiping tracks progress

**Given**

* I am on the carousel.

**When**

* I swipe between slides.

**Then**

* The page-dot indicator tracks my position and the active dot widens.

### Scenario 3 — No use-case selection forced

**Given**

* I am onboarding.

**When**

* I view any slide.

**Then**

* Features are presented for awareness only — no use-case selection is offered or required.

### Scenario 4 — Back/Next affordances

**Given**

* I am past the first slide.

**When**

* I view the navigation row.

**Then**

* `Back` is shown from slide 2 onward and `Next` is hidden on the last slide.

### Scenario 5 — Theme switch and language button on every slide (REQ-ONB-1 R25, R26, R31, C12, C18)

**Given**

* It is the first launch and the user has not touched either control.

**When**

* Any slide shows.

**Then**

* The language button with the full name of the language is at the top left and the switch with System, Light and Dark at the top right; System is selected.
* With no tap the intro stays English and follows the phone's light or dark mode.

### Scenario 6 — Theme applies at once (R18, R20, R25, C14, C21)

**Given**

* The user is on any slide.

**When**

* The user taps the moon.

**Then**

* The intro turns dark on the same slide, the moon is selected and nothing opens; More › Theme shows Dark afterwards.

### Scenario 7 — Language keeps the place (R19, R20, R26, C13, C15, C22, C23, C39)

**Given**

* The user is on slide 4 and opened the language popup, which lists the languages only.

**When**

* The user picks ไทย.

**Then**

* The popup closes and slide 4 returns in Thai, without the splash or slide 1 in between; the choice is saved in the same store as More › Language; a profile name or currency already entered is kept.

### Scenario 8 — Back closes the popup first; many languages scroll (R22, R23, C16, C20, C24)

**Given**

* The language popup is open.

**When**

* The user presses system back, or the list has more languages than fit.

**Then**

* The popup closes and the slide is unchanged (a second back moves to the previous slide); with many languages the list scrolls inside the popup.

### Scenario 9 — Core features are lifetime free (R28, C26)

**Given**

* The user opens the app for the first time.

**When**

* The Welcome slide shows.

**Then**

* "Core features are lifetime free. No ads." is below its text, in the chosen language, and can be reached at every text size.

### Scenario 10 — The Reports slide shows a month calendar (R29, R30, C27)

**Given**

* The user is on the Reports slide.

**When**

* It shows, in light or dark.

**Then**

* A sample month as a calendar in the four colours of the Reports screen, its total above, and "See where the month went, day by day."

### Scenario 11 — Slides stay in place and their samples add up (R34, R35, C30, C31)

**Given**

* The user goes through all six slides.

**When**

* The slide changes.

**Then**

* Picture and title stay at the same height whatever the length of the text.
* The amounts on Event Budget and Journal add up to the totals shown.

### Scenario 12 — The free core features are listed by name (R42–R45, C40–C43)

**Given**

* The Welcome slide shows.

**When**

* The user looks at the card below its text.

**Then**

* Quick Log, Journal, Budgets and events, Splits and loans, Reports, PIN and backup are listed in this order under "Core features are lifetime free. No ads.".
* Tapping the card does nothing.
* Every name can be read in full on a small phone, with large text, in Thai and in Burmese.

---

## Functional Requirements

* [ ] First launch routes from Splash into the Onboarding carousel (never returning users).
* [ ] Carousel order is fixed: Welcome, Quick Log, Money with friends, Event Budget, Reports, Journal.
* [ ] Page-dot indicator reflects current slide with a widened active dot.
* [ ] `Back` hidden on slide 1; `Next` hidden on the last slide.

---

## Non-Functional Requirements

* [ ] **Accessibility** — swipe gesture has an equivalent tap target (`Next`/`Back`) for users who can't swipe.
* [ ] **Performance** — slide transition is smooth (no dropped frames) on a swipe or tap.

---

## Business Rules

* Onboarding never asks the user to pick a single use case — it is descriptive, not configurational.
* The carousel always runs in the same fixed slide order.

---

## UI / UX Notes

* **Design / Mockup:** [`02-onboarding.md`](../../../design-system-spec/screens/02-onboarding.md).
* **User Flow:** Splash → Onboarding carousel → Profile Setup ([US-ONB-3](US-ONB-3.md)).
* **Empty States:** none — content is static per slide.

---

## Dependencies

* **Story/Task:** [US-ONB-2](US-ONB-2.md) (leaving the intro), [US-ONB-5](US-ONB-5.md) (launch routing).

---

## Definition of Done

* [ ] Acceptance criteria met
* [ ] Code reviewed
* [ ] Unit tests completed
* [ ] Screenshot (Roborazzi) test for each slide passes
* [ ] Documentation updated
* [ ] Product Owner accepted

---

## Notes

Onboarding is shown once per fresh install; returning users skip straight to PIN Entry or Home (see [US-ONB-5](US-ONB-5.md)).
