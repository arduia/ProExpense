# REQ-CAT-1 — Categories: defaults, custom, reorder, edit and duplicate-name validation

> **Service:** `feature:categories` · **Screens:** 11 Category List (list, edit, duplicate name) · **Priority:** 🔴 Must
> **Status:** 📝 Draft — derived from the canvas designs; awaiting review
> **Builds on:** US-CAT-1…3

## Summary

A single list manages categories: **Default** (locked, always first, 9) and **Custom** (drag to reorder),
with a type per category (Expense or Income), an icon and a colour. The order here mirrors the chip order
in Add Expense.

## Scope

**In scope:** list sections and counts, create/edit sheet (type, name ≤ 30, icon, colour), duplicate-name validation, drag reorder, delete with reassignment.
**Out of scope:** sub-categories, category budgets, importing categories.

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | The list shows **Default** ("always first", count) then **Custom** ("drag to reorder", count); default categories show a Locked marker and cannot be edited, reordered or deleted (US-CAT-1). |
| R2 | **Create new category** opens the sheet: type (Expense/Income), name (1–30, counter), icon, colour; **Save changes** is disabled until valid. |
| R3 | Names are unique per type, case-insensitive on the trimmed text; a duplicate shows "A category named “{name}” already exists" and blocks Save. |
| R4 | Custom categories can be reordered by drag with a handle and an accessible move up/down alternative; the new order is saved immediately and used by Add Expense chips and Journal filter chips. |
| R5 | Editing a custom category updates its name, icon and colour everywhere; the type can be changed only when it has no entries *(Q1)*. |
| R6 | Deleting a custom category asks for confirmation and reassigns its entries to **Uncategorized** (US-CAT-3 S2); Uncategorized is not listed or editable. |
| R7 | The footer line "Order here mirrors chip order in Add Expense" is shown under the custom list. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Fresh install | 9 defaults, 0 custom | R1 |
| C2 | Create "Coffee runs" | Appears in Custom and in Add chips | R2, R4 |
| C3 | Create "food" | "A category named “food” already exists" | R3 |
| C4 | Drag Pet care above Coffee runs | New order in Add and Journal | R4 |
| C5 | Delete a category with 12 entries | Entries become Uncategorized | R6 |
| C6 | Tap a default category | No edit sheet | R1 |

## Added states (design review round 2)

| ID | Requirement |
|---|---|
| A1 | Deleting a custom category asks for confirmation naming the number of records using it; confirming moves them to Uncategorized and deletes no record. Built-in categories have no delete action. |

## Open questions

- **Q1 Changing type.** Proposed: allowed only with no entries.
- **Q2 Icon/colour sets.** Proposed: a fixed palette from the design tokens; no free colour picker.
