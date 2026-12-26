# 19 · On-device AI (REQ-PRD-1 phase B)

> **Removed (2026-12):** voice entry, receipt scan, the On-device AI model and the home-screen widget were taken out of
> the app to cut its size. Nothing below is in the app; it is kept as the record of what was built.

**Flow:** More · On this phone
**Purpose:** Download, update and remove the model Voice and Scan need; everything then runs on the phone.

> Images: `prd/ai-<state>-light|dark.png`; stress `prd/ai-<state>-font130|font200|compact|landscape|long.png`;
> annotated `prd/ai-downloading-annotated.png`, `prd/ai-update-annotated.png`, `prd/ai-ready-annotated.png`.

![Downloading, annotated](../screenshots/screens/prd/ai-downloading-annotated.png)

## States

| State | Condition | Requirement / case |
|-------|-----------|--------------------|
| Not downloaded | model absent; size shown; **Download · size** | R25, R26, C28 |
| Downloading | progress "x of y MB"; **Cancel download**; leaving the screen keeps it going | R26, C29 |
| Waiting for Wi-Fi | Wi-Fi only on and phone on mobile data | R26, C30 |
| Ready | version and size; **Check for update**, **Remove model** | R26, R28 |
| Update available | after **Check for update**; size and what changed; current version keeps working | R27, C32 |
| Download stopped | connection lost; partial file deleted; **Try again** | R28, C31 |
| Not available | phone cannot run the model; Voice and Scan stay hidden | R9 |

## Behaviour

- The only network use in REQ-PRD-1: the download or update the user starts; no background check, no
  data about the user sent, checksum verified before Voice and Scan turn on (R2, R27, C33).
- Remove frees the space and returns Home to **Turn on Voice & Scan** (R28, C34).
- Back → the origin (More, or Home when opened from the Turn on button).

## Annotations

| # | Component | Edge case / concern | What happens | Requirement |
|---|-----------|---------------------|--------------|-------------|
| ❷ | Download | tap on mobile data with Wi-Fi only on | the job is queued with an unmetered-network constraint; status "Waiting for Wi-Fi"; nothing turns on; it starts by itself on Wi-Fi | R26, C30 |
| ❸ | Progress | user leaves the screen, app goes to background | download runs as background work and survives the screen; **Cancel download** stops it and deletes the partial files | R26, C29, R28 |
| ❹ | Status | files downloaded | each file's SHA-256 is checked against the catalog before the model counts as installed; a mismatch or lost connection → "Download stopped at x of y MB", partial files deleted, **Try again** | R26, R28, C31 |
| ❺ | Check for update | app open for days | the only update check is the tap; an update downloads beside the installed version, which keeps working until the new one is verified, then the old files are removed | R27, C32, C33 |
| ❻ | Remove model | accidental tap | a confirm dialog states the size freed; after removal Home shows **Turn on Voice & Scan**; entries are untouched | R28, C34 |

- 200% text and landscape: the screen scrolls; buttons stay full width (stress renders).
- The catalog that names the files ships in the app; until it is filled the phone counts as unsupported (TD D19).
