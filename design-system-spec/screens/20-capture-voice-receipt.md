# 20 · Voice and receipt capture (draft — REQ-PRD-1)

**Flow:** Quick log · capture
**Purpose:** Speak or scan an expense; always a draft the user confirms.

> Draft from the REQ-PRD-1 pipeline (stage 2); images and annotations follow at stage 4.

## States

| State | Condition | Requirement / case |
|-------|-----------|--------------------|
| Listening | after **Voice**; "Heard and read on this phone only"; **Stop** | R6 |
| Voice draft | amount, category guess, date, note; **Edit**, **Save** | R6, C1 |
| Split offer | heard "split" + n (2…limit) → "Sounds like a split between n people" · **Split it** | R7, C3 |
| Not caught | no amount heard → **Try again**, **Type it**; nothing saved | R6, C2 |
| Mic denied | microphone permission off → **Open settings**, **Type it** | R6 |
| Receipt draft | total and date read; **Keep photo** off by default | R8, C5 |
| Receipt unreadable | total not read → form opens with the date filled | R8 |

## Behaviour

- Audio and heard text are never stored or logged; the photo is discarded after reading unless **Keep
  photo** is on (R6, R8). Amount limit 999,999,999.99 applies to drafts (C25).
- Sheets close before any screen pops; back closes the sheet and returns to Home.
