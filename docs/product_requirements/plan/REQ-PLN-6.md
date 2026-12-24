# REQ-PLN-6 — Plan description

> **Service:** `feature:plan` · **Screens:** New / Edit plan (Event, Trip, Group cost), Plan detail · **Priority:** 🔵 Phase 2
> **Status:** ✅ Implemented (approved by the requester, 2026-12-23, option B) · **Extends:** [Plan core](index.md#plan-core-shared-rules-referenced-by-all-three-prds) PC1, PC9, PC11; [REQ-PLN-4](REQ-PLN-4.md) S1–S2; [REQ-PLN-5](REQ-PLN-5.md) R1, R7

## Summary

A plan can carry a short free-text description, such as the address, times, a booking reference or who to ask for. The
user writes it while setting the plan up or later in Edit, and reads it on the plan's page. It is always optional and
never slows down creating a plan.

## Scope

**In scope**
- One optional description per plan, for all three plan types: add, change, clear, read.
- Export, import and opt-in sync of the description.

**Out of scope**
- Descriptions on event items, funds or friends.
- Formatting, attachments, photos, tappable links, phone numbers or addresses.
- Showing or searching the description on the Plans hub, Home, Journal or Reports.

## Current behaviour

- A plan holds a name, type, currency, limit, dates and status; there is no free text (`core/domain/.../Plan.kt`).
- All three types share one setup screen (`PlanSetupScreen.kt`) and one page (`PlanDetailScreen.kt`).
- Leaving setup with changes asks "Discard this plan?" (REQ-PLN-4 S1).
- Plan files ignore unknown extra columns when read (`PlanCsv.kt`, PC11).

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | The system shall offer a **Description (optional)** field when creating and when editing an Event, a Trip and a Group cost. It is the **last section of the form** for every type (event: after the items; trip: after the currency; group cost: after friends and the starting fund). It accepts several lines, starts sentences with a capital, and Enter adds a line. |
| R2 | The system shall accept at most **500 characters**, show the count as "95/500", and stop accepting characters at the limit, including in pasted text. |
| R3 | The system shall trim spaces and blank lines at both ends when saving and keep line breaks inside the text. A description that is blank after trimming is saved as none. |
| R4 | The system shall never require a description: the name keeps the focus when setup opens, and an empty description never blocks or delays saving. |
| R5 | The system shall treat the description like every other setup field: it is kept when the type changes, on rotation and when a save fails, and an unsaved change to it makes Back ask "Discard this plan?". |
| R6 | The system shall show a saved description on the plan's page, in an **About** section below the money summary, for active, closed and archived plans. Text longer than four lines starts shortened, with **Show more** / **Show less**. |
| R7 | A plan without a description shall show no About section at all: no heading, placeholder, add button or gap. The description is then added through Edit plan. |
| R8 | The system shall let the description change only while the plan is active; a closed plan shows it read-only, without the **Edit plan** link (PC7). |
| R9 | The system shall keep the description unchanged, line breaks, quotes, commas and emoji included, through export, import and opt-in sync. A file without a description still imports; a sync file written by an app version that does not know descriptions never erases the one on this device, and importing an older file over an existing plan keeps its description. |
| R10 | Existing plans shall keep all their data after the update and have no description. |

### Wording

| Key meaning | English | Meaning for th / my |
|-------------|---------|---------------------|
| Field label | Description (optional) | extra details about the plan, not required |
| Field placeholder | Place, times, booking number… | examples of what is useful to keep here |
| Expand / collapse | Show more / Show less | read the rest / shorten again |
| Heading on the page | About | what this plan is about |
| Link beside the heading | Edit plan | the existing wording, opens the same form |

| English | Thai | Burmese |
|---------|------|---------|
| Description (optional) | รายละเอียด (ไม่บังคับ) | အကြောင်းအရာ (မထည့်လည်းရ) |
| Place, times, booking number… | สถานที่ เวลา เลขที่จอง… | နေရာ၊ အချိန်၊ ဘိုကင်နံပါတ်… |
| About | เกี่ยวกับแผนนี้ | အစီအစဉ်အကြောင်း |
| Show more / Show less | แสดงเพิ่มเติม / แสดงน้อยลง | ပိုပြရန် / လျှော့ပြရန် |

Thai and Burmese still need a native speaker's review.

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | New event with a two-line description, Create | The plan's page shows the text with its line break | R1, R3, R6 |
| C2 | Create a trip and a group cost with a description | Same as C1 for both types | R1 |
| C3 | Create a plan without touching the field | Saved as before; the page has no placeholder and no gap | R4, R7 |
| C4 | Only spaces and blank lines | Saved as no description | R3, R7 |
| C5 | 500 characters; then type one more; paste 600 | 500 kept each time; the count reads "500/500" | R2 |
| C6 | Write a description, switch Event → Trip | The text is still there | R5 |
| C7 | Edit only the description, press Back | "Discard this plan?"; Keep editing returns with the text | R5 |
| C8 | Edit, clear the description, Save | The page shows none | R1, R7 |
| C9 | Text longer than the shortened view | Show more opens all of it, Show less shortens it; short text has neither | R6 |
| C10 | Closed plan with a description | Shown, not editable; Reopen allows Edit again | R6, R8 |
| C11 | Text with a comma, quotes, a line break and an emoji, exported and imported | Identical text | R9 |
| C12 | Import a file written before this change | New plans import with no description; a plan already here keeps its own | R9 |
| C13 | Sync file from an app version without descriptions, newer than this device's plan | Its other changes are taken; the description here stays | R9 |
| C14 | Update the app with plans stored | Every plan, item, friend and expense link intact | R10 |

## Non-functional constraints

- Personal text: stored only in the encrypted local database, never logged, never drawn above the PIN lock (PC11).
- Offline; no network call and no new permission.
- 48 dp touch targets; nothing clipped at 200 % text; long words wrap (PC14).

## Required verification

- Unit tests for R2, R3, R5, R8, R9 and R10, including the upgrade of a stored database and an older sync file.
- State matrix: opening a plan, saving an edit and Show more / Show less, each with its in-between states; the page never flashes "no description" while a plan loads.
- Navigation: on-screen back and system back from setup both ask before discarding a changed description.
- Roborazzi for each designed state, light and dark, compared with the approved mockups.
- Wording test for the new keys in English, Thai and Burmese.
- `./gradlew verifyAll`, including the iOS compile.

## Impact

- **Screens:** New / Edit plan, Plan detail · **Modules:** `core:domain`, `core:storage`, `feature:plan` · **Other requirements:** extends PC1 with an optional description
- **Design:** needed · approved option: B · its own section, with the field last in the form and the section hidden when empty
- **Stage 3 (technical design):** needed — the stored data, export and sync formats change

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| "Plans" means the Event, Trip and Group cost plans, all three | the request; Plan core PC1 |
| 500 characters | expense notes allow 500 (`FinanceRecord.MAX_NOTE_LENGTH`) |
| Optional, focus stays on the name | philosophy belief 2, speed beats completeness |
| Missing part in an older sync file keeps the phone's own value | how plan rates already behave (`PlanSyncCsv.kt`) |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Should text be selectable on the page, to copy a booking number? | Not now; Edit allows copying |
| Should the Plans hub show a line of it? | No, the hub cards stay about money |
