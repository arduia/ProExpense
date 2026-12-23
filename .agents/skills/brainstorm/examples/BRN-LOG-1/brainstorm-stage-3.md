# BRN-LOG-1 Recurring expenses — Stage 3: Option details & final approval  *(worked example)*

*Illustrative only: REQ-LOG-2 is not a requirement of the project.*

## Part 1 — Option details

### Option B — Templates

**1. Detail.** Any expense can be saved as a template from its detail screen (**Save as
template**). Add expense shows the templates as a chip row above the keypad; one tap fills
category, amount, currency and note, and the user saves. Templates are edited or deleted from
More → Templates.

**2. Scope**
| In | Out |
|----|-----|
| Save as template · chip row on Add expense (most-used first, max 8 visible, scrolls) · edit / delete templates | Dates, due items, reminders · auto-posting · variable amounts |

**3. Trade-offs.** The cheapest and most flexible option, and the user stays in full
control. It solves re-typing but **not forgetting**: nothing tells the user a bill is due, so the
stage 1 problem ("Home and Reports understate the month") is only half solved. It also adds a row
to the 5-second logging screen, which costs a little speed for every entry, repeating or not.

**4. Design**
- *Add expense:* a horizontal chip row between the amount field and the keypad; chips use the
  shared category chip (icon + name), with a fading edge when it overflows. Tapping a chip fills
  the form and highlights the chip; tapping it again clears it.
- *Expense detail:* a **Save as template** text action in the overflow menu; a snackbar confirms.
- *More → Templates:* a list with the shared row component; swipe to delete with undo; tap to edit
  in the Add expense form.
- *Empty state:* no chip row at all when there are no templates (no empty placeholder).
- Light and dark from Blue Banking tokens; 48dp touch targets; chips readable at 200% font scale.

**5. Technical flexibility.** A template table in `feature:logging` (`commonMain` model, Room on
Android); no scheduling, so nothing runs in the background. The same template model can later be
the *source* of a due list (option C), of favourites, and of import/export without redesign.

**6. Security considerations.** Templates hold the same data as expenses (amount, note) — stored
in the same local database under the PIN lock, included in export only if the user exports
templates, never logged in plain text, no network. No new permission.

### Option C — Due list

**1. Detail.** Any expense can be marked **Repeats monthly** or **Repeats yearly** in its detail
screen. On each due date an item appears in a **Due** card on Home with name, amount and date.
**Log** opens Add expense prefilled (amount editable, date = due date); one more tap saves it.
**Skip this time** hides that item until the next date. When notifications are on (REQ-NOTIF-1),
an optional reminder is sent on the due date. Nothing is ever posted without the user.

**2. Scope**
| In | Out |
|----|-----|
| Repeat rule (monthly — last day when the day is missing; yearly) · Due card on Home · prefilled Add expense · skip · stop repeating · optional reminder | Weekly / custom rules · variable bills · income · auto-posting |

**3. Trade-offs.** Solves **both** re-typing and forgetting while the user confirms
every entry, and keeps working with notifications off. The cost: Home gets one more card, a
scheduling rule has edge cases (month ends, missed months, time zones) that need tests, and a
reminder ties it to the notifications feature. Medium effort versus B's low.

**4. Design**
- *Home:* a **Due** card above Recent — each row: category icon, name, amount, due date, a
  **Log** text action; collapsed after 3 rows with "Show all (n)"; overdue rows show the date in
  the warning colour. No card at all when nothing is due.
- *Due row actions:* **Log** → Add expense prefilled; long-press or the row's menu → **Skip this
  time** / **Stop repeating**; skip shows an undo snackbar.
- *Expense detail:* a **Repeats** row (Off / Monthly / Yearly) opening a small bottom sheet;
  the next due date is shown under it.
- *Reminder (optional):* one notification per due item, text "Rent is due — tap to log", opening
  the prefilled Add expense; only when Notifications is on in More.
- *Missed months:* one row per missed date, oldest first.
- Light and dark from Blue Banking tokens; 48dp touch targets; amounts follow the currency's
  minor unit; card readable at 200% font scale.

**5. Technical flexibility.** A repeat-rule model plus a pure `dueItems(rules, today)` function in
`feature:logging` `commonMain` — no background job; due items are computed at app open, so it is
offline and iOS-ready. `app` composes the Home card; `feature:notifications` is only called from
`app` (no feature→feature dependency). New rule kinds (weekly, custom), "ask amount each time" and
a monthly fixed-costs figure in Reports fit the same model; templates (B) can be added later on top.

**6. Security considerations.** Rules live in the local database under the PIN lock; a due item
never shows on Home while the app is locked. The reminder text shows **name only, never the
amount**, so nothing sensitive appears on the lock screen; no reminder unless the user opted in
(REQ-NOTIF-1); no network; rules are included in export/import with the expenses. No new
permission beyond the existing opt-in notification permission.

