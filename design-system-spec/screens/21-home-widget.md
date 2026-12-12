# 21 · Home-screen widget (draft — REQ-PRD-1)

**Flow:** Capture from outside the app
**Purpose:** One tap to Voice or Scan, without showing any money data.

> Draft from the REQ-PRD-1 pipeline (stage 2); images and annotations follow at stage 4.

| State | Condition | Requirement / case |
|-------|-----------|--------------------|
| Ready | model downloaded → **Voice** and **Scan**, "No amounts shown" | R10, R25 |
| Not offered | model absent or phone cannot run it | R9, R25, C28 |

- Never shows amounts or names; both buttons open the app, which asks for the PIN first when PIN is on
  (R10, R24, C19).
