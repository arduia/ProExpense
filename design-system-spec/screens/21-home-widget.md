# 21 · Home-screen widget (REQ-PRD-1 phase B)

> **Removed (2026-12):** voice entry, receipt scan, the On-device AI model and the home-screen widget were taken out of
> the app to cut its size. Nothing below is in the app; it is kept as the record of what was built.

**Flow:** Capture from outside the app
**Purpose:** One tap to Voice or Scan, without showing any money data.

> Images: `prd/widget-light|dark.png`, stress variants, `prd/widget-annotated.png`.

![Widget, annotated](../screenshots/screens/prd/widget-annotated.png)

| State | Condition | Requirement / case |
|-------|-----------|--------------------|
| Ready | model downloaded → **Voice** and **Scan**, "No amounts shown" | R10, R25 |
| Not offered | model absent or phone cannot run it | R9, R25, C28 |

- Never shows amounts or names; both buttons open the app, which asks for the PIN first when PIN is on
  (R10, R24, C19).

## Annotations

| # | Component | Edge case / concern | What happens | Requirement |
|---|-----------|---------------------|--------------|-------------|
| ⓬ | Widget | model removed while the widget is placed; PIN on; large text | the widget is offered only while the model is ready (component enabled/disabled); a placed widget whose model was removed opens the On-device AI screen instead of capture; taps open the app, the PIN lock shows first, then the capture starts; at large text the header drops "No amounts shown" to its own line and buttons keep one line | R9, R10, R24, R25, C19 |
