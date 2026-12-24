# 31 · Download report

> From REQ-REP-2; technical design TD-REP-1.

**Purpose:** make a file to keep or send, with everything it holds chosen in one sheet.
## States

| State | Condition | Light | Dark | Implementation |
|---|---|---|---|---|
| Opens on File | Download was tapped | ![](../screenshots/screens/31-download-report-file-light.png) | ![](../screenshots/screens/31-download-report-file-dark.png) | `ReportDownloadScreenshotTest.file` |
| Dates and currencies open | those cards are open | ![](../screenshots/screens/31-download-report-dates-light.png) | ![](../screenshots/screens/31-download-report-dates-dark.png) | `ReportDownloadScreenshotTest.dates` |
| Groups open | What to include and its groups are open | ![](../screenshots/screens/31-download-report-groups-light.png) | ![](../screenshots/screens/31-download-report-groups-dark.png) | `ReportDownloadScreenshotTest.groups` |
| The end: entries, then privacy | the sheet is scrolled down | ![](../screenshots/screens/31-download-report-end-light.png) | ![](../screenshots/screens/31-download-report-end-dark.png) | `ReportDownloadScreenshotTest.end` |
| A choice opened in place | Paper, Language or Order was tapped | ![](../screenshots/screens/31-download-report-language-light.png) | ![](../screenshots/screens/31-download-report-language-dark.png) | `ReportDownloadScreenshotTest.language` |
| Categories opened | Categories was tapped | ![](../screenshots/screens/31-download-report-categories-light.png) | ![](../screenshots/screens/31-download-report-categories-dark.png) | `ReportDownloadScreenshotTest.categories` |
| CSV | CSV is chosen | ![](../screenshots/screens/31-download-report-csv-light.png) | ![](../screenshots/screens/31-download-report-csv-dark.png) | `ReportDownloadScreenshotTest.csv` |
| Nothing ticked, no data | no part is ticked | ![](../screenshots/screens/31-download-report-nothing-light.png) | ![](../screenshots/screens/31-download-report-nothing-dark.png) | `ReportDownloadScreenshotTest.nothing` |
| Name | Name was tapped; the keyboard is open | ![](../screenshots/screens/31-download-report-name-light.png) | ![](../screenshots/screens/31-download-report-name-dark.png) | `ReportDownloadScreenshotTest.name` |
| Password | Password was tapped; the keyboard is open | ![](../screenshots/screens/31-download-report-password-light.png) | ![](../screenshots/screens/31-download-report-password-dark.png) | `ReportDownloadScreenshotTest.password` |
| Making the report | Save to phone or Send was tapped | ![](../screenshots/screens/31-download-report-making-light.png) | ![](../screenshots/screens/31-download-report-making-dark.png) | `ReportDownloadScreenshotTest.making` |
| Could not be made | the file could not be made | ![](../screenshots/screens/31-download-report-failed-light.png) | ![](../screenshots/screens/31-download-report-failed-dark.png) | `ReportDownloadScreenshotTest.failed` |
| PDF, first page | a PDF is made | ![](../screenshots/screens/31-download-report-file-made-pdf-light.png) | same as light | `ReportFileScreenshotTest.pdf_firstPage` |
| PDF, entries | “Every entry” is ticked | ![](../screenshots/screens/31-download-report-file-made-pdf-entries-light.png) | same as light | `ReportFileScreenshotTest.pdf_entriesPage` |
| Text | Text is chosen | ![](../screenshots/screens/31-download-report-file-made-text-light.png) | same as light | — a text file has no picture; its lines are checked by `ReportFilesTest` and `ReportFileScreenshotTest` |
| CSV | CSV is chosen | ![](../screenshots/screens/31-download-report-file-made-csv-light.png) | same as light | — a CSV file has no picture; its rows are checked by `ReportFilesTest` and `ReportFileScreenshotTest` |
| Month ready | the switch is on, the 1st has come and the month had entries | ![](../screenshots/screens/31-download-report-notification-month-light.png) | same as light | — Android draws the notification; its words and target are checked by `MonthReadyNotificationTest` |

## Behavior & interactions

- **Opens on File:** Tap a format → the choices below follow it; Tap a folded card → opens it; Save to phone or Send → makes the file
- **Dates and currencies open:** Tap a chip or a date → the report’s dates; Tick a currency → counts follow
- **Groups open:** Tick a group → all its parts; Tick a part → the group shows a line when only some are ticked
- **The end: entries, then privacy:** Tick Hide notes or Hide names → names become “Person 1”
- **A choice opened in place:** Tap a choice → selected, the row closes
- **Categories opened:** Tick or untick a category → the entry count follows
- **CSV:** same as File
- **Nothing ticked, no data:** Tick a part → the buttons come back
- **Name:** Use → keeps the name
- **Password:** Set → works once both match and have 4 characters
- **Making the report:** Cancel or Back → the builder, nothing is left behind
- **Could not be made:** Try again → makes it again

## Component composition

