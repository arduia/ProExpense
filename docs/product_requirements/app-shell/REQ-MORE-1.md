# REQ-MORE-1 — More: switches first, tool grid, preferences, and its sub-screens

> **Service:** `app` (More) · **Screens:** 13 More (hub, Currency, Language, Theme, Google Drive, Import picked, Clear data) · **Priority:** 🔴 Must
> **Status:** 📝 Draft — derived from the stable canvas design (2026-12-05); awaiting review
> **Builds on:** US-MORE-1…4, REQ-NOTIF-1/2 (Notifications toggle), US-AUTH-1/6 (PIN), US-SYNC-1…7, US-IE-1/2
> **Amendment G1 (✅ Implemented — option A, stage 1):** settings are separated into named groups (R15–R18); it replaces the order in R1
> **Amended by REQ-UI-6:** a saved monthly budget is changed in two steps (Q4).
> **Amended by REQ-UI-7:** tools and settings rows have two-shade icons; settings icons have no background.

## Summary

More becomes a three-part hub: **switches** (PIN lock, Google Drive sync, Notifications — all off by
default), a **tool grid** (Reports, Loans, Shared costs, Events, Categories, Import and export)
and **preferences** (Currency, Monthly budget, Language, Theme). A privacy line states that data stays
on the device unless sync is turned on. Each preference and tool opens a focused sub-screen.

## Scope

**In scope**
- Hub layout, copy and row/tile behaviour; the privacy line.
- Switch rows: PIN lock (opens PIN setup/verify), Google Drive sync (opens the Sync screen, not a bare
  switch), Notifications (REQ-NOTIF-1 toggle).
- Tool tiles and their destinations; preference rows showing the current value.
- Sub-screens: Currency, Language, Theme, Google Drive, Import (file picked), Clear data.

**Out of scope**
- Sync engine behaviour (US-SYNC-1…7), PIN internals (REQ-AUTH-1), notification delivery (REQ-NOTIF-1/2).
- New languages beyond those in the picker; per-entry multi-currency (US-CUR-4 is separate).

## Current behaviour

