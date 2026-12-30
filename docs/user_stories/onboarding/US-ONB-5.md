# User Story

> **ID:** US-ONB-5 · **Service:** `feature:onboarding` · **Screen:** 01 Splash
> **Priority:** 🔴 Must · **Status:** ✅ Implemented · **Persona:** any returning user

## Title

> Be routed correctly on every launch

---

## User Story

**As** any returning user
**I want to** be sent to the right place by the splash screen
**So that** I don't have to navigate manually after opening the app

---

## Description

### Background

Splash is a brief, non-interactive branding moment, but it also carries the app's routing logic:
first launch goes to Onboarding, returning users go to PIN Entry (if PIN is on) or Home, and an
unfinished Add-Expense draft takes priority over all of it so nothing is silently lost.

### Scope

**In Scope**

* Android's launch window, and the splash with the mark, its orbit ring and the name.
* Routing decision: first launch vs. returning, PIN on vs. off.
* Draft-restore prompt priority over PIN Entry.

**Out of Scope**

* The PIN entry flow itself — covered by [US-AUTH-4](../auth/US-AUTH-4.md).
* Draft auto-save mechanics — covered by [US-LOG-7](../logging/US-LOG-7.md).

---

## Acceptance Criteria

### Scenario 1 — Splash is brief and non-interactive (REQ-ONB-1 R48, R50, R51, C46)

**Given**

* The app is opened fresh and its data is ready.

**When**

* Splash is shown.

**Then**

* On the plain background the mark moves up into its circle while the name fades in, and the ring around it draws itself once, led by its dot; no still logo comes first. After about 0.6 s the first screen fades in, with nothing to tap.

### Scenario 2 — Routing after splash

**Given**

* Splash dismisses.

**When**

* Routing runs.

**Then**

* First launch → Onboarding; returning user with PIN on → PIN Entry; returning user with PIN off → Home.

### Scenario 3 — Draft restore takes priority

**Given**

* An unfinished Add-Expense draft exists.

**When**

* The app relaunches.

**Then**

* The restore prompt shows before PIN Entry — no authentication is required just to see or discard the restore prompt.

### Scenario 4 — One splash, one background (R33, R50, R52, C28, C47)

**Given**

* The app is opened from its icon, a reminder or a widget.

**When**

* It starts.

**Then**

* The background is the app's own from the launch window to the first screen, without a second mark or a blank frame; when the app was still in memory, its screen shows directly, with no part of the splash.

### Scenario 5 — The splash waits for the data (R51, C51)

**Given**

* The data is not ready.

**When**

* The ring is closed.

**Then**

* The finished splash stays, without a loading sign, until the data is ready.

### Scenario 6 — The launch follows the saved theme (R41, C7, C36)

**Given**

* Dark is saved in the app and the phone is in light mode.

**When**

* The app is opened again.

**Then**

* It is dark from the first frame on Android 12 or later, and from the app's first frame on older versions; with reduce-motion on, nothing moves.

### Scenario 7 — Everything fits (R48, R49, C48)

**Given**

* A small phone, a short window or large text.

**When**

* The splash shows.

**Then**

* Circle, ring, dot and name are whole and one group a little above the middle; the mark is 96dp and gets smaller only when the picture does.

### Scenario 8 — Fading to the first screen (R53, R54, C49, C50)

**Given**

* The splash is finished and the data is ready.

**When**

* The first screen fades in.

**Then**

* Taps during the fade do nothing; with a PIN only the lock screen is there; with reduce-motion on, the finished splash shows at once and there is no fade.

---

## Functional Requirements

* [ ] Splash has no tap targets and hides ready data for about 0.8 s on a cold start, fade included, and not at all when the app was in memory.
* [ ] Routing branches correctly on (first launch) × (PIN on/off).
* [ ] A pending draft's restore prompt always appears before any PIN gate.

---

## Non-Functional Requirements

* [ ] **Performance** — routing decision resolves within the splash duration; no visible delay/flicker after dismiss.
* [ ] **Security** — the draft-restore prompt exposes no financial data beyond what the user typed themselves (no auth bypass risk, since it's the user's own unsaved input).

---

## Business Rules

* Draft restore is offered without authentication because it is pre-save, user-authored input — not stored financial history.
* PIN gate only applies to *stored* data access, never to viewing/discarding an unsaved draft.

---

## UI / UX Notes

* **Design / Mockup:** [`01-splash.md`](../../../design-system-spec/screens/01-splash.md).
* **User Flow:** Splash → (draft prompt) → PIN Entry → Home, or Splash → Onboarding (first launch).

---

## Dependencies

* **Story/Task:** [US-ONB-1](US-ONB-1.md) (Onboarding), [US-AUTH-4](../auth/US-AUTH-4.md) (PIN Entry), [US-LOG-7](../logging/US-LOG-7.md) (draft auto-save).

---

## Definition of Done

* [ ] Acceptance criteria met
* [ ] Code reviewed
* [ ] Unit tests completed
* [ ] Documentation updated
* [ ] Product Owner accepted

---

## Notes

Routing order is: draft prompt (if any) → PIN gate (if on) → Home/Onboarding. Skipping or
mis-ordering this sequence either loses user data or weakens the PIN gate — both are regressions.
