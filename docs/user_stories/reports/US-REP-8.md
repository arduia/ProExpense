# User Story

> **ID:** US-REP-8 · **Service:** `feature:reports` · **Screen:** [31 Download report](../../../design-system-spec/screens/31-download-report.md)
> **Priority:** 🟡 Should · **Status:** ✅ Implemented · **Persona:** any user
> **Requirement:** [REQ-REP-2](../../product_requirements/reports/REQ-REP-2.md) R15–R22, R25

## Title

> Download a report

---

## User Story

**As** any user
**I want to** save or send a report with exactly the parts I choose
**So that** I can keep it, print it or show it to someone

---

## Acceptance Criteria

### Scenario 1 — CSV (C18)

**Given** the builder is open

**When** I choose CSV

**Then** Paper is greyed and only entries are written

### Scenario 2 — Password (C19)

**Given** I type two different passwords

**When** I tap Set

**Then** a message says so and nothing is set

### Scenario 3 — Currencies (C20)

**Given** only baht is ticked

**When** I look at the totals

**Then** they are in baht

### Scenario 4 — Nothing ticked (C21)

**Given** one part is ticked

**When** I untick it

**Then** "Tick at least one part" shows and both buttons are off

### Scenario 5 — Hide names (C22)

**Given** names are hidden and loans are included

**When** the file is made

**Then** people read "Person 1" and loans and shared bills carry no notes

### Scenario 6 — Not saved (C23)

**Given** the chosen place is full or missing

**When** the copy fails

**Then** "The report was not saved" shows with Try again

### Scenario 7 — Saved behind the lock (C24)

**Given** a PIN is set

**When** I choose a folder and unlock

**Then** Reports shows that the file is saved

### Scenario 8 — Same figures (C25)

**Given** a month is shown

**When** I make its PDF

**Then** every figure equals the page

### Scenario 9 — Kept choices (C26)

**Given** I set the builder up and closed it

**When** I open it again

**Then** the choices are there, without the password, on the dates of the page

### Scenario 10 — Making the report (C31, C32)

**Given** I tapped Save to phone or Send

**When** the overlay shows

**Then** nothing behind it reacts, and Cancel or Back returns to the same choices without a file

### Scenario 11 — Could not be made (C33)

**Given** the file cannot be made

**When** the overlay closes

**Then** "The report could not be made" shows with Try again

### Scenario 12 — Order of the buttons (R21)

**Given** the builder is open, at any text size

**When** I look at the footer

**Then** Send comes first and Save to phone comes last

### Scenario 13 — Only some kinds of data

**Given** I use only a part of the app, for example without bills, spending or loans

**When** I make a report with every part ticked

**Then** the file is made from what is there

### Scenario 14 — The mark of the app (C36)

**Given** I make a PDF or a picture

**When** I look at the first page

**Then** the Pro Expense logo, woven from fine pale lines like the ground of a banknote, fills a quarter circle from the top right corner to the middle of the page (in a picture, to its left edge), barely visible behind the words; later pages, text and CSV have none

---

## Functional Requirements

* [x] The file is made on the phone; no network is used.
* [x] The builder says that the file is not protected by the PIN; a password makes an encrypted ZIP and is never saved.
* [x] Text that starts like a formula is written as text in a CSV (C30).
