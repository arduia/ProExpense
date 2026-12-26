# User Story

> **Removed (2026-12):** voice entry, receipt scan, the On-device AI model and the home-screen widget were taken out of
> the app to cut its size. Nothing below is in the app; it is kept as the record of what was built.

> **Updated by REQ-HOME-4 (2026-12):** the capture row is the section **Add by voice or photo** with two rows.

## Title

> Start Voice or Scan from Home or the home-screen widget

---

## User Story

**As a** user who logs on the go
**I want to** reach Voice and Scan with one tap from Home or the widget
**So that** capture starts in a second without showing my money on the home screen

---

## Description

### Background

REQ-PRD-1 (R9, R9a, R10, R24, R25; cases C4, C4a, C19, C28) — spec 03 capture row and spec 21 widget.

---

## Acceptance Criteria

### Scenario 1 — Capture row (C4a, R9a)

**Given** the model is ready
**When** Home shows
**Then** **Add by voice or photo** has the rows **Say an expense** and **Scan a receipt**; the whole row can be tapped

### Scenario 2 — Turn on (C28, R25)

**Given** the model is not downloaded on a supported phone
**When** Home shows
**Then** one **Turn on Voice & Scan** row opens the On-device AI screen; back returns to Home

### Scenario 3 — Not supported (C4, R9)

**Given** the phone cannot run the model
**When** Home shows
**Then** the section is not shown; the bottom-bar Add still works

### Scenario 4 — Widget (R10, C19)

**Given** the model is ready
**When** I add the widget
**Then** it shows only **Voice** and **Scan** and "No amounts shown"; both open the app, which asks for the PIN first when PIN is on, then starts that capture

### Scenario 5 — Locked (R24)

**Given** the PIN lock is showing
**When** a capture was started from the widget
**Then** no capture sheet or On-device AI screen draws over the lock; capture starts after unlock
