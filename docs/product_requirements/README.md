# Product requirements — screen redesign (v2)

Requirements derived from the stable Blue Banking canvas designs (Splash, Home, Journal, Events, More)
and the remaining core-flow screens added to the canvas. Each REQ states scope, requirements (R), cases (C) and
open questions (Q) with a proposed default. They build on the existing user stories in
[`../user_stories/`](../user_stories/README.md); where a design changes a story, the REQ says so and the
story is updated when the REQ is approved (AGENTS.md Step 4.5).

| Service | Requirement | Screens |
|---|---|---|
| app-shell | [REQ-HOME-2](app-shell/REQ-HOME-2.md) | Home |
| app-shell | [REQ-MORE-1](app-shell/REQ-MORE-1.md), [REQ-MORE-5](app-shell/REQ-MORE-5.md) | More + sub-screens, Clear data |
| onboarding | [REQ-ONB-1](onboarding/REQ-ONB-1.md), [REQ-ONB-2](onboarding/REQ-ONB-2.md) | Splash, intro, profile, Google sign-in |
| logging | [REQ-LOG-1](logging/REQ-LOG-1.md), [REQ-LOG-2](logging/REQ-LOG-2.md) | Add expense, tax on an expense |
| history | [REQ-HIS-1](history/REQ-HIS-1.md), [REQ-HIS-2](history/REQ-HIS-2.md), [REQ-HIS-3](history/REQ-HIS-3.md) | Journal, detail |
| plan | [REQ-PLN-1](plan/REQ-PLN-1.md), [REQ-PLN-2](plan/REQ-PLN-2.md), [REQ-PLN-3](plan/REQ-PLN-3.md) | Plans: Events, Trips, Group costs |
| loan | [REQ-LOAN-1](loan/REQ-LOAN-1.md) | Loan |
| sharedcost | [REQ-SHC-1](sharedcost/REQ-SHC-1.md) | Shared costs |
| categories | [REQ-CAT-1](categories/REQ-CAT-1.md) | Categories |
| reports | [REQ-REP-2](reports/REQ-REP-2.md) (replaces [REQ-REP-1](reports/REQ-REP-1.md)) | Reports, choose dates, download report, entries behind a figure |
| auth | [REQ-AUTH-1](auth/REQ-AUTH-1.md) | PIN |
| importexport | [REQ-IE-1](importexport/REQ-IE-1.md), [REQ-IE-2](importexport/REQ-IE-2.md) | Export / import |
| sync | [REQ-SYNC-1](sync/REQ-SYNC-1.md), [REQ-SYNC-2](sync/REQ-SYNC-2.md), [REQ-SYNC-3](sync/REQ-SYNC-3.md), [REQ-SYNC-4](sync/REQ-SYNC-4.md) | Google Drive sync engine, one Drive connection, protected monthly files, cloud sync status |
| product | [REQ-PRD-1](product/REQ-PRD-1.md) | Product direction: capture, people, on-device AI (Home, More, People, widget) |

Status: 📝 Draft until the user approves each; then ✅ Approved and the design specification
(`design-system-spec/screens/`, with annotations) is refined from it.


## Decisions resolved in design review round 2

| ID | Decision |
|---|---|
| Q1 | Brand blue: fills with white text use `#0277BD`; blue text on light backgrounds uses `#0269A4`; `#039BE5` stays for non-text accents only. |
| Q2 | Muted text `#616161`; status colours: success `#2E7D32`, danger `#C62828`, warning text `#8A5A00` (all ≥ 4.5:1 on their surface). |
| Q3 | Minimum text size is 12sp everywhere; larger is preferred for body and amounts. |
| Q4 | Every tap target is at least 48×48dp. |
| Q5 | The missing states are drawn and specified (see each REQ's "Added states"). |
| Q6 | Naming: the Home tile, the tab and the screen are **Events**; the Journal range control is **Date range**. |
| Q7 | Amount decimals follow the currency's minor unit; the decimal key is hidden for 0-decimal currencies. |