### Alignment with stage 1

| Stage 1 goal / boundary | B Templates | C Due list |
|-------------------------|-------------|------------|
| G1 — no re-typing | ✅ one tap fills the form | ✅ **Log** opens it prefilled |
| G2 — not forgotten | ❌ nothing tells the user a bill is due | ✅ Due card on the date, optional reminder |
| G3 — user confirms | ✅ the user saves each entry | ✅ nothing is posted without the user |
| Scope: fixed amounts, no bank data | ✅ | ✅ |

### Side by side

| | B Templates | C Due list |
|---|---|---|
| Solves re-typing / forgetting | ✅ / ❌ | ✅ / ✅ |
| Effort | Low | Medium |
| Logging-screen speed | −1 row on every entry | unchanged |
| Grows into | favourites, due list | weekly rules, variable bills, templates |
| Security surface | none new | lock-screen reminder text (name only) |

**Recommendation:** C — it solves the whole stage 1 problem; B stays on record as a later
enhancement on the same model.

### Refinement log

| Round | Option | Requester (verbatim) | What changed |
|-------|--------|----------------------|--------------|
| 1 | C | "Collapse after 3 is too many on a small phone — make it 2." | Kept at 3 after a check of the 360dp layout; reason added under Design (2 hides the third bill of a typical month). Requester accepted. |
| 2 | C | "Skip should have undo." | Design: skip shows an undo snackbar; Detail and Scope updated. |
| 3 | C | "Should the reminder show the amount?" | No — Security: name only on the lock screen; noted as a deliberate choice. |
| 4 | B | "If we pick C, can B come later on the same data?" | Technical flexibility of B and C: templates can reuse C's repeat-rule model; B recorded as a future enhancement. |
| 5 | C | "Let's go with C." | C is the option to finalize; B recorded as a future enhancement; Part 2 completed and presented. |

**Option to finalize:** C — chosen in round 5; B kept as a future enhancement.

## Part 2 — Final solution package

### 1. Complete document — REQ-LOG-2 Recurring expenses

*Shortened for the example; a real run fills in every section of the pipeline requirement template.*

| Section | Content |
|---------|---------|
| Problem statement | From stage 1 |
| Summary | Repeating bills (monthly/yearly) appear as Due items on Home; the user logs each with one tap or skips it; optional reminder |
| Scope | Part 1, option C, heading 2 |
| Current behaviour | No repeat concept (REQ-LOG-1 §Out of scope) |
| Requirements | R1–R6 (repeat rule, Due card, prefilled log, skip, stop, reminder) |
| Cases | C1 month end · C2 missed months · C3 amount changed · C4 nothing due · C5 app locked · C6 notifications off |
| Design | Part 1, option C, heading 4 + the design set below |
| Technical notes | Repeat-rule model + `dueItems(rules, today)` in `feature:logging` `commonMain`; Home card in `app`; no feature→feature dependency |
| Security | Part 1, option C, heading 6: PIN lock hides Due items; reminder shows name only; opt-in only; local storage; included in export |
| Non-functional | Offline; iOS-ready (KMP); 48dp targets; 200% font scale |
| Required verification | Unit tests R1–R6 / C1–C6; Roborazzi per designed state; state matrix for the Due card (log, skip, undo); iOS compile |
| Decision history | Stage 2: A 3.25, B 3.80, C 4.80; stage 3: B vs C; **C chosen**, **B recorded for later** |
| Open questions | none |

### 2. Complete designs

| Screen | States | Images |
|--------|--------|--------|
| Home — Due card | 1 item · 3+ collapsed · expanded · overdue · nothing due (no card) | `design/final-home-due-{one,collapsed,expanded,overdue,none}-{light,dark}.png` |
| Due row actions | menu open · skipped + undo snackbar | `design/final-due-{menu,skip-undo}-{light,dark}.png` |
| Expense detail | Repeats Off · Monthly (next date shown) · sheet open | `design/final-detail-repeat-{off,monthly,sheet}-{light,dark}.png` |
| Add expense | prefilled from a due item | `design/final-add-prefilled-{light,dark}.png` |
| Reminder | notification (name only) | `design/final-reminder.png` |
| Flow | Detail → Due card → Add expense → Home | `design/final-flow.png` |

### 3. Final check

| Check | Result |
|-------|--------|
| Every stage 1 goal (G1–G3) is met | ✅ |
| Every document listed in stage 1 is delivered (requirement, screen designs) | ✅ |
| Every requirement R has a case and a design state | ✅ |
| Every screen in the document has its designs | ✅ |
| No drift from what was agreed in the rounds | ✅ |

**Requester decision:** "approved" → ✅ final approval; **solution final.** REQ-LOG-2 recorded as ✅ Approved; the pipeline was not named, so nothing was built.
