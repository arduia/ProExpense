# 20 · Voice and receipt capture (REQ-PRD-1 phase B)

> **Removed (2026-12):** voice entry, receipt scan, the On-device AI model and the home-screen widget were taken out of
> the app to cut its size. Nothing below is in the app; it is kept as the record of what was built.

**Flow:** Quick log · capture
**Purpose:** Speak or scan an expense; always a draft the user confirms.

> Images: `prd/voice-*` and `prd/receipt-*` light/dark with stress variants; annotated `prd/voice-draft-annotated.png`,
> `prd/voice-split-annotated.png`, `prd/receipt-draft-annotated.png`, `prd/receipt-unreadable-annotated.png`.

![Voice draft, annotated](../screenshots/screens/prd/voice-draft-annotated.png)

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

## Annotations

| # | Component | Edge case / concern | What happens | Requirement |
|---|-----------|---------------------|--------------|-------------|
| ❼ | Listening → draft | first use, silence, privacy | first **Voice** tap asks for the microphone; denied → "Microphone is off"; listening ends on **Stop**, a final result or 8 s without speech; the heard text lives only in the sheet's memory and is never stored or logged | R6, R2 |
| ❽ | Save / Edit | amount over the limit; Save failure | over 999,999,999.99 → "Didn't catch an amount"; **Save** creates one expense with the draft values (toast); **Edit** opens Add expense prefilled; a failed save keeps the sheet with an error | R6, C1, C25 |
| ❾ | Split offer | "split one", "split fifty" | offered only for 2–20 people (US-SHC-3); **Split it** opens the split form with the total and people count; **Save as mine** saves the whole amount as an expense | R7, C3 |
| ❿ | Keep photo | Android 9 and below; camera cancelled | off by default; on Android 10+ the photo is saved to Pictures/Pro Expense on Save; below Android 10 the switch is hidden; a cancelled camera returns Home with nothing saved; the temporary photo is always deleted from the app cache | R8, C5 |
| ⓫ | Unreadable total | no TOTAL line found | "Couldn't read the total" with the date found (else today); **Type the amount** opens Add expense with that date; **Scan again** reopens the camera | R8, C6 |

- At 200% text the sheet content scrolls and the two buttons stay on one row (stress renders).
