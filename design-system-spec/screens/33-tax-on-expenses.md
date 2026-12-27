# 33 · Tax on expenses

**Flow:** More · **Requirement:** REQ-LOG-2 · **Design:** TD-LOG-1  
**Purpose:** Turn the recording of tax on, set the usual percent and choose the categories it is offered for.

## States

| State | Shows when | Light | Dark | Implementation |
|---|---|---|---|---|
| Reading the setting | the setting has not been read: header only | ![](../screenshots/screens/33-tax-reading-light.png) | ![](../screenshots/screens/33-tax-reading-dark.png) | `TaxScreenshotTest.tax_reading` `TaxScreenshotTest.tax_reading_dark` |
| Off (default) | tax was never turned on | ![](../screenshots/screens/33-tax-off-light.png) | ![](../screenshots/screens/33-tax-off-dark.png) | `TaxScreenshotTest.tax_off` `TaxScreenshotTest.tax_off_dark` |
| First percent | the switch was turned on without a percent | ![](../screenshots/screens/33-tax-first-percent-light.png) | ![](../screenshots/screens/33-tax-first-percent-dark.png) | `TaxScreenshotTest.tax_first_percent` `TaxScreenshotTest.tax_first_percent_dark` |
| Percent missing | the percent sheet was closed without a percent; Save waits | ![](../screenshots/screens/33-tax-percent-missing-light.png) | ![](../screenshots/screens/33-tax-percent-missing-dark.png) | `TaxScreenshotTest.tax_percent_missing` `TaxScreenshotTest.tax_percent_missing_dark` |
| On | a percent and a category are chosen | ![](../screenshots/screens/33-tax-on-light.png) | ![](../screenshots/screens/33-tax-on-dark.png) | `TaxScreenshotTest.tax_on` `TaxScreenshotTest.tax_on_dark` |
| Last category tapped | the only chosen category was tapped | ![](../screenshots/screens/33-tax-last-category-light.png) | ![](../screenshots/screens/33-tax-last-category-dark.png) | `TaxScreenshotTest.tax_last_category` `TaxScreenshotTest.tax_last_category_dark` |
| Percent above 100 | more than 100 was typed; Done waits | ![](../screenshots/screens/33-tax-percent-over-light.png) | ![](../screenshots/screens/33-tax-percent-over-dark.png) | `TaxScreenshotTest.tax_percent_over` `TaxScreenshotTest.tax_percent_over_dark` |
| Turned off, not saved | the switch was turned off after being on | ![](../screenshots/screens/33-tax-turned-off-light.png) | ![](../screenshots/screens/33-tax-turned-off-dark.png) | `TaxScreenshotTest.tax_turned_off` `TaxScreenshotTest.tax_turned_off_dark` |
| Save failed | the setting could not be stored | ![](../screenshots/screens/33-tax-save-failed-light.png) | ![](../screenshots/screens/33-tax-save-failed-dark.png) | `TaxScreenshotTest.tax_save_failed` `TaxScreenshotTest.tax_save_failed_dark` |

## Behavior & interactions

- Off by default, on a new install and after an update. Off shows the switch and one line only.
- The first turn-on opens **Usual tax** at once. Closing it without a percent leaves **Set percent**.
- **Save** needs a change, a percent above 0 and up to 100, and at least one category while on. It returns to More, which shows the percent.
- On-screen back and system back return to More without saving. An open sheet closes first.
- In the sheet the first digit replaces the figure shown; ⌫ and the decimal key edit it.

## Component composition

`ProFlatHeader`, `ProCard` with `proSwitchRow` and `ProSwitch`, `CategoryMultiPicker` (`CategoryChip` with a tick), `ProButton`, `ProBottomSheetHost` with `ProFigureSheetContent`, `ProToastHost`.

## Stress behaviour

| Variant | Behaviour | Proof |
|---|---|---|
| 360×640, 130% and 200% text | The page scrolls under a pinned **Save** with a soft edge; text wraps, nothing is cut | `TaxScreenshotTest.tax_on_compact_font130` `TaxScreenshotTest.tax_on_compact_font200` |
| Sheet at 360×640, 200% text | The keypad scrolls; **Cancel** and **Done** stay in reach | `TaxScreenshotTest.tax_percent_compact_font200` |
| Short window 844×390 | Same: content scrolls, actions stay | `TaxScreenshotTest.tax_on_landscape` `TaxScreenshotTest.tax_percent_landscape` |

## Annotations

![](../screenshots/screens/33-tax-annotated.png)

### ① Record tax

- **Concern:** state
- **Requirement:** R1, R3, C3
- **What happens:**
  - When the setting is still being read → only the header is drawn, so Off never flashes before On.
  - When it is turned off and saved → percent and categories are remembered, and saved taxes stay on their expenses.

### ② Usual tax

- **Concern:** rule
- **Requirement:** R5
- **What happens:**
  - When tapped → the percent sheet opens; two decimals at most, above 0 and up to 100.
  - The example always uses $54 in the home currency; it is an illustration, not a figure of the user.

### ③ Categories with tax

- **Concern:** rule
- **Requirement:** R4, C14
- **What happens:**
  - When the last chosen one is tapped → it stays chosen and the reason appears.
  - When a chosen category was deleted elsewhere → it is left out here; with none left, Save waits and More reads **Choose category**.
  - Income categories are not listed.

### ④ Save

- **Concern:** failure
- **Requirement:** R3
- **What happens:**
  - When saving fails → the page and every choice stay, a message says so, and Save tries again.
  - When the page is left while saving → the save still finishes.