- Feature links plus a settings list with toggles for biometric, stay-unlocked and notifications (US-MORE-1, REQ-NOTIF-1 R3).
- Monthly budget, theme and language exist as separate rows (US-MORE-2/3); Clear data is a selective wipe (US-MORE-4).

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | The hub shall list, top to bottom: the privacy line ("Your data stays on this device unless you turn sync on."), the three switch rows, the Tools grid, then Preferences. |
| R2 | The PIN lock, Google Drive sync and Notifications rows shall each be off on first use; each row's whole width is its touch target and rows share one height (REQ-NOTIF-1 R3/C20). |
| R3 | PIN lock: turning on opens PIN setup (REQ-AUTH-1); turning off requires the current PIN first. The row subtitle reads "Ask for a PIN when opening". |
| R4 | Google Drive sync: the row shows "Not connected" or the connected state and opens the Sync screen; it never silently starts syncing. |
| R5 | Notifications: behaviour per REQ-NOTIF-1; the row subtitle shall not promise reminders the product does not send *(Q1)*. |
| R6 | Tool tiles open: Reports, Loans, Shared costs, Events, Categories, Import and export; back from each returns to More. |
| R7 | Preference rows show the current value (Currency "USD", Monthly budget "Off" or the amount, Language "English", Theme "System", Tax on expenses "Off", the usual percent or "Choose category", [REQ-LOG-2](../logging/REQ-LOG-2.md) R2) and open their screens. *(REQ-MORE-4)* Week starts on ("Monday") and Month starts on ("Day 1") follow Monthly budget; each opens a sheet. |
| R8 | Currency screen: searchable list, current currency checked, Save disabled until the selection changes; copy states it is the home currency applied to all entries. Saving changes the display currency only — stored amounts are not converted *(Q2)*. |
| R9 | Language screen lists the available languages with native name and English name; Save applies the language to all screens without altering data. |
| R10 | Theme screen offers Light, Dark, System (each with its description); System follows the phone; Save applies immediately and persists. |
| R11 | Google Drive screen: states the opt-in and privacy model, and shows account email, last-sync time ("Never synced yet" before the first sync), **Sync now** and **Disconnect** (US-SYNC-1/6). *Changed by [REQ-SYNC-2](../sync/REQ-SYNC-2.md): the screen is "Google Drive", with profile and records.* |
| R12 | Import screen: after a file is chosen show its name and "N records found" and the action "Import N records"; the file is read on-device only; **Choose another file** replaces the selection (US-IE-2). |
| R13 | *Replaced by [REQ-MORE-5](REQ-MORE-5.md):* Clear data removes nothing before the data was saved and checked in another place. |
| R14 | Every sub-screen has a back affordance returning to More with the hub's scroll position kept. |
| R15 | **(G1)** The hub shall list, top to bottom: the privacy line, Tools, then the settings in six named groups, each a card under its own heading: **Money** (Currency, Monthly budget, Default category, Tax on expenses), **General** (Language, Theme, Week starts on, Month starts on), **Alerts** (Notifications, Reminders), **Security** (PIN authentication and, while the PIN is on, Biometric unlock, Stay unlocked while switching apps, Lock now), **Your data** (Cloud sync, Backup, Clear data), **About** (App version). |
| R16 | **(G1)** Every row keeps its label, value, switch and destination; only its place changes. The separate card of switches above Tools is removed: each switch sits in its group. |
| R17 | **(G1)** A row that appears on a condition appears in its group: "Reminders are blocked" under Reminders, the security rows under PIN authentication, Cloud sync when it is available. A group without rows shows no heading. |
| R18 | **(G1)** Group headings shall be announced as headings by a screen reader and wrap, never cut, at 200 % font scale. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | First launch | All three switches off, Monthly budget "Off" | R2, R7 |
| C2 | Tap the "PIN lock" label | PIN setup opens (not only the switch) | R2, R3 |
| C3 | Disable PIN lock | Current PIN requested first | R3 |
| C4 | Open Sync, not signed in | "Not connected"; Connect available; no network call before the user acts | R4, R11 |
| C5 | Pick a currency, Save | Currency row shows it; amounts unchanged | R8 |
| C6 | Open Currency, change nothing | Save disabled | R8 |
| C7 | Choose Dark, Save | App switches to dark immediately; survives restart | R10 |
| C8 | Pick a backup with 42 records | "42 records found" + "Import 42 records" | R12 |
| C9 | Pick an unreadable file | Error message; Import stays disabled; nothing changed | R12 |
| C10 | Clear data → Keep my data | Nothing removed ([REQ-MORE-5](REQ-MORE-5.md)) | R13 |
| C11 | Clear data → Start over, after a checked backup | Everything removed; the app opens as on first launch ([REQ-MORE-5](REQ-MORE-5.md) C2) | R13 |
| C12 | Back from Reports | Returns to More at the same scroll position | R6, R14 |
| C13 | **(G1)** Open More with the PIN off | Six headings in the R15 order; Security holds only PIN authentication | R15, R17 |
| C14 | **(G1)** Turn the PIN on | Biometric unlock, Stay unlocked and Lock now appear under PIN authentication, nothing else moves group | R15, R17 |
| C15 | **(G1)** Reminders on, phone blocks them | The blocked row is directly under Reminders in Alerts | R17 |
| C16 | **(G1)** Every row before and after the change | Same set of rows, each once, same destination | R16 |
| C17 | **(G1)** Open Backup, go back | More at the same scroll position | R14, R16 |

## Required verification (G1)

- Unit test: every setting belongs to exactly one group, in order (C13–C16). Compose tests: C14, C15, C17.
- Roborazzi: hub from top to bottom, PIN off and on, light and dark, 200 % font. `compose-product-auditor` pass.
- Wording: six headings reviewed in English, Thai and Burmese. Story update: US-MORE-1.

## Added states (design review round 2)

| ID | Requirement |
|---|---|
| A1 | While Google Drive sync runs the main action is disabled and reads **Syncing…**; the user can leave the screen and logging is never blocked. |
| A2 | A failed sync says what happened in plain words, that records on this phone are safe, keeps **Last synced** visible, and offers **Try again** and **Disconnect**; it never alters local records. |

## Open questions

- **Q1 Notifications copy.** The design reads "Reminders and alerts" but US-LOAN-2 and REQ-NOTIF-1 allow no local reminders in MVP. Proposed default: "Messages from Pro Expense".
- **Q2 Currency change semantics.** Proposed: changes the home currency label for new entries and display; existing entries keep their stored currency and conversion.
- **Q3 Language list.** Canvas shows English, Burmese, Thai. Proposed: ship only languages with complete translations; the picker lists exactly those.
- **Q4 Monthly budget screen.** Not drawn on the canvas. Proposed: reuse the amount-entry pattern; needs its own design before implementation.
