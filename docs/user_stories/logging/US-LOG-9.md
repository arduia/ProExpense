# User Story

> **Removed (2026-12):** voice entry, receipt scan, the On-device AI model and the home-screen widget were taken out of
> the app to cut its size. Nothing below is in the app; it is kept as the record of what was built.

## Title

> Log an expense by voice, on the phone only

---

## User Story

**As a** user with my hands full
**I want to** say what I spent and check a draft
**So that** logging takes one sentence, and nothing I say leaves the phone

---

## Description

### Background

REQ-PRD-1 (R2, R6, R7; cases C1, C2, C3, C24, C25) adds **Voice** to Home's capture row (spec 03) and
the widget (spec 21). Speech is recognised by the downloaded On-device AI model (US-LOG-11); the heard
text is turned into a draft by a rule-based parser. Spec 20 holds the states and annotations.

### Scope

**In Scope**

* Listening, draft, split offer, not caught and microphone-off states
* English speech (the language of the first model); amount words and digits, "yesterday", "split <n>"

**Out of Scope**

* Other languages (a later model)
* Income by voice

---

## Acceptance Criteria

### Scenario 1 — Draft from speech (C1)

**Given** the model is ready
**When** I tap **Voice** and say "lunch twelve with Sam"
**Then** a draft shows $12.00, Food, Today and the note "with Sam"; **Save** creates one expense and **Edit** opens Add expense with these values

### Scenario 2 — No amount heard (C2)

**Given** I am listening
**When** I say "uh lunch with" or stay silent
**Then** "Didn't catch an amount" shows with **Try again** and **Type it**, and nothing is saved

### Scenario 3 — Split offer (C3, R7)

**Given** the heard text has "split" and a number of people from 2 to 20 (US-SHC-3)
**When** the draft shows
**Then** it offers "Sounds like a split between <n> people" with **Split it**, which opens the split form with the total and the people count filled

### Scenario 4 — Yesterday

**Given** I say "taxi eight fifty yesterday"
**When** the draft shows
**Then** the amount is $8.50 and the date is yesterday

### Scenario 5 — Over the amount limit (C25)

**Given** the heard amount is above 999,999,999.99
**When** the draft would show
**Then** it is refused as "Didn't catch an amount" and nothing is saved

### Scenario 6 — Microphone off

**Given** the microphone permission is denied
**When** I tap **Voice**
**Then** "Microphone is off for Pro Expense" shows with **Open settings** and **Type it**

### Scenario 7 — Private (R2, C24)

**Given** airplane mode
**When** I use Voice
**Then** it works; no audio or heard text is stored, logged or sent

---

## Functional Requirements

- [ ] Parser turns English number words and digits into cents; refuses amounts above the limit
- [ ] Category guess from keywords (food, transport, groceries, …); otherwise the default category
- [ ] Listening stops on **Stop**, on a final result or after 8 seconds of silence
