# REQ-MORE-1 — More: switches first, tool grid, preferences, and its sub-screens

> **Service:** `app` (More) · **Screens:** 13 More (hub, Currency, Language, Theme, Google Drive, Import picked, Clear data) · **Priority:** 🔴 Must
> **Status:** 📝 Draft — derived from the stable canvas design (2026-12-05); awaiting review
> **Builds on:** US-MORE-1…4, REQ-NOTIF-1/2 (Notifications toggle), US-AUTH-1/6 (PIN), US-SYNC-1…7, US-IE-1/2
> **Amended by REQ-UI-6:** a saved monthly budget is changed in two steps (Q4).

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
| R13 | Clear data: a confirmation screen listing what is removed (records, categories, events, loans, splits), stating it cannot be undone, offering **Export a backup** first, **Delete all data** (destructive) and **Cancel** (US-MORE-4). |
| R14 | Every sub-screen has a back affordance returning to More with the hub's scroll position kept. |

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
| C10 | Clear data → Cancel | Nothing deleted | R13 |
| C11 | Clear data → Delete all data | Everything removed; app returns to first-run routing | R13 |
| C12 | Back from Reports | Returns to More at the same scroll position | R6, R14 |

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
