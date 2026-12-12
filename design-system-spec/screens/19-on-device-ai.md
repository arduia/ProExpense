# 19 · On-device AI (draft — REQ-PRD-1)

**Flow:** More · On this phone
**Purpose:** Download, update and remove the model Voice and Scan need; everything then runs on the phone.

> Draft from the REQ-PRD-1 pipeline (stage 2); images and annotations follow at stage 4.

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