| Element | Exact form in the final design |
|---|---|
| Sheet | Tall bottom sheet on the grey page colour, title, **Apply defaults** as blue text, close cross; the cards scroll, the footer stays |
| File card | First, always open, no arrow: four-part pill switch, then Name, Paper, Language, Password with their blue values |
| Other cards | Dates, Currencies, What to include, Entries, Privacy — in this order. Each folds; folded, one grey line says what is set |
| Checkboxes | The app’s square checkbox with a tick, and a short line when only some parts are on; group rows also show “4 of 4” and an arrow |
| Choices in place | Paper, Language and Order open their options under the row: the chosen one is tinted with a tick |
| Dialogs | Name and Password use the app’s dialog: round icon, title, short text, fields, Cancel and a blue button |
| Footer | One grey line (parts, entries, protection), then a smaller outlined **Send** at the start and a wide blue **Save to phone** at the end; at large text they stack in that order |
| Making the report | Dark layer over everything; a centred card with a turning ring, “Making your report…”, name and format, and Cancel |

## Stress behaviour

| Variant | Image |
|---|---|
| file · compact | ![](../screenshots/screens/31-download-report-file-compact.png) |
| file · font130 | ![](../screenshots/screens/31-download-report-file-font130.png) |
| groups · compact | ![](../screenshots/screens/31-download-report-groups-compact.png) |
| groups · font130 | ![](../screenshots/screens/31-download-report-groups-font130.png) |
| password · compact | ![](../screenshots/screens/31-download-report-password-compact.png) |
| password · font130 | ![](../screenshots/screens/31-download-report-password-font130.png) |

| Variant | Behaviour |
|---|---|
| Compact 320–360dp | Everything scrolls; the day grid keeps seven equal columns and bleeds up to 2dp; the footer of the sheet is pinned |
| Text 130–200% | Header action moves under the title; the legend becomes one sentence; tabs scroll with a soft edge; amounts move under names |
| Long content | Names wrap to two lines, amounts are never cut |
| Short window | Page and sheet content scroll; sheet title and footer stay |
| Right-to-left | Mirrored; amounts and ranges keep their direction |

## Annotations

![](../screenshots/screens/31-download-report-file-annotated.png)

![](../screenshots/screens/31-download-report-making-annotated.png)

### ① Apply defaults

- **Concern:** behaviour
- **Requirement:** R22
- **What happens:**
  - When tapped → every choice returns to the first setup, dates return to those of the page, name and password are cleared.
- **Not shown in the design because:** seen after the tap

### ② File — name and password

- **Concern:** rule · privacy
- **Requirement:** R16, R17, C19, C26
- **What happens:**
  - When the name is not edited → it follows the dates and the language.
  - When it holds characters a file cannot have → they are left out; an empty name returns to the suggested one.
  - When the sheet closes or the app locks → the password is forgotten.
- **Not shown in the design because:** values change over time

### ③ Sections — counts

- **Concern:** state
- **Requirement:** R18–R20, C18, C20, C21
- **What happens:**
  - When dates change → currencies and categories without entries leave the lists; what was unticked stays unticked.
  - When CSV is chosen → only "Every entry" can be included; the earlier ticks return with another format.
  - When the last currency or category is unticked → it stays ticked.
- **Not shown in the design because:** depends on the data

### ④ Save to phone and Send

- **Concern:** failure · privacy
- **Requirement:** R21, C23, C24
- **What happens:**
  - When the save window is closed without a place → back to the builder, choices kept, no message.
  - When the copy fails → a message with Try again; the made file is kept until then.
  - When Android closes the app during the save window → the copy still finishes on return.
  - When a report was sent → the private copy stays until the next app start.
- **Not shown in the design because:** happens in another app

### ⑤ Making your report

- **Concern:** state
- **Requirement:** R25, C31–C33
- **What happens:**
  - When Cancel or Back is tapped → the work stops, the unfinished file is removed.
  - When the app locks meanwhile → the work stops; the choices are kept.
- **Not shown in the design because:** happens in time

### ⑥ The signature on a PDF and a picture

- **Concern:** trust · readability
- **Requirement:** R16, C36
- **What happens:**
  - When a PDF is made → the first page has the logo in its top corner, woven from fine pale lines like the ground of a banknote and cut to a quarter circle that reaches from the corner to the middle of the page; it is so pale that every word over it stays readable.
  - When a picture is made → the same signature, as wide as the picture.
  - On later pages, in a text or CSV → no signature.
- **Not shown in the design because:** the other kinds of file have nothing to show

## Built differently from the image

| Element | In the image | In the app | Why |
|---|---|---|---|
| Date fields, dialogs, checkboxes, buttons, sheet header | drawn for this sheet | the app's shared ones | one look across the app |
| Languages | English first, then Thai | the app's own order: English, Myanmar, Thai | same order as in More |
| Password dialog with both fields cleared | Set | the button reads Remove | says what it does |
| PDF page | a narrow page with two biggest expenses | true A4 or Letter with longer bars and five biggest expenses | the real paper size |
| Large text | one row | the format switch is 2 × 2, **Apply defaults** goes under the title, the two buttons stack | the words stay whole |

In the files, CSV column names and types are English in every language, so a spreadsheet can be reused; category names are the user's own.
