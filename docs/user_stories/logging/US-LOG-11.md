# User Story

> **Removed (2026-12):** voice entry, receipt scan, the On-device AI model and the home-screen widget were taken out of
> the app to cut its size. Nothing below is in the app; it is kept as the record of what was built.

## Title

> Download the On-device AI model myself

---

## User Story

**As a** privacy-minded user
**I want to** choose when to download the model that Voice and Scan need, update it on request and remove it
**So that** the app makes no network call I did not start, and the features run on my phone

---

## Description

### Background

REQ-PRD-1 (R2, R9, R25–R28; cases C28–C34) adds More · **On-device AI** (spec 19). The model is two
files (speech model and receipt-reading data) published as public, versioned release assets of the
project, each checked against a SHA-256 pinned in the app before Voice and Scan turn on.

### Scope

**In Scope**

* Not downloaded, Downloading, Waiting for Wi-Fi, Ready, Update available, Download stopped, Not available
* Download on Wi-Fi only (on by default), Cancel, Check for update, Remove model

---

## Acceptance Criteria

### Scenario 1 — Not downloaded (C28)

**Given** a fresh install on a supported phone
**When** Home shows
**Then** one **Turn on Voice & Scan** button shows the download size; no Voice or Scan buttons; the widget is not offered

### Scenario 2 — Download (C29)

**Given** the On-device AI screen
**When** I tap **Download**
**Then** progress shows, continues when I leave the screen, and Voice and Scan turn on only after every file's checksum matches

### Scenario 3 — Wi-Fi only (C30)

**Given** Download on Wi-Fi only is on and the phone is on mobile data
**When** I tap **Download**
**Then** it waits for Wi-Fi; nothing is turned on

### Scenario 4 — Stopped (C31)

**Given** a download in progress
**When** the connection is lost, the checksum does not match, or I cancel
**Then** "Download stopped" (or Not downloaded after cancel) shows, the partial files are deleted and Voice and Scan stay as they were

### Scenario 5 — Update on request (C32, C33)

**Given** the model is ready
**When** I tap **Check for update** and a newer version exists
**Then** its size and what changed show; the installed version keeps working until the update has downloaded and matched; no update check ever runs unless I tap

### Scenario 6 — Remove (C34)

**Given** the model is ready
**When** I tap **Remove model** and confirm
**Then** the files are deleted, Home shows **Turn on Voice & Scan** and my entries are unchanged

### Scenario 7 — Not available (R9, C4)

**Given** a phone that cannot run the model, or an app language without a model
**When** Home shows
**Then** no capture row, no widget, and the screen explains why
