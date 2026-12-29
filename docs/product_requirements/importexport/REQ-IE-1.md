# REQ-IE-1 — Export (ZIP/JSON, optional password) and import review

> **Service:** `feature:importexport` · **Screens:** 13 More → Data export · Import picked · **Priority:** 🔴 Must
> **Status:** 📝 Draft — derived from the canvas designs; awaiting review
> **Builds on:** US-IE-1, US-IE-2
> **Replaced in part by [REQ-IE-2](REQ-IE-2.md):** R1 (formats and file list), R3 (share window), R5 (CSV and JSON files), R6, R7, R10, A1–A3. R2, R4, R8 and R9 stay.

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | Export offers **ZIP (CSV)** (one CSV per feature: expenses, events, loans, shared costs) and **JSON** (one file); an expense carries its tax and percent ([REQ-LOG-2](../logging/REQ-LOG-2.md) R14); the chosen format is highlighted and a file list previews what will be exported. |
| R2 | An optional password encrypts the zip; the screen warns it is required to import the backup; an empty password exports unencrypted. The password is never stored or logged. |
| R3 | Export runs entirely on the device and hands the file to the system share/save sheet; nothing is uploaded. |
| R4 | Expense rows include the `@` event/loan tag; amounts use the entry currency and the saved rate. |
| R5 | Import accepts CSV, JSON or an exported ZIP; after picking, the screen shows the file name, "N records found" and **Import N records**; an encrypted zip asks for the password first. |
| R6 | Import validates every row before writing anything; invalid rows are listed with the reason and the import writes nothing if any blocking error exists *(Q1)*. |
| R7 | Imported records are merged, never overwriting existing records with the same id unless the user chooses *(Q2)*. |
| R8 | A backup (format 3) also carries categories and repeating bills, and import brings them back; older backups import as before. *Added by [REQ-SYNC-3](../sync/REQ-SYNC-3.md) R7.* |
| R9 | A ZIP also carries plans, friends, paybacks, settings and the profile with its picture. Import brings back every kind, also without expenses, and asks whether to bring back settings and profile. *Added by [REQ-MORE-5](../app-shell/REQ-MORE-5.md) R17, R18.* |
| R10 | Import also lists the backups in the user's Google Drive and imports them like a file; one can be deleted there after a question. *Added by [REQ-MORE-5](../app-shell/REQ-MORE-5.md) R29, R30.* |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Export ZIP, no password | A zip with 4 CSVs | R1, R3 |
| C2 | Export with a password | Encrypted zip; import asks for it | R2, R5 |
| C3 | Pick backup with 42 records | "42 records found" | R5 |
| C4 | A row with a negative amount | Import blocked with the row listed | R6 |

## Added states (design review round 2)

| ID | Requirement |
|---|---|
| A1 | Import shows progress (processed of total rows) and a **Cancel import** action; it is all-or-nothing, so cancelling or failing leaves existing records unchanged. |
| A2 | An import error names the first invalid row and reason and offers **Choose another file**; it never shows the file's path or full content. |
| A3 | An export error names the cause when known (e.g. no free space), offers **Try again**, and leaves no partial file. |

## Answered questions

- **Q1 Partial imports.** All or nothing; records that cannot be read are named first and left out (REQ-IE-2 R13, R15).
- **Q2 Duplicates.** The record on the phone stays (REQ-IE-2 R14).
- **Q3 Encryption.** AES-256 ZIP.
