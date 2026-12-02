# Audit — Stage 1: Requirement refinement

> Run: refactor/v2-refinement · Requirement: REQ-HOME-1 · Audit setting: all (default)

## 1. Request → interpretation

- **Original request:** "make the notification list screen navigation from notification icon"
- **Understood as:** tapping the Home header bell opens a Notifications list screen; back returns to Home.
- **Classification:** new capability (the bell exists but is inert; the screen does not exist)

## 2. Where it lives

Service `app` (Home). Related: US-HOME-1 (header), US-DEBT-2 (no reminders in MVP). New requirement
`REQ-HOME-1` in `docs/product_requirements/app-shell/`.

## 3. Change summary versus today

| Kind | Behaviour |
|------|-----------|
| Added | Notifications screen (title, back, list rows, empty state); bell → screen navigation |
| Changed | Bell's `onNotificationsClick` goes from a no-op default to a real destination |
| Removed | — |
| Unchanged but affected | Home header layout and bell touch target; back-stack behaviour from Home |

## 4. The business requirement

Full text: `docs/product_requirements/app-shell/REQ-HOME-1.md`.

- **R1** Bell opens Notifications. **R2** Back returns to Home with state intact. **R3** Title and
  labelled back control. **R4** Empty state "No notifications yet". **R5** Scrolling list of rows
  (title, optional body, timestamp). **R6** No network, no data collection.
- **Cases:** C1 bell → screen · C2 back → Home intact · C3 empty · C4 populated, newest first ·
  C5 offline identical · C6 screen-reader labels.
- **Required verification:** ViewModel/unit tests for empty, populated and navigation; Roborazzi per
  state; `@Preview` per state; `compose-product-auditor` pass; canvas compare if a counterpart
  exists; device check of bell → screen → back.

## 5. Assumptions & sources · Open questions

| Assumption | Source |
|------------|--------|
| In-app list, not push/system notifications | PRD + philosophy exclude *push* only |
| No producer exists, so the list ships empty | US-DEBT-2; no model/repository in code |
| Rows are newest-first with title, optional body, timestamp | convention only — no project source |

| Question | Proposed default |
|----------|------------------|
| What populates the list? | Nothing in this change; producers need their own requirement |
| Is an in-app list consistent with "no push notifications" in the MVP? | Yes (local, empty by default) — please confirm |
| Persist / dismiss / mark-as-read? | No; display-only |
| Unread dot on the bell? | No; post-MVP |
| **Should the bell lead to an always-empty screen at all?** | Alternative: keep it inert until a producer exists. **This is the main decision.** |

## 6. Impact and recommendations

- Screens: 03 Home, new Notifications · Modules: `app`; `feature:*` only if a repository contract is chosen.
- Stage 2 (screen design): **needed** — new screen and navigation target.
- Stage 3 (technical design): **needed** — new destination, and a decision on a notification model / contract.

## 7. Decision requested

☐ **Approve**  ☐ **Changes requested** — answer the open questions inline if you can, above all the bold one.
